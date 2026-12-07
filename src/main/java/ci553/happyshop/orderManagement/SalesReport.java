package ci553.happyshop.orderManagement;

import ci553.happyshop.utility.StorageLocation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * A summary of all orders in the system, built from the order files
 * (orders/ordered, orders/progressing and orders/collected).
 *
 * It provides:
 * - the number of orders in each state,
 * - total revenue and number of items sold,
 * - sales per product (quantity and revenue), with the best sellers first.
 *
 * Item lines in an order file are written by ProductListFormatter, e.g.
 * " 0002    DAB Radio          ( 1) £  29.99" (ID, description, quantity, line total).
 */
public class SalesReport {

    /** Sales of one product across all orders. */
    public record ProductSales(String productId, String description, int quantity, double revenue) { }

    // " 0002    DAB Radio          ( 1) £  29.99"  -> id, description, quantity, line total
    private static final Pattern ITEM_LINE =
            Pattern.compile("^\\s*(\\d{4})\\s+(.*?)\\s*\\(\\s*(\\d+)\\)\\s*£\\s*([\\d.]+)\\s*$");

    private final Map<OrderState, Integer> ordersByState = new EnumMap<>(OrderState.class);
    private final Map<String, ProductSales> salesByProduct = new LinkedHashMap<>();
    private double totalRevenue;
    private int itemsSold;

    /** Builds the report from the order folders used by the running system. */
    public static SalesReport fromOrderFiles() {
        SalesReport report = new SalesReport();
        report.addFolder(StorageLocation.orderedPath, OrderState.ORDERED);
        report.addFolder(StorageLocation.progressingPath, OrderState.PROGRESSING);
        report.addFolder(StorageLocation.collectedPath, OrderState.COLLECTED);
        return report;
    }

    private void addFolder(Path dir, OrderState state) {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".txt")).toList()) {
                try {
                    addOrder(state, Files.readString(file, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    System.out.println("Could not read order file " + file + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("Could not list " + dir + ": " + e.getMessage());
        }
    }

    /** Adds one order (the text of its order file) in the given state to the report. */
    public void addOrder(OrderState state, String orderText) {
        ordersByState.merge(state, 1, Integer::sum);
        for (String line : orderText.split("\\R")) {
            Matcher m = ITEM_LINE.matcher(line);
            if (m.matches()) {
                String id = m.group(1);
                int quantity = Integer.parseInt(m.group(3));
                double lineTotal = Double.parseDouble(m.group(4));
                ProductSales old = salesByProduct.get(id);
                salesByProduct.put(id, old == null
                        ? new ProductSales(id, m.group(2), quantity, lineTotal)
                        : new ProductSales(id, old.description(), old.quantity() + quantity, old.revenue() + lineTotal));
                totalRevenue += lineTotal;
                itemsSold += quantity;
            }
        }
    }

    public int getOrderCount(OrderState state) {
        return ordersByState.getOrDefault(state, 0);
    }

    public int getTotalOrders() {
        return ordersByState.values().stream().mapToInt(Integer::intValue).sum();
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public int getItemsSold() {
        return itemsSold;
    }

    /** Products ordered by quantity sold (then revenue), best sellers first. */
    public List<ProductSales> getBestSellers() {
        List<ProductSales> list = new ArrayList<>(salesByProduct.values());
        list.sort(Comparator.comparingInt(ProductSales::quantity).reversed()
                .thenComparing(Comparator.comparingDouble(ProductSales::revenue).reversed()));
        return list;
    }
}
