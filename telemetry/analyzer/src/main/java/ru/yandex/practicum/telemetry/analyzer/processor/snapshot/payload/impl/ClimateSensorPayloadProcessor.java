package ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.impl;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.ClimateSensorAvro;
import ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SensorPayloadProcessorBase;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SnapshotPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

import java.util.Set;
import java.util.function.Function;

import static ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro.CO2LEVEL;
import static ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro.HUMIDITY;
import static ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro.TEMPERATURE;

@Slf4j
@Component
public class ClimateSensorPayloadProcessor extends SensorPayloadProcessorBase implements SnapshotPayloadProcessor<ClimateSensorAvro> {
    public ClimateSensorPayloadProcessor(SensorRepository sensorRepository, ConditionRepository conditionRepository) {
        super(Set.of(TEMPERATURE, HUMIDITY, CO2LEVEL), sensorRepository, conditionRepository);
    }

    @Override
    public Set<Long> getSatisfiedConditionIds(String hubId, String sensorId, ClimateSensorAvro sensorData) {
        if (log.isDebugEnabled()) {
            log.debug("Processing climate sensor data: {}", sensorData.toString());
        }
        Function<ConditionTypeAvro, Integer> valueFunction = conditionType -> switch (conditionType) {
            case TEMPERATURE -> sensorData.getTemperatureC();
            case HUMIDITY -> sensorData.getHumidity();
            case CO2LEVEL -> sensorData.getCo2Level();
            default -> throw new IllegalArgumentException("Unknown condition type: " + conditionType.name());
        };
        Set<Long> result = this.processSnapshotDefault(sensorId, hubId, valueFunction);

        if (log.isDebugEnabled()) {
            log.debug("Finished processing climate sensor data: {}", sensorData.toString());
        }

        return result;
    }

    @Override
    public Class<ClimateSensorAvro> getPayloadType() {
        return ClimateSensorAvro.class;
    }

    @Override
    protected Logger getLogger() {
        return log;
    }
}
