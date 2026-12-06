package ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.ScenarioRemovedEventAvro;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Scenario;
import ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.HubEventPayloadProcessor;
import ru.yandex.practicum.telemetry.analyzer.processor.hub.payload.ScenarioProcessorBase;
import ru.yandex.practicum.telemetry.analyzer.repository.ActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioActionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.ScenarioRepository;

import java.util.Optional;

@Slf4j
@Component
public class ScenarioRemovedPayloadProcessor extends ScenarioProcessorBase implements HubEventPayloadProcessor<ScenarioRemovedEventAvro> {
    private final ScenarioRepository scenarioRepository;

    @Autowired
    public ScenarioRemovedPayloadProcessor(
            ConditionRepository conditionRepository,
            ScenarioConditionRepository scenarioConditionRepository,
            ActionRepository actionRepository,
            ScenarioActionRepository scenarioActionRepository,
            ScenarioRepository scenarioRepository
    ) {
        super(conditionRepository, scenarioConditionRepository, actionRepository, scenarioActionRepository);
        this.scenarioRepository = scenarioRepository;
    }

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
}
