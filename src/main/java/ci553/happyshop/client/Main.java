package ci553.happyshop.client;

import ci553.happyshop.client.customer.*;

import ci553.happyshop.client.orderDashboard.OrderDashboard;
import ci553.happyshop.client.picker.PickerController;
import ci553.happyshop.client.picker.PickerModel;
import ci553.happyshop.client.picker.PickerView;

import ci553.happyshop.client.warehouse.*;
import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.storageAccess.DatabaseRWCreator;
import javafx.application.Application;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The main JavaFX application class. This class can be executed directly.
 *
 * At start-up it opens a single Control Centre window. From there the user opens the
 * clients (Customer, Picker, Order_Dashboard, Warehouse) on demand; this class knows how
 * to build each client and link it into the fully working system.
 *
 * It also performs essential setup tasks, such as initializing the
 * order map in OrderHub and registering observers.
 *
 * @version 1.5
 * @author  Shine Shan University of Brighton
 */

public class Main extends Application {

    // If your IDE shows 'public' as redundant (greyed out),
   // see the explanation in the Launcher class.
    public static void main(String[] args) {
        launch(args); // Launches the JavaFX application and calls the @Override start()
    }

    /**
     * Starts the system:
     * loads the existing orders into OrderHub, then shows the Control Centre.
     *
     * Any number of clients of each type can be opened from the Control Centre, so a
     * multi-user environment (several users, including several in the same role, working
     * concurrently on shared data) can still be simulated, without opening every window at once.
     */
    @Override
    public void start(Stage window) {
        // Load existing orders first; observers opened later are given the current state when they open.
        initializeOrderMap();

        Map<ControlCentre.Role, Supplier<Stage>> openers = new EnumMap<>(ControlCentre.Role.class);
        openers.put(ControlCentre.Role.CUSTOMER, this::startCustomerClient);
        openers.put(ControlCentre.Role.PICKER, this::startPickerClient);
        openers.put(ControlCentre.Role.DASHBOARD, this::startOrderDashboard);
        openers.put(ControlCentre.Role.WAREHOUSE, this::startWarehouseClient);

        new ControlCentre(window, openers).show();
    }

    /** The customer GUI -search prodduct, add to trolley, cancel/submit trolley, view receipt.
     *
     * Responsible for setting up the MVC structure:
     * creates the Model, View, and Controller and links them together.
     *
     * It also creates the DatabaseRW instance via the DatabaseRWCreator
     * and passed into the CustomerModel using constructor injection.
     *
     * Once the components are linked, the customer interface (view) is started.
     *
     * Also creates the RemoveProductNotifier, which tracks the position of the Customer View
     * and is triggered by the Customer Model when needed (used by the extension helper).
     */
    private Stage startCustomerClient(){

        DatabaseRW databaseRW = DatabaseRWCreator.createDatabaseRW();

        CustomerView cusView = new CustomerView();
        CustomerController cusController = new CustomerController();
        CustomerModel cusModel = new OrganizedCustomerModel(databaseRW); // trolley merges & sorts products

        cusView.cusController = cusController;
        cusController.cusModel = cusModel;
        cusModel.cusView = cusView;
        Stage stage = new Stage();
        cusView.start(stage);

        // Handling Stock Shortages at Checkout: notifier window shown when products are removed
        RemoveProductNotifier removeProductNotifier = new RemoveProductNotifier();
        removeProductNotifier.cusView = cusView;
        cusModel.removeProductNotifier = removeProductNotifier;
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> removeProductNotifier.closeNotifierWindow());
        return stage;
    }

    /** The picker GUI, - for staff to pack customer's order,
     *
     * Creates the Model, View, and Controller objects for the Picker client.
     * Links them together so they can communicate with each other.
     * Starts the Picker interface.
     *
     * Also registers the PickerModel with the OrderHub to receive order notifications.
     */
    private Stage startPickerClient(){
        PickerModel pickerModel = new PickerModel();
        PickerView pickerView = new PickerView();
        PickerController pickerController = new PickerController();
        pickerView.pickerController = pickerController;
        pickerController.pickerModel = pickerModel;
        pickerModel.pickerView = pickerView;
        pickerModel.registerWithOrderHub();
        Stage stage = new Stage();
        pickerView.start(stage);

        OrderHub orderHub = OrderHub.getOrderHub();
        orderHub.notifyPickerModels(); // show the current orders straight away
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> orderHub.unregisterPickerModel(pickerModel));
        return stage;
    }

    //The OrderDashboard GUI - for customer to track their order's state(Ordered, Progressing, Collected)
    //This client is simple and does not follow the MVC pattern, as it only registers with the OrderHub
    //to receive order status notifications. All logic is handled internally within the OrderDashboard.
    private Stage startOrderDashboard(){
        OrderDashboard orderDashboard = new OrderDashboard();
        orderDashboard.registerWithOrderHub();

        OrderHub orderHub = OrderHub.getOrderHub();
        orderHub.notifyOrderDashboards(); // show the current orders straight away
        Stage stage = orderDashboard.getWindow();
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> orderHub.unregisterOrderDashboard(orderDashboard));
        return stage;
    }

    //initialize the orderMap<orderId, orderState> for OrderHub during system startup
    private void initializeOrderMap(){
        OrderHub orderHub = OrderHub.getOrderHub();
        orderHub.initializeOrderMap();
    }


    /** The Warehouse GUI- for warehouse staff to manage stock;
     *
     * Initializes the Warehouse client's Model, View, and Controller,and links them together for communication.
     * It also creates the DatabaseRW instance via the DatabaseRWCreator and passed into the warehouse Model using constructor injection.
     * Once the components are linked, the warehouse interface (view) is started.
     *
     * Also creates the dependent HistoryWindow and AlertSimulator,
     * which track the position of the Warehouse window and are triggered by the Model when needed.
     * These components are linked after launching the Warehouse interface.
     */
    private Stage startWarehouseClient(){
        DatabaseRW databaseRW = DatabaseRWCreator.createDatabaseRW();
        WarehouseView view = new WarehouseView();
        WarehouseController controller = new WarehouseController();
        WarehouseModel model = new WarehouseModel(databaseRW);

        // Link controller, model, and view and start view
        view.controller = controller;
        controller.model = model;
        model.view = view;
        Stage stage = new Stage();
        view.start(stage);

        //create dependent views that need window info
        HistoryWindow historyWindow = new HistoryWindow();
        AlertSimulator alertSimulator = new AlertSimulator();

        // Link after start
        model.successHistoryWindow = historyWindow;
        model.alertSimulator = alertSimulator;
        historyWindow.warehouseView = view;
        alertSimulator.warehouseView = view;
        return stage;
    }

    // Note: the separate EmergencyExit window is no longer opened at start-up;
    // the Control Centre's "Shut down" button (or closing the Control Centre) replaces it.
}



