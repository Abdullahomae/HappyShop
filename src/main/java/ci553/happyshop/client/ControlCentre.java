package ci553.happyshop.client;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Control Centre is the single home window of HappyShop.
 *
 * Instead of opening every client window at start-up, the system opens only this window. From here the user can:
 * - read a short guide on how the system works,
 * - open any number of Customer, Picker, Order Dashboard and Warehouse screens,
 * - open a demo setup (one screen of each role),
 * - tidy all open screens into a non-overlapping layout beside the Control Centre,
 * - close all screens, or shut down the whole system.
 *
 * The Control Centre does not know how a client is built: Main passes a Supplier per role that creates
 * the client (MVC wiring etc.) and returns its window. This keeps client creation in Main and
 * window management here.
 */
public class ControlCentre {

    /** The screens (roles) that can be opened from the Control Centre. */
    public enum Role {
        CUSTOMER("🛒", "Customer", "Search products, fill a trolley and check out.",
                "#2e9e4f", "#dff3e3"),
        PICKER("📦", "Order Picker", "Staff: pick the next order and mark it collected.",
                "#b58900", "#fbf3d0"),
        DASHBOARD("📋", "Order Dashboard", "Live status of every order for customers.",
                "#5a6270", "#e7e9ee"),
        WAREHOUSE("🏭", "Warehouse", "Staff: edit prices and stock, add or delete products.",
                "#c2185b", "#fbe0ea");

        final String icon;
        final String title;
        final String description;
        final String accent;      // strong colour (buttons, text)
        final String accentLight; // soft colour (icon background), matches the client's window colour family

        Role(String icon, String title, String description, String accent, String accentLight) {
            this.icon = icon;
            this.title = title;
            this.description = description;
            this.accent = accent;
            this.accentLight = accentLight;
        }
    }

    private static final double WIDTH = 360;
    private static final double MAX_HEIGHT = 720;
    private static final double GAP = 10;

    // Styles (kept here because they are only used by the Control Centre)
    private static final String FONT = "-fx-font-family: 'Segoe UI', 'Helvetica Neue', Arial, sans-serif;";
    private static final String ROOT_STYLE = FONT + "-fx-background-color: #f4f5fa;";
    private static final String HEADER_STYLE = "-fx-background-color: linear-gradient(to right, #4a2380, #8e44ad);"
            + "-fx-padding: 16 18 14 18;";
    private static final String SECTION_TITLE_STYLE = "-fx-font-size: 12px; -fx-font-weight: bold; "
            + "-fx-text-fill: #6b6f80;";
    private static final String CARD_STYLE = "-fx-background-color: white; -fx-background-radius: 10; "
            + "-fx-border-color: #e1e3ec; -fx-border-radius: 10; -fx-padding: 10 12 10 10;";
    private static final String SECONDARY_BTN_STYLE = "-fx-background-color: white; -fx-text-fill: #4a2380; "
            + "-fx-border-color: #c9b6e4; -fx-border-radius: 6; -fx-background-radius: 6; "
            + "-fx-font-size: 12px; -fx-padding: 6 10 6 10;";
    private static final String SECONDARY_BTN_HOVER = "-fx-background-color: #f1eafb; -fx-text-fill: #4a2380; "
            + "-fx-border-color: #8e44ad; -fx-border-radius: 6; -fx-background-radius: 6; "
            + "-fx-font-size: 12px; -fx-padding: 6 10 6 10;";
    private static final String SHUTDOWN_BTN_STYLE = "-fx-background-color: #d32f2f; -fx-text-fill: white; "
            + "-fx-font-weight: bold; -fx-font-size: 13px; -fx-background-radius: 6; -fx-padding: 7 14 7 14;";
    private static final String SHUTDOWN_BTN_HOVER = "-fx-background-color: #b71c1c; -fx-text-fill: white; "
            + "-fx-font-weight: bold; -fx-font-size: 13px; -fx-background-radius: 6; -fx-padding: 7 14 7 14;";

    private final Stage window;
    private final Map<Role, Supplier<Stage>> screenOpeners;

