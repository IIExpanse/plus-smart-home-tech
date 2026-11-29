package ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.ScenarioRemovedEventAvro;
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

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScenarioRemovedPayloadProcessor implements HubEventPayloadProcessor<ScenarioRemovedEventAvro> {
    private final ScenarioRepository scenarioRepository;
    private final ConditionRepository conditionRepository;
    private final ActionRepository actionRepository;
    private final ScenarioActionRepository scenarioActionRepository;
    private final ScenarioConditionRepository scenarioConditionRepository;

    @Override
    public void processEvent(String hubId, ScenarioRemovedEventAvro payload) {
        if (log.isDebugEnabled()) {
            log.debug("Processing scenario removed event: {}", payload);
        }
        Optional<Scenario> scenarioOpt = scenarioRepository.findByHubIdAndName(hubId.strip(), payload.getName().strip());
        if (scenarioOpt.isEmpty()) {
            return;
        }
        Scenario scenario = scenarioOpt.get();

        this.removeActions(scenario.getId());
        this.removeConditions(scenario.getId());
        scenarioRepository.delete(scenario);
        if (log.isDebugEnabled()) {
            log.debug("Finished processing scenario removed event: {}", payload);
        }
    }

    @Override
    public Class<ScenarioRemovedEventAvro> getPayloadType() {
        return ScenarioRemovedEventAvro.class;
    }

    private void removeActions(Long scenarioId) {
        List<ScenarioAction> scenarioActions = scenarioActionRepository.findScenarioActionById_ScenarioId(scenarioId);
        List<Action> actions = scenarioActions.stream()
                .map(ScenarioAction::getAction)
                .toList();

        scenarioActionRepository.deleteAllInBatch(scenarioActions);
        actionRepository.deleteAllInBatch(actions);
    }

    private void removeConditions(Long scenarioId) {
        List<ScenarioCondition> scenarioConditions = scenarioConditionRepository.findScenarioConditionById_ScenarioId(scenarioId);
        List<Condition> conditions = scenarioConditions.stream()
                .map(ScenarioCondition::getCondition)
                .toList();

        scenarioConditionRepository.deleteAllInBatch(scenarioConditions);
        conditionRepository.deleteAllInBatch(conditions);
    }
}
