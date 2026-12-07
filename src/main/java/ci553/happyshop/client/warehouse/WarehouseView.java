package ci553.happyshop.client.warehouse;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.utility.StorageLocation;
import ci553.happyshop.utility.UIStyle;
import ci553.happyshop.utility.WindowBounds;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import javafx.scene.input.MouseEvent;
/**
 * Some emojis used in the UI. If the emoji does not work on your OS,
 * please change them to their unique Unicode codes.
 * 🔍 (Search): \uD83D\uDD0D
 * ➕ (Plus): \u2795
 * ➖ (Minus): \u2796
 * 🛒 (Shopping Cart): \uD83D\uDED2
 * 🏬 (Department Store): \uD83C\uDFEC
 *
 * eg Button btnSearch = new Button("\uD83D\uDD0D");
 *    Button btnSearch = new Button("🔍");
 *    case "\uD83D\uDD0D",
 *    case "🔍"
 */

/**
 * The Warehouse interface (WarehouseView) contains two main pages:
 * a divider line is between the two pages
 * 1. Search Page:
 *    - The key data model for the search page is an observable product list.
 *    - This list is updated by the model when searching the database.
 *    - A ListView observes the product list. Whenever the list changes,
 *      the ListView automatically updates itself based on the specified cell factory.
 *
 * 2. Product Form Page:
 *    - The form page contains a ComboBox for selecting between two actions:
 *      * Editing an existing product
 *      * Adding a new product to stock
 *    - Based on the ComboBox selection, one of two VBoxes will be shown:
 *      * EditProductForm (for editing existing products), referred to as **EditChild** in the code
 *      * NewProductForm (for adding new products), referred to as **NewProChild** in the code
 *    - Only one VBox (EditChild or NewProChild) is active and visible at a time, depending on the selected action.
 */

public class WarehouseView  {
    private final int WIDTH = UIStyle.warehouseWinWidth;
    private final int HEIGHT = UIStyle.warehouseWinHeight;

    public WarehouseController controller;
    private HBox hbRoot; // root of this screen; its screen bounds are used to position the History/Alert dialogs

    //some elements in searchPage
    TextField tfSearchKeyword; //user typing in it
    private Label laSearchSummary; //eg. the lable shows "3 products found" after search
    private ObservableList<Product> searchResultsCopy;
    //A UI-side copy of searchResults from the Model.
    // It is manually updated whenever searchResults changes in the Model.
    // This list is bound to the ListView for display.
    ListView<Product> lvSearchResults;
    // UI component ListView that observes and displays searchResultsCopy.
    // It automatically updates when searchResultsCopy is modified.

    //ProductFormPage:has two children at a time,
    ComboBox<String> cbProductFormMode; //the first child
    private VBox vbEditProductForm; //the seceond child
    private VBox vbNewProductForm; //another second child
    String productFormMode ="EDIT";
    /** productFormPage has two children at a time,
     * 1. cbProductFormMode: A ComboBox that holds two action types for the product form:
     *    - "EDIT": For editing an existing product
     *    - "NEW": For adding a new product to stock
     * The action mode (either "EDIT" or "NEW") is stored in the 'theProductFormMode' variable to keep track of the current mode.
     *
     * The following two second children swap based on the selected value of the ComboBox:
     * 2. vbEditProductForm: contains the UI elements for editing an existing product (visible when "EDIT" is selected)
     * 2. vbNewProductForm: contains the UI elements for adding a new product to stock (visible when "NEW" is selected)
     */

    //some elements in vbEditProductForm, we need to getValue from them and setValue for them
    private TextField tfIdEdit;
    TextField tfPriceEdit;
    TextField tfStockChangeByEdit;
    TextArea taDescriptionEdit;
    private ImageView ivProEdit;
    String userSelectedImageUriEdit;
    boolean isUserSelectedImageEdit = false;
    /** userSelectedImageUriEdit: URI of the image selected by the user during editing.
     * This value is retrieved from the image chooser when the user selects or changes the image for an existing product.
     *
     * isUserSelectedImageEdit: A flag indicating if the user has selected a new image for editing an existing product.
     * This helps the model determine if the old image should be deleted and the new image copied to the destination folder.
     */

