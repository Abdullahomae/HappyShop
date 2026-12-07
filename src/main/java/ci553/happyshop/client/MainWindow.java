package ci553.happyshop.client;

import ci553.happyshop.utility.UIStyle;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.EnumMap;
import java.util.Map;

/**
 * The single main window of HappyShop.
 *
 * Layout: a navigation sidebar on the left and the selected screen on the right.
 * Every client screen (Customer, Order Picker, Order Dashboard, Warehouse) is a page inside
 * this window, so the user switches between them with one click instead of managing many windows.
 * The Home page explains what each screen is for and how an order flows through the system.
 *
 * MainWindow only handles navigation and layout: Main builds each client (MVC wiring) and
 * hands its root node over with addPage().
 */
public class MainWindow {

    /** The pages of the application, in sidebar order. */
    public enum Page {
        HOME("🏠", "Home", "Welcome to HappyShop",
                "Overview of the system and how to use it."),
        CUSTOMER("🛒", "Customer", "Customer",
                "Search products, fill a trolley and check out."),
        PICKER("📦", "Order Picker", "Order Picker",
                "Staff: pick the next order and mark it collected."),
        DASHBOARD("📋", "Order Dashboard", "Order Dashboard",
                "Live status of every order for customers."),
        PRODUCTS("☰", "Products", "Products",
                "Staff: every product in one table – edit price, stock and image."),
        WAREHOUSE("🏭", "Warehouse", "Warehouse",
                "Staff: edit prices and stock, add or delete products."),
        REPORTS("📊", "Reports", "Reports",
                "Staff: sales summary, best sellers and low-stock alerts.");

        final String icon;
        final String navText;
        final String title;
        final String description;

        Page(String icon, String navText, String title, String description) {
            this.icon = icon;
            this.navText = navText;
            this.title = title;
            this.description = description;
        }
    }

    private final Stage window;
    private final Map<Page, Parent> pages = new EnumMap<>(Page.class);
    private final Map<Page, Button> navButtons = new EnumMap<>(Page.class);
    private final Map<Page, Runnable> onShowActions = new EnumMap<>(Page.class); // e.g. refresh data when opened

    private final StackPane content = new StackPane();
    private final Label laPageTitle = new Label();
    private final Label laPageSubtitle = new Label();

    public MainWindow(Stage window) {
        this.window = window;
        pages.put(Page.HOME, createHomePage());
    }

    /** Registers the root node of a client screen as a page of the main window. */
    public void addPage(Page page, Parent root) {
        pages.put(page, root);
    }

    /** Registers a page together with an action to run every time the page is opened. */
    public void addPage(Page page, Parent root, Runnable onShow) {
        addPage(page, root);
        onShowActions.put(page, onShow);
    }

    public void show() {
        BorderPane root = new BorderPane();
        root.setLeft(createSidebar());

        laPageTitle.getStyleClass().add("page-title");
        laPageSubtitle.getStyleClass().add("muted");
        VBox header = new VBox(2, laPageTitle, laPageSubtitle);
        header.getStyleClass().add("page-header");

        VBox.setVgrow(content, Priority.ALWAYS);
        root.setCenter(new VBox(header, content));

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double width = Math.min(UIStyle.mainWinWidth, screen.getWidth() - 40);
        double height = Math.min(UIStyle.mainWinHeight, screen.getHeight() - 40);

        Scene scene = new Scene(root, width, height);
        UIStyle.applyTheme(scene);
        window.setScene(scene);
        window.setTitle("HappyShop");
        window.setMinWidth(980);
        window.setMinHeight(600);
        window.setOnCloseRequest(e -> {
            e.consume();          // closing the main window shuts down the system: ask first
            confirmShutDown();
        });

        showPage(Page.HOME);
        window.show();
        window.centerOnScreen();
    }

    /** Switches the content area to the given page and highlights it in the sidebar. */
    public void showPage(Page page) {
        Parent root = pages.get(page);
        if (root == null) {
            return;
        }
        content.getChildren().setAll(root);
        laPageTitle.setText(page.title);
        laPageSubtitle.setText(page.description);
        navButtons.forEach((p, btn) -> btn.getStyleClass().remove("active"));
        navButtons.get(page).getStyleClass().add("active");
        Runnable onShow = onShowActions.get(page);
        if (onShow != null) {
            onShow.run();
        }
    }

    // ------------------------------------------------------------------ sidebar

    private VBox createSidebar() {
        Label laBrand = new Label("🛒  HappyShop");
        laBrand.getStyleClass().add("brand");

        VBox sidebar = new VBox(laBrand, navButton(Page.HOME));
        sidebar.getChildren().add(navSection("CUSTOMERS"));
        sidebar.getChildren().addAll(navButton(Page.CUSTOMER), navButton(Page.DASHBOARD));
        sidebar.getChildren().add(navSection("STAFF"));
        sidebar.getChildren().addAll(navButton(Page.PICKER), navButton(Page.PRODUCTS),
                navButton(Page.WAREHOUSE), navButton(Page.REPORTS));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button btnShutDown = new Button("Shut down", icon("✕"));
        btnShutDown.getStyleClass().addAll("nav-button", "shutdown");
        btnShutDown.setMaxWidth(Double.MAX_VALUE);
        btnShutDown.setOnAction(e -> confirmShutDown());

        sidebar.getChildren().addAll(spacer, btnShutDown);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(210);
        sidebar.setMinWidth(210);
        return sidebar;
    }

