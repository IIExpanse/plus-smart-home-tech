package ru.yandex.practicum.telemetry.analyzer.processor.hub.payload;

import lombok.RequiredArgsConstructor;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Action;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Condition;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioAction;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioCondition;
import ru.yandex.practicum.telemetry.analyzer.repository.ActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioConditionRepository;

import java.util.List;

@RequiredArgsConstructor
public abstract class ScenarioProcessorBase {
    protected final ConditionRepository conditionRepository;
    protected final ScenarioConditionRepository scenarioConditionRepository;
    protected final ActionRepository actionRepository;
    protected final ScenarioActionRepository scenarioActionRepository;

    protected void removeActions(Long scenarioId) {
        List<ScenarioAction> scenarioActions = scenarioActionRepository.findScenarioActionById_ScenarioId(scenarioId);
        List<Action> actions = scenarioActions.stream()
                .map(ScenarioAction::getAction)
                .toList();

        scenarioActionRepository.deleteAllInBatch(scenarioActions);
        actionRepository.deleteAllInBatch(actions);
    }

    protected void removeConditions(Long scenarioId) {
        List<ScenarioCondition> scenarioConditions = scenarioConditionRepository.findScenarioConditionById_ScenarioId(scenarioId);
        List<Condition> conditions = scenarioConditions.stream()
                .map(ScenarioCondition::getCondition)
                .toList();

        scenarioConditionRepository.deleteAllInBatch(scenarioConditions);
        conditionRepository.deleteAllInBatch(conditions);
    }
}
