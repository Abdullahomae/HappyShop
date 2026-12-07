package ci553.happyshop.client.reports;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.orderManagement.SalesReport;
import ci553.happyshop.storageAccess.DatabaseRW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Model for the Reports screen (staff):
 * - a sales summary built from all order files (see SalesReport),
 * - the products whose stock is at or below a chosen threshold (low-stock alerts).
 */
public class ReportsModel {
    public ReportsView view; // part of MVC
    private final DatabaseRW databaseRW; // injected, so a fake/mock database can be used in tests

    public ReportsModel(DatabaseRW databaseRW) {
        this.databaseRW = databaseRW;
    }

    /** Rebuilds the reports and updates the view. */
    void refresh(int lowStockThreshold) {
        SalesReport report = SalesReport.fromOrderFiles();
        List<Product> lowStock = findLowStock(lowStockThreshold);
        view.update(report, lowStock, lowStockThreshold);
    }

    /** Products with stock at or below the threshold, lowest stock first. */
    List<Product> findLowStock(int threshold) {
        ArrayList<Product> all = databaseRW.searchProductByKeyword(""); // an empty keyword matches every product
        List<Product> low = new ArrayList<>();
        if (all != null) {
            for (Product p : all) {
                if (p.getStockQuantity() <= threshold) {
                    low.add(p);
                }
            }
        }
        low.sort(Comparator.comparingInt(Product::getStockQuantity).thenComparing(Product::getProductId));
        return low;
    }
}
