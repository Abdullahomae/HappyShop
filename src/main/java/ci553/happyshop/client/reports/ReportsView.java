package ci553.happyshop.client.reports;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.orderManagement.OrderState;
import ci553.happyshop.orderManagement.SalesReport;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The Reports screen (staff):
 * - a row of headline figures (orders, revenue, items sold, low-stock products),
 * - a "Best sellers" table built from all orders,
 * - a "Customers" table (orders placed and total spent per customer name),
 * - a "Low stock" table listing products at or below a chosen stock level.
 *
 * The data is rebuilt when the page is opened and when "Refresh" is clicked.
 */
public class ReportsView {
    public ReportsModel model; // part of MVC (this simple screen needs no separate controller)

    private final Label laOrders = statValue();
    private final Label laOrdersSub = statSub();
    private final Label laRevenue = statValue();
    private final Label laItems = statValue();
    private final Label laLowCount = statValue();
    private final Label laLowSub = statSub();
    private final Label laUpdated = new Label();

    private final Spinner<Integer> spThreshold = new Spinner<>(0, 1000, 10, 5);
    private final TableView<SalesReport.ProductSales> tvBestSellers = new TableView<>();
    private final TableView<Product> tvLowStock = new TableView<>();
    private final TableView<SalesReport.CustomerSales> tvCustomers = new TableView<>();
    private final Label laCustomers = statValue();

