package engine;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ExecutorService;

import static org.junit.jupiter.api.Assertions.*;

public class MatchingEngineTest {
    private MatchingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new MatchingEngine(1024);
        engine.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        Field executorField = MatchingEngine.class.getDeclaredField("executor");
        executorField.setAccessible(true);
        ExecutorService executor = (ExecutorService) executorField.get(engine);
        executor.shutdownNow();
    }

    private OrderBook getOrderBook(String product) throws Exception {
        Field field = MatchingEngine.class.getDeclaredField("orderBookMap");
        field.setAccessible(true);

        Map<String, OrderBook> orderBookMap;
        orderBookMap = (Map<String, OrderBook>) field.get(engine);

        return orderBookMap.get(product);
    }

    @Test
    void testSubmitOrderGoesToRestingBook() throws Exception {
        // Submit bid 150.00
        engine.submit("101", "GOOG", Side.BID, 155.00);
        Thread.sleep(50);

        OrderBook book = getOrderBook("GOOG");

        assertNotNull(book);
        assertFalse(book.bidOrders.isEmpty());

        // Internal price: 15000L
        assertEquals(
                "101", book.bidOrders.get(15500L).getFirstOrder().id);
    }

    @Test
    void testMatchingAskBid() throws Exception {
        engine.submit("101", "GOOG", Side.BID, 155.00);
        Thread.sleep(50);

        engine.submit("102", "GOOG", Side.ASK, 155.00);
        Thread.sleep(50);

        OrderBook book = getOrderBook("GOOG");

        assertTrue(book.bidOrders.isEmpty());
        assertTrue(book.askOrders.isEmpty());
        assertNull(book.idToOrderNodeMap.get("101"));
    }

    @Test
    void testWithdrawOrder() throws Exception {
        engine.submit("101", "GOOG", Side.BID, 155.00);

        Thread.sleep(50);

        OrderBook book = getOrderBook("GOOG");

        assertTrue(book.bidOrders.containsKey(15500L));

        engine.withdraw("101", "GOOG");

        Thread.sleep(50);

        assertFalse(book.bidOrders.containsKey(15500L));
        assertNull(book.idToOrderNodeMap.get("101"));
    }

    @Test
    void testTimePriorityWithSamePrice() throws Exception {
        // bid1 submit
        engine.submit("101", "GOOG", Side.BID, 155.00);
        Thread.sleep(50);
        // bid2 submit
        engine.submit("102", "GOOG", Side.BID, 155.00);
        Thread.sleep(50);

        // ask submit
        engine.submit("103", "GOOG", Side.ASK, 155.00);
        Thread.sleep(50);

        OrderBook book = getOrderBook("GOOG");

        // bid 101 should match
        assertNull(book.idToOrderNodeMap.get("101"));

        // bid 102 should not match and is still
        assertNotNull(book.idToOrderNodeMap.get("102"));
    }

    @Test
    void testOrderWithPriceChanged() throws Exception{
        engine.submit("101", "GOOG", Side.ASK, 155.00);
        Thread.sleep(50);
        OrderBook book = getOrderBook("GOOG");
        long oldTimestamp =
                book.idToOrderNodeMap
                        .get("101")
                        .order
                        .timeStamp;
        engine.update("101", "GOOG", 100.00);
        Thread.sleep(50);
        assertTrue(book.askOrders.containsKey(10000L));
        assertFalse(book.askOrders.containsKey(15500L));

        Order updatedOrder =
                book.idToOrderNodeMap
                        .get("101")
                        .order;

        assertEquals(10000L, updatedOrder.price);
        assertTrue(updatedOrder.timeStamp > oldTimestamp);
    }

    @Test
    void testUpdateOrderImmediatelyMatch() throws Exception {
        engine.submit("101", "GOOG", Side.BID, 100.00);
        engine.submit("102", "GOOG", Side.ASK, 155.00);
        Thread.sleep(50);

        OrderBook book = getOrderBook("GOOG");

        assertFalse(book.bidOrders.isEmpty());
        assertFalse(book.askOrders.isEmpty());

        engine.update("102", "GOOG", 100.00);

        Thread.sleep(50);

        assertTrue(book.bidOrders.isEmpty());
        assertTrue(book.askOrders.isEmpty());
    }

    @Test
    void testConcurrentProducers() throws Exception {
        int TaskNum = 5;
        int ordersNum = 50;

        Runnable task = () -> {
            for (int i = 0; i < ordersNum; i++) {
                String orderId =
                        Thread.currentThread().getName() + "-10" + i;

                engine.submit(
                        orderId,
                        "GOOG",
                        Side.BID,
                        100.00
                );
            }
        };

        Thread[] producers = new Thread[TaskNum];

        for (int i = 0; i < TaskNum; i++) {
            producers[i] = new Thread(task, "producer-" + i);
            producers[i].start();
        }

        for (Thread t : producers) {
            t.join();
        }

        Thread.sleep(1000);

        OrderBook book = getOrderBook("GOOG");

        assertNotNull(book);

        // All the orders should be in 10000L price list
        assertTrue(book.bidOrders.containsKey(10000L));

        OrderNodeList list =
                book.bidOrders.get(10000L);

        // No orders missed
        assertEquals(
                ordersNum * TaskNum,
                book.idToOrderNodeMap.size()
        );
        //OrderNodeList is not empty
        assertNotNull(list.getFirstOrder());
    }
}
