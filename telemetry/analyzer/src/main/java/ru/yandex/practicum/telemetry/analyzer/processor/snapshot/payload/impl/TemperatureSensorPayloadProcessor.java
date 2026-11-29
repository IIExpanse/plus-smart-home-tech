package ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.impl;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.TemperatureSensorAvro;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SensorPayloadProcessorBase;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SnapshotPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

import java.util.Set;
import java.util.function.Function;

import static ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro.TEMPERATURE;

@Slf4j
@Component
public class TemperatureSensorPayloadProcessor extends SensorPayloadProcessorBase implements SnapshotPayloadProcessor<TemperatureSensorAvro> {
    public TemperatureSensorPayloadProcessor(SensorRepository sensorRepository, ConditionRepository conditionRepository) {
        super(Set.of(TEMPERATURE), sensorRepository, conditionRepository);
    }

    @Override
    public Set<Long> getSatisfiedConditionIds(String hubId, String sensorId, TemperatureSensorAvro sensorData) {
        if (log.isDebugEnabled()) {
            log.debug("Processing temperature sensor data: {}", sensorData.toString());
        }
        Function<ConditionTypeAvro, Integer> valueFunction = conditionType -> {
            if (TEMPERATURE.equals(conditionType)) {
                return sensorData.getTemperatureC();
            }
            throw new IllegalArgumentException("Unknown condition type: " + conditionType.name());
        };

        Set<Long> result = this.processSnapshotDefault(sensorId, hubId, valueFunction);

        if (log.isDebugEnabled()) {
            log.debug("Finished processing temperature sensor data: {}", sensorData.toString());
        }

        return result;
    }

    @Override
    public Class<TemperatureSensorAvro> getPayloadType() {
        return TemperatureSensorAvro.class;
    }

    @Override
    protected Logger getLogger() {
        return log;
    }
}
