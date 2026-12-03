package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import java.util.Optional;

/** Экспресс в день заказа: 900 руб., в этот же день. */
public record SameDayDelivery() implements DeliveryTariff {

    private static final Money PRICE = Money.rubles(900);

    @Override
    public Money cost(Money goods) {
        return PRICE;
    }

    @Override
    public int days() {
        return 0;
    }

    @Override
    public boolean isExpress() {
        return true;
    }

    @Override
    public Optional<String> deliveryText() {
        return Optional.of("Экспресс-доставка: привезём сегодня.");
    }
}
