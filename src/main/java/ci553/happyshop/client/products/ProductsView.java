package ci553.happyshop.client.products;

import ci553.happyshop.catalogue.Product;
import ci553.happyshop.utility.StorageLocation;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Products screen (staff): every product in one table, with an edit panel beside it.
 *
 * - Left: a filter box, an "Add product" button and a table of all products
 *   (picture, ID, description, price, stock and a stock status badge).
 * - Right: the selected product's details, which can be edited and saved:
 *   description, price, the number in stock, and the picture (click "Change image").
 *   The same panel is used to add a new product; there the ID can be typed too.
 *
 * All checking and saving is done by the ProductsModel; this class only shows the data.
 */
public class ProductsView {
    public ProductsModel model; // part of MVC (this screen needs no separate controller)

    private final TextField tfFilter = new TextField();
    private final Label laCount = new Label();
    private final TableView<Product> tvProducts = new TableView<>();
    private List<Product> allProducts = new ArrayList<>();

    // ----- edit panel
    private final Label laFormTitle = new Label("Product details");
    private final Label laFormHint = new Label();
    private final ImageView ivImage = new ImageView();
    private final TextField tfId = new TextField();
    private final TextField tfDescription = new TextField();
    private final TextField tfPrice = new TextField();
    private final TextField tfStock = new TextField();
    private final Button btnChangeImage = new Button("Change image…");
    private final Button btnDelete = new Button("Delete");
    private final Button btnCancel = new Button("Cancel");
    private final Button btnSave = new Button("Save changes");
    private final Label laMessage = new Label();
    private final VBox vbForm = new VBox(12);

    private Product editing;          // the product being edited, or null
    private boolean adding;           // true while a new product is being added
    private String chosenImagePath;   // a newly chosen image file, or null
    private final Map<String, Image> thumbnails = new HashMap<>(); // image name -> small picture

