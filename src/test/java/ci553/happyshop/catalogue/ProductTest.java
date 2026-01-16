package ci553.happyshop.catalogue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ProductTest {

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product(
                "0001",
                "Organic Milk",
                "0001.jpg",
                1.50,
                100
        );
    }

    //Normal case: Constructor correctly initialises all fields.
    @Test
    void testConstructorAndGetters() {
        assertEquals("0001", product.getProductId());
        assertEquals("Organic Milk", product.getProductDescription());
        assertEquals("0001.jpg", product.getProductImageName());
        assertEquals(1.50, product.getUnitPrice());
        assertEquals(100, product.getStockQuantity());
    }

    // Default behaviour: orderedQuantity should default to 1.
    @Test
    void testDefaultOrderedQuantity() {
        assertEquals(1, product.getOrderedQuantity());
    }

    //Normal case: setOrderedQuantity updates the value correctly.
    @Test
    void testSetOrderedQuantity() {
        product.setOrderedQuantity(3);
        assertEquals(3, product.getOrderedQuantity());
    }

    // Integration-style unit test: compareTo should sort by product ID.
    @Test
    void testCompareToByProductId() {
        Product other =
                new Product("0002", "Bread", "0002.jpg", 1.20, 50);

        assertTrue(product.compareTo(other) < 0);
    }
}
