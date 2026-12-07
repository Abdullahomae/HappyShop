package ci553.happyshop.orderManagement;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests that SalesReport reads order files in the format written by ProductListFormatter. */
class SalesReportTest {

    private static final String ORDER_A = """
            Order ID: 10\s
            Customer: Sarah Khan\s
            State: ORDERED\s
            OrderedDateTime: 2026-12-06 00:02:19\s
            ProgressingDateTime: \s
            CollectedDateTime:\s
            Items:
             0002    DAB Radio          ( 2) £  59.98
             0007    USB drive          ( 1) £   6.99
            --------------------------------------------
             Total                               £  66.97
            """;

    private static final String ORDER_B = """
            Order ID: 11\s
            State: COLLECTED\s
            Items:
             0007    USB drive          ( 3) £  20.97
            --------------------------------------------
             Total                               £  20.97
            """;

    @Test
    void countsOrdersRevenueAndItems() {
        SalesReport report = new SalesReport();
        report.addOrder(OrderState.ORDERED, ORDER_A);
        report.addOrder(OrderState.COLLECTED, ORDER_B);

        assertEquals(2, report.getTotalOrders());
        assertEquals(1, report.getOrderCount(OrderState.ORDERED));
        assertEquals(0, report.getOrderCount(OrderState.PROGRESSING));
        assertEquals(1, report.getOrderCount(OrderState.COLLECTED));
        assertEquals(87.94, report.getTotalRevenue(), 0.001); // the "Total" line is not counted twice
        assertEquals(6, report.getItemsSold());
    }

    @Test
    void bestSellersAreSortedByQuantity() {
        SalesReport report = new SalesReport();
        report.addOrder(OrderState.ORDERED, ORDER_A);
        report.addOrder(OrderState.COLLECTED, ORDER_B);

        List<SalesReport.ProductSales> best = report.getBestSellers();
        assertEquals("0007", best.get(0).productId());
        assertEquals("USB drive", best.get(0).description());
        assertEquals(4, best.get(0).quantity());
        assertEquals(27.96, best.get(0).revenue(), 0.001);
        assertEquals("0002", best.get(1).productId());
    }

    @Test
    void emptyReport() {
        SalesReport report = new SalesReport();
        assertEquals(0, report.getTotalOrders());
        assertTrue(report.getBestSellers().isEmpty());
    }

    private static final String ORDER_C = """
            Order ID: 12\s
            Customer: Sarah Khan\s
            State: ORDERED\s
            Items:
             0004    Watch              ( 1) £  29.99
            --------------------------------------------
             Total                               £  29.99
            """;

    @Test
    void spendingIsTrackedPerCustomer() {
        SalesReport report = new SalesReport();
        report.addOrder(OrderState.ORDERED, ORDER_A);   // Sarah Khan, £66.97
        report.addOrder(OrderState.COLLECTED, ORDER_B); // no customer line (older order): Guest, £20.97
        report.addOrder(OrderState.ORDERED, ORDER_C);   // Sarah Khan, £29.99

        List<SalesReport.CustomerSales> customers = report.getCustomers();
        assertEquals(2, customers.size());
        assertEquals("Sarah Khan", customers.get(0).customerName()); // biggest spender first
        assertEquals(2, customers.get(0).orders());
        assertEquals(96.96, customers.get(0).spent(), 0.001);
        assertEquals("Guest", customers.get(1).customerName());
        assertEquals(1, customers.get(1).orders());
    }
}
