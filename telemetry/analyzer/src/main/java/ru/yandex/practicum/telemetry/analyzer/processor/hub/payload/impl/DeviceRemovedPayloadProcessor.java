package ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.DeviceRemovedEventAvro;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Action;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Condition;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Scenario;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioAction;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioCondition;
import ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.HubEventPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.repository.ActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceRemovedPayloadProcessor implements HubEventPayloadProcessor<DeviceRemovedEventAvro> {
    private final SensorRepository sensorRepository;
    private final ScenarioRepository scenarioRepository;
    private final ScenarioActionRepository scenarioActionRepository;
    private final ActionRepository actionRepository;
    private final ScenarioConditionRepository scenarioConditionRepository;
    private final ConditionRepository conditionRepository;

    @Override
    public void processEvent(String hubId, DeviceRemovedEventAvro payload) {
        if (log.isDebugEnabled()) {
            log.debug("Processing device removed event: {}", payload);
        }
        Set<Scenario> scenarios = new HashSet<>();
        String sensorId = payload.getId().strip();

        scenarios.addAll(this.removeActions(sensorId));
        scenarios.addAll(this.removeConditions(sensorId));
        scenarioRepository.deleteAllInBatch(scenarios);

        sensorRepository.deleteById(sensorId);

        if (log.isDebugEnabled()) {
            log.debug("Finished processing device removed event: {}", payload);
        }
    }

    @Override
    public Class<DeviceRemovedEventAvro> getPayloadType() {
        return DeviceRemovedEventAvro.class;
    }

    private Set<Scenario> removeActions(String sensorId) {
        List<ScenarioAction> scenarioActions = scenarioActionRepository.findScenarioActionById_SensorId(sensorId);
        if (scenarioActions.isEmpty()) {
            return Set.of();
        }
        List<Action> actions = scenarioActions.stream().map(ScenarioAction::getAction).toList();
        Set<Scenario> scenarios = scenarioActions.stream()
                .map(ScenarioAction::getScenario)
                .collect(Collectors.toSet());

        scenarioActionRepository.deleteAllInBatch(scenarioActions);
        actionRepository.deleteAllInBatch(actions);

        return scenarios;
    }

    private Set<Scenario> removeConditions(String sensorId) {
        List<ScenarioCondition> scenarioConditions = scenarioConditionRepository.findScenarioConditionById_SensorId(sensorId);
        if (scenarioConditions.isEmpty()) {
            return Set.of();
        }
        List<Condition> conditions = scenarioConditions.stream()
                .map(ScenarioCondition::getCondition)
                .toList();
        Set<Scenario> scenarios = scenarioConditions.stream()
                .map(ScenarioCondition::getScenario)
                .collect(Collectors.toSet());

        scenarioConditionRepository.deleteAllInBatch(scenarioConditions);
        conditionRepository.deleteAllInBatch(conditions);

        return scenarios;
    }
}
