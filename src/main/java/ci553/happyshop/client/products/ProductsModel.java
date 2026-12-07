package ci553.happyshop.client.products;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.storageAccess.DbOperationResult;
import ci553.happyshop.storageAccess.ImageFileManager;
import ci553.happyshop.utility.StorageLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Model of the Products screen (staff): the complete product catalogue in one place.
 *
 * - loads every product (sorted by ID) and filters it by ID or description,
 * - edits a product: description, price, image and the stock level itself
 *   (staff type the real number in stock; the model works out the change for the database),
 * - adds new products and deletes products.
 *
 * All input is validated here and every operation returns a Result with a message for the user,
 * so the model can be unit-tested without a user interface.
 */
public class ProductsModel {

    /** The outcome of an operation: whether it worked, and a message to show the user. */
    public record Result(boolean ok, String message) {
        static Result ok(String message) { return new Result(true, message); }
        static Result error(String message) { return new Result(false, message); }
    }

    /** Products with this many items or fewer in stock are shown as "Low". */
    public static final int LOW_STOCK_LEVEL = 10;

    private static final String PRICE_PATTERN = "^[0-9]+(\\.[0-9]{0,2})?$"; // e.g. 12, 12.5, 12.99
    private static final String STOCK_PATTERN = "^[0-9]{1,6}$";              // 0 .. 999999

    private final DatabaseRW databaseRW;
    private final String imageFolder;

    public ProductsModel(DatabaseRW databaseRW) {
        this(databaseRW, StorageLocation.imageFolder);
    }

    ProductsModel(DatabaseRW databaseRW, String imageFolder) { // a different image folder is used in tests
        this.databaseRW = databaseRW;
        this.imageFolder = imageFolder;
    }

    /** Every product in the database, sorted by product ID. */
    public List<Product> loadProducts() {
        List<Product> products = new ArrayList<>(databaseRW.searchProductByKeyword("")); // "" matches every product
        products.sort(Comparator.comparing(Product::getProductId));
        return products;
    }

    /** The products whose ID or description contains the filter text (ignoring case). */
    public static List<Product> filter(List<Product> products, String filterText) {
        String text = filterText == null ? "" : filterText.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            return new ArrayList<>(products);
        }
        return products.stream()
                .filter(p -> p.getProductId().contains(text)
                        || p.getProductDescription().toLowerCase(Locale.ROOT).contains(text))
                .toList();
    }

    /**
     * Saves changes to an existing product.
     *
     * @param newImagePath path of a newly chosen image file, or null to keep the current image
     */
    public Result saveProduct(String id, String description, String priceText, String stockText, String newImagePath) {
        String error = validate(description, priceText, stockText);
        if (error != null) {
            return Result.error(error);
        }
        Product current = databaseRW.searchProductById(id); // re-read: stock may have changed since the list was loaded
        if (current == null) {
            return Result.error("Product " + id + " no longer exists.");
        }

        double price = Double.parseDouble(priceText.trim());
        int newStock = Integer.parseInt(stockText.trim());
        int stockChangeBy = newStock - current.getStockQuantity(); // the database adjusts stock by a relative amount
        String oldImageName = current.getProductImageName();
        String imageName = newImagePath == null ? oldImageName : ImageFileManager.buildImageFileName(newImagePath, id);

        DbOperationResult result = databaseRW.updateProduct(id, description.trim(), price, imageName, stockChangeBy);
        switch (result) {
            case SUCCESS -> {
                if (newImagePath != null) {
                    if (!ImageFileManager.copyFileToDestination(newImagePath, imageFolder, imageName)) {
                        return Result.error("Product " + id + " saved, but the new image could not be copied.");
                    }
                    if (oldImageName != null && !oldImageName.equals(imageName)) {
                        ImageFileManager.deleteImageFile(imageFolder, oldImageName);
                    }
                }
                return Result.ok("Product " + id + " saved.");
            }
            case NOT_FOUND -> { return Result.error("Product " + id + " no longer exists."); }
            case INVALID_STOCK -> { return Result.error("Stock cannot be below 0."); }
            default -> { return Result.error("Product " + id + " could not be saved. Please try again."); }
        }
    }

    /** Adds a new product; an image is required. */
    public Result addProduct(String id, String description, String priceText, String stockText, String imagePath) {
        String trimmedId = id == null ? "" : id.trim();
        if (!trimmedId.matches("\\d{4}")) {
            return Result.error("Product ID must be exactly 4 digits, e.g. 0013.");
        }
        String error = validate(description, priceText, stockText);
        if (error != null) {
            return Result.error(error);
        }
        if (imagePath == null) {
            return Result.error("Please choose an image for the new product.");
        }
        if (databaseRW.productExists(trimmedId)) {
            return Result.error("Product ID " + trimmedId + " is already used.");
        }

        String imageName = ImageFileManager.buildImageFileName(imagePath, trimmedId);
        boolean inserted = databaseRW.insertNewProduct(trimmedId, description.trim(),
                Double.parseDouble(priceText.trim()), imageName, Integer.parseInt(stockText.trim()));
        if (!inserted) {
            return Result.error("Product " + trimmedId + " could not be added. Please try again.");
        }
        if (!ImageFileManager.copyFileToDestination(imagePath, imageFolder, imageName)) {
            databaseRW.deleteProduct(trimmedId); // keep database and images consistent
            return Result.error("The image could not be copied, so the product was not added.");
        }
        return Result.ok("Product " + trimmedId + " added.");
    }

    /** Deletes a product and its image. */
    public Result deleteProduct(Product product) {
        if (!databaseRW.deleteProduct(product.getProductId())) {
            return Result.error("Product " + product.getProductId() + " could not be deleted.");
        }
        if (product.getProductImageName() != null) {
            ImageFileManager.deleteImageFile(imageFolder, product.getProductImageName());
        }
        return Result.ok("Product " + product.getProductId() + " deleted.");
    }

    // Checks the fields shared by "add" and "edit"; returns an error message, or null if all are valid.
    static String validate(String description, String priceText, String stockText) {
        if (description == null || description.isBlank()) {
            return "Please enter a description.";
        }
        if (description.trim().length() > 100) {
            return "The description must be 100 characters or fewer.";
        }
        String price = priceText == null ? "" : priceText.trim();
        if (!price.matches(PRICE_PATTERN)) {
            return "Price must be a number with up to 2 decimal places, e.g. 19.99.";
        }
        if (Double.parseDouble(price) <= 0) {
            return "Price must be more than 0.";
        }
        String stock = stockText == null ? "" : stockText.trim();
        if (!stock.matches(STOCK_PATTERN)) {
            return "Stock must be a whole number of 0 or more.";
        }
        return null;
    }
}
