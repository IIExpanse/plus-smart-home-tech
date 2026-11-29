package ru.yandex.practicum.telemetry.analyzer.exception;

public class InvalidScenarioRequestException extends RuntimeException {
    public InvalidScenarioRequestException(String message) {
        super(message);
    }
}
