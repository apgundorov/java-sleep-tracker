package ru.yandex.practicum.sleeptracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static ru.yandex.practicum.sleeptracker.SleepAnalysis.*;
import static ru.yandex.practicum.sleeptracker.SleepingSession.Quality.GOOD;

class SleepTrackerAppTest {
    private static final LocalDateTime BASE = LocalDateTime.of(2025, 12, 31, 0, 0);

    private static SleepingSession session(int start, int end) {
        return new SleepingSession(BASE.plusHours(start), BASE.plusHours(end), GOOD);
    }

    private final List<SleepingSession> sample = List.of(session(14, 15),
            new SleepingSession(BASE.plusHours(23), BASE.plusHours(31).plusMinutes(1), SleepingSession.Quality.BAD));

    @Test
    void countsSessions() {
        assertEquals(2, COUNT.apply(sample));
    }

    @Test
    void countsEmptyList() {
        assertEquals(0, COUNT.apply(List.of()));
    }

    @Test
    void shortestIncludesNap() {
        assertEquals(60L, MIN.apply(sample));
    }

    @Test
    void shortestSingle() {
        assertEquals(180L, MIN.apply(List.of(session(2, 5))));
    }

    @Test
    void longestAcrossYear() {
        assertEquals(481L, MAX.apply(sample));
    }

    @Test
    void longestSingle() {
        assertEquals(120L, MAX.apply(List.of(session(2, 4))));
    }

    @Test
    void fractionalMean() {
        assertEquals(270.5, AVERAGE.apply(sample));
    }

    @Test
    void singleMean() {
        assertEquals(60.0, AVERAGE.apply(List.of(session(2, 3))));
    }

    @Test
    void badSleep() {
        assertEquals(1L, BAD.apply(sample));
    }

    @Test
    void noBadSleep() {
        assertEquals(0L, BAD.apply(List.of(session(2, 3))));
    }


    @Test
    void countsPartialOverlapOnEitherSideOfMidnight() {
        assertEquals(0L, SLEEPLESS.apply(List.of(session(23, 27))));
        assertEquals(0L, SLEEPLESS.apply(List.of(session(2, 7))));
        assertEquals(0L, SLEEPLESS.apply(List.of(session(2, 5))));
    }

    @Test
    void eveningAndMorningOutsideNight() {
        assertEquals(1L, SLEEPLESS.apply(List.of(session(17, 23))));
        assertEquals(1L, SLEEPLESS.apply(List.of(session(7, 11))));
        assertEquals(1L, SLEEPLESS.apply(List.of(session(17, 23), session(31, 35))));
    }

    @Test
    void touchingBoundariesDoesNotCountAsSleep() {
        assertEquals(1L, SLEEPLESS.apply(List.of(session(22, 24), session(30, 31))));
        assertEquals(0L, SLEEPLESS.apply(List.of(session(0, 6))));
    }

    @Test
    void noonStartsNextNight() {
        assertEquals(0L, SLEEPLESS.apply(List.of(session(12, 31))));
        assertEquals(1L, SLEEPLESS.apply(List.of(session(11, 31))));
    }

    @Test
    void longSessionCoversTwoNights() {
        assertEquals(0L, SLEEPLESS.apply(List.of(session(23, 56))));
    }

    @Test
    void includesMissingDatesAcrossMonths() {
        assertEquals(31L, SLEEPLESS.apply(List.of(session(23, 31), session(23 + 32 * 24, 31 + 32 * 24))));
    }

    @Test
    void combinesFragmentsBeforeClassification() {
        List<SleepingSession> sessions = List.of(session(21, 25), session(27, 34));
        assertEquals(Chronotype.PIGEON, TYPE.apply(sessions));
    }

    @Test
    void splitNightCountsOnce() {
        List<SleepingSession> sessions = List.of(session(21, 25), session(27, 30), session(72, 82));
        assertEquals(1L, SLEEPLESS.apply(sessions));
        assertEquals(Chronotype.PIGEON, TYPE.apply(sessions));
    }

    @Test
    void distinguishesAllChronotypes() {
        assertEquals(Chronotype.OWL, TYPE.apply(List.of(session(1, 10))));
        assertEquals(Chronotype.LARK, TYPE.apply(List.of(session(21, 30))));
        assertEquals(Chronotype.PIGEON, TYPE.apply(List.of(session(2, 5))));
    }

    @Test
    void chronotypeThresholdsAreStrict() {
        assertEquals(Chronotype.PIGEON, TYPE.apply(List.of(session(22, 30))));
        assertEquals(Chronotype.PIGEON, TYPE.apply(List.of(session(21, 31))));
        assertEquals(Chronotype.PIGEON, TYPE.apply(List.of(session(23, 34))));
        assertEquals(Chronotype.PIGEON, TYPE.apply(List.of(session(0, 9))));
    }

    @Test
    void ignoresNapsAndMissingNights() {
        assertEquals(Chronotype.OWL, TYPE.apply(List.of(session(1, 10), session(14, 15),
                session(38, 40), session(73, 82), session(93, 102))));
    }

    @Test
    void readsLog(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve("log"), "\n31.12.25 23:00;01.01.26 07:01;BAD \n");
        assertEquals(List.of(sample.get(1)), SleepLog.read(file));
    }

    @Test
    void reportsLineNumber(@TempDir Path dir) throws IOException {
        for (String invalid : List.of("31.02.25 00:00;01.03.25 06:00;GOOD", "x;y",
                "01.03.25 01:00;01.03.25 00:00;BAD", "01.03.25 01:00;01.03.25 02:00;UNKNOWN")) {
            Path file = Files.writeString(dir.resolve("log"), "\n" + invalid);
            var error = assertThrows(IllegalArgumentException.class, () -> SleepLog.read(file));
            assertTrue(error.getMessage().contains("Строка 2"));
        }
    }

    private Path writeExample(Path dir) throws IOException {
        return Files.writeString(dir.resolve("example.txt"), """
                01.10.25 22:15;02.10.25 08:00;GOOD
                02.10.25 23:00;03.10.25 08:00;NORMAL
                03.10.25 14:30;03.10.25 15:20;NORMAL
                03.10.25 23:30;04.10.25 06:20;BAD
                """);
    }

    @Test
    void matchesAssignmentExample(@TempDir Path dir) throws IOException {
        var sessions = SleepLog.read(writeExample(dir));
        assertEquals(4, COUNT.apply(sessions));
        assertEquals(50L, MIN.apply(sessions));
        assertEquals(585L, MAX.apply(sessions));
        assertEquals(396.25, AVERAGE.apply(sessions));
        assertEquals(1L, BAD.apply(sessions));
        assertEquals(0L, SLEEPLESS.apply(sessions));
        assertEquals(Chronotype.PIGEON, TYPE.apply(sessions));
    }

    @Test
    void printsAllMetricsFromCommandLine(@TempDir Path dir) throws IOException {
        Path file = writeExample(dir);
        var output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (var capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            SleepTrackerApp.main(new String[]{file.toString()});
        } finally {
            System.setOut(original);
        }
        assertEquals(List.of(
                "Всего сессий: 4",
                "Минимум, мин: 50",
                "Максимум, мин: 585",
                "Среднее, мин: 396,25",
                "Сессий с плохим сном: 1",
                "Бессонных ночей: 0",
                "Хронотип: Голубь"
        ), output.toString(StandardCharsets.UTF_8).lines().toList());
    }
}
