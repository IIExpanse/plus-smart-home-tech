package ru.yandex.practicum.telemetry.analyzer.client.grpc;

import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.grpc.telemetry.hubrouter.HubRouterControllerGrpc;
import ru.yandex.practicum.telemetry.analyzer.client.HubRouterClient;

@Slf4j
@Component
public class HubRouterGrpcClient implements HubRouterClient {
    @GrpcClient("hub-router")
    private HubRouterControllerGrpc.HubRouterControllerBlockingStub hubRouterClient;

    @Override
    @SuppressWarnings("ResultOfMethodCallIgnored")
    public void sendDeviceActionRequest(DeviceActionRequest request) {
        if (log.isDebugEnabled()) {
            log.debug("Sending device action request. Scenario: {}, HubId: {}, ActionSensorId: {}, ActionType: {}, ActionValue: {}",
                    request.getScenarioName(),
                    request.getHubId(),
                    request.getAction().getSensorId(),
                    request.getAction().getType(),
                    request.getAction().getValue()
            );
        }
        hubRouterClient.handleDeviceAction(request);
        if (log.isDebugEnabled()) {
            log.debug("Finished sending device action request. Scenario: {}, HubId: {}, ActionSensorId: {}, ActionType: {}, ActionValue: {}",
                    request.getScenarioName(),
                    request.getHubId(),
                    request.getAction().getSensorId(),
                    request.getAction().getType(),
                    request.getAction().getValue()
            );
        }
    }
}