    private final Map<Stage, Role> openScreens = new LinkedHashMap<>(); // open screens, in opening order
    private final Map<Role, Integer> openedCount = new EnumMap<>(Role.class); // used to number windows (#1, #2...)
    private final Map<Role, Label> countBadges = new EnumMap<>(Role.class);
    private Label laStatus;

    /**
     * @param window        the primary stage used for the Control Centre
     * @param screenOpeners for each role, a function that creates a client and returns its (shown) window
     */
    public ControlCentre(Stage window, Map<Role, Supplier<Stage>> screenOpeners) {
        this.window = window;
        this.screenOpeners = screenOpeners;
    }

    public void show() {
        VBox content = new VBox(14,
                sectionTitle("OPEN A SCREEN"), createRoleCards(),
                sectionTitle("QUICK ACTIONS"), createQuickActions(),
                createHelp());
        content.setPadding(new Insets(14, 14, 14, 14));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: #f4f5fa;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox root = new VBox(createHeader(), scroll, createFooter());
        root.setStyle(ROOT_STYLE);

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double height = Math.min(MAX_HEIGHT, screen.getHeight() - 2 * GAP - 40);

        window.setScene(new Scene(root, WIDTH, height));
        window.setTitle("🛒 HappyShop – Control Centre");
        window.setX(screen.getMinX() + GAP);
        window.setY(screen.getMinY() + GAP);
        window.setOnCloseRequest(e -> {
            e.consume();          // closing the Control Centre means shutting down: ask first
            confirmShutDown();
        });
        window.show();
        refreshCounts();
    }

    // ------------------------------------------------------------------ UI building

    private VBox createHeader() {
        Label laTitle = new Label("🛒 HappyShop");
        laTitle.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label laSubtitle = new Label("Control Centre · open the screens you need");
        laSubtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #eadcf7;");
        VBox header = new VBox(2, laTitle, laSubtitle);
        header.setStyle(HEADER_STYLE);
        return header;
    }

    private Label sectionTitle(String text) {
        Label label = new Label(text);
        label.setStyle(SECTION_TITLE_STYLE);
        return label;
    }

    private VBox createRoleCards() {
        VBox cards = new VBox(8);
        for (Role role : Role.values()) {
            cards.getChildren().add(createRoleCard(role));
        }
        return cards;
    }

    private HBox createRoleCard(Role role) {
        Label laIcon = new Label(role.icon);
        laIcon.setAlignment(Pos.CENTER);
        laIcon.setMinSize(42, 42);
        laIcon.setMaxSize(42, 42);
        laIcon.setStyle("-fx-font-size: 20px; -fx-background-radius: 21; -fx-background-color: "
                + role.accentLight + "; -fx-text-fill: " + role.accent + ";");

        Label laName = new Label(role.title);
        laName.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #222533;");
        Label laDesc = new Label(role.description);
        laDesc.setWrapText(true);
        laDesc.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #626677;");
        VBox vbText = new VBox(2, laName, laDesc);
        HBox.setHgrow(vbText, Priority.ALWAYS);

        String btnStyle = "-fx-background-color: " + role.accent + "; -fx-text-fill: white; -fx-font-weight: bold; "
                + "-fx-font-size: 12px; -fx-background-radius: 6; -fx-padding: 5 14 5 14;";
        Button btnOpen = new Button("Open");
        btnOpen.setStyle(btnStyle);
        btnOpen.setCursor(Cursor.HAND);
        btnOpen.setOnMouseEntered(e -> btnOpen.setStyle(btnStyle + "-fx-opacity: 0.85;"));
        btnOpen.setOnMouseExited(e -> btnOpen.setStyle(btnStyle));
        btnOpen.setOnAction(e -> {
            openScreen(role);
            arrangeScreens();
        });

        Label laCount = new Label();
        laCount.setStyle("-fx-font-size: 11px; -fx-text-fill: #8a8ea0;");
        countBadges.put(role, laCount);

        VBox vbRight = new VBox(4, btnOpen, laCount);
        vbRight.setAlignment(Pos.CENTER);
        vbRight.setMinWidth(70);

        HBox card = new HBox(10, laIcon, vbText, vbRight);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle(CARD_STYLE);
        return card;
    }

