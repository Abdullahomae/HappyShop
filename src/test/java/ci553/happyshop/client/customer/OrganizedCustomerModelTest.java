package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.OrganizedTrolley;
import ci553.happyshop.catalogue.Product;
import ci553.happyshop.catalogue.Trolley;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Tests for the factory method (createTrolley) and the stock-shortage handling at checkout.
 * Uses FakeDatabaseRW: any product ordered more than 50 times is treated as insufficient.
 */
class OrganizedCustomerModelTest {

    private Product product(String id, int orderedQty) {
        return new Product(id, "desc " + id, id + ".jpg", 5.0, orderedQty, 100);
    }

    @Test
    void factoryMethod_selectsTrolleyType() {
        assertInstanceOf(OrganizedTrolley.class, new OrganizedCustomerModel(new FakeDatabaseRW()).getTrolley());
        assertFalse(new CustomerModel(new FakeDatabaseRW()).getTrolley() instanceof OrganizedTrolley);
    }

    @Test
    void checkout_removesInsufficientProducts_andShowsNotifier() {
        CustomerModel model = new OrganizedCustomerModel(new FakeDatabaseRW());
        model.cusView = mock(CustomerView.class);
        when(model.cusView.getCustomerName()).thenReturn("Test Customer");
        RemoveProductNotifier notifier = mock(RemoveProductNotifier.class);
        model.removeProductNotifier = notifier;

        Trolley trolley = model.getTrolley();
        trolley.addProduct(product("0001", 60)); // insufficient
        trolley.addProduct(product("0002", 1));  // sufficient

        model.checkOut();

        assertNull(trolley.findProduct("0001"), "insufficient product should be removed");
        assertNotNull(trolley.findProduct("0002"), "sufficient product should stay");
        verify(notifier).showRemovalMsg(contains("0001"));
        assertTrue(model.getTrolleyContentsText().contains("0002"));
        assertFalse(model.getTrolleyContentsText().contains("0001"));
    }

    @Test
    void checkout_withoutNotifier_fallsBackToSearchResultText() {
        CustomerModel model = new OrganizedCustomerModel(new FakeDatabaseRW());
        model.cusView = mock(CustomerView.class);
        when(model.cusView.getCustomerName()).thenReturn("Test Customer");

        model.getTrolley().addProduct(product("0005", 60));
        model.checkOut();

        assertTrue(model.getTrolley().isEmpty());
        assertTrue(model.getSearchResultProductText().contains("0005"));
        assertEquals("Your trolley is empty", model.getTrolleyContentsText());
    }

    @Test
    void cancel_closesNotifierWindow() {
        CustomerModel model = new OrganizedCustomerModel(new FakeDatabaseRW());
        model.cusView = mock(CustomerView.class);
        when(model.cusView.getCustomerName()).thenReturn("Test Customer");
        RemoveProductNotifier notifier = mock(RemoveProductNotifier.class);
        model.removeProductNotifier = notifier;

        model.getTrolley().addProduct(product("0001", 1));
        model.cancel();

        assertTrue(model.getTrolley().isEmpty());
        verify(notifier).closeNotifierWindow();
        verify(notifier, never()).showRemovalMsg(anyString());
    }
}
