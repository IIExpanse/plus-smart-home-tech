package ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.impl;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.SwitchSensorAvro;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SensorPayloadProcessorBase;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SnapshotPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

import java.util.Set;
import java.util.function.Function;

import static ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro.SWITCH;

@Slf4j
@Component
public class SwitchSensorPayloadProcessor extends SensorPayloadProcessorBase implements SnapshotPayloadProcessor<SwitchSensorAvro> {
    public SwitchSensorPayloadProcessor(SensorRepository sensorRepository, ConditionRepository conditionRepository) {
        super(Set.of(SWITCH), sensorRepository, conditionRepository);
    }

    @Override
    public Set<Long> getSatisfiedConditionIds(String hubId, String sensorId, SwitchSensorAvro sensorData) {
        if (log.isDebugEnabled()) {
            log.debug("Processing switch sensor data: {}", sensorData.toString());
        }
        Function<ConditionTypeAvro, Integer> valueFunction = conditionType -> {
            if (SWITCH.equals(conditionType)) {
                return sensorData.getState() ? 1 : 0;
            }
            throw new IllegalArgumentException("Unknown condition type: " + conditionType.name());
        };

        Set<Long> result = this.processSnapshotDefault(sensorId, hubId, valueFunction);

        if (log.isDebugEnabled()) {
            log.debug("Finished processing switch sensor data: {}", sensorData.toString());
        }

        return result;
    }

    @Override
    public Class<SwitchSensorAvro> getPayloadType() {
        return SwitchSensorAvro.class;
    }

    @Override
    protected Logger getLogger() {
        return log;
    }
}
