package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankExampleTest {

    private final Account anna = Account.debit(new AccountId("40817-001"));
    private final Account boris = Account.credit(new AccountId("40817-002"), Amount.rubles(1000));
    private final Ledger ledger = new Ledger();

    @Test
    void перевод_и_его_отмена() {
        ledger.run(new Deposit(anna, Amount.rubles(500)));
        ledger.run(new Transfer(anna, boris, Amount.rubles(200)));

        assertThat(anna.balance()).isEqualTo(30_000);
        assertThat(boris.balance()).isEqualTo(20_000);

        ledger.undoLast();

        assertThat(anna.balance()).isEqualTo(50_000);
        assertThat(boris.balance()).isZero();
    }

    @Test
    void дебетовый_счёт_не_уходит_в_минус() {
        assertThatThrownBy(() -> anna.withdraw(Amount.rubles(1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isZero();
    }

    @Test
    void кредитный_счёт_уходит_в_минус_до_лимита() {
        boris.withdraw(Amount.rubles(1000));

        assertThat(boris.balance()).isEqualTo(-100_000);
        assertThat(boris.available()).isEqualTo(Amount.ZERO);
    }

    @Test
    void сумма_сравнивается_по_копейкам() {
        Amount amount = Amount.rubles(1234).plus(new Amount(5));

        assertThat(amount).isEqualTo(new Amount(123_405)).hasToString("1234.05 руб.");
        assertThat(amount.minus(new Amount(5))).isEqualTo(Amount.rubles(1234));
        assertThat(amount.isAtLeast(Amount.rubles(1234))).isTrue();
        assertThatThrownBy(() -> Amount.ZERO.minus(new Amount(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void перевод_на_счёт_с_тем_же_номером_запрещён() {
        Account sameAccount = Account.credit(anna.id(), Amount.rubles(100));
        anna.deposit(Amount.rubles(10));

        assertThat(anna).isEqualTo(sameAccount).hasSameHashCodeAs(sameAccount);
        assertThatThrownBy(() -> new Transfer(anna, sameAccount, Amount.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void перевод_при_переполнении_не_меняет_счета_и_журнал() {
        anna.deposit(Amount.rubles(1));
        boris.deposit(new Amount(Long.MAX_VALUE));

        assertThatThrownBy(() -> ledger.run(new Transfer(anna, boris, Amount.rubles(1))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isEqualTo(100);
        assertThat(boris.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(boris.available()).isEqualTo(new Amount(Long.MAX_VALUE));
        assertThat(ledger.size()).isZero();
    }

    @Test
    void неудачную_отмену_перевода_можно_повторить() {
        Account recipient = Account.debit(new AccountId("40817-003"));
        Amount amount = Amount.rubles(10);
        anna.deposit(amount);
        ledger.run(new Transfer(anna, recipient, amount));
        recipient.withdraw(amount);

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isZero();
        assertThat(recipient.balance()).isZero();
        assertThat(ledger.size()).isOne();

        recipient.deposit(amount);
        ledger.undoLast();

        assertThat(anna.balance()).isEqualTo(amount.kopecks());
        assertThat(recipient.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void отмена_пополнения_восстанавливает_прежний_долг() {
        boris.withdraw(Amount.rubles(100));
        ledger.run(new Deposit(boris, Amount.rubles(200)));

        ledger.undoLast();

        assertThat(boris.balance()).isEqualTo(-10_000);
        assertThat(ledger.size()).isZero();
    }

    @Test
    void отмена_потраченного_пополнения_не_создаёт_новый_долг() {
        Amount amount = Amount.rubles(100);
        ledger.run(new Deposit(boris, amount));
        boris.withdraw(amount);

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        assertThat(boris.balance()).isZero();
        assertThat(ledger.size()).isOne();
    }

    @Test
    void команду_нельзя_отменить_дважды() {
        Amount amount = Amount.rubles(100);
        anna.deposit(amount);
        Command withdraw = new Withdraw(anna, amount);
        Command transfer = new Transfer(anna, boris, amount);

        withdraw.execute();
        withdraw.undo();
        transfer.execute();
        transfer.undo();

        assertThatThrownBy(withdraw::undo).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(transfer::undo).isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isEqualTo(amount.kopecks());
        assertThat(boris.balance()).isZero();
    }

    @Test
    void журнал_отменяет_операции_в_обратном_порядке() {
        ledger.run(new Deposit(anna, Amount.rubles(100)));
        ledger.run(new Withdraw(anna, Amount.rubles(25)));

        ledger.undoLast();

        assertThat(anna.balance()).isEqualTo(10_000);
        assertThat(ledger.size()).isOne();

        ledger.undoLast();

        assertThat(anna.balance()).isZero();
        assertThat(ledger.size()).isZero();
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
    }
}
