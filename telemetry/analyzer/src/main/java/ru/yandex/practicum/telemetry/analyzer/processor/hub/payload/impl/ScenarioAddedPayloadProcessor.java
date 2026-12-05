package ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.DeviceActionAvro;
import ru.yandex.practicum.kafka.telemetry.event.ScenarioAddedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.ScenarioConditionAvro;
import ru.yandex.practicum.telemetry.analyzer.exception.InvalidScenarioRequestException;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Action;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Condition;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Scenario;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioAction;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioCondition;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Sensor;
import ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.HubEventPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.ScenarioProcessorBase;
import ru.yandex.practicum.telemetry.analyzer.repository.ActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ScenarioAddedPayloadProcessor extends ScenarioProcessorBase implements HubEventPayloadProcessor<ScenarioAddedEventAvro> {
    private final SensorRepository sensorRepository;
    private final ScenarioRepository scenarioRepository;

    @Autowired
    public ScenarioAddedPayloadProcessor(
            ConditionRepository conditionRepository,
            ScenarioConditionRepository scenarioConditionRepository,
            ActionRepository actionRepository,
            ScenarioActionRepository scenarioActionRepository,
            SensorRepository sensorRepository,
            ScenarioRepository scenarioRepository
    ) {
        super(conditionRepository, scenarioConditionRepository, actionRepository, scenarioActionRepository);
        this.sensorRepository = sensorRepository;
        this.scenarioRepository = scenarioRepository;
    }

    @Override
    public void processEvent(String hubId, ScenarioAddedEventAvro payload) {
        if (log.isDebugEnabled()) {
            log.debug("Processing scenario added event: {}", payload);
        }
        String normalizedHubId = hubId.strip();

        Scenario scenario = scenarioRepository.findByHubIdAndName(normalizedHubId, payload.getName())
                .orElseGet(() -> {
                    Scenario newScenario = Scenario.builder().hubId(normalizedHubId).name(payload.getName()).build();
                    if (log.isDebugEnabled()) {
                        log.debug("Scenario not found, creating new. Scenario name: {}", newScenario.getName());
                    }
                    return newScenario;
                });

        this.validateConditionsAndActions(payload.getConditions(), payload.getActions(), normalizedHubId);

        if (scenario.getId() == null) {
            scenario = scenarioRepository.save(scenario);
        } else {
            this.removeActions(scenario.getId());
            this.removeConditions(scenario.getId());
        }

        this.processConditions(scenario, payload.getConditions());
        this.processActions(scenario, payload.getActions());

        if (log.isDebugEnabled()) {
            log.debug("Finished processing scenario added event: {}", payload);
        }
    }

    @Override
    public Class<ScenarioAddedEventAvro> getPayloadType() {
        return ScenarioAddedEventAvro.class;
    }

    private void validateConditionsAndActions(List<ScenarioConditionAvro> conditions, List<DeviceActionAvro> actions, String hubId) {
        if (!this.allSensorsExist(conditions, actions, hubId)) {
            throw new InvalidScenarioRequestException("Invalid scenario request: one or more sensors with specified ids do not exist.");
        }
    }

    private void processConditions(Scenario scenario, List<ScenarioConditionAvro> conditionAvros) {
        List<Condition> conditions = conditionAvros.stream()
                .map(this::mapCondition)
                .toList();

        conditions = conditionRepository.saveAll(conditions);

        List<ScenarioCondition> scenarioConditions = new ArrayList<>();
        for (int i = 0; i < conditionAvros.size(); i++) {
            Sensor sensor = sensorRepository.getReferenceById(conditionAvros.get(i).getSensorId().strip());

            scenarioConditions.add(ScenarioCondition.builder()
                    .scenario(scenario)
                    .sensor(sensor)
                    .condition(conditions.get(i))
                    .build()
            );
        }

        scenarioConditionRepository.saveAll(scenarioConditions);
    }

    private void processActions(Scenario scenario, List<DeviceActionAvro> actionsAvro) {
        List<Action> actions = actionsAvro.stream()
                .map(this::mapAction)
                .toList();
        actions = actionRepository.saveAll(actions);

        List<ScenarioAction> deviceActions = new ArrayList<>();
        for (int i = 0; i < actionsAvro.size(); i++) {
            Sensor sensor = sensorRepository.getReferenceById(actionsAvro.get(i).getSensorId().strip());

            deviceActions.add(ScenarioAction.builder()
                    .scenario(scenario)
                    .sensor(sensor)
                    .action(actions.get(i))
                    .build()
            );
        }
        scenarioActionRepository.saveAll(deviceActions);
    }

    private Condition mapCondition(ScenarioConditionAvro conditionAvro) {
        Condition condition = Condition.builder()
                .type(conditionAvro.getType().name())
                .operation(conditionAvro.getOperation().name())
                .build();

        switch (conditionAvro.getValue()) {
            case Integer num -> condition.setValue(num);
            case Boolean bool -> condition.setValue(bool ? 1 : 0);
            default -> {
                // already null
            }
        }
        return condition;
    }

    private Action mapAction(DeviceActionAvro actionAvro) {
        return Action.builder()
                .type(actionAvro.getType().name())
                .value(actionAvro.getValue())
                .build();
    }

    private boolean allSensorsExist(List<ScenarioConditionAvro> conditions, List<DeviceActionAvro> actions, String hubId) {
        Set<String> sensorIds = conditions.stream()
                .map(scenarioConditionAvro -> scenarioConditionAvro.getSensorId().strip())
                .collect(Collectors.toCollection(HashSet::new));

        sensorIds.addAll(
                actions.stream()
                        .map(deviceActionAvro -> deviceActionAvro.getSensorId().strip())
                        .collect(Collectors.toSet())
        );

        return sensorRepository.countByIdInAndHubId(sensorIds, hubId) == sensorIds.size();
    }
}
