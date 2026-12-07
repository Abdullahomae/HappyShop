package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.Order;
import ci553.happyshop.catalogue.Product;
import ci553.happyshop.catalogue.Trolley;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.utility.StorageLocation;
import ci553.happyshop.utility.ProductListFormatter;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

// Extensions implemented: organised trolley (via the createTrolley() factory method, see
// OrganizedCustomerModel), removal of insufficient-stock products at checkout with a
// RemoveProductNotifier message window, keyword search, quantity selection and removing
// single items from the trolley.
public class CustomerModel {
    public CustomerView cusView; //part of MVC
    private DatabaseRW databaseRW; //Interface type, not specific implementation
                                  //Benefits: Flexibility: Easily change the database implementation.

    private Product searchResult =null; // product found from search
    private ArrayList<Product> searchMatches = new ArrayList<>(); // products found by the last keyword search
    private final Trolley trolley; // holds the products currently in the customer's trolley, created by createTrolley()
    public RemoveProductNotifier removeProductNotifier; // optional: notifies the customer when products are removed at checkout

    // Data passed to CustomerView for UI updates (including search, trolley and receipt page)
    private String searchResultImageName = "imageHolder.jpg";
                    // Image file name representing the current search result.
                    // - Product image if a product is found
                   // - Default placeholder image otherwise
    private String searchResultProductText = "No product has been searched yet";
                  // Textual representation of the product from the search result.
                  // - Shows product details (e.g. "0001, 40-inch TV, ...") if found
                 // - Otherwise shows a status message
    private String trolleyContentsText = "";
                 // Textual representation of current trolley contents,
                 // used for display in the Trolley page
    private String receiptContentsText = "";
                 // Textual representation of the generated receipt after checkout,
                // used for display in the Receipt page

    // Dependency Injection via constructor
    public CustomerModel(DatabaseRW databaseRW){
        this.databaseRW = databaseRW;
        this.trolley = createTrolley();
    }

    /**
     * Factory method that decides which kind of Trolley this model uses.
     * Subclasses (e.g. OrganizedCustomerModel) override it to change trolley behaviour
     * without modifying this class.
     */
    protected Trolley createTrolley() {
        return new Trolley();
    }

    //SELECT productID, description, image, unitPrice,inStock quantity
    /**
     * Searches by product ID if one is typed; otherwise searches by keyword (part of the description).
     * A keyword search can match several products: they are listed in the view and the customer
     * selects one with selectSearchMatch().
     */
    void search(){
        search(cusView.tfId.getText(), cusView.tfKeyword.getText());
    }

    // Searches by the given ID, or (if no ID is given) by the given keyword
    void search(String productIdInput, String keywordInput){
        String productId = productIdInput == null ? "" : productIdInput.trim();
        String keyword = keywordInput == null ? "" : keywordInput.trim();
        searchMatches = new ArrayList<>();
        if(!productId.isEmpty()){
            searchResult = databaseRW.searchProductById(productId); //search database
            if(searchResult != null && searchResult.getStockQuantity()>0){
                searchResultProductText = describeProduct(searchResult);
                System.out.println(searchResultProductText);
            }
            else{
                searchResult =null;
                searchResultProductText = "No Product was found with ID " + productId;
                System.out.println("No Product was found with ID " + productId);
            }
        }else if(!keyword.isEmpty()){
            searchResult = null;
            ArrayList<Product> found = databaseRW.searchProductByKeyword(keyword);
            if (found != null) {
                for (Product p : found) {
                    if (p.getStockQuantity() > 0) {
                        searchMatches.add(p); // only products that can be bought
                    }
                }
            }
            if (searchMatches.isEmpty()) {
                searchResultProductText = "No products in stock match \"" + keyword + "\"";
            } else if (searchMatches.size() == 1) {
                selectSearchMatch(searchMatches.get(0)); // a single match is selected straight away
                return;
            } else {
                searchResultProductText = searchMatches.size() + " products match \"" + keyword
                        + "\".\nSelect one from the list below.";
            }
        }else{
            searchResult =null;
            searchResultProductText = "Please type a Product ID or a keyword";
            System.out.println("Please type ProductID or keyword.");
        }
        updateView();
    }

    /** Selects one of the products found by a keyword search as the current search result. */
    void selectSearchMatch(Product product) {
        if (product == null) {
            return;
        }
        searchResult = product;
        searchResultProductText = describeProduct(product);
        updateView();
    }

    // Text shown for a found product: ID, description, price and (if low) the stock left
    private String describeProduct(Product product) {
        int stock = product.getStockQuantity();
        String baseInfo = String.format("Product_Id: %s\n%s,\nPrice: £%.2f",
                product.getProductId(), product.getProductDescription(), product.getUnitPrice());
        String quantityInfo = stock < 100 ? String.format("\n%d units left.", stock) : "";
        return baseInfo + quantityInfo;
    }