    public Parent createRoot() {
        // ----- toolbar: threshold + refresh
        Label laThreshold = new Label("Low-stock level");
        laThreshold.getStyleClass().add("field-label");
        spThreshold.setPrefWidth(90);
        spThreshold.valueProperty().addListener((obs, old, value) -> refresh());
        Button btnRefresh = new Button("Refresh");
        btnRefresh.getStyleClass().add("primary");
        btnRefresh.setOnAction(e -> refresh());
        laUpdated.getStyleClass().add("muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox hbToolbar = new HBox(10, laUpdated, spacer, laThreshold, spThreshold, btnRefresh);
        hbToolbar.setAlignment(Pos.CENTER_LEFT);

        // ----- headline figures
        HBox hbStats = new HBox(12,
                statTile("Orders", laOrders, laOrdersSub),
                statTile("Revenue", laRevenue, statSubText("from all orders")),
                statTile("Items sold", laItems, statSubText("across all orders")),
                statTile("Customers", laCustomers, statSubText("who placed orders")),
                statTile("Low-stock products", laLowCount, laLowSub));

        // ----- tables
        VBox vbBest = tableCard("Best sellers", "Quantity sold across all orders", createBestSellersTable());
        VBox vbLow = tableCard("Low stock", "Products to restock in the Warehouse", createLowStockTable());
        VBox vbCustomers = tableCard("Customers", "Orders and spending per customer", createCustomersTable());
        HBox.setHgrow(vbCustomers, Priority.NEVER); // narrow: three short columns
        vbCustomers.setPrefWidth(270);
        vbCustomers.setMinWidth(250);
        HBox hbTables = new HBox(16, vbCustomers, vbBest, vbLow);
        VBox.setVgrow(hbTables, Priority.ALWAYS);

        VBox root = new VBox(16, hbToolbar, hbStats, hbTables);
        root.getStyleClass().add("page");
        return root;
    }

    /** Asks the model to rebuild the reports (called when the page is shown and on Refresh). */
    public void refresh() {
        model.refresh(spThreshold.getValue());
    }

    void update(SalesReport report, List<Product> lowStock, int threshold) {
        int waiting = report.getOrderCount(OrderState.ORDERED) + report.getOrderCount(OrderState.PROGRESSING);
        laOrders.setText(String.valueOf(report.getTotalOrders()));
        laOrdersSub.setText(waiting + " waiting · " + report.getOrderCount(OrderState.COLLECTED) + " collected");
        laRevenue.setText(String.format("£%,.2f", report.getTotalRevenue()));
        laItems.setText(String.valueOf(report.getItemsSold()));
        laLowCount.setText(String.valueOf(lowStock.size()));
        laLowSub.setText("with " + threshold + " or fewer in stock");
        tvBestSellers.getItems().setAll(report.getBestSellers());
        tvLowStock.getItems().setAll(lowStock);
        tvCustomers.getItems().setAll(report.getCustomers());
        laCustomers.setText(String.valueOf(report.getCustomers().size()));
        laUpdated.setText("Last updated " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    // ------------------------------------------------------------------ building blocks

    private TableView<SalesReport.ProductSales> createBestSellersTable() {
        TableColumn<SalesReport.ProductSales, String> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().productId()));
        TableColumn<SalesReport.ProductSales, String> colName = new TableColumn<>("Product");
        colName.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().description()));
        TableColumn<SalesReport.ProductSales, Integer> colQty = new TableColumn<>("Sold");
        colQty.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().quantity()));
        TableColumn<SalesReport.ProductSales, String> colRevenue = new TableColumn<>("Revenue");
        colRevenue.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(String.format("£%,.2f", c.getValue().revenue())));
        rightAlign(colQty);
        rightAlign(colRevenue);

        tvBestSellers.getColumns().addAll(colId, colName, colQty, colRevenue);
        tvBestSellers.setPlaceholder(new Label("No orders yet"));
        tvBestSellers.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colId.setMaxWidth(50);
        colQty.setMaxWidth(50);
        colRevenue.setMinWidth(80);
        return tvBestSellers;
    }

    private TableView<SalesReport.CustomerSales> createCustomersTable() {
        TableColumn<SalesReport.CustomerSales, String> colName = new TableColumn<>("Customer");
        colName.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().customerName()));
        TableColumn<SalesReport.CustomerSales, Integer> colOrders = new TableColumn<>("Orders");
        colOrders.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().orders()));
        TableColumn<SalesReport.CustomerSales, String> colSpent = new TableColumn<>("Spent");
        colSpent.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(String.format("£%,.2f", c.getValue().spent())));
        rightAlign(colOrders);
        rightAlign(colSpent);

        tvCustomers.getColumns().addAll(colName, colOrders, colSpent);
        tvCustomers.setPlaceholder(new Label("No orders yet"));
        tvCustomers.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colOrders.setMaxWidth(70);
        return tvCustomers;
    }

    private TableView<Product> createLowStockTable() {
        TableColumn<Product, String> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getProductId()));
        TableColumn<Product, String> colName = new TableColumn<>("Product");
        colName.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getProductDescription()));
        TableColumn<Product, Integer> colStock = new TableColumn<>("Stock");
        colStock.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getStockQuantity()));
        rightAlign(colStock);
        TableColumn<Product, Integer> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getStockQuantity()));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer stock, boolean empty) {
                super.updateItem(stock, empty);
                if (empty || stock == null) {
                    setGraphic(null);
                    return;
                }
                // Status is always shown as an icon + text label, never by colour alone
                Label badge = new Label(stock == 0 ? "✖ Out of stock" : "⚠ Low");
                badge.getStyleClass().addAll("status-badge", stock == 0 ? "status-critical" : "status-warning");
                setGraphic(badge);
            }
        });

        tvLowStock.getColumns().addAll(colId, colName, colStock, colStatus);
        tvLowStock.setPlaceholder(new Label("No products at or below this stock level"));
        tvLowStock.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colId.setMaxWidth(50);
        colStock.setMaxWidth(65);
        colStatus.setMinWidth(118);
        return tvLowStock;
    }

    private static <S, T> void rightAlign(TableColumn<S, T> col) {
        col.setStyle("-fx-alignment: CENTER-RIGHT;");
    }

    private VBox tableCard(String title, String hint, TableView<?> table) {
        Label laTitle = new Label(title);
        laTitle.getStyleClass().add("card-title");
        Label laHint = new Label(hint);
        laHint.getStyleClass().add("muted");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox card = new VBox(10, new VBox(2, laTitle, laHint), table);
        card.getStyleClass().add("card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox statTile(String title, Label value, Label sub) {
        Label laTitle = new Label(title);
        laTitle.getStyleClass().add("muted");
        VBox tile = new VBox(4, laTitle, value, sub);
        tile.getStyleClass().add("card");
        HBox.setHgrow(tile, Priority.ALWAYS);
        tile.setPrefWidth(0);
        tile.setMaxWidth(Double.MAX_VALUE);
        return tile;
    }

    private static Label statValue() {
        Label label = new Label("–");
        label.getStyleClass().add("stat-value");
        return label;
    }

    private static Label statSub() {
        Label label = new Label();
        label.getStyleClass().add("muted");
        return label;
    }

    private static Label statSubText(String text) {
        Label label = statSub();
        label.setText(text);
        return label;
    }
}