    private Label navSection(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("nav-section");
        return label;
    }

    private Button navButton(Page page) {
        Button btn = new Button(page.navText, icon(page.icon));
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> showPage(page));
        navButtons.put(page, btn);
        return btn;
    }

    private Label icon(String glyph) {
        Label label = new Label(glyph);
        label.setMinWidth(20);
        label.setAlignment(Pos.CENTER);
        return label;
    }

    // ------------------------------------------------------------------ home page

    private Parent createHomePage() {
        GridPane gpScreens = new GridPane();
        gpScreens.setHgap(12);
        gpScreens.setVgap(12);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        gpScreens.getColumnConstraints().addAll(half, half);
        gpScreens.add(screenCard(Page.CUSTOMER), 0, 0);
        gpScreens.add(screenCard(Page.DASHBOARD), 1, 0);
        gpScreens.add(screenCard(Page.PICKER), 0, 1);
        gpScreens.add(screenCard(Page.WAREHOUSE), 1, 1);
        gpScreens.add(screenCard(Page.PRODUCTS), 0, 2);
        gpScreens.add(screenCard(Page.REPORTS), 1, 2);

        Label laScreens = new Label("Screens");
        laScreens.getStyleClass().add("card-title");
        Label laScreensHint = new Label("Choose a screen here or in the sidebar. All screens share the same live data.");
        laScreensHint.getStyleClass().add("muted");
        laScreensHint.setWrapText(true);
        VBox vbScreens = new VBox(12, new VBox(4, laScreens, laScreensHint), gpScreens);
        HBox.setHgrow(vbScreens, Priority.ALWAYS);

        VBox vbHelp = createHowItWorks();
        vbHelp.setPrefWidth(360);
        vbHelp.setMinWidth(320);

        HBox hb = new HBox(16, vbScreens, vbHelp);
        hb.getStyleClass().add("page");

        ScrollPane scroll = new ScrollPane(hb);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: #f4f5fa;");
        return scroll;
    }

    private VBox screenCard(Page page) {
        Label laIcon = new Label(page.icon);
        laIcon.setAlignment(Pos.CENTER);
        laIcon.setMinSize(40, 40);
        laIcon.setMaxSize(40, 40);
        laIcon.setStyle("-fx-font-size: 18px; -fx-background-color: #efe8fa; -fx-background-radius: 20;");

        Label laName = new Label(page.title);
        laName.getStyleClass().add("card-title");
        HBox hbTitle = new HBox(10, laIcon, laName);
        hbTitle.setAlignment(Pos.CENTER_LEFT);

        Label laDesc = new Label(page.description);
        laDesc.setWrapText(true);
        laDesc.getStyleClass().add("muted");

        Button btnOpen = new Button("Open " + page.navText);
        btnOpen.getStyleClass().add("primary");
        btnOpen.setOnAction(e -> showPage(page));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        VBox card = new VBox(10, hbTitle, laDesc, spacer, btnOpen);
        card.getStyleClass().add("card");
        card.setMaxHeight(Double.MAX_VALUE);
        card.setMinHeight(150);
        return card;
    }

    private VBox createHowItWorks() {
        Label laTitle = new Label("How it works");
        laTitle.getStyleClass().add("card-title");

        VBox card = new VBox(12, laTitle,
                step("1", "Place an order",
                        "In Customer, enter a product ID (0001 – 0012) and click Search, then Add to Trolley. "
                                + "Click Check Out to place the order and see the receipt."),
                step("2", "Pick the order",
                        "In Order Picker, click Pick Next Order, then Customer Collected once it has been handed over."),
                step("3", "Track it",
                        "Order Dashboard updates live: Ordered → Progressing → Collected."),
                step("4", "Manage stock",
                        "In Warehouse, search by ID or keyword (e.g. \"tv\"), select a product and Edit or Delete it, "
                                + "or choose \"Add New Product to Stock\" from the drop-down."),
                step("5", "Check the reports",
                        "Reports shows orders, revenue, best sellers and which products are running low."));
        card.getStyleClass().add("card");
        return card;
    }

    private HBox step(String number, String title, String text) {
        Label laNum = new Label(number);
        laNum.setAlignment(Pos.CENTER);
        laNum.setMinSize(22, 22);
        laNum.setMaxSize(22, 22);
        laNum.getStyleClass().add("step-number");

        Label laTitle = new Label(title);
        laTitle.getStyleClass().add("field-label");
        Label laText = new Label(text);
        laText.setWrapText(true);
        laText.getStyleClass().add("muted");
        VBox vb = new VBox(2, laTitle, laText);
        HBox.setHgrow(vb, Priority.ALWAYS);

        HBox hb = new HBox(10, laNum, vb);
        hb.setPadding(new Insets(0, 0, 2, 0));
        return hb;
    }

    // ------------------------------------------------------------------ shut down

    private void confirmShutDown() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "All HappyShop screens will be closed.", ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(window);
        alert.setTitle("Shut down HappyShop");
        alert.setHeaderText("Shut down HappyShop?");
        UIStyle.applyTheme(alert.getDialogPane().getScene());
        alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .ifPresent(response -> {
                    Platform.exit();   // gracefully exit JavaFX
                    System.exit(0);    // stop any non-JavaFX threads too
                });
    }
}
