package ru.csu.iit.master2026.oot.hw01bank;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/** Пополнение счёта. Отмена снимает те же деньги — если они ещё на счёте. */
public final class Deposit implements Command {

    private final Account account;
    private final Amount amount;
    private final Deque<Long> balancesBeforeDeposit = new ArrayDeque<>();

    public Deposit(Account account, Amount amount) {
        this.account = Objects.requireNonNull(account);
        this.amount = Objects.requireNonNull(amount);
    }

    @Override
    public void execute() {
        synchronized (account) {
            long previousBalance = account.balance();
            account.deposit(amount);
            balancesBeforeDeposit.push(previousBalance);
        }
    }

    @Override
    public void undo() {
        synchronized (account) {
            Long previousBalance = balancesBeforeDeposit.peek();
            if (previousBalance == null) {
                throw new IllegalStateException("Нет пополнения для отмены");
            }
            account.undoDeposit(amount, previousBalance);
            balancesBeforeDeposit.pop();
        }
    }
}