    private Button btnCancelEdit;
    private Button btnSubmitEdit;
    /** Normally, buttons are not kept as instance variables. However, in this case,
     * btnCancelEdit and btnSubmitEdit:
     * They are kept as instance variables to manage their states (enabled/disabled) when necessary,
     * eg. when the Cancel or Submit buttons are clicked, to prevent unintended interactions.
     */

    //some elements in vbNewProductForm
    TextField tfIdNewPro;
    TextField tfPriceNewPro;
    TextField tfStockNewPro;
    TextArea taDescriptionNewPro;
    private ImageView ivProNewPro;
    String imageUriNewPro; //user selected image Uri
    // URI of the image selected by the user for a new product. This value is retrieved from the image chooser.

    /** Builds the warehouse screen and returns its root, so it can be placed inside any window. */
    public Parent createRoot() {
        VBox vbSearchPage = createSearchPage();
        VBox vbProductFormPage = createProductFormPage();

        //top level layout manager: two cards side by side
        hbRoot = new HBox(16, vbSearchPage, vbProductFormPage);
        hbRoot.getStyleClass().add("page");
        HBox.setHgrow(vbSearchPage, Priority.ALWAYS);
        HBox.setHgrow(vbProductFormPage, Priority.ALWAYS);
        vbSearchPage.setPrefWidth(0);
        vbProductFormPage.setPrefWidth(0);
        vbSearchPage.setMaxWidth(Double.MAX_VALUE);
        vbProductFormPage.setMaxWidth(Double.MAX_VALUE);
        return hbRoot;
    }

    /** Shows the warehouse screen in its own window (used when the warehouse client runs standalone). */
    public void start(Stage window) {
        Scene scene = new Scene(createRoot(), WIDTH, HEIGHT);
        UIStyle.applyTheme(scene);
        window.setScene(scene);
        window.setTitle("HappyShop \u2013 Warehouse");
        window.show();
    }

    private VBox createSearchPage() {
        Label laTitle = new Label("Find products");
        laTitle.getStyleClass().add("card-title");

        tfSearchKeyword = new TextField();
        tfSearchKeyword.setPromptText("Product ID or keyword, e.g. 0001 or tv");
        tfSearchKeyword.setOnAction(actionEvent -> {
            controller.process("🔍");  //pressing enter can also do search
        });
        HBox.setHgrow(tfSearchKeyword, Priority.ALWAYS);
        Button btnSearch = new Button("🔍");
        //Button btnSearch = new Button("\uD83D\uDD0D"); // Unicode for 🔍
        btnSearch.getStyleClass().add("primary");
        btnSearch.setOnAction(this::buttonClick);
        HBox hbSearch = new HBox(8, tfSearchKeyword, btnSearch);
        hbSearch.setAlignment(Pos.CENTER_LEFT);

        laSearchSummary = new Label("Search to list products");
        laSearchSummary.getStyleClass().add("muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button btnEdit = new Button("Edit");
        btnEdit.getStyleClass().add("primary");
        btnEdit.setOnAction(this::buttonClick);

        Button btnDelete = new Button("Delete");
        btnDelete.getStyleClass().add("danger");
        btnDelete.setOnAction(this::buttonClick);

        HBox hbLaBtns = new HBox(8, laSearchSummary, spacer, btnEdit, btnDelete);
        hbLaBtns.setAlignment(Pos.CENTER_LEFT);

        // data, an observable ArrayList, observed by ListView lvSearchResults
        searchResultsCopy = FXCollections.observableArrayList();
        lvSearchResults = new ListView<>(searchResultsCopy);
        lvSearchResults.setFixedCellSize(58);
        lvSearchResults.setPlaceholder(new Label("No products to show"));
        VBox.setVgrow(lvSearchResults, Priority.ALWAYS);

        /**
         * When is setCellFactory() Needed?
         * If you want to customize each row’s content (e.g.,images, buttons, labels, etc.).
         * If you need special formatting (like colors or borders).
         *
         * When is setCellFactory() NOT Needed?
         * Each row is just plain text without images or formatting.
         */
        lvSearchResults.setCellFactory(param -> new ListCell<Product>() {
            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);

                if (empty || product == null) {
                    setGraphic(null);
                } else {
                    String imageName = product.getProductImageName(); // Get image name (e.g. "0001.jpg")
                    String relativeImageUrl = StorageLocation.imageFolder + imageName;
                    // Get the full absolute path to the image
                    Path imageFullPath = Paths.get(relativeImageUrl).toAbsolutePath();
                    String imageFullUri = imageFullPath.toUri().toString();// Build the full image Uri

                    ImageView ivPro;
                    try {
                        ivPro = new ImageView(new Image(imageFullUri, 50,45, true,true)); // Attempt to load the product image
                    } catch (Exception e) {
                        // If loading fails, use a default image directly from the resources folder
                        ivPro = new ImageView(new Image("imageHolder.jpg",50,45,true,true)); // Directly load from resources
                    }

                    Label laProToString = new Label(product.toString()); // Create a label for product details
                    HBox hbox = new HBox(10, ivPro, laProToString); // Put ImageView and label in a horizontal layout
                    hbox.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(hbox);  // Set the whole row content
                }
            }
        });

