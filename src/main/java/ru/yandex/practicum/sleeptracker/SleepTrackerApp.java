package ru.yandex.practicum.sleeptracker;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static ru.yandex.practicum.sleeptracker.SleepAnalysis.*;

public final class SleepTrackerApp {
    private static final List<SleepAnalysis<?>> ANALYSES =
            List.of(COUNT, MIN, MAX, AVERAGE, BAD, SLEEPLESS, TYPE);

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Укажите один аргумент: путь к файлу сна.");
            return;
        }
        try {
            List<SleepingSession> sessions = SleepLog.read(Path.of(args[0]));
            if (sessions.isEmpty()) {
                System.out.println("В файле нет записей о сне.");
                return;
            }
            ANALYSES.forEach(analysis -> {
                Object result = analysis.apply(sessions);
                System.out.println(analysis.description() + ": " + formatResult(result));
            });
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Ошибка чтения журнала сна: " + e.getMessage());
        }
    }

    private static String formatResult(Object result) {
        if (result instanceof Double) {
            return String.format(Locale.forLanguageTag("ru"), "%.2f", result);
        }
        return String.valueOf(result);
    }
}
