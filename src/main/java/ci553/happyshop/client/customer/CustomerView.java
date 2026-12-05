package ci553.happyshop.client.customer;

import ci553.happyshop.utility.UIStyle;
import ci553.happyshop.utility.WindowBounds;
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

/**
 * The CustomerView is made of two side-by-side cards:
 *
 * 1. Search card – always visible, allowing customers to browse and search for products.
 * 2. The second card – displays either the Trolley Page or the Receipt Page
 *    depending on the current context. Only one of these is shown at a time.
 *
 * The view can be embedded as a page in the main application window (createRoot())
 * or shown in its own window when the customer client runs standalone (start()).
 */

public class CustomerView  {
    public CustomerController cusController;

    private final int WIDTH = UIStyle.customerWinWidth;
    private final int HEIGHT = UIStyle.customerWinHeight;

    private HBox hbRoot; // Top-level layout manager
    private VBox vbTrolleyPage;  //vbTrolleyPage and vbReceiptPage will swap with each other when need
    private VBox vbReceiptPage;

    TextField tfId; //for user input on the search page. Made accessible so it can be accessed or modified by CustomerModel
    TextField tfKeyword; // part of the product description
                         // for user input on the search page.
                         // Optional extension: made accessible so it can be accessed by CustomerModel

    //four UI controls needs updating when program going on
    private ImageView ivProduct; //image area in searchPage
    private Label lbProductText;//product text info in searchPage
    private TextArea taTrolley; //in trolley Page
    private TextArea taReceipt;//in receipt page

    /** Builds the customer screen and returns its root, so it can be placed inside any window. */
    public Parent createRoot() {
        VBox vbSearchPage = createSearchPage();
        vbTrolleyPage = CreateTrolleyPage();
        vbReceiptPage = createReceiptPage();

        hbRoot = new HBox(16, vbSearchPage, vbTrolleyPage); //initialize to show trolleyPage
        hbRoot.getStyleClass().add("page");
        for (VBox card : new VBox[]{vbSearchPage, vbTrolleyPage, vbReceiptPage}) {
            HBox.setHgrow(card, Priority.ALWAYS); // both cards share the width equally
            card.setPrefWidth(0);
            card.setMaxWidth(Double.MAX_VALUE);
        }
        return hbRoot;
    }

    /** Shows the customer screen in its own window (used when the customer client runs standalone). */
    public void start(Stage window) {
        Scene scene = new Scene(createRoot(), WIDTH, HEIGHT);
        UIStyle.applyTheme(scene);
        window.setScene(scene);
        window.setTitle("HappyShop – Customer");
        window.show();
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

        GridPane gpFields = new GridPane();
        gpFields.setHgap(12);
        gpFields.setVgap(10);
        gpFields.addRow(0, laId, tfId);
        gpFields.addRow(1, laKeyword, tfKeyword);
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

        VBox vbSearchPage = new VBox(14, laPageTitle, gpFields, hbBtns, new Separator(), laResult, hbSearchResult);
        vbSearchPage.getStyleClass().add("card");
        return vbSearchPage;
    }

    private VBox CreateTrolleyPage() {
        Label laPageTitle = new Label("Trolley");
        laPageTitle.getStyleClass().add("card-title");

        taTrolley = new TextArea();
        taTrolley.setEditable(false);
        taTrolley.setPromptText("Your trolley is empty");
        taTrolley.getStyleClass().add("mono");
        VBox.setVgrow(taTrolley, Priority.ALWAYS);

        Button btnCancel = new Button("Cancel");
        btnCancel.setOnAction(this::buttonClicked);

        Button btnCheckout = new Button("Check Out");
        btnCheckout.getStyleClass().add("primary");
        btnCheckout.setOnAction(this::buttonClicked);

        HBox hbBtns = new HBox(10, btnCancel, btnCheckout);
        hbBtns.setAlignment(Pos.CENTER_RIGHT);

        vbTrolleyPage = new VBox(14, laPageTitle, taTrolley, hbBtns);
        vbTrolleyPage.getStyleClass().add("card");
        return vbTrolleyPage;
    }

    private VBox createReceiptPage() {
        Label laPageTitle = new Label("Receipt");
        laPageTitle.getStyleClass().add("card-title");

        taReceipt = new TextArea();
        taReceipt.setEditable(false);
        taReceipt.getStyleClass().add("mono");
        VBox.setVgrow(taReceipt, Priority.ALWAYS);

        Button btnCloseReceipt = new Button("OK & Close"); //btn for closing receipt and showing trolley page
        btnCloseReceipt.getStyleClass().add("primary");
        btnCloseReceipt.setOnAction(this::buttonClicked);
        HBox hbBtns = new HBox(btnCloseReceipt);
        hbBtns.setAlignment(Pos.CENTER_RIGHT);

        vbReceiptPage = new VBox(14, laPageTitle, taReceipt, hbBtns);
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
        }
        cusController.doAction(action);
    }


    public void update(String productImageName, String productTextInfo, String trolley, String receipt) {
        ivProduct.setImage(new Image(productImageName));
        lbProductText.setText(productTextInfo);
        taTrolley.setText(trolley);
        if (!receipt.equals("")) {
            showTrolleyOrReceiptPage(vbReceiptPage);
            taReceipt.setText(receipt);
        }
    }

    // Replaces the last child of hbRoot with the specified page.
    // the last child is either vbTrolleyPage or vbReceiptPage.
    private void showTrolleyOrReceiptPage(Node pageToShow) {
        int lastIndex = hbRoot.getChildren().size() - 1;
        if (lastIndex >= 0) {
            hbRoot.getChildren().set(lastIndex, pageToShow);
        }
    }

    // Bounds of this screen on the display, used to position the RemoveProductNotifier next to it.
    WindowBounds getWindowBounds() {
        Bounds b = hbRoot.localToScreen(hbRoot.getBoundsInLocal());
        return new WindowBounds(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight());
    }

    // The window currently showing this screen (owner for dialogs), or null if it is not shown.
    Window getWindow() {
        return hbRoot.getScene() == null ? null : hbRoot.getScene().getWindow();
    }
}
