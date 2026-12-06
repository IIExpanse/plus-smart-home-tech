package ru.yandex.practicum.telemetry.analyzer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

import java.util.Objects;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "scenarios", uniqueConstraints = {
        @UniqueConstraint(name = "unique_hub_name", columnNames = {"hub_id", "name"})
})
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Scenario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "hub_id")
    private String hubId;
    private String name;
    @OneToMany(mappedBy = "scenario")
    private Set<ScenarioCondition> scenarioConditions;
    @OneToMany(mappedBy = "scenario")
    private Set<ScenarioAction> scenarioActions;

    @Override
    public String toString() {
        return "Scenario{" +
                "id=" + id +
                ", hubId='" + hubId + '\'' +
                ", name='" + name + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;

        Scenario scenario = (Scenario) o;
        return Objects.equals(getId(), scenario.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