    private HBox createQuickActions() {
        Button btnDemo = secondaryButton("▶ Demo setup",
                "Open one screen of every role, neatly arranged");
        btnDemo.setOnAction(e -> {
            for (Role role : Role.values()) {
                openScreen(role);
            }
            arrangeScreens();
        });

        Button btnArrange = secondaryButton("▦ Arrange", "Tile all open screens beside the Control Centre");
        btnArrange.setOnAction(e -> arrangeScreens());

        Button btnCloseAll = secondaryButton("✕ Close all", "Close every open screen (the system keeps running)");
        btnCloseAll.setOnAction(e -> closeAllScreens());

        HBox hb = new HBox(8, btnDemo, btnArrange, btnCloseAll);
        for (var node : hb.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
            ((Button) node).setMaxWidth(Double.MAX_VALUE);
        }
        return hb;
    }

    private Button secondaryButton(String text, String tooltip) {
        Button btn = new Button(text);
        btn.setStyle(SECONDARY_BTN_STYLE);
        btn.setCursor(Cursor.HAND);
        btn.setTooltip(new javafx.scene.control.Tooltip(tooltip));
        btn.setOnMouseEntered(e -> btn.setStyle(SECONDARY_BTN_HOVER));
        btn.setOnMouseExited(e -> btn.setStyle(SECONDARY_BTN_STYLE));
        return btn;
    }

    private TitledPane createHelp() {
        VBox steps = new VBox(8,
                helpStep("1", "Place an order",
                        "Open a Customer screen. Type a product ID (0001 – 0012) and click Search, "
                                + "then Add to Trolley. Click Check Out to place the order and see your receipt."),
                helpStep("2", "Pick the order",
                        "Open an Order Picker. Click Pick Next Order to start packing it, then "
                                + "Customer Collected when it has been handed over."),
                helpStep("3", "Track it",
                        "The Order Dashboard updates live: Ordered → Progressing → Collected."),
                helpStep("4", "Manage stock",
                        "In the Warehouse, search by ID or keyword (e.g. \"tv\"), then Edit the price or stock, "
                                + "Delete a product, or switch the drop-down to add a new one."),
                tip("💡 Open two Customer or Picker screens to see several users "
                        + "working on the same live data at once."),
                tip("⚠ If there isn't enough stock at checkout, those items are removed from the "
                        + "trolley and a message explains what to do."));
        steps.setPadding(new Insets(10));

        TitledPane help = new TitledPane("❓ How to use HappyShop", steps);
        help.setExpanded(true);
        help.setStyle("-fx-font-size: 13px;");
        return help;
    }

    private HBox helpStep(String number, String title, String text) {
        Label laNum = new Label(number);
        laNum.setAlignment(Pos.CENTER);
        laNum.setMinSize(22, 22);
        laNum.setMaxSize(22, 22);
        laNum.setStyle("-fx-background-color: #8e44ad; -fx-background-radius: 11; -fx-text-fill: white; "
                + "-fx-font-weight: bold; -fx-font-size: 11px;");

        Label laTitle = new Label(title);
        laTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-text-fill: #222533;");
        Label laText = new Label(text);
        laText.setWrapText(true);
        laText.setStyle("-fx-font-size: 12px; -fx-text-fill: #4a4e5e;");
        VBox vb = new VBox(1, laTitle, laText);
        HBox.setHgrow(vb, Priority.ALWAYS);

        HBox hb = new HBox(8, laNum, vb);
        hb.setAlignment(Pos.TOP_LEFT);
        return hb;
    }

