package ci553.happyshop.systemSetup;

import ci553.happyshop.catalogue.Order;
import ci553.happyshop.catalogue.Product;
import ci553.happyshop.orderManagement.OrderState;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.storageAccess.DatabaseRWCreator;
import ci553.happyshop.storageAccess.OrderFileManager;
import ci553.happyshop.utility.StorageLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads sample data so the system has something to show straight away (useful for demos and testing).
 *
 * Run it once, AFTER SetDatabase (the products must exist). It:
 * 1. Sets realistic stock levels for the 12 sample products, including a few low / out-of-stock
 *    products so the Reports page shows low-stock alerts.
 * 2. Replaces all orders with 15 sample orders from the last week:
 *    6 Collected, 3 Progressing (being picked) and 6 Ordered (waiting to be picked).
 *    The order files are written with the same classes the shop uses (Order, OrderFileManager),
 *    so they look exactly like real orders.
 * 3. Sets the order counter to 15, so the next order placed in the app is order 16.
 *
 * Warning: this deletes all existing orders.
 */
public class SetSampleData {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Stock level for each product after loading the sample data
    private static final Map<String, Integer> STOCK = Map.ofEntries(
            Map.entry("0001", 14),   // 40 inch TV
            Map.entry("0002", 42),   // DAB Radio
            Map.entry("0003", 6),    // Toaster          -> low stock
            Map.entry("0004", 25),   // Watch
            Map.entry("0005", 3),    // Digital Camera   -> low stock
            Map.entry("0006", 0),    // i Watch          -> out of stock
            Map.entry("0007", 120),  // USB Drive
            Map.entry("0008", 85),   // USB2 Drive
            Map.entry("0009", 64),   // USB3 Drive
            Map.entry("0010", 150),  // USB-C Cable
            Map.entry("0011", 9),    // Type C Drive     -> low stock
            Map.entry("0012", 37));  // San USB Drive

    /**
     * The sample orders: customer name, state, ordered (days ago, hour, minute), and items as "productId x quantity".
     * Progressing/collected times are a little after the ordered time.
     */
    private record SampleOrder(String customer, OrderState state, int daysAgo, int hour, int minute, String... items) { }

    private static final SampleOrder[] ORDERS = {
            new SampleOrder("Sarah Khan", OrderState.COLLECTED, 7, 10, 15, "0001x1", "0010x2"),
            new SampleOrder("James Wilson", OrderState.COLLECTED, 6, 14, 40, "0002x1", "0007x3"),
            new SampleOrder("Aisha Patel", OrderState.COLLECTED, 5, 9, 5, "0004x1"),
            new SampleOrder("Tom Bennett", OrderState.COLLECTED, 5, 16, 30, "0005x1", "0009x2", "0010x1"),
            new SampleOrder("Sarah Khan", OrderState.COLLECTED, 4, 11, 20, "0003x2", "0012x1"),
            new SampleOrder("Emily Clarke", OrderState.COLLECTED, 3, 13, 55, "0006x1", "0007x2"),
            new SampleOrder("James Wilson", OrderState.PROGRESSING, 2, 10, 10, "0001x1", "0002x1"),
            new SampleOrder("Omar Hussain", OrderState.PROGRESSING, 1, 15, 45, "0008x4"),
            new SampleOrder("Lucy Evans", OrderState.PROGRESSING, 1, 17, 5, "0004x2", "0011x1"),
            new SampleOrder("Sarah Khan", OrderState.ORDERED, 0, 9, 12, "0003x1", "0010x3"),
            new SampleOrder("Daniel Okafor", OrderState.ORDERED, 0, 9, 48, "0005x1"),
            new SampleOrder("Aisha Patel", OrderState.ORDERED, 0, 10, 30, "0007x5", "0008x2", "0012x2"),
            new SampleOrder("Tom Bennett", OrderState.ORDERED, 0, 11, 2, "0002x2"),
            new SampleOrder("Hannah Moore", OrderState.ORDERED, 0, 11, 40, "0009x1", "0011x2"),
            new SampleOrder("James Wilson", OrderState.ORDERED, 0, 12, 15, "0001x1", "0004x1", "0010x1")
    };

    public static void main(String[] args) throws IOException, SQLException {
        setStockLevels();
        resetOrderFolders();
        createSampleOrders();
        System.out.println("Sample data loaded: " + STOCK.size() + " products updated, "
                + ORDERS.length + " orders created.");
    }

    private static void setStockLevels() throws SQLException {
        String sql = "UPDATE ProductTable SET inStock = ? WHERE productID = ?";
        try (Connection conn = DriverManager.getConnection(DatabaseRWCreator.dbURL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (Map.Entry<String, Integer> entry : STOCK.entrySet()) {
                stmt.setInt(1, entry.getValue());
                stmt.setString(2, entry.getKey());
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
        System.out.println("Stock levels set.");
    }

    // Deletes all order files and recreates the empty order folders
    private static void resetOrderFolders() throws IOException {
        for (Path dir : new Path[]{StorageLocation.orderedPath, StorageLocation.progressingPath,
                StorageLocation.collectedPath}) {
            Files.createDirectories(dir);
            try (Stream<Path> files = Files.list(dir)) {
                for (Path file : files.toList()) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private static void createSampleOrders() throws IOException {
        DatabaseRW db = DatabaseRWCreator.createDatabaseRW();
        LocalDateTime today = LocalDateTime.now();
        int orderId = 0;

        for (SampleOrder sample : ORDERS) {
            orderId++;
            ArrayList<Product> products = new ArrayList<>();
            for (String item : sample.items()) {
                String[] parts = item.split("x");
                Product p = db.searchProductById(parts[0]);
                if (p == null) {
                    throw new IllegalStateException("Product " + parts[0] + " not found - run SetDatabase first.");
                }
                p.setOrderedQuantity(Integer.parseInt(parts[1]));
                products.add(p);
            }

            LocalDateTime ordered = today.minusDays(sample.daysAgo())
                    .withHour(sample.hour()).withMinute(sample.minute()).withSecond(0).withNano(0);
            String progressing = sample.state() == OrderState.ORDERED ? ""
                    : ordered.plusMinutes(25).format(FORMAT);
            String collected = sample.state() == OrderState.COLLECTED
                    ? ordered.plusHours(2).format(FORMAT) : "";

            Order order = new Order(orderId, sample.state(), ordered.format(FORMAT), progressing, collected, products,
                    sample.customer());
            OrderFileManager.createOrderFile(folderFor(sample.state()), orderId, order.orderDetails());
        }

        Files.writeString(StorageLocation.orderCounterPath, String.valueOf(orderId));
    }

    private static Path folderFor(OrderState state) {
        return switch (state) {
            case ORDERED -> StorageLocation.orderedPath;
            case PROGRESSING -> StorageLocation.progressingPath;
            case COLLECTED -> StorageLocation.collectedPath;
        };
    }
}
