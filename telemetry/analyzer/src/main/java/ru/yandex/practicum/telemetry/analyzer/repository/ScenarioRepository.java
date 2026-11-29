package ru.yandex.practicum.telemetry.analyzer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Scenario;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ScenarioRepository extends JpaRepository<Scenario, Long> {
    Optional<Scenario> findByHubIdAndName(String hubId, String name);

    @Query("""
            SELECT s.id
            FROM Scenario s
                JOIN s.scenarioConditions sc
                JOIN sc.condition c
            GROUP BY s.id
            HAVING COUNT(c.id) = COUNT(CASE WHEN c.id IN :satisfiedConditionIds THEN c.id END)
            """)
    List<Long> findAllActivatedScenarioIds(Collection<Long> satisfiedConditionIds);

    @Query("""
            SELECT s
            FROM Scenario s
                JOIN FETCH s.scenarioActions sa
                JOIN FETCH sa.action
            WHERE s.id IN :scenarioIds
            """)
    List<Scenario> findAllByIdFetchActions(Collection<Long> scenarioIds);
}
