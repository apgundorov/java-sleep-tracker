package ru.yandex.practicum.sleeptracker;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static ru.yandex.practicum.sleeptracker.Chronotype.*;

final class Nights {
    // Ключ — дата полуночи. Раздельные фрагменты одной ночи дают один голос.
    private record SleepWindow(LocalDateTime start, LocalDateTime end) {
        SleepWindow combine(SleepWindow other) {
            return new SleepWindow(start.isBefore(other.start) ? start : other.start,
                    end.isAfter(other.end) ? end : other.end);
        }

        Chronotype classify(LocalDate date) {
            LocalDate evening = date.minusDays(1);
            if (start.isAfter(evening.atTime(23, 0)) && end.isAfter(date.atTime(9, 0))) {
                return OWL;
            }
            if (start.isBefore(evening.atTime(22, 0)) && end.isBefore(date.atTime(7, 0))) {
                return LARK;
            }
            return PIGEON;
        }
    }

    private static Map<LocalDate, SleepWindow> byNight(List<SleepingSession> sessions) {
        return sessions.stream().flatMap(session -> session.start().toLocalDate()
                        .datesUntil(session.end().toLocalDate().plusDays(1))
                        .filter(session::overlapsNight)
                        .map(date -> Map.entry(date, new SleepWindow(session.start(), session.end()))))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, SleepWindow::combine));
    }

    static long sleepless(List<SleepingSession> sessions) {
        if (sessions.isEmpty()) {
            return 0;
        }
        LocalDateTime start = sessions.getFirst().start();
        LocalDate first = start.toLocalTime().isBefore(LocalTime.NOON)
                ? start.toLocalDate() : start.toLocalDate().plusDays(1);
        LocalDate last = sessions.getLast().end().toLocalDate();
        // Даже для единственной вечерней записи учитываем ближайшую ночь.
        long total = Math.max(1, ChronoUnit.DAYS.between(first, last) + 1);
        return total - byNight(sessions).size();
    }

    static Chronotype chronotype(List<SleepingSession> sessions) {
        Map<Chronotype, Long> counts = byNight(sessions).entrySet().stream()
                .collect(Collectors.groupingBy(entry -> entry.getValue().classify(entry.getKey()),
                        Collectors.counting()));
        long owls = counts.getOrDefault(OWL, 0L);
        long larks = counts.getOrDefault(LARK, 0L);
        long pigeons = counts.getOrDefault(PIGEON, 0L);
        if (owls > Math.max(larks, pigeons)) {
            return OWL;
        }
        if (larks > Math.max(owls, pigeons)) {
            return LARK;
        }
        return PIGEON;
    }
}
