package ru.yandex.practicum.telemetry.analyzer.service.impl;

import com.google.protobuf.Timestamp;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.grpc.telemetry.event.ActionTypeProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorsSnapshotAvro;
import ru.yandex.practicum.telemetry.analyzer.client.HubRouterClient;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Scenario;
import ru.yandex.practicum.telemetry.analyzer.processor.DynamicPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.HubEventPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload.SnapshotPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioRepository;
import ru.yandex.practicum.telemetry.analyzer.service.AnalyzerService;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static ru.yandex.practicum.telemetry.analyzer.utils.EnumUtils.ACTION_TYPES;

@Slf4j
@Service
public class AnalyzerServiceImpl implements AnalyzerService {
    private final EntityManager entityManager;
    private final HubRouterClient hubRouterClient;
    private final Map<String, HubEventPayloadProcessor<?>> hubEventProcessorMap;
    private final Map<String, SnapshotPayloadProcessor<?>> snapshotProcessorMap;
    private final ScenarioRepository scenarioRepository;

    public AnalyzerServiceImpl(
            @Autowired EntityManager entityManager,
            @Autowired HubRouterClient hubRouterClient,
            @Autowired List<HubEventPayloadProcessor<?>> hubEventProcessors,
            @Autowired List<SnapshotPayloadProcessor<?>> snapshotProcessors,
            @Autowired ScenarioRepository scenarioRepository
    ) {
        this.entityManager = entityManager;
        this.hubRouterClient = hubRouterClient;
        this.hubEventProcessorMap = this.buildProcessorMap(hubEventProcessors);
        this.snapshotProcessorMap = this.buildProcessorMap(snapshotProcessors);
        this.scenarioRepository = scenarioRepository;
    }

    @Override
    @Transactional
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void processHubEvent(HubEventAvro hubEventAvro) {
        if (log.isDebugEnabled()) {
            log.debug("Received hub event: {}", hubEventAvro.toString());
        }
        String processorName = hubEventAvro.getPayload().getClass().getCanonicalName();
        HubEventPayloadProcessor processor = hubEventProcessorMap.get(processorName);

        if (processor == null) {
            throw new IllegalArgumentException(
                    String.format("Processor for event payload type '%s' does not exist.", processorName)
            );
        }
        processor.processEvent(hubEventAvro.getHubId(), hubEventAvro.getPayload());
        entityManager.flush();

        if (log.isDebugEnabled()) {
            log.debug("Finished processing hub event: {}", hubEventAvro);
        }
    }

    @Override
    public void processSnapshot(SensorsSnapshotAvro snapshotAvro) {
        if (log.isDebugEnabled()) {
            log.debug("Received snapshot: {}", snapshotAvro);
        }
        Set<Long> satisfiedConditionIds = snapshotAvro.getSensorsState().entrySet().stream()
                .map(
                        entry -> this.getSatisfiedConditionIds(
                                snapshotAvro.getHubId().strip(),
                                entry.getKey().strip(),
                                entry.getValue()
                        )
                ).reduce(new HashSet<>(), (set1, set2) -> {
                    set1.addAll(set2);
                    return set1;
                });
        if (log.isDebugEnabled()) {
            log.debug("Found satisfied conditions with ids={}", satisfiedConditionIds);
        }

        List<Long> activatedScenarioIds = scenarioRepository.findAllActivatedScenarioIds(satisfiedConditionIds);
        if (activatedScenarioIds.isEmpty()) {
            if (log.isDebugEnabled()) {
                log.debug("No scenarios were activated by snapshot with hubId={}, timestamp={}",
                        snapshotAvro.getHubId(), snapshotAvro.getTimestamp()
                );
            }
            return;
        }
        if (log.isDebugEnabled()) {
            log.debug("Found activated scenarios with ids={}", activatedScenarioIds);
        }

        List<Scenario> scenariosToActivate = scenarioRepository.findAllByIdFetchActions(activatedScenarioIds);
        if (log.isDebugEnabled()) {
            log.debug("Found scenarios to activate: {}", scenariosToActivate);
        }

        scenariosToActivate.stream()
                .flatMap(scenario -> scenario.getScenarioActions().stream()
                        .map(scenarioAction -> {
                            if (log.isDebugEnabled()) {
                                log.debug("Extracting actions from scenarioAction: {}", scenarioAction.toString());
                            }
                            return this.buildRequest(
                                    snapshotAvro.getHubId(),
                                    scenario.getName(),
                                    scenarioAction.getSensor().getId(),
                                    scenarioAction.getAction().getType(),
                                    scenarioAction.getAction().getValue(),
                                    snapshotAvro.getTimestamp()
                            );
                        }))
                .forEach(hubRouterClient::sendDeviceActionRequest); // n + 1, но других ручек не предусмотрено

        if (log.isDebugEnabled()) {
            log.debug("Finished processing snapshot: {}", snapshotAvro);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Set<Long> getSatisfiedConditionIds(String hubId, String sensorId, SensorStateAvro state) {
        String processorName = state.getData().getClass().getCanonicalName();
        SnapshotPayloadProcessor processor = snapshotProcessorMap.get(processorName);

        if (processor == null) {
            throw new IllegalArgumentException(
                    String.format("Processor for sensor state payload type '%s' does not exist.", processorName)
            );
        }
        if (log.isDebugEnabled()) {
            log.debug("Found processor for type {}. \n Processing sensor state with hubId={}, sensorId={}, state={}",
                    state.getData().getClass().getCanonicalName(),
                    hubId,
                    sensorId,
                    state
            );
        }
        return processor.getSatisfiedConditionIds(hubId, sensorId, state.getData());
    }

    private <T extends DynamicPayloadProcessor<?>> Map<String, T> buildProcessorMap(List<T> processors) {
        Map<String, T> map = new HashMap<>();
        processors.forEach(processor -> map.compute(
                processor.getPayloadType().getCanonicalName(),
                (key, val) -> {
                    if (val != null) {
                        throw new IllegalStateException("More than one processor exists for payload type: " + key);
                    }
                    return processor;
                }));

        return Collections.unmodifiableMap(map);
    }

    private DeviceActionRequest buildRequest(
            String hubId,
            String scenarioName,
            String sensorId,
            String actionType,
            Integer value,
            Instant timeStamp
    ) {
        if (!ACTION_TYPES.contains(actionType)) {
            throw new IllegalArgumentException("Unknown action type for ActionTypeProto: " + actionType);
        }
        ActionTypeProto actionTypeProto = ActionTypeProto.valueOf(actionType);

        DeviceActionProto.Builder deviceActionProto = DeviceActionProto.newBuilder()
                .setSensorId(sensorId)
                .setType(actionTypeProto);
        if (value != null) {
            deviceActionProto.setValue(value);
        }

        return DeviceActionRequest.newBuilder()
                .setHubId(hubId)
                .setScenarioName(scenarioName)
                .setAction(deviceActionProto.build())
                .setTimestamp(Timestamp.newBuilder()
                        .setSeconds(timeStamp.getEpochSecond())
                        .setNanos(timeStamp.getNano())
                        .build())
                .build();
    }
}
