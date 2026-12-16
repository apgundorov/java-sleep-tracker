package ru.yandex.practicum.sleeptracker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.stream.IntStream;

final class SleepLog {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter
            .ofPattern("dd.MM.uu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    static List<SleepingSession> read(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path);
        return IntStream.range(0, lines.size())
                .filter(i -> !lines.get(i).isBlank())
                .mapToObj(i -> parse(lines.get(i), i + 1))
                .toList();
    }

    private static SleepingSession parse(String line, int number) {
        String[] parts = line.split(";", -1);
        try {
            if (parts.length != 3) {
                throw new IllegalArgumentException("Ожидаются три поля");
            }
            return new SleepingSession(LocalDateTime.parse(parts[0].strip(), FORMAT),
                    LocalDateTime.parse(parts[1].strip(), FORMAT),
                    parseQuality(parts[2].strip()));
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new IllegalArgumentException("Строка " + number + " — " + e.getMessage(), e);
        }
    }

    private static SleepingSession.Quality parseQuality(String value) {
        try {
            return SleepingSession.Quality.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Качество сна должно быть GOOD, NORMAL или BAD", e);
        }
    }
}
