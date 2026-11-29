package ru.yandex.practicum.telemetry.analyzer.exception;

public class DeviceAssignedToDifferentHubException extends RuntimeException {
    public DeviceAssignedToDifferentHubException(String message) {
        super(message);
    }
}
