package ci553.happyshop.client.products;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.storageAccess.DbOperationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests for the Products screen's model: listing, filtering, validation, editing (with the
 * stock level typed as an absolute number), adding and deleting products.
 * The database is mocked and images are copied into a temporary folder.
 */
class ProductsModelTest {

    @TempDir
    Path imageFolder;

    private DatabaseRW db;
    private ProductsModel model;

    private static Product product(String id, String desc, int stock) {
        return new Product(id, desc, id + ".jpg", 10.0, stock);
    }

    @BeforeEach
    void setUp() {
        db = mock(DatabaseRW.class);
        model = new ProductsModel(db, imageFolder + "/");
    }

    @Test
    void loadProducts_returnsAllProductsSortedById() {
        when(db.searchProductByKeyword("")).thenReturn(new ArrayList<>(List.of(
                product("0003", "Toaster", 6), product("0001", "TV", 14), product("0002", "DAB Radio", 42))));

        assertEquals(List.of("0001", "0002", "0003"),
                model.loadProducts().stream().map(Product::getProductId).toList());
    }

    @Test
    void filter_matchesIdOrDescriptionIgnoringCase() {
        List<Product> all = List.of(product("0001", "TV", 1), product("0002", "DAB Radio", 1), product("0012", "USB drive", 1));

        assertEquals(1, ProductsModel.filter(all, "radio").size());
        assertEquals(1, ProductsModel.filter(all, "0012").size());
        assertEquals(3, ProductsModel.filter(all, "  ").size());
    }

    @Test
    void validate_rejectsBadInput() {
        assertNotNull(ProductsModel.validate("", "10", "5"));
        assertNotNull(ProductsModel.validate("TV", "ten", "5"));
        assertNotNull(ProductsModel.validate("TV", "10.999", "5"));
        assertNotNull(ProductsModel.validate("TV", "0", "5"));
        assertNotNull(ProductsModel.validate("TV", "10", "-1"));
        assertNotNull(ProductsModel.validate("TV", "10", "2.5"));
        assertNull(ProductsModel.validate("TV", "10.5", "0"));
    }

    @Test
    void saveProduct_convertsTheNewStockLevelIntoAStockChange() {
        when(db.searchProductById("0001")).thenReturn(product("0001", "TV", 14));
        when(db.updateProduct(anyString(), anyString(), anyDouble(), anyString(), anyInt()))
                .thenReturn(DbOperationResult.SUCCESS);

        ProductsModel.Result result = model.saveProduct("0001", " Smart TV ", "249.99", "20", null);

        assertTrue(result.ok(), result.message());
        verify(db).updateProduct("0001", "Smart TV", 249.99, "0001.jpg", 6); // 20 in stock now, was 14
    }

    @Test
    void saveProduct_invalidInputIsNotSaved() {
        ProductsModel.Result result = model.saveProduct("0001", "TV", "abc", "20", null);

        assertFalse(result.ok());
        verify(db, never()).updateProduct(anyString(), anyString(), anyDouble(), anyString(), anyInt());
    }

    @Test
    void saveProduct_withNewImage_copiesItAndRemovesTheOldOne() throws IOException {
        Files.writeString(imageFolder.resolve("0001.jpg"), "old");
        Path newImage = Files.writeString(Files.createTempFile("photo", ".png"), "new");
        when(db.searchProductById("0001")).thenReturn(product("0001", "TV", 14));
        when(db.updateProduct(anyString(), anyString(), anyDouble(), anyString(), anyInt()))
                .thenReturn(DbOperationResult.SUCCESS);

        ProductsModel.Result result = model.saveProduct("0001", "TV", "10", "14", newImage.toString());

        assertTrue(result.ok(), result.message());
        verify(db).updateProduct("0001", "TV", 10.0, "0001.png", 0);
        assertTrue(Files.exists(imageFolder.resolve("0001.png")));
        assertFalse(Files.exists(imageFolder.resolve("0001.jpg")));
        Files.deleteIfExists(newImage);
    }

    @Test
    void addProduct_requiresAFourDigitUnusedIdAndAnImage() throws IOException {
        Path image = Files.writeString(Files.createTempFile("photo", ".jpg"), "img");
        when(db.productExists("0001")).thenReturn(true);

        assertFalse(model.addProduct("13", "Kettle", "19.99", "5", image.toString()).ok());
        assertFalse(model.addProduct("0001", "Kettle", "19.99", "5", image.toString()).ok());
        assertFalse(model.addProduct("0013", "Kettle", "19.99", "5", null).ok());
        verify(db, never()).insertNewProduct(anyString(), anyString(), anyDouble(), anyString(), anyInt());

        when(db.insertNewProduct("0013", "Kettle", 19.99, "0013.jpg", 5)).thenReturn(true);
        assertTrue(model.addProduct("0013", "Kettle", "19.99", "5", image.toString()).ok());
        assertTrue(Files.exists(imageFolder.resolve("0013.jpg")));
        Files.deleteIfExists(image);
    }

    @Test
    void deleteProduct_removesItsImage() throws IOException {
        Files.writeString(imageFolder.resolve("0005.jpg"), "img");
        when(db.deleteProduct("0005")).thenReturn(true);

        assertTrue(model.deleteProduct(product("0005", "Camera", 3)).ok());
        assertFalse(Files.exists(imageFolder.resolve("0005.jpg")));
    }
}
