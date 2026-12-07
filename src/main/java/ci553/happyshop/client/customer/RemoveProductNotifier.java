package ci553.happyshop.client.customer;

import ci553.happyshop.utility.UIStyle;
import ci553.happyshop.utility.WindowBounds;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * The RemoveProductNotifier class provides a dependent window that displays messages
 * and suggested actions to the customer when certain products are removed from their trolley.
 *
 * It is triggered by the CustomerModel when the customer submits a trolley that includes
 * products exceeding available stock.
 *
 * This window tracks the position of the main CustomerView window to appear nearby,
 * maintaining a cohesive and user-friendly interface.
 */

/**
 * - The scene is created only once to avoid unnecessary recreation of the same layout.
 * - The window is created and shown only when needed. If the window is already open, it will be brought to the front.
 * - The `window` and `scene` are managed separately, allowing the scene to be reused while creating the window as needed.
 * - The window is closed and reset when the "Ok" button is clicked.
 * - The window is also closed when Cancel or Check Out(successfully) was clicked even the window is showing
 */

public class RemoveProductNotifier {
    public CustomerView cusView; //tracking the window of cusView

    private static int WIDTH = UIStyle.removeProNotifierWinWidth;
    private static int HEIGHT = UIStyle.removeProNotifierWinHeight;

    private Stage window; //window for ProductRemovalNotifier
    private Scene scene; // Scene for ProductRemovalNotifier
    private TextArea taRemoveMsg;// TextArea to display removal products messages

    // Create the Scene (only once)
    private void createScene() {
        Label laTitle = new Label("\u26A0 Some changes have been made to your trolley."); // ⚠️
        laTitle.setStyle(UIStyle.alertTitleLabelStyle);

        taRemoveMsg = new TextArea();
        taRemoveMsg.setEditable(false);
        taRemoveMsg.setWrapText(true);
        taRemoveMsg.setPrefHeight(80);
        taRemoveMsg.setStyle(UIStyle.alertContentTextAreaStyle);

        Label laCustomerAction = new Label(cutomerActionBuilder());
        laCustomerAction.setWrapText(true);
        laCustomerAction.setStyle(UIStyle.alertContentUserActionStyle);

        Button btnOk = new Button("OK");
        btnOk.getStyleClass().add("primary");
        btnOk.setOnAction(e -> {
            window.close();
        });

        // HBox: Customer action Label + OK button
        HBox hbCustomerAction = new HBox(20, laCustomerAction, btnOk);
        hbCustomerAction.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(laCustomerAction, javafx.scene.layout.Priority.ALWAYS);
        laCustomerAction.setMaxWidth(Double.MAX_VALUE);

        // Top level layout
        javafx.scene.layout.VBox pane = new javafx.scene.layout.VBox(laTitle, taRemoveMsg, hbCustomerAction);
        pane.getStyleClass().add("dialog-root");
        javafx.scene.layout.VBox.setVgrow(taRemoveMsg, javafx.scene.layout.Priority.ALWAYS);

        scene = new Scene(pane, WIDTH, HEIGHT);
        UIStyle.applyTheme(scene);
    }

    private String cutomerActionBuilder(){
        StringBuilder actions = new StringBuilder(" \u26A1 You can now: \n");
        actions.append("\u2022 Checkout your trolley as it is \n");
        actions.append("\u2022 Re-add the removed products (up to the available quantity) \n");
        actions.append("\u2022 Or cancel your trolley if you no longer wish to proceed.\n");
        actions.append("Thank you for understanding! \n");
        return  actions.toString();
    }

    // Create the window if not exists
    //also recreate a window if the user closed it with messages in it
    private void createWindow() {
        if (scene == null) {
            createScene();  //create scene if not exists
        }

        window = new Stage();
        window.initModality(Modality.NONE); //Optional: explicitly set as non-blocking, though this is the default
        if (cusView.getWindow() != null) {
            window.initOwner(cusView.getWindow()); // stays on top of, and minimises with, the main window
        }
        window.setTitle("Trolley updated");
        window.setScene(scene);

        //get bounds of betterCustomer window which trigers the ProductRemovalNotifier
        // so that we can put the ProductRemovalNotifier at a suitable position
        WindowBounds bounds = cusView.getWindowBounds();
        window.setX(bounds.x + bounds.width - WIDTH - 20); // bottom-right corner of the customer screen
        window.setY(bounds.y + bounds.height - HEIGHT - 20);
        window.show();
    }

    // Show remove product message
    public void showRemovalMsg(String removalMsg) {
        if (window ==null ||!window.isShowing() ) {
            createWindow(); // create window if not exists
        }

        taRemoveMsg.setText(removalMsg); // Update the error message
        window.toFront(); // Bring the window to the front if it's already open
    }

    /**
     * Closes the ProductRemovalNotifier window.
     * The purpose of this method is to provide a way to close the notifier window from outside this class,
     * when it is no longer needed (e.g., after canceling or submitting order while the window is still showing
     * from previous).
     */
    public void closeNotifierWindow() {
        if (window != null && window.isShowing()) {
            window.close();
        }
    }
}
