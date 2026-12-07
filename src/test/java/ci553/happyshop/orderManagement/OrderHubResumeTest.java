package ci553.happyshop.orderManagement;

import ci553.happyshop.catalogue.Order;
import ci553.happyshop.catalogue.Product;
import ci553.happyshop.client.picker.PickerModel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

/**
 * An order that was already being picked (e.g. before a restart) can be picked up again:
 * the picker must receive its details instead of being left with an empty screen.
 * Order files are written to target/test-orders (see pom.xml).
 */
class OrderHubResumeTest {

    @Test
    void pickerResumingAProgressingOrder_receivesItsDetails() {
        OrderHub hub = OrderHub.getOrderHub();
        Order order = hub.newOrder(new ArrayList<>(List.of(new Product("0002", "DAB Radio", "0002.jpg", 29.99, 10))));
        int id = order.getOrderId();

        PickerModel firstPicker = mock(PickerModel.class);
        hub.requestOrderStateChange(id, OrderState.PROGRESSING, firstPicker);
        verify(firstPicker).setOrderDetail(contains("Order ID: " + id));

        // Same order requested again while already PROGRESSING (no picker holds it any more)
        PickerModel resumingPicker = mock(PickerModel.class);
        hub.requestOrderStateChange(id, OrderState.PROGRESSING, resumingPicker);
        verify(resumingPicker).setOrderDetail(contains("Order ID: " + id));
    }
}