    public Parent createRoot() {
        // ----- product list card
        tfFilter.setPromptText("Filter by ID or description");
        tfFilter.textProperty().addListener((obs, old, text) -> showProducts());
        HBox.setHgrow(tfFilter, Priority.ALWAYS);
        Button btnAdd = new Button("+ Add product");
        btnAdd.getStyleClass().add("primary");
        btnAdd.setOnAction(e -> startAdding());
        HBox hbToolbar = new HBox(10, tfFilter, btnAdd);
        hbToolbar.setAlignment(Pos.CENTER_LEFT);

        Label laTitle = new Label("All products");
        laTitle.getStyleClass().add("card-title");
        laCount.getStyleClass().add("muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox hbTitle = new HBox(8, laTitle, spacer, laCount);
        hbTitle.setAlignment(Pos.BASELINE_LEFT);

        createProductsTable();
        VBox.setVgrow(tvProducts, Priority.ALWAYS);
        VBox vbList = new VBox(12, hbTitle, hbToolbar, tvProducts);
        vbList.getStyleClass().add("card");
        HBox.setHgrow(vbList, Priority.ALWAYS);

        // ----- edit card
        VBox vbEdit = createEditCard();

        HBox root = new HBox(16, vbList, vbEdit);
        root.getStyleClass().add("page");
        showNothingSelected();
        return root;
    }

    /** Reloads all products from the database (called when the page is shown and after every change). */
    public void refresh() {
        allProducts = model.loadProducts();
        thumbnails.clear(); // pictures may have been replaced
        showProducts();
        if (editing != null) { // show the latest data of the product being edited
            allProducts.stream()
                    .filter(p -> p.getProductId().equals(editing.getProductId()))
                    .findFirst()
                    .ifPresentOrElse(p -> tvProducts.getSelectionModel().select(p), this::showNothingSelected);
        }
    }

    // Shows the products that match the filter, keeping the selection if possible
    private void showProducts() {
        String selectedId = editing == null ? null : editing.getProductId();
        List<Product> shown = ProductsModel.filter(allProducts, tfFilter.getText());
        tvProducts.getItems().setAll(shown);
        laCount.setText(shown.size() == allProducts.size()
                ? allProducts.size() + " products"
                : shown.size() + " of " + allProducts.size() + " products");
        if (selectedId != null && !adding) {
            shown.stream().filter(p -> p.getProductId().equals(selectedId)).findFirst()
                    .ifPresent(p -> tvProducts.getSelectionModel().select(p));
        }
    }

    // ------------------------------------------------------------------ table

    private void createProductsTable() {
        TableColumn<Product, String> colImage = new TableColumn<>("");
        colImage.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getProductImageName()));
        colImage.setCellFactory(col -> new TableCell<>() {
            private final ImageView iv = new ImageView();
            @Override
            protected void updateItem(String imageName, boolean empty) {
                super.updateItem(imageName, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                iv.setImage(thumbnail(imageName));
                setGraphic(iv);
            }
        });
        colImage.setSortable(false);

        TableColumn<Product, String> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getProductId()));
        TableColumn<Product, String> colDescription = new TableColumn<>("Description");
        colDescription.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getProductDescription()));
        TableColumn<Product, Double> colPrice = new TableColumn<>("Price");
        colPrice.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getUnitPrice()));
        colPrice.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : String.format("£%,.2f", price));
            }
        });
        TableColumn<Product, Integer> colStock = new TableColumn<>("In stock");
        colStock.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getStockQuantity()));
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
                setGraphic(stockBadge(stock)); // icon + text, never colour alone
            }
        });
        colId.setStyle("-fx-alignment: CENTER-LEFT;");
        colDescription.setStyle("-fx-alignment: CENTER-LEFT;");
        colImage.setStyle("-fx-alignment: CENTER;");
        colStatus.setStyle("-fx-alignment: CENTER-LEFT;");
        colPrice.setStyle("-fx-alignment: CENTER-RIGHT;");
        colStock.setStyle("-fx-alignment: CENTER-RIGHT;");

        tvProducts.getColumns().addAll(colImage, colId, colDescription, colPrice, colStock, colStatus);
        tvProducts.setPlaceholder(new Label("No products found"));
        tvProducts.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tvProducts.setFixedCellSize(46);
        colImage.setMinWidth(52);
        colImage.setMaxWidth(52);
        colId.setMaxWidth(60);
        colPrice.setMaxWidth(90);
        colStock.setMaxWidth(80);
        colStatus.setMinWidth(120);
        colStatus.setMaxWidth(140);
        tvProducts.getSelectionModel().selectedItemProperty().addListener((obs, old, product) -> {
            if (product != null) {
                startEditing(product);
            }
        });
    }

    static Label stockBadge(int stock) {
        Label badge;
        if (stock == 0) {
            badge = new Label("✖ Out of stock");
            badge.getStyleClass().addAll("status-badge", "status-critical");
        } else if (stock <= ProductsModel.LOW_STOCK_LEVEL) {
            badge = new Label("⚠ Low");
            badge.getStyleClass().addAll("status-badge", "status-warning");
        } else {
            badge = new Label("✔ In stock");
            badge.getStyleClass().addAll("status-badge", "status-collected");
        }
        return badge;
    }

    // ------------------------------------------------------------------ edit panel

    private VBox createEditCard() {
        laFormTitle.getStyleClass().add("card-title");
        laFormHint.getStyleClass().add("muted");
        laFormHint.setWrapText(true);

        ivImage.setFitWidth(120);
        ivImage.setFitHeight(120);
        ivImage.setPreserveRatio(true);
        StackPane spImage = new StackPane(ivImage);
        spImage.getStyleClass().add("image-frame");
        spImage.setMinSize(132, 132);
        spImage.setMaxSize(132, 132);
        btnChangeImage.setOnAction(e -> chooseImage());
        VBox vbImage = new VBox(8, spImage, btnChangeImage);
        vbImage.setAlignment(Pos.CENTER);

        tfId.setPromptText("4 digits, e.g. 0013");
        tfDescription.setPromptText("Product description");
        tfPrice.setPromptText("e.g. 19.99");
        tfStock.setPromptText("Number in stock");
        GridPane gpFields = new GridPane();
        gpFields.setHgap(10);
        gpFields.setVgap(10);
        ColumnConstraints labels = new ColumnConstraints();
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        gpFields.getColumnConstraints().addAll(labels, fields);
        gpFields.addRow(0, fieldLabel("Product ID"), tfId);
        gpFields.addRow(1, fieldLabel("Description"), tfDescription);
        gpFields.addRow(2, fieldLabel("Price (£)"), tfPrice);
        gpFields.addRow(3, fieldLabel("In stock"), tfStock);

        btnDelete.getStyleClass().add("danger");
        btnDelete.setOnAction(e -> deleteProduct());
        btnCancel.setOnAction(e -> cancel());
        btnSave.getStyleClass().add("primary");
        btnSave.setOnAction(e -> save());
        btnSave.setDefaultButton(true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox hbButtons = new HBox(8, btnDelete, spacer, btnCancel, btnSave);
        hbButtons.setAlignment(Pos.CENTER_LEFT);

        laMessage.setWrapText(true);
        laMessage.setMaxWidth(Double.MAX_VALUE);

        vbForm.getChildren().addAll(vbImage, gpFields, hbButtons);
        VBox card = new VBox(14, new VBox(4, laFormTitle, laFormHint), vbForm, laMessage);
        card.getStyleClass().add("card");
        card.setPrefWidth(340);
        card.setMinWidth(320);
        card.setMaxWidth(360);
        card.setPadding(new Insets(16));
        return card;
    }

    private static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    private void startEditing(Product product) {
        editing = product;
        adding = false;
        chosenImagePath = null;
        laFormTitle.setText("Edit product " + product.getProductId());
        laFormHint.setText("Change the details, then click Save changes. Stock is the number in stock now.");
        tfId.setText(product.getProductId());
        tfId.setDisable(true); // the ID identifies the product and cannot change
        tfDescription.setText(product.getProductDescription());
        tfPrice.setText(String.format("%.2f", product.getUnitPrice()));
        tfStock.setText(String.valueOf(product.getStockQuantity()));
        ivImage.setImage(productImage(product.getProductImageName()));
        btnSave.setText("Save changes");
        btnDelete.setVisible(true);
        vbForm.setDisable(false);
    }

    private void startAdding() {
        tvProducts.getSelectionModel().clearSelection();
        editing = null;
        adding = true;
        chosenImagePath = null;
        laFormTitle.setText("New product");
        laFormHint.setText("Fill in every field and choose an image, then click Add product.");
        tfId.clear();
        tfId.setDisable(false);
        tfDescription.clear();
        tfPrice.clear();
        tfStock.clear();
        ivImage.setImage(new Image("WarehouseImageHolder.jpg"));
        btnSave.setText("Add product");
        btnDelete.setVisible(false);
        vbForm.setDisable(false);
        clearMessage();
        tfId.requestFocus();
    }

    private void showNothingSelected() {
        tvProducts.getSelectionModel().clearSelection();
        editing = null;
        adding = false;
        chosenImagePath = null;
        laFormTitle.setText("Product details");
        laFormHint.setText("Select a product in the table to edit it, or click + Add product.");
        tfId.clear();
        tfDescription.clear();
        tfPrice.clear();
        tfStock.clear();
        ivImage.setImage(new Image("WarehouseImageHolder.jpg"));
        btnSave.setText("Save changes");
        btnDelete.setVisible(true);
        vbForm.setDisable(true);
    }

    private void cancel() {
        if (editing != null) {
            startEditing(editing); // undo unsaved changes
        } else {
            showNothingSelected();
        }
        clearMessage();
    }

    private void chooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a product image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.gif"));
        File file = chooser.showOpenDialog(tvProducts.getScene() == null ? null : tvProducts.getScene().getWindow());
        if (file != null) {
            chosenImagePath = file.getAbsolutePath();
            ivImage.setImage(new Image(file.toURI().toString()));
        }
    }

    private void save() {
        ProductsModel.Result result;
        if (adding) {
            result = model.addProduct(tfId.getText(), tfDescription.getText(), tfPrice.getText(),
                    tfStock.getText(), chosenImagePath);
            if (result.ok()) {
                String newId = tfId.getText().trim();
                adding = false;
                refresh();
                allProducts.stream().filter(p -> p.getProductId().equals(newId)).findFirst()
                        .ifPresent(p -> {
                            tfFilter.clear();
                            tvProducts.getSelectionModel().select(p);
                            tvProducts.scrollTo(p);
                        });
            }
        } else if (editing != null) {
            result = model.saveProduct(editing.getProductId(), tfDescription.getText(), tfPrice.getText(),
                    tfStock.getText(), chosenImagePath);
            if (result.ok()) {
                refresh();
            }
        } else {
            return;
        }
        showMessage(result);
    }

    private void deleteProduct() {
        if (editing == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete product " + editing.getProductId() + " (" + editing.getProductDescription() + ")?\n"
                        + "This cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Delete product");
        confirm.setHeaderText(null);
        if (tvProducts.getScene() != null) {
            confirm.initOwner(tvProducts.getScene().getWindow());
            confirm.getDialogPane().getStylesheets().addAll(tvProducts.getScene().getStylesheets());
        }
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        ProductsModel.Result result = model.deleteProduct(editing);
        if (result.ok()) {
            showNothingSelected();
            refresh();
        }
        showMessage(result);
    }

    private void showMessage(ProductsModel.Result result) {
        laMessage.setText((result.ok() ? "✔ " : "✖ ") + result.message());
        laMessage.getStyleClass().removeAll("message-ok", "message-error");
        laMessage.getStyleClass().add(result.ok() ? "message-ok" : "message-error");
    }

    private void clearMessage() {
        laMessage.setText("");
        laMessage.getStyleClass().removeAll("message-ok", "message-error");
    }

    // ------------------------------------------------------------------ images

    private Image thumbnail(String imageName) {
        String key = imageName == null ? "" : imageName;
        return thumbnails.computeIfAbsent(key, name -> loadImage(name, 40));
    }

    private Image productImage(String imageName) {
        return loadImage(imageName == null ? "" : imageName, 0);
    }

    // Loads a picture from the images folder, or the placeholder picture if it is missing
    private static Image loadImage(String imageName, int size) {
        Path path = Path.of(StorageLocation.imageFolder, imageName);
        String url = !imageName.isEmpty() && Files.isRegularFile(path) ? path.toUri().toString() : "imageHolder.jpg";
        return size > 0 ? new Image(url, size, size, true, true, true) : new Image(url);
    }
}
