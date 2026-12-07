package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.storageAccess.DatabaseRW;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for the customer features: keyword search, quantity selection and removing trolley items.
 * The database is mocked; the view is mocked because the model calls cusView.update(...).
 */
class CustomerFeaturesTest {

    private DatabaseRW db;
    private CustomerModel model;

    private static Product product(String id, String desc, int stock) {
        return new Product(id, desc, id + ".jpg", 10.0, stock);
    }

    @BeforeEach
    void setUp() {
        db = mock(DatabaseRW.class);
        model = new OrganizedCustomerModel(db);
        model.cusView = mock(CustomerView.class);
        when(model.cusView.getCustomerName()).thenReturn("Test Customer");
    }

    @Test
    void keywordSearch_listsOnlyProductsInStock() {
        when(db.searchProductByKeyword("radio")).thenReturn(new ArrayList<>(List.of(
                product("0002", "DAB Radio", 5),
                product("0008", "Clock radio", 0),   // out of stock: not listed
                product("0009", "Radio alarm", 3))));

        model.search("", "radio");

        assertEquals(List.of("0002", "0009"),
                model.getSearchMatches().stream().map(Product::getProductId).toList());
        assertNull(model.getSearchResult(), "nothing is selected until the customer picks a match");
    }

    @Test
    void keywordSearch_singleMatchIsSelectedAutomatically() {
        when(db.searchProductByKeyword("watch")).thenReturn(new ArrayList<>(List.of(product("0004", "Watch", 5))));

        model.search(null, "watch");

        assertEquals("0004", model.getSearchResult().getProductId());
    }

    @Test
    void selectingAMatch_makesItTheSearchResult() {
        Product radio = product("0002", "DAB Radio", 5);
        model.selectSearchMatch(radio);
        assertSame(radio, model.getSearchResult());
        assertTrue(model.getSearchResultProductText().contains("DAB Radio"));
    }

    @Test
    void idSearch_takesPriorityOverKeyword() {
        when(db.searchProductById("0001")).thenReturn(product("0001", "TV", 5));

        model.search("0001", "radio");

        assertEquals("0001", model.getSearchResult().getProductId());
        verify(db, never()).searchProductByKeyword(anyString());
    }

    @Test
    void addToTrolley_usesChosenQuantity() {
        model.selectSearchMatch(product("0002", "DAB Radio", 5));
        model.addToTrolley(3);

        assertEquals(3, model.getTrolley().findProduct("0002").getOrderedQuantity());
        assertEquals(30.0, model.getTrolleyTotal(), 0.001);
    }

    @Test
    void addToTrolley_rejectsMoreThanStock() {
        model.selectSearchMatch(product("0002", "DAB Radio", 5));
        model.addToTrolley(4);
        model.addToTrolley(2); // 4 + 2 > 5 in stock

        assertEquals(4, model.getTrolley().findProduct("0002").getOrderedQuantity());
        assertTrue(model.getSearchResultProductText().startsWith("Only 5"));
    }

    @Test
    void removeFromTrolley_removesTheSelectedLine() {
        model.selectSearchMatch(product("0002", "DAB Radio", 5));
        model.addToTrolley(1);
        model.selectSearchMatch(product("0001", "TV", 5));
        model.addToTrolley(1); // organised trolley: [0001, 0002]

        model.removeFromTrolley(0);

        assertNull(model.getTrolley().findProduct("0001"));
        assertNotNull(model.getTrolley().findProduct("0002"));

        model.removeFromTrolley(5); // invalid position: nothing removed
        assertEquals(1, model.getTrolley().getProducts().size());
    }

    @Test
    void checkOut_withoutAName_isRejectedAndTrolleyKept() {
        when(model.cusView.getCustomerName()).thenReturn("   ");
        model.selectSearchMatch(product("0002", "DAB Radio", 5));
        model.addToTrolley(1);

        model.checkOut();

        assertEquals("Please enter your name before checking out.", model.getSearchResultProductText());
        assertFalse(model.getTrolley().isEmpty(), "the trolley is kept so the customer can add their name");
        verify(db, never()).purchaseStocks(any());
    }
}