    // Adds the quantity chosen in the view
    void addToTrolley(){
        addToTrolley(cusView.getQuantity());
    }

    /**
     * Adds the current search result to the trolley with the given quantity.
     * The quantity is rejected if it is less than 1, or if together with the same product
     * already in the trolley it would exceed the stock that was available when searching.
     */
    void addToTrolley(int quantity){
        if(searchResult != null){
            int alreadyInTrolley = quantityInTrolley(searchResult.getProductId());
            int stock = searchResult.getStockQuantity();
            if (quantity < 1) {
                searchResultProductText = "Please choose a quantity of at least 1";
            } else if (alreadyInTrolley + quantity > stock) {
                searchResultProductText = String.format(
                        "Only %d of %s in stock (%d already in your trolley).",
                        stock, searchResult.getProductDescription(), alreadyInTrolley);
            } else {
                // Add a copy of the selected product (with the chosen quantity) to the trolley.
                // A copy is used so the trolley never shares the same object with the search result:
                // otherwise changing the quantity of one trolley entry would silently change others.
                // How the trolley is organised (append vs merge & sort) depends on the Trolley
                // created by createTrolley().
                trolley.addProduct(new Product(searchResult.getProductId(), searchResult.getProductDescription(),
                        searchResult.getProductImageName(), searchResult.getUnitPrice(),
                        quantity, searchResult.getStockQuantity()));
                // Build a formatted string so the trolley contents can be displayed in the UI
                trolleyContentsText = ProductListFormatter.buildString(trolley.getProducts());
            }
        }
        else{
            searchResultProductText = "Please search and get an available product before adding to trolley";
            System.out.println("must search and get an available product before add to trolley");
        }
        receiptContentsText =""; // Clear receipt to switch back to trolleyPage (receipt shows only when not empty)
        updateView();
    }

    // Total quantity of a product already in the trolley (it may appear more than once in a plain Trolley)
    private int quantityInTrolley(String productId) {
        int total = 0;
        for (Product p : trolley.getProducts()) {
            if (p.getProductId().equals(productId)) {
                total += p.getOrderedQuantity();
            }
        }
        return total;
    }

    // Removes the trolley line selected in the view
    void removeSelectedFromTrolley() {
        removeFromTrolley(cusView.getSelectedTrolleyIndex());
    }

    /** Removes the trolley line at the given position (as listed in the view). */
    void removeFromTrolley(int index) {
        ArrayList<Product> items = trolley.getProducts();
        if (index >= 0 && index < items.size()) {
            Product removed = items.remove(index);
            searchResultProductText = "Removed " + removed.getProductDescription() + " from your trolley.";
            trolleyContentsText = items.isEmpty() ? "" : ProductListFormatter.buildString(items);
        } else {
            searchResultProductText = "Select an item in your trolley to remove it.";
        }
        updateView();
    }

    /** Total price of everything in the trolley. */
    double getTrolleyTotal() {
        double total = 0;
        for (Product p : trolley.getProducts()) {
            total += p.getUnitPrice() * p.getOrderedQuantity();
        }
        return total;
    }

    public void checkOut()  {
        String customerName = cusView.getCustomerName();
        customerName = customerName == null ? "" : customerName.trim();
        if(!trolley.getProducts().isEmpty() && customerName.isEmpty()){
            // The customer's name is recorded with the order so staff can track who it is for
            searchResultProductText = "Please enter your name before checking out.";
        }
        else if(!trolley.getProducts().isEmpty()){
            // Group the products in the trolley by productId to optimize stock checking
            // Check the database for sufficient stock for all products in the trolley.
            // If any products are insufficient, the update will be rolled back.
            // If all products are sufficient, the database will be updated, and insufficientProducts will be empty.
            // Note: If the trolley is already organized (merged and sorted), grouping is unnecessary.
            ArrayList<Product> groupedProducts= groupProductsById(trolley.getProducts());
            ArrayList<Product> insufficientProducts= databaseRW.purchaseStocks(groupedProducts);

            if(insufficientProducts.isEmpty()){ // If stock is sufficient for all products
                //get OrderHub and tell it to make a new Order
                OrderHub orderHub =OrderHub.getOrderHub();
                Order theOrder = orderHub.newOrder(trolley.getProducts(), customerName);
                trolley.clear();
                trolleyContentsText ="";
                searchResult = null;
                searchResultProductText ="Thank you for shopping with us.";
                closeRemoveProductNotifier(); // a previous removal message is no longer relevant
                receiptContentsText = String.format(
                        "Order_ID: %s\nCustomer: %s\nOrdered_Date_Time: %s\n%s",
                        theOrder.getOrderId(),
                        theOrder.getCustomerName(),
                        theOrder.getOrderedDateTime(),
                        ProductListFormatter.buildString(theOrder.getProductList())
                );
                System.out.println(receiptContentsText);
            }
            else{ // Some products have insufficient stock — build an error message to inform the customer
                StringBuilder errorMsg = new StringBuilder();
                for(Product p : insufficientProducts){
                    errorMsg.append("\u2022 "+ p.getProductId()).append(", ")
                            .append(p.getProductDescription()).append(" (Only ")
                            .append(p.getStockQuantity()).append(" available, ")
                            .append(p.getOrderedQuantity()).append(" requested)\n");
                }
                searchResult =null;

                // 1. Remove products with insufficient stock from the trolley,
                //    so the customer can check out the rest or re-add up to the available quantity.
                for (Product p : insufficientProducts) {
                    trolley.removeProduct(p.getProductId());
                }
                trolleyContentsText = trolley.isEmpty()
                        ? "Your trolley is empty"
                        : ProductListFormatter.buildString(trolley.getProducts());

                // 2. Notify the customer in a separate message window (if one is available)
                String removalMsg = "The following products were removed from your trolley " +
                        "due to insufficient stock:\n" + errorMsg;
                if (removeProductNotifier != null) {
                    removeProductNotifier.showRemovalMsg(removalMsg);
                    searchResultProductText = "Some products were removed from your trolley (insufficient stock).";
                } else {
                    searchResultProductText = removalMsg; // fallback when no notifier window is wired up
                }
                System.out.println("stock is not enough");
            }
        }
        else{
            trolleyContentsText = "Your trolley is empty";
            System.out.println("Your trolley is empty");
        }
        updateView();
    }

