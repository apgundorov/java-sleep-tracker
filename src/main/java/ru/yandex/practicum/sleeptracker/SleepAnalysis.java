package ru.yandex.practicum.sleeptracker;

import java.util.List;
import java.util.function.Function;
import java.util.stream.LongStream;

record SleepAnalysis<T>(String description, Function<List<SleepingSession>, T> calculate) {
    static final SleepAnalysis<Integer> COUNT = new SleepAnalysis<>("Всего сессий", List::size);
    static final SleepAnalysis<Long> MIN = new SleepAnalysis<>("Минимум, мин",
            sessions -> minutes(sessions).min().orElse(0));
    static final SleepAnalysis<Long> MAX = new SleepAnalysis<>("Максимум, мин",
            sessions -> minutes(sessions).max().orElse(0));
    static final SleepAnalysis<Double> AVERAGE = new SleepAnalysis<>("Среднее, мин",
            sessions -> minutes(sessions).average().orElse(0));
    static final SleepAnalysis<Long> BAD = new SleepAnalysis<>("Сессий с плохим сном",
            sessions -> sessions.stream().filter(s -> s.quality() == SleepingSession.Quality.BAD).count());
    static final SleepAnalysis<Long> SLEEPLESS = new SleepAnalysis<>("Бессонных ночей", Nights::sleepless);
    static final SleepAnalysis<Chronotype> TYPE = new SleepAnalysis<>("Хронотип", Nights::chronotype);

    private static LongStream minutes(List<SleepingSession> sessions) {
        return sessions.stream().mapToLong(SleepingSession::minutes);
    }

    T apply(List<SleepingSession> sessions) {
        return calculate.apply(sessions);
    }
}
