package ci553.happyshop.catalogue;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * State-based tests for OrganizedTrolley: merging by product ID, sorting, and isolation from callers.
 */
class OrganizedTrolleyTest {

    private Product product(String id) {
        return new Product(id, "desc " + id, id + ".jpg", 10.0, 100);
    }

    @Test
    void addingSameProductTwice_mergesQuantities() {
        Trolley trolley = new OrganizedTrolley();
        trolley.addProduct(product("0001"));
        trolley.addProduct(product("0001"));

        assertEquals(1, trolley.getProducts().size());
        assertEquals(2, trolley.getProducts().get(0).getOrderedQuantity());
    }

    @Test
    void productsAreSortedByProductId() {
        Trolley trolley = new OrganizedTrolley();
        trolley.addProduct(product("0007"));
        trolley.addProduct(product("0002"));
        trolley.addProduct(product("0010"));
        trolley.addProduct(product("0002"));

        List<String> ids = trolley.getProducts().stream().map(Product::getProductId).toList();
        assertEquals(List.of("0002", "0007", "0010"), ids);
        assertEquals(2, trolley.findProduct("0002").getOrderedQuantity());
    }

    @Test
    void addingTheSameObjectTwice_doesNotDoubleCountOrShareState() {
        Trolley trolley = new OrganizedTrolley();
        Product p = product("0003");
        trolley.addProduct(p);
        trolley.addProduct(p);

        assertEquals(2, trolley.findProduct("0003").getOrderedQuantity());
        assertEquals(1, p.getOrderedQuantity(), "caller's product must not be modified");
        assertNotSame(p, trolley.findProduct("0003"));
    }

    @Test
    void removeProduct_removesById() {
        Trolley trolley = new OrganizedTrolley();
        trolley.addProduct(product("0001"));
        trolley.addProduct(product("0002"));

        assertTrue(trolley.removeProduct("0001"));
        assertFalse(trolley.removeProduct("0099"));
        assertNull(trolley.findProduct("0001"));
        assertEquals(1, trolley.getProducts().size());
    }

    @Test
    void plainTrolley_stillAppendsWithoutMerging() {
        Trolley trolley = new Trolley();
        trolley.addProduct(product("0002"));
        trolley.addProduct(product("0001"));
        trolley.addProduct(product("0002"));

        assertEquals(3, trolley.getProducts().size());
        assertEquals("0002", trolley.getProducts().get(0).getProductId());
    }
}
