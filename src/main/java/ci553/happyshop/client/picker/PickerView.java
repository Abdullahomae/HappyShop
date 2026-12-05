package ci553.happyshop.client.picker;

import ci553.happyshop.utility.UIStyle;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * The Order Picker window is for staff to prepare customer's order.
 * It contains two root views:
 * 1. vbOrderMapRoot - the default view, displaying available orders awaiting assignment.
 * 2. vbOrderDetailRoot - displayed once this picker is assigned an order, allowing them to view
 *    and prepare the order.
 *
 * The window initially shows the orderMapRoot.
 * Once an order is assigned to this picker,the view switches to orderDetailRoot.
 * The view switches to orderMapRoot for the next task after the order is prepared and collected by customer.
 */

public class PickerView  {
    public PickerController pickerController;

    private final int WIDTH = UIStyle.pickerWinWidth;
    private final int HEIGHT = UIStyle.pickerWinHeight;

    private StackPane root; // shows either vbOrderMapRoot or vbOrderDetailRoot
    private VBox vbOrderMapRoot;
    private VBox vbOrderDetailRoot;

    //Three UI controls need updating when program going on
    private TextArea taOrderMap = new TextArea();
          // TextArea for displaying a list of orders and their states(orderId → state)
    private TextArea taOrderDetail = new TextArea();
        // TextArea for displaying detailed information about an order after it is assigned to this picker.
    private Label laOrderDetailRootTitle;
       // Label used as the title for the Order Detail root.
       // Reminds the picker not to close the window if the order hasn't been collected by the customer.

    /** Builds the picker screen and returns its root, so it can be placed inside any window. */
    public Parent createRoot() {
        vbOrderMapRoot = createOrderMapRoot();
        vbOrderDetailRoot = createOrderDetailRoot();
        root = new StackPane(vbOrderMapRoot);
        root.getStyleClass().add("page");
        root.setAlignment(Pos.TOP_CENTER);
        return root;
    }

    /** Shows the picker screen in its own window (used when the picker client runs standalone). */
    public void start(Stage window) {
        Scene scene = new Scene(createRoot(), WIDTH, HEIGHT);
        UIStyle.applyTheme(scene);
        window.setScene(scene);
        window.setTitle("HappyShop – Order Picker");
        window.show();

        // Set the window close request to prevent closing if the order is not collected
        window.setOnCloseRequest(event -> {
            if (hasOrderInProgress()) {
                event.consume(); // Prevent window from closing
                laOrderDetailRootTitle.setText("Please complete the order before closing.");
            }
        });
    }

    /** True while this picker is preparing an order that has not been collected yet. */
    public boolean hasOrderInProgress() {
        return !taOrderDetail.getText().equals("");
    }

    private VBox createOrderMapRoot() {
        Label laOrderMapRootTitle = new Label("Orders waiting for processing");
        laOrderMapRootTitle.getStyleClass().add("card-title");
        Label laHint = new Label("Pick the next order to start preparing it.");
        laHint.getStyleClass().add("muted");

        taOrderMap.setEditable(false);
        taOrderMap.setPromptText("No orders waiting");
        taOrderMap.getStyleClass().add("mono");
        VBox.setVgrow(taOrderMap, Priority.ALWAYS);

        Button btnPickNextOrder = new Button("Pick Next Order");
        btnPickNextOrder.getStyleClass().add("primary");
        btnPickNextOrder.setOnAction(this::buttonClicked);
        HBox hbBtns = new HBox(btnPickNextOrder);
        hbBtns.setAlignment(Pos.CENTER_RIGHT);

        return card(new VBox(4, laOrderMapRootTitle, laHint), taOrderMap, hbBtns);
    }

    private VBox createOrderDetailRoot() {
        laOrderDetailRootTitle = new Label("Progressing order details");
        laOrderDetailRootTitle.getStyleClass().add("card-title");
        Label laHint = new Label("Prepare the items below, then confirm when the customer has collected them.");
        laHint.getStyleClass().add("muted");
        laHint.setWrapText(true);

        taOrderDetail.setEditable(false);
        taOrderDetail.getStyleClass().add("mono");
        VBox.setVgrow(taOrderDetail, Priority.ALWAYS);

        Button btnCollected = new Button("Customer Collected");
        btnCollected.getStyleClass().add("primary");
        btnCollected.setOnAction(this::buttonClicked);
        HBox hbBtns = new HBox(btnCollected);
        hbBtns.setAlignment(Pos.CENTER_RIGHT);

        return card(new VBox(4, laOrderDetailRootTitle, laHint), taOrderDetail, hbBtns);
    }

    // Wraps the content in a card of a comfortable reading width
    private VBox card(Node... children) {
        VBox card = new VBox(14, children);
        card.getStyleClass().add("card");
        card.setMaxWidth(640);
        return card;
    }


    private void buttonClicked(ActionEvent event) {
        Button button = (Button) event.getSource();
        String btnText = button.getText();
        // Based on the button's text, performs the appropriate action and switches the displayed root.
        switch (btnText) {
            case "Pick Next Order":
                root.getChildren().setAll(vbOrderDetailRoot); // switch to OrderDetailRoot
                pickerController.doPickNextOrder();
                break;
            case "Customer Collected":
                pickerController.doCollected();
                root.getChildren().setAll(vbOrderMapRoot); // switch back to orderMapRoot
                break;
        }
    }

    void update(String orderMapText, String orderDetailText) {
        taOrderMap.setText(orderMapText);
        taOrderDetail.setText(orderDetailText);
        laOrderDetailRootTitle.setText("Progressing order details");
    }
}
