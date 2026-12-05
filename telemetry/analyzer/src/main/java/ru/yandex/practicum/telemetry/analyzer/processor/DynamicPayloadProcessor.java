package ru.yandex.practicum.telemetry.analyzer.processor;

public interface DynamicPayloadProcessor<T> {
    Class<T> getPayloadType();
}
