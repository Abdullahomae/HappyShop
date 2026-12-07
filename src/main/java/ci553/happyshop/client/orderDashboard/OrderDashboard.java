package ci553.happyshop.client.orderDashboard;

import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.orderManagement.OrderState;
import ci553.happyshop.utility.UIStyle;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.TreeMap;

/**
 * OrderDashboard displays active orders and their status for customer tracking.
 *
 * - Left: the list of orders (order ID + current status), received from the OrderHub,
 *   which this dashboard observes.
 * - Right: the full details of the selected order (items, total and the time of each status change),
 *   read through the OrderHub from the order's file.
 *
 * The selection is kept when the list is refreshed, and the details are refreshed too, so the
 * customer can watch their order move from Ordered to Progressing to Collected.
 */
public class OrderDashboard {
    private final int WIDTH = UIStyle.orderDashBoardWinWidth;
    private final int HEIGHT = UIStyle.orderDashBoardWinHeight;

    // Map of order IDs to their current states, received from OrderHub
    private static final TreeMap<Integer, OrderState> orderMap = new TreeMap<>();

    private final ListView<Integer> lvOrders = new ListView<>(); // order IDs, displayed with their state
    private final TextArea taOrderDetail = new TextArea();       // details of the selected order
    private final Label laDetailTitle = new Label("Order details");
    private final HBox root;                                     // root of this screen

     //Constructor initializes the UI: the order list card and the order detail card.
    public OrderDashboard() {
        // ----- order list card
        Label laTitle = new Label("Orders");
        laTitle.getStyleClass().add("card-title");
        Label laHint = new Label("Select an order to see its details.");
        laHint.getStyleClass().add("muted");

        lvOrders.setPlaceholder(new Label("No orders found"));
        lvOrders.setCellFactory(list -> new OrderCell());
        lvOrders.getSelectionModel().selectedItemProperty().addListener((obs, old, id) -> showOrderDetails(id));
        VBox.setVgrow(lvOrders, Priority.ALWAYS);

        VBox vbList = new VBox(12, new VBox(4, laTitle, laHint), lvOrders);
        vbList.getStyleClass().add("card");
        vbList.setPrefWidth(300);
        vbList.setMinWidth(260);

        // ----- order detail card
        laDetailTitle.getStyleClass().add("card-title");
        Label laDetailHint = new Label("Status updates live: Ordered → Progressing → Collected");
        laDetailHint.getStyleClass().add("muted");

        taOrderDetail.setEditable(false);
        taOrderDetail.setPromptText("No order selected");
        taOrderDetail.getStyleClass().add("mono");
        VBox.setVgrow(taOrderDetail, Priority.ALWAYS);

        VBox vbDetail = new VBox(12, new VBox(4, laDetailTitle, laDetailHint), taOrderDetail);
        vbDetail.getStyleClass().add("card");
        HBox.setHgrow(vbDetail, Priority.ALWAYS);

        root = new HBox(16, vbList, vbDetail);
        root.getStyleClass().add("page");
    }

    /** The root of this screen, so it can be placed inside the main application window. */
    public Parent getRoot() {
        return root;
    }

    /** Shows the dashboard in its own window (used when the dashboard client runs standalone). */
    public void start(Stage window) {
        Scene scene = new Scene(root, 760, HEIGHT);
        UIStyle.applyTheme(scene);
        window.setScene(scene);
        window.setTitle("HappyShop – Order Dashboard");
        window.show();
    }

    /**
     * Registers this OrderDashboard instance with the OrderHub.
     * This allows the OrderDashboard to receive updates on order state changes.
     */
    public void registerWithOrderHub(){
        OrderHub orderHub = OrderHub.getOrderHub();
        orderHub.registerOrderDashboard(this);
    }

    /**
     * Sets the order map with new data and refreshes the display.
     * This method is called by OrderHub when order states are updated. The OrderHub may call it
     * from a background thread (e.g. when a collected order is removed after a delay), so the
     * display is always updated on the JavaFX application thread.
     */
    public void setOrderMap(TreeMap<Integer, OrderState> om) {
        TreeMap<Integer, OrderState> copy = new TreeMap<>(om);
        runOnFxThread(() -> {
            orderMap.clear(); // Clears the current map to replace it with the new data.
            orderMap.putAll(copy);// Adds all new order data to the map.
            displayOrderMap();// Updates the display with the new order map.
        });
    }

    // Updates the order list, keeping the selected order selected (and its details up to date)
    private void displayOrderMap() {
        Integer selected = lvOrders.getSelectionModel().getSelectedItem();
        lvOrders.getItems().setAll(orderMap.descendingKeySet()); // newest orders first
        if (selected != null && orderMap.containsKey(selected)) {
            lvOrders.getSelectionModel().select(selected);
            showOrderDetails(selected); // the state (and its timestamp) may have changed
        }
        lvOrders.refresh(); // redraw the state labels
    }

    private void showOrderDetails(Integer orderId) {
        if (orderId == null) {
            return; // keep the last details visible (e.g. when a collected order leaves the list)
        }
        String details = OrderHub.getOrderHub().getOrderDetails(orderId);
        laDetailTitle.setText("Order #" + orderId);
        taOrderDetail.setText(details == null ? "Details for this order are not available." : details);
    }

    private static void runOnFxThread(Runnable task) {
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            try {
                Platform.runLater(task);
            } catch (IllegalStateException toolkitNotRunning) {
                task.run(); // no JavaFX toolkit (e.g. in unit tests)
            }
        }
    }

    // A list row: "Order #12" on the left, its status as a labelled badge on the right
    private static class OrderCell extends ListCell<Integer> {
        @Override
        protected void updateItem(Integer orderId, boolean empty) {
            super.updateItem(orderId, empty);
            if (empty || orderId == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            OrderState state = orderMap.get(orderId);
            Label laId = new Label("Order #" + orderId);
            laId.setStyle("-fx-font-weight: bold;");
            Label laCustomer = new Label(OrderHub.getOrderHub().getCustomerName(orderId));
            laCustomer.getStyleClass().add("muted");
            VBox vbText = new VBox(1, laId, laCustomer);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label laState = new Label(state == null ? "" : state.toString());
            laState.getStyleClass().addAll("status-badge", state == null ? "" : "status-" + state.name().toLowerCase());
            HBox row = new HBox(8, vbText, spacer, laState);
            row.setAlignment(Pos.CENTER_LEFT);
            setText(null);
            setGraphic(row);
        }
    }
}
