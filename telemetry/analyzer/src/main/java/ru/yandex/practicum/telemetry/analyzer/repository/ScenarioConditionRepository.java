package ru.yandex.practicum.telemetry.analyzer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioCondition;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioConditionId;

import java.util.List;

@Repository
public interface ScenarioConditionRepository extends JpaRepository<ScenarioCondition, ScenarioConditionId> {
    List<ScenarioCondition> findScenarioConditionById_SensorId(String sensorId);

    List<ScenarioCondition> findScenarioConditionById_ScenarioId(Long scenarioId);
}
