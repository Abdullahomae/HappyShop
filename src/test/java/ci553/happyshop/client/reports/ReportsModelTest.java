package ci553.happyshop.client.reports;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.storageAccess.DatabaseRW;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Tests the low-stock filter of the Reports screen with a mocked database. */
class ReportsModelTest {

    @Test
    void lowStock_includesProductsAtOrBelowThreshold_lowestFirst() {
        DatabaseRW db = mock(DatabaseRW.class);
        when(db.searchProductByKeyword("")).thenReturn(new ArrayList<>(List.of(
                new Product("0001", "TV", "0001.jpg", 100, 50),
                new Product("0002", "Radio", "0002.jpg", 20, 10),
                new Product("0003", "Toaster", "0003.jpg", 15, 0),
                new Product("0004", "Watch", "0004.jpg", 30, 4))));

        List<Product> low = new ReportsModel(db).findLowStock(10);

        assertEquals(List.of("0003", "0004", "0002"), low.stream().map(Product::getProductId).toList());
    }

    @Test
    void lowStock_handlesNoProducts() {
        DatabaseRW db = mock(DatabaseRW.class);
        when(db.searchProductByKeyword("")).thenReturn(null);
        assertTrue(new ReportsModel(db).findLowStock(10).isEmpty());
    }
}