        VBox vbSearchPage = new VBox(12, laTitle, hbSearch, hbLaBtns, lvSearchResults);
        vbSearchPage.getStyleClass().add("card");
        return vbSearchPage;

        /** NOTE for make image
         * user selected image at runtime, like with a FileChooser, you cannot use getResource().
         * getResource() is only for static files already bundled inside app.
         * User-selected files are real files on the computer, not inside the app resources.
         */
    }

    private VBox createProductFormPage() {
        Label laTitle = new Label("Manage product");
        laTitle.getStyleClass().add("card-title");

        cbProductFormMode = new ComboBox<>();
        cbProductFormMode.getItems().addAll("Edit Existing Product in Stock", "Add New Product to Stock");
        // Set default selected value, so only when value changed trigger setOnAction
        cbProductFormMode.setValue("Edit Existing Product in Stock");
        cbProductFormMode.setMaxWidth(Double.MAX_VALUE);

        vbEditProductForm = createEditProdcutChild();
        disableEditProductChild(true); //disable editable component until user selects a product and cilck btnEdit
        vbNewProductForm = createNewProductChild();
        VBox.setVgrow(vbEditProductForm, Priority.ALWAYS);
        VBox.setVgrow(vbNewProductForm, Priority.ALWAYS);

        // The form (edit or new) is always the last child
        VBox vbProductFormPage = new VBox(12, laTitle, cbProductFormMode, vbEditProductForm);
        int formIndex = vbProductFormPage.getChildren().size() - 1;

        // Check selected value and place the corerect child
        //isImageNameEditable for imageChooser using a single method to differciate from edit/add product
        cbProductFormMode.setOnAction(actionEvent -> {
            if (cbProductFormMode.getValue().equals("Edit Existing Product in Stock")) {
                vbProductFormPage.getChildren().set(formIndex, vbEditProductForm);
                productFormMode = "EDIT";
            }
            if (cbProductFormMode.getValue().equals("Add New Product to Stock")) {
                vbProductFormPage.getChildren().set(formIndex, vbNewProductForm);
                productFormMode = "NEW";
            }
        });

        vbProductFormPage.getStyleClass().add("card");
        return vbProductFormPage;
    }

    // A two-column form grid (label | field) with a consistent label width
    private GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(105);
        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labelCol, fieldCol);
        return grid;
    }

    private Label formLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    // Clickable product image with a caption, used by both forms
    private VBox imagePicker(ImageView imageView) {
        imageView.setFitWidth(110);
        imageView.setFitHeight(110);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);//make it smooth and nice-looking
        imageView.setOnMouseClicked(this::imageChooser); // Image Click Event (Open File Chooser)
        imageView.setCursor(Cursor.HAND); // Change cursor to hand when hovering

        StackPane frame = new StackPane(imageView);
        frame.getStyleClass().add("image-frame");
        frame.setMinSize(124, 124);
        frame.setMaxSize(124, 124);
        Label caption = new Label("Click image to change");
        caption.getStyleClass().add("muted");
        VBox vb = new VBox(4, frame, caption);
        vb.setAlignment(Pos.TOP_CENTER);
        return vb;
    }

    private VBox createEditProdcutChild() {
        tfIdEdit = new TextField();
        tfIdEdit.setEditable(false);
        tfPriceEdit = new TextField();
        tfPriceEdit.setPromptText("e.g. 19.99");
        tfStockChangeByEdit = new TextField();
        tfStockChangeByEdit.setPromptText("+10 or -5");

        GridPane grid = formGrid();
        grid.addRow(0, formLabel("ID"), tfIdEdit);
        grid.addRow(1, formLabel("Price (£)"), tfPriceEdit);
        grid.addRow(2, formLabel("Change stock by"), tfStockChangeByEdit);
        HBox.setHgrow(grid, Priority.ALWAYS);

        // Product Image
        ivProEdit = new ImageView("WarehouseImageHolder.jpg");

        // HBox for Id, Price, changing-stock-by and Image in one row
        HBox hbIdPriceChangeStockByImage = new HBox(16, grid, imagePicker(ivProEdit));
        hbIdPriceChangeStockByImage.setAlignment(Pos.TOP_LEFT);

        // Description label and TextArea
        taDescriptionEdit = new TextArea();
        taDescriptionEdit.setPrefRowCount(3);
        taDescriptionEdit.setWrapText(true);
        VBox.setVgrow(taDescriptionEdit, Priority.ALWAYS);

        // Cancel & Submit Buttons
        btnCancelEdit = new Button("Cancel");
        btnCancelEdit.setPrefWidth(100);
        btnCancelEdit.setOnAction(this::buttonClick);

        btnSubmitEdit = new Button("Submit");
        btnSubmitEdit.getStyleClass().add("primary");
        btnSubmitEdit.setPrefWidth(100);
        btnSubmitEdit.setOnAction(this::buttonClick);

        HBox hbOkCancelBtns = new HBox(10, btnCancelEdit, btnSubmitEdit);
        hbOkCancelBtns.setAlignment(Pos.CENTER_RIGHT);

        // Main Layout
        return new VBox(10, hbIdPriceChangeStockByImage, formLabel("Description"), taDescriptionEdit, hbOkCancelBtns);
    }


    private VBox createNewProductChild() {
        tfIdNewPro = new TextField();
        tfIdNewPro.setPromptText("4 digits");
        tfPriceNewPro = new TextField();
        tfPriceNewPro.setPromptText("e.g. 19.99");
        tfStockNewPro = new TextField();
        tfStockNewPro.setPromptText("e.g. 50");

        GridPane grid = formGrid();
        grid.addRow(0, formLabel("ID"), tfIdNewPro);
        grid.addRow(1, formLabel("Price (£)"), tfPriceNewPro);
        grid.addRow(2, formLabel("Stock"), tfStockNewPro);
        HBox.setHgrow(grid, Priority.ALWAYS);

        // Product Image
        ivProNewPro = new ImageView("WarehouseImageHolder.jpg");

        //Hbox for id,price,stock,image
        HBox hbIdPriceStockImage = new HBox(16, grid, imagePicker(ivProNewPro));
        hbIdPriceStockImage.setAlignment(Pos.TOP_LEFT);

        // Description TextArea
        taDescriptionNewPro = new TextArea();
        taDescriptionNewPro.setPrefRowCount(3);
        taDescriptionNewPro.setWrapText(true);
        VBox.setVgrow(taDescriptionNewPro, Priority.ALWAYS);

        // Cancel & Submit Buttons
        Button btnClear = new Button("Cancel");
        btnClear.setPrefWidth(100);
        btnClear.setOnAction(this::buttonClick);

        Button btnAddNewPro = new Button("Submit");
        btnAddNewPro.getStyleClass().add("primary");
        btnAddNewPro.setPrefWidth(100);
        btnAddNewPro.setOnAction(this::buttonClick);
        HBox hbOkCancelBtns = new HBox(10, btnClear, btnAddNewPro);
        hbOkCancelBtns.setAlignment(Pos.CENTER_RIGHT);

        // Main Layout
        return new VBox(10, hbIdPriceStockImage, formLabel("Description"), taDescriptionNewPro, hbOkCancelBtns);
    }

    //disable editable controls before user select a product and click the button edit
    private void disableEditProductChild(boolean disable) {
        tfIdEdit.setDisable(disable); //optional,
        tfPriceEdit.setDisable(disable);
        tfStockChangeByEdit.setDisable(disable);
        ivProEdit.setDisable(disable);
        taDescriptionEdit.setDisable(disable);
        btnCancelEdit.setDisable(disable);
        btnSubmitEdit.setDisable(disable);
    }

    private void buttonClick(ActionEvent event)  {
        Button btn= (Button)event.getSource();
        String action = btn.getText();

        //only when user click the button Edit and a product was selected, show EditChild
        if(action.equals("Edit") && lvSearchResults.getSelectionModel().getSelectedItem()!=null) {
            cbProductFormMode.setValue("Edit Existing Product in Stock");
        }
        controller.process(action);
    }

    private void imageChooser(MouseEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File file = fileChooser.showOpenDialog(getWindow()); //return absolute fullpath of the user selected file
                                                              //eg C:/Users/John/Pictures/sample.jpg
        if (file != null) {

            if (productFormMode.equals("EDIT")) {
                isUserSelectedImageEdit = true;
                // Set image preview
                ivProEdit.setImage(new Image(file.toURI().toString()));
                // Get the selected image path, and name
                userSelectedImageUriEdit = file.getAbsolutePath(); //eg C:\Users\shan\Desktop\mark.jpg
                //file.getParent();  // Get the folder
                System.out.println("Selected Image Path: " + userSelectedImageUriEdit);
                System.out.println("Selected Image name: " + file.getName());
            }
            if (productFormMode.equals("NEW")) {
                // Set image preview
                ivProNewPro.setImage(new Image(file.toURI().toString()));
                imageUriNewPro = file.getAbsolutePath();
                System.out.println("Selected Image Path: " + imageUriNewPro);
                System.out.println("Selected Image name: " + file.getName());
            }
        }
    }

    //update the product listVew of serachPage
    void updateObservableProductList( ArrayList<Product> productList) {
        int proCounter = productList.size();
        System.out.println(proCounter);
        laSearchSummary.setText(proCounter + (proCounter == 1 ? " product found" : " products found"));
        laSearchSummary.setVisible(true);
        searchResultsCopy.clear();
        searchResultsCopy.addAll(productList);
    }

    //update editChild: populate the product data for edting
    void updateEditProductChild(String id, String price, String des, String imageUrl) {
        // enable editable field of editChild
        disableEditProductChild(false);
        tfIdEdit.setText(id);
        tfPriceEdit.setText(price);
        taDescriptionEdit.setText(des);
        try{
            ivProEdit.setImage(new Image(imageUrl));  // Attempt to load the product image
        } catch (Exception e) {
            // If loading fails, use a default image directly from the resources folder
            ivProEdit.setImage(new Image("imageHolder.jpg"));
        }
    }

    void resetEditChild() {
        tfIdEdit.setText("");
        tfPriceEdit.setText("");
        tfStockChangeByEdit.setText("");
        taDescriptionEdit.setText("");
        ivProEdit.setImage(new Image("WarehouseImageHolder.jpg"));
        disableEditProductChild(true);
    }

    void resetNewProChild() {
       tfIdNewPro.setText("");
       tfPriceNewPro.setText("");
       tfStockNewPro.setText("");
       taDescriptionNewPro.setText("");
       ivProNewPro.setImage(new Image("WarehouseImageHolder.jpg"));
       imageUriNewPro = null; //clear the selcted image
       System.out.println("resetNewProChild in view called");
    }

    // Bounds of this screen on the display, used to position the History and Alert dialogs over it.
    WindowBounds getWindowBounds() {
        Bounds b = hbRoot.localToScreen(hbRoot.getBoundsInLocal());
        return new WindowBounds(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight());
    }

    // The window currently showing this screen (owner for dialogs), or null if it is not shown.
    Window getWindow() {
        return hbRoot.getScene() == null ? null : hbRoot.getScene().getWindow();
    }

    //   //another way to reset the editChild and NewProChild
//   // remove the current one then recreate them and add them back
//    //not use it in this version
//    public void resetManageStockChild() {
//        vbManagePage.getChildren().remove(1); // Remove the second child (editChild or addNewProChild)
//
//        //Decide which child to recreate and add back
//        if (theManageType.equals("edit")) {
//            vbEditProChild = editStockChild(); // Recreate the child
//            vbManagePage.getChildren().add(vbEditProChild);
//            proListView.requestFocus();
//            imageSelectedEdit = false;//reset to false if the user canged image in previous editing
//        }
//        if (theManageType.equals("addNew")) {
//            vbAddProChild = addNewProductToStockChild();  // Recreate the child
//            vbManagePage.getChildren().add(vbAddProChild);
//            tfIdNewPro.requestFocus();
//            imageSelectedNewPro = false;
//        }
//    }

//

}


