package ci553.happyshop.client.customer;

public class CustomerController {
    public CustomerModel cusModel;

    public void doAction(String action) {
        switch (action) {
            case "Search":
                cusModel.search();
                break;
            case "Add to Trolley":
                cusModel.addToTrolley();
                break;
            case "Cancel":
                cusModel.cancel();
                break;
            case "Check Out":
                cusModel.checkOut();
                break;
            case "OK & Close":
                cusModel.closeReceipt();
                break;
            case "Remove Selected":
                cusModel.removeSelectedFromTrolley();
                break;
        }
    }

    // Called when the customer types or changes their name: shows their orders
    public void customerNameChanged() {
        cusModel.loadCustomerOrders();
    }

    // Called when the customer picks one product from the keyword search results
    public void selectSearchMatch(ci553.happyshop.catalogue.Product product) {
        cusModel.selectSearchMatch(product);
    }

}
