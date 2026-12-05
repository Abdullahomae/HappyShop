package ci553.happyshop.client.orderDashboard;

import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.orderManagement.OrderState;
import ci553.happyshop.utility.UIStyle;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.Map;
import java.util.TreeMap;

/**
 * OrderDashboard displays active orders and their status for customer tracking.
 * It shows the orderMap (a list of orders with their current status) in a TextArea.
 * The orderMap data is received from the OrderHub, which this dashboard observes.
 */
public class OrderDashboard {
    private final int WIDTH = UIStyle.orderDashBoardWinWidth;
    private final int HEIGHT = UIStyle.orderDashBoardWinHeight;

    // Map of order IDs to their current states, received from OrderHub
    private static final TreeMap<Integer, OrderState> orderMap = new TreeMap<>();
    private final TextArea taOrderMap; //area to show orderMap on the GUI
    private final StackPane root;      //root of this screen, can be placed inside any window

     //Constructor initializes the UI, a title Label, and a TextArea for displaying the orderMap.
    public OrderDashboard() {
        Label laTitle = new Label("Order status");
        laTitle.getStyleClass().add("card-title");
        Label laHint = new Label("Updates live: Ordered → Progressing → Collected");
        laHint.getStyleClass().add("muted");

        taOrderMap = new TextArea();
        taOrderMap.setEditable(false);
        taOrderMap.getStyleClass().add("mono");
        VBox.setVgrow(taOrderMap, Priority.ALWAYS);

        VBox card = new VBox(14, new VBox(4, laTitle, laHint), taOrderMap);
        card.getStyleClass().add("card");
        card.setMaxWidth(520);

        root = new StackPane(card);
        root.setAlignment(Pos.TOP_CENTER);
        root.getStyleClass().add("page");
    }

    /** The root of this screen, so it can be placed inside the main application window. */
    public Parent getRoot() {
        return root;
    }

    /** Shows the dashboard in its own window (used when the dashboard client runs standalone). */
    public void start(Stage window) {
        Scene scene = new Scene(root, WIDTH, HEIGHT);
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
     * This method is called by OrderHub when order states are updated.
     */
    public void setOrderMap(TreeMap<Integer, OrderState> om) {
        orderMap.clear(); // Clears the current map to replace it with the new data.
        orderMap.putAll(om);// Adds all new order data to the map.
        displayOrderMap();// Updates the display with the new order map.
    }

     //Displays the current order map in the TextArea.
    private void displayOrderMap() {
        String orderMapText = buildOrderMapText();
        taOrderMap.setText(orderMapText);
    }

    //Builds a formatted string representing the current order map.
    //Iterates over the orderMap and formats each order ID and state.
    //Each line contains the order ID followed by its state, aligned with spacing.
    private String buildOrderMapText() {
        if (orderMap.isEmpty()) {
            return "No orders found";
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, OrderState> entry : orderMap.entrySet()) {
            sb.append(entry.getKey())
                    .append(" ".repeat(5))
                    .append(entry.getValue())
                    .append("\n");
        }
        return sb.toString();
    }

}
