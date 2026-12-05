package ru.yandex.practicum.telemetry.analyzer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Condition;

import java.util.Collection;
import java.util.List;

@Repository
public interface ConditionRepository extends JpaRepository<Condition, Long> {
    @Query("""
            SELECT c
            FROM Condition c
                JOIN c.scenarioCondition sc
                JOIN sc.sensor sen
            WHERE sen.id = :sensorId AND sen.hubId = :hubId AND c.type IN :conditionTypes
            """)
    List<Condition> findBySensorIdAndTypeWithActions(String sensorId, String hubId, Collection<String> conditionTypes);
}
