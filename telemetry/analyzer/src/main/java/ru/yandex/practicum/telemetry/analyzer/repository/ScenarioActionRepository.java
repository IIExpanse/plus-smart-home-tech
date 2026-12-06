package ru.yandex.practicum.telemetry.analyzer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioAction;
import ru.yandex.practicum.telemetry.analyzer.model.entity.ScenarioActionId;

import java.util.List;


@Repository
public interface ScenarioActionRepository extends JpaRepository<ScenarioAction, ScenarioActionId> {
    List<ScenarioAction> findScenarioActionById_SensorId(String sensorId);

    List<ScenarioAction> findScenarioActionById_ScenarioId(Long scenarioId);
}
