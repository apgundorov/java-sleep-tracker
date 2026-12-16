package ru.yandex.practicum.sleeptracker;

enum Chronotype {
    OWL("Сова"), LARK("Жаворонок"), PIGEON("Голубь");

    private final String label;

    Chronotype(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
