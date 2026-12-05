package ci553.happyshop.catalogue;

import java.util.Collections;

/**
 * A Trolley that keeps its contents organised.
 *
 * Behaviour (overrides {@link Trolley#addProduct(Product)}):
 * 1. Merges products with the same product ID by combining their ordered quantities,
 *    so each product ID appears in the trolley at most once.
 * 2. Keeps the products sorted by product ID (ascending), using Product.compareTo().
 *
 * Products are copied when they are first added, so later changes to the caller's
 * Product object (e.g. the current search result) never alter the trolley contents.
 *
 * Implements "Approach 3" from the TODO in Trolley: the original Trolley class is
 * left unchanged in behaviour, and the organised behaviour is selected by
 * CustomerModel's factory method createTrolley() (see OrganizedCustomerModel).
 */
public class OrganizedTrolley extends Trolley {

    @Override
    public void addProduct(Product product) {
        if (product == null) {
            return;
        }
        Product existing = findProduct(product.getProductId());
        if (existing != null) {
            // Merge: same product already in trolley, so combine the quantities
            existing.setOrderedQuantity(existing.getOrderedQuantity() + product.getOrderedQuantity());
        } else {
            // New product: store a copy to avoid sharing state with the caller
            getProducts().add(new Product(product.getProductId(), product.getProductDescription(),
                    product.getProductImageName(), product.getUnitPrice(),
                    product.getOrderedQuantity(), product.getStockQuantity()));
            Collections.sort(getProducts()); // sort by product ID
        }
    }
}
