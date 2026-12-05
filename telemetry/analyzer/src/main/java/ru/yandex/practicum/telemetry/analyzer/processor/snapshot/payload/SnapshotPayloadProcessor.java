package ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload;

import ru.yandex.practicum.telemetry.analyzer.processor.DynamicPayloadProcessor;

import java.util.Set;

public interface SnapshotPayloadProcessor<T> extends DynamicPayloadProcessor<T> {
    Set<Long> getSatisfiedConditionIds(String hubId, String sensorId, T sensorData);
}
