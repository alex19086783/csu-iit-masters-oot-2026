package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class OrderScenariosTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final List<OrderItem> laptop = List.of(new OrderItem("Ноутбук", 1, rubles(64990)));

    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final PlaceOrder placeOrder = new PlaceOrder(repository, notifier);
    private final PayOrder payOrder = new PayOrder(repository, notifier);
    private final CancelOrder cancelOrder = new CancelOrder(repository, notifier);

    private static Order captureConsoleOutput(ByteArrayOutputStream output, Supplier<Order> action) {
        PrintStream originalOut = System.out;

        try (PrintStream capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            return action.get();
        } finally {
            System.setOut(originalOut);
        }
    }

    @ParameterizedTest
    @MethodSource("deliveriesTypes")
    @ResourceLock(Resources.SYSTEM_OUT)
    void заказ_сохранён_и_клиент_уведомлён(
            DeliveryTariff tariff, String expectedTotal, String deliveryText) {
        PlaceOrder consolePlaceOrder = new PlaceOrder(repository, new ConsoleNotifier());
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Order order = captureConsoleOutput(output, () -> consolePlaceOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(tariff)));

        assertThat(repository.find(order.id())).contains(order);
        assertThat(output.toString(StandardCharsets.UTF_8).lines().toList()).containsExactly(
                "[SMS +79000000001] Анна, заказ ORD-1 принят. Сумма: "
                        + expectedTotal + " руб." + deliveryText);
    }

    static Stream<Arguments> deliveriesTypes() {
        return Stream.of(
                Arguments.of(new CourierDelivery(), "64990.00", ""),
                Arguments.of(new Pickup(), "64990.00", ""),
                Arguments.of(new ExpressDelivery(), "65490.00", " Экспресс-доставка: привезём завтра."),
                Arguments.of(new SameDayDelivery(), "65890.00", " Экспресс-доставка: привезём сегодня."));
    }

    @Test
    void оплата_не_по_чеку_отклоняется() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void отмена_оплаченного_возвращает_деньги() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));
        payOrder.pay(order.id(), rubles(64990));

        cancelOrder.cancel(order.id());

        assertThat(notifier.events).containsExactly(
                "placed ORD-1", "paid ORD-1", "cancelled ORD-1 refund 64990.00 руб.");
    }

    @Test
    void отмена_заказа_на_сборке_удерживает_пять_процентов() {
        Order order = placeOrder.place(Order.builder().customer(anna).item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));
        payOrder.pay(order.id(), rubles(650));
        order.assemble();

        cancelOrder.cancel(order.id());

        assertThat(repository.find(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(notifier.events).containsExactly(
                "placed ORD-1", "paid ORD-1", "cancelled ORD-1 refund 617.50 руб.");
        assertThatThrownBy(order::assemble).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void запрещённая_отмена_не_меняет_заказ_и_не_уведомляет_клиента() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));
        payOrder.pay(order.id(), rubles(64990));
        order.ship();

        assertThatThrownBy(() -> cancelOrder.cancel(order.id())).isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(notifier.events).containsExactly("placed ORD-1", "paid ORD-1");
    }
}
