package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Locale;

/** Неотрицательная сумма в копейках. */
public record Amount(long kopecks) {

    public static final Amount ZERO = new Amount(0);

    /** @throws IllegalArgumentException если {@code kopecks < 0} */
    public Amount {
        requireNonNegative(kopecks);
    }

    public static Amount rubles(long rubles) {
        requireNonNegative(rubles);
        return new Amount(Math.multiplyExact(rubles, 100));
    }

    public Amount plus(Amount other) {
        return new Amount(Math.addExact(kopecks, other.kopecks));
    }

    /** @throws IllegalArgumentException если результат меньше нуля */
    public Amount minus(Amount other) {
        return new Amount(kopecks - other.kopecks);
    }

    public boolean isAtLeast(Amount other) {
        return kopecks >= other.kopecks;
    }

    /** Например, {@code 1234.05 руб.} */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%d.%02d руб.", kopecks / 100, kopecks % 100);
    }

    private static void requireNonNegative(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Сумма не может быть отрицательной: " + amount);
        }
    }
}
