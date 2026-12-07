package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.orderManagement.OrderHub.CustomerOrder;
import ci553.happyshop.orderManagement.OrderState;
import ci553.happyshop.utility.UIStyle;
import ci553.happyshop.utility.WindowBounds;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.List;

/**
 * The CustomerView is made of:
 *
 * 0. "Your details" bar at the top – the customer's name, used for checkout and to find their orders.
 * 1. Search card – always visible, allowing customers to browse and search for products.
 * 2. The second card – displays either the Trolley Page or the Receipt Page
 *    depending on the current context. Only one of these is shown at a time.
 * 3. "Your orders" card – every order placed under the customer's name with its live status;
 *    clicking one shows its full details.
 *
 * The view can be embedded as a page in the main application window (createRoot())
 * or shown in its own window when the customer client runs standalone (start()).
 */

public class CustomerView  {
    public CustomerController cusController;

    private final int WIDTH = UIStyle.customerWinWidth;
    private final int HEIGHT = UIStyle.customerWinHeight;

    private VBox vbRoot; // Top-level layout manager: details bar above the cards
    private HBox hbRoot; // the cards
    private VBox vbRightColumn; // trolley (or receipt) card above the "Your orders" card
    private VBox vbTrolleyPage;  //vbTrolleyPage and vbReceiptPage will swap with each other when need
    private VBox vbReceiptPage;

    TextField tfId; //for user input on the search page. Made accessible so it can be accessed or modified by CustomerModel
    TextField tfKeyword; // part of the product description
                         // for user input on the search page.
                         // Optional extension: made accessible so it can be accessed by CustomerModel

    //four UI controls needs updating when program going on
    private ImageView ivProduct; //image area in searchPage
    private Label lbProductText;//product text info in searchPage
    private ListView<Product> lvTrolley; //in trolley Page, one line per product
    private Label laTrolleyTotal; //in trolley Page
    private Spinner<Integer> spQuantity; //quantity to add to the trolley
    private TextField tfCustomerName; //name of the customer, recorded with the order at checkout
    private ListView<Product> lvMatches; //products found by a keyword search
    private TextArea taReceipt;//in receipt page
    private Label laReceiptTitle; // "Receipt", or "Order #12" when showing one of the customer's orders
    private ListView<CustomerOrder> lvOrders; // the customer's orders
    private Label laOrdersHint;

    /** Builds the customer screen and returns its root, so it can be placed inside any window. */
    public Parent createRoot() {
        HBox hbDetails = createDetailsBar();
        VBox vbSearchPage = createSearchPage();
        vbTrolleyPage = CreateTrolleyPage();
        vbReceiptPage = createReceiptPage();
        VBox vbOrders = createOrdersCard();
        for (VBox card : new VBox[]{vbTrolleyPage, vbReceiptPage}) {
            VBox.setVgrow(card, Priority.ALWAYS);
            card.setMinWidth(0); // the column decides the width, not the card's content
            card.setPrefWidth(0);
        }
        taReceipt.setPrefColumnCount(20);

        vbRightColumn = new VBox(16, vbTrolleyPage, vbOrders); //initialize to show trolleyPage
        hbRoot = new HBox(16, vbSearchPage, vbRightColumn);
        for (Region column : new Region[]{vbSearchPage, vbRightColumn}) {
            // both columns always get exactly half of the width, whatever they show
            column.setMinWidth(0);
            column.prefWidthProperty().bind(hbRoot.widthProperty().subtract(16).divide(2));
            column.maxWidthProperty().bind(column.prefWidthProperty());
        }
        VBox.setVgrow(hbRoot, Priority.ALWAYS);
        vbRoot = new VBox(16, hbDetails, hbRoot);
        vbRoot.getStyleClass().add("page");
        return vbRoot;
    }

    /** Shows the customer screen in its own window (used when the customer client runs standalone). */
    public void start(Stage window) {
        Scene scene = new Scene(createRoot(), WIDTH, HEIGHT);
        UIStyle.applyTheme(scene);
        window.setScene(scene);
        window.setTitle("HappyShop – Customer");
        window.show();
    }

