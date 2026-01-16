package ci553.happyshop.catalogue;

import ci553.happyshop.orderManagement.OrderState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

public class OrderTest {

    private Order order;
    private ArrayList<Product> products;

    @BeforeEach
    void setUp() {
        products = new ArrayList<>();
        products.add(new Product("0001", "Milk", "0001.jpg", 1.50, 10));
        products.add(new Product("0002", "Bread", "0002.jpg", 1.20, 20));

        order = new Order(
                10,
                OrderState.Ordered,
                "2025-05-03 16:52:24",
                products
        );
    }

    //Integration test: Constructor correctly initialises order fields.
    @Test
    void testConstructorAndGetters() {
        assertEquals(10, order.getOrderId());
        assertEquals(OrderState.Ordered, order.getState());
        assertEquals("2025-05-03 16:52:24", order.getOrderedDateTime());
        assertEquals(2, order.getProductList().size());
    }

    //Integration test: orderDetails() contains key order information.
    @Test
    void testOrderDetailsContainsCoreInfo() {
        String details = order.orderDetails();

        assertTrue(details.contains("Order ID: 10"));
        assertTrue(details.contains("State: Ordered"));
        assertTrue(details.contains("0001"));
        assertTrue(details.contains("0002"));
    }
}
