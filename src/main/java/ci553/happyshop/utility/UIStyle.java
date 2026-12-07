package ci553.happyshop.utility;

/**
 * UIStyle is a centralized Java final class that holds all JavaFX UI-related style and size constants
 * used across all client views in the system.
 *
 * These values are grouped here rather than being hardcoded throughout the codebase:
 * - improves maintainability, ensures style consistency,
 * - avoids hardcoded values scattered across the codebase.
 *
 * Example usages:
 * - UIStyle.HistoryWinHeight for setting the height of the order history window
 * - UIStyle.labelStyle for applying consistent styling to labels
 *
 * Design rationale:
 * - Declared as a final class: prevents inheritance and misuse
 * - Private constructor: prevents instantiation (this is a static-only utility class)
 * - Holds only static constants: ensures minimal memory usage and clean syntax
 *
 *  Why a Record is NOT appropriate:
 * - Records are intended for immutable instance data (e.g., DTOs), not static constants
 * - This class has no record components — everything is static
 * - We're using this as a utility container, not a data model
 *
 *  Reminder:
 *  Just because a class has no behavior and only data does NOT mean it should be a record.
 *  If all members are static constants, use a final utility class like this one.
 */

public final class UIStyle {

    //private constructor prevents instantiation
    private UIStyle() {
        throw new UnsupportedOperationException("UIStyle is a utility class");
    }

    /** Stylesheet with the shared HappyShop theme (src/main/resources/happyshop.css). */
    public static final String STYLESHEET = "/happyshop.css";

    /** Applies the shared HappyShop theme to a scene, so every screen and dialog looks consistent. */
    public static void applyTheme(javafx.scene.Scene scene) {
        java.net.URL css = UIStyle.class.getResource(STYLESHEET);
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
    }

    //size of the main application window (all screens are shown inside it)
    public static final int mainWinWidth = 1200;
    public static final int mainWinHeight = 740;

    //size of each screen when its client is run on its own (standalone)
    public static final int customerWinWidth = 900;
    public static final int customerWinHeight = 520;
    public static final int removeProNotifierWinWidth = 440;
    public static final int removeProNotifierWinHeight = 280;

    public static final int pickerWinWidth = 460;
    public static final int pickerWinHeight = 480;

    public static final int orderDashBoardWinWidth = 380;
    public static final int orderDashBoardWinHeight = 480;

    public static final int warehouseWinWidth = 1000;
    public static final int warehouseWinHeight = 580;
    public static final int AlertSimulatorWinWidth = 320;
    public static final int AlertSimulatorWinHeight = 190;
    public static final int HistoryWinWidth = 340;
    public static final int HistoryWinHeight = 180;

    public static final int EmergencyExitWinWidth = 200;
    public static final int EmergencyExitWinHeight = 300;

    //Button styles
    public static final String buttonStyle = "-fx-font-size: 15";
    public static final String greenFillBtnStyle = "-fx-background-color: green; " +
            "-fx-text-fill: white; -fx-font-size: 14px;";
    public static final String grayFillBtnStyle = "-fx-background-color: gray; " +
            "-fx-text-fill: white; -fx-font-size: 14px; ";
    public static final String blueFillBtnStyle = "-fx-background-color: blue; " +
            "-fx-text-fill: white; -fx-font-size: 14px;";
    public static final String redFillBtnStyle = "-fx-background-color: red; " +
            "-fx-text-fill: white; -fx-font-size: 14px; ";
    public static final String boldPurpleFillBtnStyle = "-fx-background-color: purple; " +
            "-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;";

    //Label styles
    public static final String labelStyle = "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-text-fill: black; " +
            "-fx-background-color: lightblue;";
    public static final String labelTitleStyle = "-fx-font-weight: bold; " +
            "-fx-font-size: 16px; -fx-text-fill: purple;";
    public static final String labelMulLineStyle = "-fx-font-size: 16px; " +
            "-fx-background-color: lightpink";
    public static final String labelPriceStyle = "-fx-font-size: 16px; " +
            "-fx-background-color: lightyellow";
    public static final String labelLowStockStyle =
            "-fx-font-size: 12px; -fx-text-fill: red;";

    //TextField styles
    public static final String textFieldStyle = "-fx-font-size: 16";
    public static final String customerTextFieldStyle = "-fx-font-size: 14px; -fx-pref-width: 175px;";
    public static final String warehouseProductFormTextFieldStyle = "-fx-font-size: 14px; -fx-pref-width: 80px;";
    public static final String smallTextFieldStyle = "-fx-font-size: 14";
    public static final String tinyTextFieldStyle = "-fx-font-size: 12";

    //Styles for AlertSimulator
    public static final String alertBtnStyle = "-fx-background-color: #6d3fb5; -fx-border-color: #6d3fb5; " +
            "-fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: bold;";
    public static final String alertTitleLabelStyle = "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; -fx-text-fill: #b23b3b;";
    public static final String alertContentTextAreaStyle = "-fx-font-size: 13px;" +
            "-fx-font-weight: normal; -fx-control-inner-background: #fffaf0; -fx-text-fill: #1f2433;";
    public static final String alertContentUserActionStyle = "-fx-font-size: 13px;" +
            "-fx-font-weight: normal; -fx-text-fill: #2e6b3f;";

    //ListView, used in warehouse search page, display a list of products
    public static final String listViewStyle = "-fx-border-color: #ccc; " +
            "-fx-border-width: 1px; -fx-background-color: white; -fx-font-size: 14px;";

    //combobox style, used in warehouse stock management page
    public static final String comboBoxStyle = "-fx-font-weight: bold; " +
            "-fx-font-size: 14px;";

    public static final String manageStockEditChildStyle = "-fx-background-color: lightgrey; " +
            "-fx-border-color: lightgrey; " +
            "-fx-border-width: 1px; " +
            "-fx-padding: 5px;";

    public static final String manageStockNewChildStyle = "-fx-background-color: lightyellow; " +
            "-fx-border-color: lightyellow; " +
            "-fx-border-width: 1px; " +
            "-fx-padding: 5px;";

    //Root styles
    public static final String rootStyleGreen = "-fx-padding: 8px; " +
            "-fx-background-color: lightgreen";
    public static final String rootStyleBlue = "-fx-padding: 8px; " +
            "-fx-background-color: lightblue";
    public static final String rootStyleGray = "-fx-padding: 8px; " +
            "-fx-background-color: lightgray";
    public static final String rootStyleYellow = "-fx-padding: 8px; " +
            "-fx-background-color: lightyellow";
    public static final String rootStylePink = "-fx-padding: 8px; " +
            "-fx-background-color: lightpink";

    //Other styles for future use
    public static final String tooltipStyle = "-fx-background-color: lightyellow; -fx-text-fill: red;";
    public static final String rootVipCustomerStyle = "-fx-padding: 8px; " +
            "-fx-background-color: burlywood";
    public static final String spinnerArrowStyle = "-fx-font-size: 12px; -fx-padding: 0;";
}