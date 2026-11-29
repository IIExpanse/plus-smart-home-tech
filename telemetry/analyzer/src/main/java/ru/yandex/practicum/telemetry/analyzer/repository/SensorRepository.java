package ru.yandex.practicum.telemetry.analyzer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.telemetry.analyzer.model.entity.Sensor;

import java.util.Collection;

@Repository
public interface SensorRepository extends JpaRepository<Sensor, String> {
    long countByIdInAndHubId(Collection<String> ids, String hubId);
}
