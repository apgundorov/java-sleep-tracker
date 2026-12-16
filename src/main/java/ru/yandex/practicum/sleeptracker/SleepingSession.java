package ru.yandex.practicum.sleeptracker;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

record SleepingSession(LocalDateTime start, LocalDateTime end, Quality quality) {
    enum Quality { GOOD, NORMAL, BAD }

    SleepingSession {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Пробуждение должно быть позже засыпания");
        }
    }

    boolean overlapsNight(LocalDate date) {
        return start.isBefore(date.atTime(6, 0)) && end.isAfter(date.atStartOfDay());
    }

    long minutes() {
        return Duration.between(start, end).toMinutes();
    }
}
