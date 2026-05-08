package engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderBookTest {
    private OrderBook orderBook;

    @BeforeEach
    void setUp() {
        orderBook = new OrderBook();
    }

    @Test
    void testBidPriceDescending() {
        // Bid orders---Highest price first
        orderBook.addOrder(new Order("101", "GOOG", Side.BID, 100, 1L));
        orderBook.addOrder(new Order("102", "GOOG", Side.BID, 105, 2L)); // 价格更高

        assertEquals(105, orderBook.bidOrders.firstKey(), "Bid orders should be descending.");
    }

    @Test
    void testAskPriceAscending() {
        // Ask orders ---Lowest price first
        orderBook.addOrder(new Order("101", "GOOG", Side.ASK, 100, 1L));
        orderBook.addOrder(new Order("102", "GOOG", Side.ASK, 105, 2L));

        assertEquals(100, orderBook.askOrders.firstKey(), "Ask orders should be ascending.");
    }

    @Test
    void testMultipleOrdersAtSamePriceLevel() {
        orderBook.addOrder(new Order("101", "GOOG", Side.BID, 100, 1L));
        orderBook.addOrder(new Order("102", "GOOG", Side.BID, 100, 2L));

        // Remove the first one
        orderBook.removeOrder("101");

        // Order 102 is there
        assertTrue(orderBook.bidOrders.containsKey(100L));
        assertEquals("102", orderBook.bidOrders.get(100L).getFirstOrder().id);
    }

    @Test
    void testRemoveNonExistingOrder() {
        // Attempt to delete a non-existing order, the system should not throw NullPointerException
        assertDoesNotThrow(() -> orderBook.removeOrder("123"),
                "Without throwing exceptions after deleting a non-existing order.");
    }

}