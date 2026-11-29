package ru.yandex.practicum.telemetry.analyzer.processor.hub.payload;

import ru.yandex.practicum.telemetry.analyzer.processor.DynamicPayloadProcessor;

public interface HubEventPayloadProcessor<T> extends DynamicPayloadProcessor<T> {

    void processEvent(String hubId, T event);
}
