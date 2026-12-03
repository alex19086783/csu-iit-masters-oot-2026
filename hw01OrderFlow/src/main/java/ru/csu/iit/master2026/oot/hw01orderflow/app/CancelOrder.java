package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;

/** Сценарий «отменить заказ» и сообщить клиенту сумму возврата. */
public final class CancelOrder {

    private final OrderRepository orders;
    private final Notifier notifier;

    public CancelOrder(OrderRepository orders, Notifier notifier) {
        this.orders = orders;
        this.notifier = notifier;
    }

    public void cancel(OrderId id) {
        Order order = orders.find(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ не найден " + id));
        Money refund = order.cancelWithRefund();
        orders.save(order);
        notifier.orderCancelled(order, refund);
    }
}
