package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/**
 * Перевод между счетами. Атомарен: и выполнение, и отмена либо меняют оба счёта, либо ни одного.
 */
public final class Transfer implements Command {

    private final Account from;
    private final Account to;
    private final Amount amount;
    private long pendingExecutions;

    /** @throws IllegalArgumentException если {@code from} и {@code to} — один и тот же счёт */
    public Transfer(Account from, Account to, Amount amount) {
        this.from = Objects.requireNonNull(from);
        this.to = Objects.requireNonNull(to);
        if (from.equals(to)) {
            throw new IllegalArgumentException("Нельзя перевести деньги на тот же счёт");
        }
        this.amount = Objects.requireNonNull(amount);
    }

    @Override
    public synchronized void execute() {
        Account.transfer(from, to, amount);
        pendingExecutions++;
    }

    @Override
    public synchronized void undo() {
        if (pendingExecutions == 0) {
            throw new IllegalStateException("Нет перевода для отмены");
        }
        Account.transfer(to, from, amount);
        pendingExecutions--;
    }
}
