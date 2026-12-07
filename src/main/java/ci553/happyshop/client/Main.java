package ci553.happyshop.client;

import ci553.happyshop.client.customer.*;

import ci553.happyshop.client.orderDashboard.OrderDashboard;
import ci553.happyshop.client.picker.PickerController;
import ci553.happyshop.client.picker.PickerModel;
import ci553.happyshop.client.picker.PickerView;

import ci553.happyshop.client.products.ProductsModel;
import ci553.happyshop.client.products.ProductsView;
import ci553.happyshop.client.reports.ReportsModel;
import ci553.happyshop.client.reports.ReportsView;
import ci553.happyshop.client.warehouse.*;
import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.storageAccess.DatabaseRWCreator;
import javafx.application.Application;
import javafx.stage.Stage;
import javafx.scene.Parent;

/**
 * The main JavaFX application class. This class can be executed directly.
 *
 * At start-up it builds the clients (Customer, Picker, Order_Dashboard, Warehouse), links
 * them into a fully working system, and shows them as pages of a single MainWindow.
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
     * builds every client (Customer, Picker, Order Dashboard, Warehouse) and shows them
     * as pages of one main window with a navigation sidebar.
     *
     * All pages share the same data (database and OrderHub), so an order placed on the
     * Customer page appears immediately on the Picker and Order Dashboard pages.
     */
    @Override
    public void start(Stage window) {
        MainWindow mainWindow = new MainWindow(window);
        mainWindow.addPage(MainWindow.Page.CUSTOMER, startCustomerClient());
        mainWindow.addPage(MainWindow.Page.PICKER, startPickerClient());
        mainWindow.addPage(MainWindow.Page.DASHBOARD, startOrderDashboard());
        mainWindow.addPage(MainWindow.Page.WAREHOUSE, startWarehouseClient());
        ProductsView productsView = startProductsClient();
        mainWindow.addPage(MainWindow.Page.PRODUCTS, productsView.createRoot(), productsView::refresh); // reload on open
        ReportsView reportsView = startReportsClient();
        mainWindow.addPage(MainWindow.Page.REPORTS, reportsView.createRoot(), reportsView::refresh); // refresh on open

        // Initializes the order map for the OrderHub.
        // Must be called after starting observer clients (Order_Dashboard and Picker clients)
        // so they receive updates.
        initializeOrderMap();

        mainWindow.show();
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
    private Parent startCustomerClient(){

        DatabaseRW databaseRW = DatabaseRWCreator.createDatabaseRW();

        CustomerView cusView = new CustomerView();
        CustomerController cusController = new CustomerController();
        CustomerModel cusModel = new OrganizedCustomerModel(databaseRW); // trolley merges & sorts products

        cusView.cusController = cusController;
        cusController.cusModel = cusModel;
        cusModel.cusView = cusView;
        Parent root = cusView.createRoot();
        cusModel.watchOrders(); // "Your orders" follows order status changes live

        // Handling Stock Shortages at Checkout: notifier window shown when products are removed
        RemoveProductNotifier removeProductNotifier = new RemoveProductNotifier();
        removeProductNotifier.cusView = cusView;
        cusModel.removeProductNotifier = removeProductNotifier;
        return root;
    }

    /** The picker GUI, - for staff to pack customer's order,
     *
     * Creates the Model, View, and Controller objects for the Picker client.
     * Links them together so they can communicate with each other.
     * Starts the Picker interface.
     *
     * Also registers the PickerModel with the OrderHub to receive order notifications.
     */
    private Parent startPickerClient(){
        PickerModel pickerModel = new PickerModel();
        PickerView pickerView = new PickerView();
        PickerController pickerController = new PickerController();
        pickerView.pickerController = pickerController;
        pickerController.pickerModel = pickerModel;
        pickerModel.pickerView = pickerView;
        pickerModel.registerWithOrderHub();
        return pickerView.createRoot();
    }

    //The OrderDashboard GUI - for customer to track their order's state(Ordered, Progressing, Collected)
    //This client is simple and does not follow the MVC pattern, as it only registers with the OrderHub
    //to receive order status notifications. All logic is handled internally within the OrderDashboard.
    private Parent startOrderDashboard(){
        OrderDashboard orderDashboard = new OrderDashboard();
        orderDashboard.registerWithOrderHub();
        return orderDashboard.getRoot();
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
    private Parent startWarehouseClient(){
        DatabaseRW databaseRW = DatabaseRWCreator.createDatabaseRW();
        WarehouseView view = new WarehouseView();
        WarehouseController controller = new WarehouseController();
        WarehouseModel model = new WarehouseModel(databaseRW);

        // Link controller, model, and view and start view
        view.controller = controller;
        controller.model = model;
        model.view = view;
        Parent root = view.createRoot();

        //create dependent views that need window info
        HistoryWindow historyWindow = new HistoryWindow();
        AlertSimulator alertSimulator = new AlertSimulator();

        // Link after start
        model.successHistoryWindow = historyWindow;
        model.alertSimulator = alertSimulator;
        historyWindow.warehouseView = view;
        alertSimulator.warehouseView = view;
        return root;
    }

    /** The Reports GUI - for staff: sales summary, best sellers and low-stock alerts.
     * Creates the Model and View, links them, and injects the DatabaseRW into the model.
     */
    private ReportsView startReportsClient(){
        ReportsModel model = new ReportsModel(DatabaseRWCreator.createDatabaseRW());
        ReportsView view = new ReportsView();
        view.model = model;
        model.view = view;
        return view;
    }

    /** The Products GUI - for staff: all products in one table, with editing of every field.
     * Creates the Model and View, links them, and injects the DatabaseRW into the model.
     */
    private ProductsView startProductsClient(){
        ProductsView view = new ProductsView();
        view.model = new ProductsModel(DatabaseRWCreator.createDatabaseRW());
        return view;
    }

    // Note: the separate EmergencyExit window is no longer opened at start-up;
    // the main window's "Shut down" button (or closing the main window) replaces it.
}



