package ru.yandex.practicum.telemetry.analyzer.utils;

import ru.yandex.practicum.grpc.telemetry.event.ActionTypeProto;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public final class EnumUtils {
    public static final Set<String> ACTION_TYPES = Arrays.stream(ActionTypeProto.values())
            .map(ActionTypeProto::name)
            .collect(Collectors.toUnmodifiableSet());

    private EnumUtils() {
    }
}
