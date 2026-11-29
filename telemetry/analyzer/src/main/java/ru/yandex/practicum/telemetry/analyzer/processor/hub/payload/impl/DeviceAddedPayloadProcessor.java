package ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.DeviceAddedEventAvro;
import ru.yandex.practicum.telemetry.analyzer.exception.DeviceAssignedToDifferentHubException;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Sensor;
import ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.HubEventPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceAddedPayloadProcessor implements HubEventPayloadProcessor<DeviceAddedEventAvro> {
    private final SensorRepository sensorRepository;

    @Override
    public void processEvent(String hubId, DeviceAddedEventAvro payload) {
        if (log.isDebugEnabled()) {
            log.debug("Processing device added event: {}", payload);
        }
        String sensorId = payload.getId().strip();

        Sensor sensor = sensorRepository.findById(sensorId).orElse(Sensor.builder().hubId(hubId.strip()).build());
        if (sensor.getId() == null) {
            sensor.setId(sensorId);
            sensorRepository.save(sensor);
            return;
        }
        if (!hubId.strip().equals(sensor.getHubId())) {
            throw new DeviceAssignedToDifferentHubException(String.format(
                    "Device with id=%s is already assigned to hubId=%s and cannot be assigned to hubId=%s.",
                    payload.getId(), sensor.getHubId(), hubId
            ));
        }
        if (log.isDebugEnabled()) {
            log.debug("Finished processing device added event: {}", payload);
        }
    }

    @Override
    public Class<DeviceAddedEventAvro> getPayloadType() {
        return DeviceAddedEventAvro.class;
    }
}
