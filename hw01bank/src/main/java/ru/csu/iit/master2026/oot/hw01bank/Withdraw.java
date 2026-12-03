package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/** Снятие со счёта. Отмена возвращает деньги на счёт. */
public final class Withdraw implements Command {

    private final Account account;
    private final Amount amount;
    private long pendingExecutions;

    public Withdraw(Account account, Amount amount) {
        this.account = Objects.requireNonNull(account);
        this.amount = Objects.requireNonNull(amount);
    }

    @Override
    public synchronized void execute() {
        account.withdraw(amount);
        pendingExecutions++;
    }

    @Override
    public synchronized void undo() {
        if (pendingExecutions == 0) {
            throw new IllegalStateException("Нет снятия для отмены");
        }
        account.deposit(amount);
        pendingExecutions--;
    }
}
