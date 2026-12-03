package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/**
 * Счёт клиента — сущность: равенство по номеру, баланс меняется.
 *
 * <p>Два вида счетов:
 * <ul>
 *   <li>дебетовый — баланс никогда не меньше нуля;</li>
 *   <li>кредитный с лимитом — баланс никогда не меньше {@code -limit}.</li>
 * </ul>
 */
public final class Account {

    private final AccountId id;
    private final long creditLimit;
    private long balance;

    private Account(AccountId id, Amount limit) {
        this.id = Objects.requireNonNull(id);
        this.creditLimit = limit.kopecks();
    }

    /** Дебетовый счёт с нулевым балансом. */
    public static Account debit(AccountId id) {
        return new Account(id, Amount.ZERO);
    }

    /** Кредитный счёт с нулевым балансом и лимитом {@code limit}. */
    public static Account credit(AccountId id, Amount limit) {
        return new Account(id, limit);
    }

    public AccountId id() {
        return id;
    }

    /** Баланс в копейках; отрицательный — только у кредитного счёта. */
    public synchronized long balance() {
        return balance;
    }

    /** Сколько можно снять прямо сейчас, не нарушив инвариант счёта. */
    public synchronized Amount available() {
        return new Amount(availableKopecks());
    }

    public synchronized void deposit(Amount amount) {
        balance = balanceAfterDeposit(amount);
    }

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public synchronized void withdraw(Amount amount) {
        balance = balanceAfterWithdrawal(amount);
    }

    synchronized void undoDeposit(Amount amount, long balanceBeforeDeposit) {
        long balanceAfterUndo = balanceAfterWithdrawal(amount);
        if (amount.kopecks() > 0 && balanceAfterUndo < Math.min(0, balanceBeforeDeposit)) {
            throw new IllegalStateException("Недостаточно средств для отмены пополнения");
        }
        balance = balanceAfterUndo;
    }

    static void transfer(Account from, Account to, Amount amount) {
        // Порядок блокировки по номеру счёта одинаков для обоих направлений перевода.
        Account first = from.id.value().compareTo(to.id.value()) < 0 ? from : to;
        Account second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                long fromBalance = from.balanceAfterWithdrawal(amount);
                long toBalance = to.balanceAfterDeposit(amount);
                from.balance = fromBalance;
                to.balance = toBalance;
            }
        }
    }

    private long availableKopecks() {
        return balance > Long.MAX_VALUE - creditLimit ? Long.MAX_VALUE : balance + creditLimit;
    }

    private long balanceAfterDeposit(Amount amount) {
        if (balance > Long.MAX_VALUE - amount.kopecks()) {
            throw new IllegalStateException("Переполнение баланса счёта " + id);
        }
        return balance + amount.kopecks();
    }

    private long balanceAfterWithdrawal(Amount amount) {
        if (amount.kopecks() > availableKopecks()) {
            throw new IllegalStateException("Недостаточно средств на счёте " + id);
        }
        return balance - amount.kopecks();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Account account && id.equals(account.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
