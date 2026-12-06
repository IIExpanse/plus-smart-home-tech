package ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.impl;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorAvro;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SensorPayloadProcessorBase;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SnapshotPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

import java.util.Set;
import java.util.function.Function;

import static ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro.MOTION;

@Slf4j
@Component
public class MotionSensorPayloadProcessor extends SensorPayloadProcessorBase implements SnapshotPayloadProcessor<MotionSensorAvro> {
    public MotionSensorPayloadProcessor(SensorRepository sensorRepository, ConditionRepository conditionRepository) {
        super(Set.of(MOTION), sensorRepository, conditionRepository);
    }

    @Override
    public Set<Long> getSatisfiedConditionIds(String hubId, String sensorId, MotionSensorAvro sensorData) {
        if (log.isDebugEnabled()) {
            log.debug("Processing motion sensor data: {}", sensorData.toString());
        }
        Function<ConditionTypeAvro, Integer> valueFunction = conditionType -> {
            if (MOTION.equals(conditionType)) {
                return sensorData.getMotion() ? 1 : 0;
            }
            throw new IllegalArgumentException("Unknown condition type: " + conditionType.name());
        };

        Set<Long> result = this.processSnapshotDefault(sensorId, hubId, valueFunction);

        if (log.isDebugEnabled()) {
            log.debug("Finished processing motion sensor data: {}", sensorData.toString());
        }

        return result;
    }

    @Override
    public Class<MotionSensorAvro> getPayloadType() {
        return MotionSensorAvro.class;
    }

    @Override
    protected Logger getLogger() {
        return log;
    }
}
