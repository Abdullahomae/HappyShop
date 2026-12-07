package ci553.happyshop.orderManagement;

import ci553.happyshop.catalogue.Order;
import ci553.happyshop.catalogue.Product;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The customer's name given at checkout is stored with the order (in its order file),
 * so staff can see who each order is for. Order files are written to target/test-orders (see pom.xml).
 */
class OrderHubCustomerTest {

    private static ArrayList<Product> oneRadio() {
        return new ArrayList<>(List.of(new Product("0002", "DAB Radio", "0002.jpg", 29.99, 10)));
    }

    @Test
    void customerNameIsSavedInTheOrderFile() {
        OrderHub hub = OrderHub.getOrderHub();
        Order order = hub.newOrder(oneRadio(), "  Sarah Khan ");

        assertEquals("Sarah Khan", order.getCustomerName());
        assertTrue(hub.getOrderDetails(order.getOrderId()).contains("Customer: Sarah Khan"));
        assertEquals("Sarah Khan", hub.getCustomerName(order.getOrderId()));
    }

    @Test
    void orderWithoutANameBelongsToGuest() {
        Order order = OrderHub.getOrderHub().newOrder(oneRadio());

        assertEquals("Guest", order.getCustomerName());
        assertEquals("Guest", OrderHub.getOrderHub().getCustomerName(order.getOrderId()));
    }
}
