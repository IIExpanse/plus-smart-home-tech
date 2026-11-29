package ru.yandex.practicum.telemetry.analyzer.deserializer.avro;

import ru.yandex.practicum.kafka.telemetry.event.SensorsSnapshotAvro;

public class SensorsEventDeserializer extends BaseAvroDeserializer<SensorsSnapshotAvro> {
    public SensorsEventDeserializer() {
        super(SensorsSnapshotAvro.getClassSchema());
    }
}