    /**
     * Groups products by their productId to optimize database queries and updates.
     * By grouping products, we can check the stock for a given `productId` once, rather than repeatedly
     */
    private ArrayList<Product> groupProductsById(ArrayList<Product> proList) {
        Map<String, Product> grouped = new HashMap<>();
        for (Product p : proList) {
            String id = p.getProductId();
            if (grouped.containsKey(id)) {
                Product existing = grouped.get(id);
                existing.setOrderedQuantity(existing.getOrderedQuantity() + p.getOrderedQuantity());
            } else {
                // Make a shallow copy to avoid modifying the original
                grouped.put(id,new Product(p.getProductId(),p.getProductDescription(),
                        p.getProductImageName(),p.getUnitPrice(),p.getOrderedQuantity(),p.getStockQuantity()));
            }
        }
        return new ArrayList<>(grouped.values());
    }

    void cancel(){
        trolley.clear();
        trolleyContentsText ="";
        closeRemoveProductNotifier();
        updateView();
    }

    private void closeRemoveProductNotifier() {
        if (removeProductNotifier != null) {
            removeProductNotifier.closeNotifierWindow();
        }
    }

    // for test
    ArrayList<Product> getSearchMatches() {
        return searchMatches;
    }

    Product getSearchResult() {
        return searchResult;
    }

    String getSearchResultProductText() {
        return searchResultProductText;
    }

    String getTrolleyContentsText() {
        return trolleyContentsText;
    }
    void closeReceipt(){
        receiptContentsText ="";
    }

    /**
     * Shows the orders placed under the name in the "Your name" box, with their current status.
     * Called when the name changes and whenever an order is created or changes state.
     */
    public void loadCustomerOrders() {
        String name = cusView.getCustomerName();
        name = name == null ? "" : name.trim();
        cusView.showCustomerOrders(name, OrderHub.getOrderHub().getOrdersOfCustomer(name));
    }

    /** Keeps "Your orders" up to date: OrderHub tells this model whenever any order changes. */
    public void watchOrders() {
        OrderHub.getOrderHub().addOrderChangeListener(() -> cusView.runOnUiThread(this::loadCustomerOrders));
    }

    void updateView() {
        if(searchResult != null){
            searchResultImageName = searchResult.getProductImageName();
            String relativeImageUrl = StorageLocation.imageFolder + searchResultImageName; //relative file path, eg images/0001.jpg
            // Get the full absolute path to the image
            Path imageFullPath = Paths.get(relativeImageUrl).toAbsolutePath();
            searchResultImageName = imageFullPath.toUri().toString(); //get the image full Uri then convert to String
            System.out.println("Image absolute path: " + imageFullPath); // Debugging to ensure path is correct
        }
        else{
            searchResultImageName = "imageHolder.jpg";
        }
        cusView.update(searchResultImageName, searchResultProductText,
                new ArrayList<>(trolley.getProducts()), String.format("Total: £%.2f", getTrolleyTotal()),
                receiptContentsText);
        cusView.showSearchMatches(searchMatches);
    }
     // extra notes:
     //Path.toUri(): Converts a Path object (a file or a directory path) to a URI object.
     //File.toURI(): Converts a File object (a file on the filesystem) to a URI object

    //for test
    public Trolley getTrolley() {
        return trolley;
    }
}
