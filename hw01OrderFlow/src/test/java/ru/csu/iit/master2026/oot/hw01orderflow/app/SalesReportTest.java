package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class SalesReportTest {

    private static final Function<OrderRepository, SalesReport> TEXT = TextSalesReport::new;
    private static final Function<OrderRepository, SalesReport> CSV = CsvSalesReport::new;
    private static final Function<OrderRepository, SalesReport> HTML = HtmlSalesReport::new;

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());

    @BeforeEach
    void twoOrders() {
        Order paid = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery()));
        paid.pay();
        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("reportsWithBothExpressTariffs")
    void отчёт_считает_оба_экспресс_тарифа(
            String format, Function<OrderRepository, SalesReport> createReport, String expected) {
        placeOrder.place(Order.builder().customer(anna).item("Книга", 1, rubles(350))
                .delivery(new SameDayDelivery()));
        placeOrder.place(Order.builder().customer(anna).item("Кружка", 1, rubles(350))
                .delivery(new Pickup()));

        assertThat(createReport.apply(repository).render()).isEqualTo(expected);
    }

    static Stream<Arguments> reportsWithBothExpressTariffs() {
        return Stream.of(
                Arguments.of("Текст", TEXT, """
                        ORD-1  PAID      65490.00 руб.
                        ORD-2  NEW       650.00 руб.
                        ORD-3  NEW       1250.00 руб.
                        ORD-4  NEW       350.00 руб.
                        Заказов: 4, экспресс: 2, выручка: 65490.00 руб., крупнейший: ORD-1"""),
                Arguments.of("CSV", CSV, """
                        id;status;total_kopecks
                        ORD-1;PAID;6549000
                        ORD-2;NEW;65000
                        ORD-3;NEW;125000
                        ORD-4;NEW;35000
                        TOTAL;4;6549000
                        """),
                Arguments.of("HTML", HTML, """
                        <table>
                        <tr><th>id</th><th>status</th><th>total</th></tr>
                        <tr><td>ORD-1</td><td>PAID</td><td>65490.00 руб.</td></tr>
                        <tr><td>ORD-2</td><td>NEW</td><td>650.00 руб.</td></tr>
                        <tr><td>ORD-3</td><td>NEW</td><td>1250.00 руб.</td></tr>
                        <tr><td>ORD-4</td><td>NEW</td><td>350.00 руб.</td></tr>
                        <tr><td colspan="2">Заказов: 4, экспресс: 2, крупнейший: ORD-1</td><td>65490.00 руб.</td></tr>
                        </table>
                        """));
    }

    @Test
    void один_скелет_текстовый_формат() {
        assertThat(new TextSalesReport(repository).render()).isEqualTo("""
                ORD-1  PAID      65490.00 руб.
                ORD-2  NEW       650.00 руб.
                Заказов: 2, экспресс: 1, выручка: 65490.00 руб., крупнейший: ORD-1""");
    }

    @Test
    void один_скелет_csv() {
        assertThat(new CsvSalesReport(repository).render()).isEqualTo("""
                id;status;total_kopecks
                ORD-1;PAID;6549000
                ORD-2;NEW;65000
                TOTAL;2;6549000
                """);
    }

    @Test
    void один_скелет_html() {
        assertThat(new HtmlSalesReport(repository).render()).isEqualTo("""
                <table>
                <tr><th>id</th><th>status</th><th>total</th></tr>
                <tr><td>ORD-1</td><td>PAID</td><td>65490.00 руб.</td></tr>
                <tr><td>ORD-2</td><td>NEW</td><td>650.00 руб.</td></tr>
                <tr><td colspan="2">Заказов: 2, экспресс: 1, крупнейший: ORD-1</td><td>65490.00 руб.</td></tr>
                </table>
                """);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("reportsWithAssemblingOrder")
    void отчёт_учитывает_заказ_на_сборке_в_выручке(
            String format, Function<OrderRepository, SalesReport> createReport, String expected) {
        Order assembling = placeOrder.place(Order.builder().customer(anna).item("Кружка", 2, rubles(350))
                .delivery(new Pickup()));
        assembling.pay();
        assembling.assemble();

        assertThat(createReport.apply(repository).render()).isEqualTo(expected);
    }

    static Stream<Arguments> reportsWithAssemblingOrder() {
        return Stream.of(
                Arguments.of("Текст", TEXT, """
                        ORD-1  PAID      65490.00 руб.
                        ORD-2  NEW       650.00 руб.
                        ORD-3  ASSEMBLING 700.00 руб.
                        Заказов: 3, экспресс: 1, выручка: 66190.00 руб., крупнейший: ORD-1"""),
                Arguments.of("CSV", CSV, """
                        id;status;total_kopecks
                        ORD-1;PAID;6549000
                        ORD-2;NEW;65000
                        ORD-3;ASSEMBLING;70000
                        TOTAL;3;6619000
                        """),
                Arguments.of("HTML", HTML, """
                        <table>
                        <tr><th>id</th><th>status</th><th>total</th></tr>
                        <tr><td>ORD-1</td><td>PAID</td><td>65490.00 руб.</td></tr>
                        <tr><td>ORD-2</td><td>NEW</td><td>650.00 руб.</td></tr>
                        <tr><td>ORD-3</td><td>ASSEMBLING</td><td>700.00 руб.</td></tr>
                        <tr><td colspan="2">Заказов: 3, экспресс: 1, крупнейший: ORD-1</td><td>66190.00 руб.</td></tr>
                        </table>
                        """));
    }

    @ParameterizedTest
    @MethodSource("reportFormats")
    void отчёт_совпадает_при_повторном_вызове(
            String format, Function<OrderRepository, SalesReport> createReport, String expected) {
        Order shipped = placeOrder.place(Order.builder().customer(anna).item("Кружка", 2, rubles(350))
                .delivery(new Pickup()));
        shipped.pay();
        shipped.ship();
        SalesReport report = createReport.apply(repository);

        String rendered = report.render();

        assertThat(rendered).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(rendered);
    }

    static Stream<Arguments> reportFormats() {
        return Stream.of(
                Arguments.of("Текст", TEXT, """
                        ORD-1  PAID      65490.00 руб.
                        ORD-2  NEW       650.00 руб.
                        ORD-3  SHIPPED   700.00 руб.
                        Заказов: 3, экспресс: 1, выручка: 66190.00 руб., крупнейший: ORD-1"""),
                Arguments.of("CSV", CSV, """
                        id;status;total_kopecks
                        ORD-1;PAID;6549000
                        ORD-2;NEW;65000
                        ORD-3;SHIPPED;70000
                        TOTAL;3;6619000
                        """),
                Arguments.of("HTML", HTML, """
                        <table>
                        <tr><th>id</th><th>status</th><th>total</th></tr>
                        <tr><td>ORD-1</td><td>PAID</td><td>65490.00 руб.</td></tr>
                        <tr><td>ORD-2</td><td>NEW</td><td>650.00 руб.</td></tr>
                        <tr><td>ORD-3</td><td>SHIPPED</td><td>700.00 руб.</td></tr>
                        <tr><td colspan="2">Заказов: 3, экспресс: 1, крупнейший: ORD-1</td><td>66190.00 руб.</td></tr>
                        </table>
                        """));
    }
}
