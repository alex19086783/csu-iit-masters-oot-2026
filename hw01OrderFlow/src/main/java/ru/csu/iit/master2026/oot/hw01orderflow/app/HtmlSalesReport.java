package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

/** Отчёт о продажах в виде HTML-таблицы. */
public final class HtmlSalesReport extends SalesReport {

    public HtmlSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("<table>\n<tr><th>id</th><th>status</th><th>total</th></tr>\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("<tr><td>").append(order.id())
                .append("</td><td>").append(order.status())
                .append("</td><td>").append(order.total())
                .append("</td></tr>\n");
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("<tr><td colspan=\"2\">Заказов: ").append(totals.count())
                .append(", экспресс: ").append(totals.express())
                .append(", крупнейший: ").append(totals.largest().map(Object::toString).orElse("—"))
                .append("</td><td>").append(totals.revenue())
                .append("</td></tr>\n</table>\n");
    }
}
