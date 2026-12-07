package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.OrganizedTrolley;
import ci553.happyshop.catalogue.Trolley;
import ci553.happyshop.storageAccess.DatabaseRW;

/**
 * A CustomerModel whose trolley merges duplicate products and keeps them sorted by product ID.
 *
 * Factory Method pattern: CustomerModel creates its trolley via createTrolley();
 * this subclass overrides it to supply an OrganizedTrolley. The system chooses which
 * model to use in Main / CustomerClient, and both models can coexist.
 */
public class OrganizedCustomerModel extends CustomerModel {

    public OrganizedCustomerModel(DatabaseRW databaseRW) {
        super(databaseRW);
    }

    @Override
    protected Trolley createTrolley() {
        return new OrganizedTrolley();
    }
}