    // The customer's name: required to check out, and used to show "Your orders"
    private HBox createDetailsBar() {
        Label laName = new Label("Your name");
        laName.getStyleClass().add("field-label");
        tfCustomerName = new TextField();
        tfCustomerName.setPromptText("e.g. Sarah Khan");
        tfCustomerName.setPrefWidth(280);
        tfCustomerName.textProperty().addListener((obs, old, text) -> cusController.customerNameChanged());
        Button btnNotYou = new Button("Not you?");
        btnNotYou.setOnAction(e -> {
            tfCustomerName.clear();
            showTrolleyOrReceiptPage(vbTrolleyPage);
            tfCustomerName.requestFocus();
        });
        btnNotYou.disableProperty().bind(tfCustomerName.textProperty().isEmpty());
        Label laHint = new Label("Enter your name to check out and to follow your orders.");
        laHint.getStyleClass().add("muted");
        HBox hbDetails = new HBox(12, laName, tfCustomerName, btnNotYou, laHint);
        hbDetails.setAlignment(Pos.CENTER_LEFT);
        hbDetails.getStyleClass().add("card");
        return hbDetails;
    }

    private VBox createSearchPage() {
        Label laPageTitle = new Label("Search products");
        laPageTitle.getStyleClass().add("card-title");

        Label laId = new Label("Product ID");
        laId.getStyleClass().add("field-label");
        tfId = new TextField();
        tfId.setPromptText("e.g. 0001");

        Label laKeyword = new Label("Keyword");
        laKeyword.getStyleClass().add("field-label");
        tfKeyword = new TextField();
        tfKeyword.setPromptText("Part of the description (optional)");

        Label laQuantity = new Label("Quantity");
        laQuantity.getStyleClass().add("field-label");
        spQuantity = new Spinner<>(1, 99, 1);
        spQuantity.setPrefWidth(90);

        // Pressing Enter in either search field also searches
        tfId.setOnAction(e -> cusController.doAction("Search"));
        tfKeyword.setOnAction(e -> cusController.doAction("Search"));

        GridPane gpFields = new GridPane();
        gpFields.setHgap(12);
        gpFields.setVgap(10);
        gpFields.addRow(0, laId, tfId);
        gpFields.addRow(1, laKeyword, tfKeyword);
        gpFields.addRow(2, laQuantity, spQuantity);
        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(80);
        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        gpFields.getColumnConstraints().addAll(labelCol, fieldCol);

        Button btnSearch = new Button("Search");
        btnSearch.getStyleClass().add("primary");
        btnSearch.setOnAction(this::buttonClicked);
        Button btnAddToTrolley = new Button("Add to Trolley");
        btnAddToTrolley.setOnAction(this::buttonClicked);
        HBox hbBtns = new HBox(10, btnSearch, btnAddToTrolley);
        hbBtns.setAlignment(Pos.CENTER_RIGHT);

        ivProduct = new ImageView("imageHolder.jpg");
        ivProduct.setFitHeight(110);
        ivProduct.setFitWidth(110);
        ivProduct.setPreserveRatio(true); // Image keeps its original shape and fits inside 110×110
        ivProduct.setSmooth(true); //make it smooth and nice-looking
        StackPane spImage = new StackPane(ivProduct);
        spImage.getStyleClass().add("image-frame");
        spImage.setMinSize(124, 124);
        spImage.setMaxSize(124, 124);

        lbProductText = new Label("Thank you for shopping with us.");
        lbProductText.setWrapText(true);
        lbProductText.getStyleClass().add("info-box");
        lbProductText.setMaxWidth(Double.MAX_VALUE);
        lbProductText.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(lbProductText, Priority.ALWAYS);
        HBox hbSearchResult = new HBox(12, spImage, lbProductText);
        hbSearchResult.setAlignment(Pos.TOP_LEFT);

        Label laResult = new Label("Result");
        laResult.getStyleClass().add("field-label");

        // Products matching a keyword search; selecting one makes it the search result
        lvMatches = new ListView<>();
        lvMatches.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Product p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null
                        : String.format("%s  %s  \u2013  £%.2f", p.getProductId(), p.getProductDescription(), p.getUnitPrice()));
            }
        });
        lvMatches.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                cusController.selectSearchMatch(selected);
            }
        });
        lvMatches.setPrefHeight(120);
        VBox.setVgrow(lvMatches, Priority.ALWAYS);
        Label laMatches = new Label("Matching products");
        laMatches.getStyleClass().add("field-label");
        VBox vbMatches = new VBox(6, laMatches, lvMatches);
        VBox.setVgrow(vbMatches, Priority.ALWAYS);
        vbMatches.visibleProperty().bind(javafx.beans.binding.Bindings.isNotEmpty(lvMatches.getItems()));
        vbMatches.managedProperty().bind(vbMatches.visibleProperty());

        VBox vbSearchPage = new VBox(12, laPageTitle, gpFields, hbBtns, new Separator(), laResult, hbSearchResult, vbMatches);
        vbSearchPage.getStyleClass().add("card");
        return vbSearchPage;
    }

    private VBox CreateTrolleyPage() {
        Label laPageTitle = new Label("Trolley");
        laPageTitle.getStyleClass().add("card-title");

        lvTrolley = new ListView<>();
        lvTrolley.setPlaceholder(new Label("Your trolley is empty"));
        lvTrolley.getStyleClass().add("mono");
        lvTrolley.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Product p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null
                        : String.format("%-5s %-18.18s x%-3d £%8.2f", p.getProductId(), p.getProductDescription(),
                        p.getOrderedQuantity(), p.getUnitPrice() * p.getOrderedQuantity()));
            }
        });
        VBox.setVgrow(lvTrolley, Priority.ALWAYS);

        laTrolleyTotal = new Label("Total: £0.00");
        laTrolleyTotal.getStyleClass().add("card-title");

        Button btnRemove = new Button("Remove Selected");
        btnRemove.getStyleClass().add("danger");
        btnRemove.setOnAction(this::buttonClicked);
        btnRemove.disableProperty().bind(lvTrolley.getSelectionModel().selectedItemProperty().isNull());

        Button btnCancel = new Button("Cancel");
        btnCancel.setOnAction(this::buttonClicked);

        Button btnCheckout = new Button("Check Out");
        btnCheckout.getStyleClass().add("primary");
        btnCheckout.setOnAction(this::buttonClicked);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox hbTotal = new HBox(10, laTrolleyTotal, spacer, btnRemove, btnCancel, btnCheckout);
        hbTotal.setAlignment(Pos.CENTER_LEFT);

        vbTrolleyPage = new VBox(12, laPageTitle, lvTrolley, hbTotal);
        vbTrolleyPage.getStyleClass().add("card");
        return vbTrolleyPage;
    }

    private VBox createReceiptPage() {
        laReceiptTitle = new Label("Receipt");
        laReceiptTitle.getStyleClass().add("card-title");

        taReceipt = new TextArea();
        taReceipt.setEditable(false);
        taReceipt.getStyleClass().add("mono");
        VBox.setVgrow(taReceipt, Priority.ALWAYS);

        Button btnCloseReceipt = new Button("OK & Close"); //btn for closing receipt and showing trolley page
        btnCloseReceipt.getStyleClass().add("primary");
        btnCloseReceipt.setOnAction(this::buttonClicked);
        HBox hbBtns = new HBox(btnCloseReceipt);
        hbBtns.setAlignment(Pos.CENTER_RIGHT);

        vbReceiptPage = new VBox(14, laReceiptTitle, taReceipt, hbBtns);
        vbReceiptPage.getStyleClass().add("card");
        return vbReceiptPage;
    }


    private void buttonClicked(ActionEvent event) {
        Button btn = (Button)event.getSource();
        String action = btn.getText();
        if(action.equals("Add to Trolley")){
            showTrolleyOrReceiptPage(vbTrolleyPage); //ensure trolleyPage shows if the last customer did not close their receiptPage
        }
        if(action.equals("OK & Close")){
            showTrolleyOrReceiptPage(vbTrolleyPage);
            lvOrders.getSelectionModel().clearSelection();
        }
        cusController.doAction(action);
    }


    public void update(String productImageName, String productTextInfo, List<Product> trolleyItems,
                       String trolleyTotal, String receipt) {
        ivProduct.setImage(new Image(productImageName));
        lbProductText.setText(productTextInfo);
        lvTrolley.getItems().setAll(trolleyItems);
        laTrolleyTotal.setText(trolleyTotal);
        if (!receipt.equals("")) {
            laReceiptTitle.setText("Receipt");
            showTrolleyOrReceiptPage(vbReceiptPage);
            taReceipt.setText(receipt);
        }
    }

    /** Shows the products found by a keyword search (the list is hidden when empty). */
    public void showSearchMatches(List<Product> matches) {
        if (!lvMatches.getItems().equals(matches)) { // keep the current selection if nothing changed
            lvMatches.getItems().setAll(matches);
        }
    }

    /** Name entered by the customer (recorded with the order at checkout). */
    public String getCustomerName() {
        return tfCustomerName.getText();
    }

    // Quantity chosen by the customer for "Add to Trolley"
    int getQuantity() {
        return spQuantity.getValue();
    }

    // Position of the selected trolley line, or -1 if none is selected
    int getSelectedTrolleyIndex() {
        return lvTrolley.getSelectionModel().getSelectedIndex();
    }

    // Replaces the first card of the right column with the specified page:
    // either vbTrolleyPage or vbReceiptPage.
    private void showTrolleyOrReceiptPage(Node pageToShow) {
        if (vbRightColumn.getChildren().get(0) != pageToShow) {
            vbRightColumn.getChildren().set(0, pageToShow);
        }
    }

    // ------------------------------------------------------------------ "Your orders"

    private VBox createOrdersCard() {
        Label laTitle = new Label("Your orders");
        laTitle.getStyleClass().add("card-title");
        laOrdersHint = new Label("Enter your name above to see your orders.");
        laOrdersHint.getStyleClass().add("muted");

        lvOrders = new ListView<>();
        lvOrders.setPlaceholder(new Label("No orders yet"));
        lvOrders.setCellFactory(list -> new CustomerOrderCell());
        lvOrders.getSelectionModel().selectedItemProperty().addListener((obs, old, order) -> {
            if (order != null) {
                showOrderDetails(order);
            }
        });
        lvOrders.setPrefHeight(190);
        VBox.setVgrow(lvOrders, Priority.ALWAYS);

        VBox card = new VBox(10, new VBox(2, laTitle, laOrdersHint), lvOrders);
        card.getStyleClass().add("card");
        card.setMinHeight(190);
        card.setPrefHeight(235);
        return card;
    }

    /** Shows the orders placed under the given name (newest first), keeping the selected order selected. */
    public void showCustomerOrders(String customerName, List<CustomerOrder> orders) {
        CustomerOrder selected = lvOrders.getSelectionModel().getSelectedItem();
        lvOrders.getItems().setAll(orders);
        if (customerName.isEmpty()) {
            laOrdersHint.setText("Enter your name above to see your orders.");
        } else {
            long active = orders.stream().filter(o -> o.state() != OrderState.COLLECTED).count();
            laOrdersHint.setText(orders.isEmpty()
                    ? "No orders for " + customerName + " yet."
                    : orders.size() + " order" + (orders.size() == 1 ? "" : "s") + " for " + customerName
                      + " · " + active + " not collected yet · click one for details");
        }
        if (selected != null) {
            orders.stream().filter(o -> o.orderId() == selected.orderId()).findFirst().ifPresent(o -> {
                lvOrders.getSelectionModel().select(o);
                if (vbRightColumn.getChildren().get(0) == vbReceiptPage
                        && laReceiptTitle.getText().equals("Order #" + o.orderId())) {
                    taReceipt.setText(o.details()); // the status (and its time) may have changed
                }
            });
        }
    }

    // Shows the full details of one of the customer's orders in the receipt card
    private void showOrderDetails(CustomerOrder order) {
        laReceiptTitle.setText("Order #" + order.orderId());
        taReceipt.setText(order.details());
        showTrolleyOrReceiptPage(vbReceiptPage);
    }

    /** Runs the task on the JavaFX thread (order changes may be reported from a background thread). */
    public void runOnUiThread(Runnable task) {
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    // A row: "Order #12" and "3 items · £45.97 · 2026-12-07 09:12" on the left, a status badge on the right
    private static class CustomerOrderCell extends ListCell<CustomerOrder> {
        @Override
        protected void updateItem(CustomerOrder order, boolean empty) {
            super.updateItem(order, empty);
            if (empty || order == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            Label laId = new Label("Order #" + order.orderId());
            laId.setStyle("-fx-font-weight: bold;");
            String when = order.orderedDateTime().length() >= 16
                    ? order.orderedDateTime().substring(0, 16) : order.orderedDateTime();
            Label laInfo = new Label(String.format("%d item%s · £%.2f · %s", order.itemCount(),
                    order.itemCount() == 1 ? "" : "s", order.total(), when));
            laInfo.getStyleClass().add("muted");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label laState = new Label(order.state().toString());
            laState.getStyleClass().addAll("status-badge", "status-" + order.state().name().toLowerCase());
            HBox row = new HBox(8, new VBox(1, laId, laInfo), spacer, laState);
            row.setAlignment(Pos.CENTER_LEFT);
            setText(null);
            setGraphic(row);
        }
    }

    // Bounds of this screen on the display, used to position the RemoveProductNotifier next to it.
    WindowBounds getWindowBounds() {
        Bounds b = vbRoot.localToScreen(vbRoot.getBoundsInLocal());
        return new WindowBounds(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight());
    }

    // The window currently showing this screen (owner for dialogs), or null if it is not shown.
    Window getWindow() {
        return vbRoot.getScene() == null ? null : vbRoot.getScene().getWindow();
    }
}
