package ru.yandex.practicum.telemetry.analyzer.processor.snapshot.payload;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import ru.yandex.practicum.kafka.telemetry.event.ConditionOperationAvro;
import ru.yandex.practicum.kafka.telemetry.event.ConditionTypeAvro;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Condition;
import ru.yandex.practicum.telemetry.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.telemetry.analyzer.repository.SensorRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public abstract class SensorPayloadProcessorBase {
    protected final Set<String> conditionTypes;
    protected final SensorRepository sensorRepository;
    protected final ConditionRepository conditionRepository;

    protected SensorPayloadProcessorBase(Set<ConditionTypeAvro> conditionTypes,
                                         SensorRepository sensorRepository,
                                         ConditionRepository conditionRepository) {
        this.conditionTypes = conditionTypes.stream()
                .map(ConditionTypeAvro::name)
                .collect(Collectors.toUnmodifiableSet());
        this.sensorRepository = sensorRepository;
        this.conditionRepository = conditionRepository;
    }

    public Set<Long> processSnapshotDefault(String sensorId, String hubId, Function<ConditionTypeAvro, Integer> valueFunction) {
        if (!sensorRepository.existsById(sensorId)) {
            getLogger().warn("Sensor with id={} not found, skipping snapshot state processing", sensorId);
            return Set.of();
        }

        List<Condition> conditions = conditionRepository.findBySensorIdAndTypeWithActions(sensorId, hubId, conditionTypes);

        if (conditions.isEmpty()) {
            log.warn("No conditions found for sensorId={}", sensorId);
            return Set.of();
        }

        return conditions.stream()
                .filter(condition -> this.isConditionSatisfied(
                        ConditionOperationAvro.valueOf(condition.getOperation()),
                        condition.getValue(),
                        valueFunction.apply(ConditionTypeAvro.valueOf(condition.getType()))
                ))
                .map(Condition::getId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    protected boolean isConditionSatisfied(ConditionOperationAvro operation, Integer target, Integer current) {
        if (target == null || current == null) {
            if (ConditionOperationAvro.EQUALS.equals(operation)) {
                return target == current;
            }
            return false;
        }
        return switch (operation) {
            case EQUALS -> target.equals(current);
            case GREATER_THAN -> current > target;
            case LOWER_THAN -> current < target;
        };
    }

    protected abstract Logger getLogger();
}
