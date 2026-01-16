package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class CustomerModelTest {

    private CustomerModel customerModel;

    @BeforeEach
    void setUp() {
        customerModel = new CustomerModel("testClient");
    }

    //Error Guessing: Adding to trolley without searching first should do nothing.
    @Test
    void testAddToTrolley_withoutSearch_notAdded() {
        customerModel.addToTrolley();

        assertTrue(customerModel.getTrolley().isEmpty());
    }

    //Equivalence Partitioning: product exists but stock = 0 (invalid case).
    @Test
    void testAddToTrolley_outOfStock_notAdded() throws Exception {
        Product outOfStockProduct =
                new Product("9999", "Test Product", "test.jpg", 10.0, 0);

        // Simulate a searched product using reflection (test-only)
        var field = CustomerModel.class.getDeclaredField("theProduct");
        field.setAccessible(true);
        field.set(customerModel, outOfStockProduct);

        customerModel.addToTrolley();

        assertTrue(customerModel.getTrolley().isEmpty());
    }

    //Boundary Case: Cancel should clear the trolley.
    @Test
    void testCancel_emptiesTrolley() throws Exception {
        Product p =
                new Product("0001", "Milk", "milk.jpg", 1.50, 10);

        var field = CustomerModel.class.getDeclaredField("theProduct");
        field.setAccessible(true);
        field.set(customerModel, p);

        customerModel.addToTrolley();
        assertFalse(customerModel.getTrolley().isEmpty());

        customerModel.cancel();
        assertTrue(customerModel.getTrolley().isEmpty());
    }
}
