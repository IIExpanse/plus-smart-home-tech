package ru.yandex.practicum.telemetry.analyzer.client;

import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;

public interface HubRouterClient {
    void sendDeviceActionRequest(DeviceActionRequest request);
}
