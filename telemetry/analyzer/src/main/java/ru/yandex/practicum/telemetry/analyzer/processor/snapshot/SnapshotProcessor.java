package ru.yandex.practicum.telemetry.analyzer.processor.snapshot;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.SensorsSnapshotAvro;
import ru.yandex.practicum.telemetry.analyzer.config.kafka.SensorsSnapshotConsumerConfig;
import ru.yandex.practicum.telemetry.analyzer.service.AnalyzerService;

import java.io.Closeable;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.StreamSupport;

@Slf4j
@Component
public class SnapshotProcessor implements Runnable, Closeable {
    private final AnalyzerService analyzerService;
    private final KafkaConsumer<String, SensorsSnapshotAvro> consumer;
    private final String consumerTopic;
    private final Duration pollTimeout;
    private final AtomicBoolean isRunning;

    public SnapshotProcessor(
            @Autowired AnalyzerService analyzerService,
            @Autowired SensorsSnapshotConsumerConfig sensorsSnapshotConsumerConfig,
            @Value("${analyzer.kafka.consumer.poll-timeout-ms}") long pollTimeoutMs
    ) {
        this.analyzerService = analyzerService;
        this.consumer = new KafkaConsumer<>(sensorsSnapshotConsumerConfig.getProperties());
        this.consumerTopic = sensorsSnapshotConsumerConfig.topic();
        this.pollTimeout = Duration.ofMillis(pollTimeoutMs);
        this.isRunning = new AtomicBoolean(true);
    }

    @Override
    public void run() {
        try {
            log.info("Starting analyzer");
            log.info("Subscribing to topic: {}", consumerTopic);
            consumer.subscribe(List.of(consumerTopic));

            while (this.isRunning.get()) {
                if (log.isTraceEnabled()) {
                    log.trace("Polling for records");
                }
                ConsumerRecords<String, SensorsSnapshotAvro> consumerRecords = consumer.poll(pollTimeout);
                if (log.isTraceEnabled()) {
                    log.trace("Polled {} records", consumerRecords.count());
                }
                // по условию - повторная обработка снапшота нежелательна
                // лучшим вариантом является ведение лога обработки в БД, но DDL скрипт в ТЗ задан готовый
                consumer.commitSync();

                if (!consumerRecords.isEmpty()) {
                    StreamSupport.stream(consumerRecords.spliterator(), false)
                            .forEach(consumerRecord -> analyzerService
                                    .processSnapshot(consumerRecord.value())
                            );
                }
            }

        } catch (WakeupException ignored) {
            // ignored
        } catch (Exception e) {
            log.error("Error while processing sensor events", e);
        } finally {
            shutdown();
        }
    }

    private void shutdown() {
        try {
            consumer.commitSync();
            consumer.unsubscribe();
        } finally {
            log.info("Closing consumer");
            consumer.close();
        }
    }

    @Override
    public void close() {
        this.isRunning.set(false);
        this.consumer.wakeup();
    }
}