    private Label tip(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #5b4a00; -fx-background-color: #fff6d6; "
                + "-fx-background-radius: 6; -fx-padding: 6 8 6 8;");
        return label;
    }

    private HBox createFooter() {
        laStatus = new Label();
        laStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #626677;");
        laStatus.setWrapText(true);
        HBox.setHgrow(laStatus, Priority.ALWAYS);
        laStatus.setMaxWidth(Double.MAX_VALUE);

        Button btnShutDown = new Button("⏻ Shut down");
        btnShutDown.setStyle(SHUTDOWN_BTN_STYLE);
        btnShutDown.setCursor(Cursor.HAND);
        btnShutDown.setOnMouseEntered(e -> btnShutDown.setStyle(SHUTDOWN_BTN_HOVER));
        btnShutDown.setOnMouseExited(e -> btnShutDown.setStyle(SHUTDOWN_BTN_STYLE));
        btnShutDown.setOnAction(e -> confirmShutDown());

        Region spacer = new Region();
        HBox footer = new HBox(10, laStatus, spacer, btnShutDown);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(10, 14, 10, 14));
        footer.setStyle("-fx-background-color: white; -fx-border-color: #e1e3ec; -fx-border-width: 1 0 0 0;");
        return footer;
    }

    // ------------------------------------------------------------------ behaviour

    /** Opens a new screen for the role, numbers its title and tracks it until it is closed. */
    private void openScreen(Role role) {
        Stage stage = screenOpeners.get(role).get();
        if (stage == null) {
            return;
        }
        int number = openedCount.merge(role, 1, Integer::sum);
        stage.setTitle(stage.getTitle() + "  #" + number);
        openScreens.put(stage, role);
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> {
            openScreens.remove(stage);
            refreshCounts();
        });
        refreshCounts();
    }

    /**
     * Tiles all open screens to the right of the Control Centre using a simple "shelf" layout:
     * each screen goes on the first row with enough free width; a new row is started when needed.
     * If the screen is full, the remaining windows are cascaded so that every title bar stays visible.
     */
    void arrangeScreens() {
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        // Dock the Control Centre on the left so the screens can use the rest of the display
        window.setX(screen.getMinX() + GAP);
        window.setY(screen.getMinY() + GAP);
        double left = window.getX() + window.getWidth() + GAP;
        double right = screen.getMaxX() - GAP;
        double bottom = screen.getMaxY() - GAP;

        List<double[]> rows = new ArrayList<>(); // each row: {y, height, nextFreeX}
        double cascade = 0;

        for (Stage stage : openScreens.keySet()) {
            double w = stage.getWidth();
            double h = stage.getHeight();
            double[] target = null;

            for (double[] row : rows) {              // first row with enough space left
                if (row[2] + w <= right && h <= row[1] + 1) {
                    target = row;
                    break;
                }
            }
            if (target == null) {                     // otherwise start a new row below the last one
                double y = rows.isEmpty() ? screen.getMinY() + GAP
                        : rows.get(rows.size() - 1)[0] + rows.get(rows.size() - 1)[1] + GAP;
                if (y + h <= bottom || rows.isEmpty()) {
                    target = new double[]{y, h, left};
                    rows.add(target);
                }
            }

            if (target != null) {
                stage.setX(target[2]);
                stage.setY(target[0]);
                target[2] += w + GAP;
            } else {                                  // no space left: cascade
                stage.setX(Math.min(left + cascade, right - w));
                stage.setY(Math.min(screen.getMinY() + GAP + cascade, bottom - h));
                cascade += 30;
            }
            stage.toFront();
        }
        window.toFront();
    }

    /** Asks every open screen to close (a picker with an order in progress may refuse). */
    private void closeAllScreens() {
        for (Stage stage : new ArrayList<>(openScreens.keySet())) {
            stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
        }
        refreshCounts();
        if (!openScreens.isEmpty()) {
            laStatus.setText("Some screens stayed open – a picker must finish its current order first.");
        }
    }

    private void confirmShutDown() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "All HappyShop screens will be closed.", ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(window);
        alert.setTitle("Shut down HappyShop");
        alert.setHeaderText("Shut down HappyShop?");
        alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .ifPresent(response -> {
                    Platform.exit();   // gracefully exit JavaFX
                    System.exit(0);    // stop any non-JavaFX threads too
                });
    }

    private void refreshCounts() {
        Map<Role, Integer> counts = new EnumMap<>(Role.class);
        for (Role role : openScreens.values()) {
            counts.merge(role, 1, Integer::sum);
        }
        for (Role role : Role.values()) {
            int n = counts.getOrDefault(role, 0);
            Label badge = countBadges.get(role);
            if (badge != null) {
                badge.setText(n == 0 ? "not open" : n + " open");
            }
        }
        if (laStatus != null) {
            int total = openScreens.size();
            laStatus.setText(total == 0
                    ? "No screens open yet – try Demo setup."
                    : total + (total == 1 ? " screen" : " screens") + " open");
        }
    }
}
