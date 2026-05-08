package engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderNodeListTest {
    private OrderNodeList list;
    private Order order1, order2, order3, order4;
    private OrderNode node1, node2, node3, node4;

    @BeforeEach
    void setUp() {
        list = new OrderNodeList();
        order1 = new Order("101", "GOOG", Side.BID, 100, 1L);
        order2 = new Order("102", "GOOG", Side.BID, 100, 2L);
        order3 = new Order("103", "GOOG", Side.BID, 100, 3L);
        order4 = new Order("104", "GOOG", Side.BID, 100, 4L);

        node1 = new OrderNode(order1);
        node2 = new OrderNode(order2);
        node3 = new OrderNode(order3);
        node4 = new OrderNode(order4);

    }

    @Test
    void testEmptyList() {
        assertTrue(list.isEmpty(), "A new created list should be empty.");
        assertNull(list.getFirstOrder(), "The first order from an empty list should return null.");
    }

    @Test
    void testAddForFIFO() {
        list.add(node1);
        list.add(node2);
        list.add(node3);
        list.add(node4);

        assertFalse(list.isEmpty());
        // Verify time priority: node1, which entered first, must be First
        assertEquals("101", list.getFirstOrder().id, "FIFO time priority principle.");
    }

    @Test
    void testRemoveOnlyNode() {
        list.add(node1);
        list.remove(node1);

        assertTrue(list.isEmpty(), "The list should be empty after removing the only one node.");
        assertNull(list.getFirstOrder());
    }

    @Test
    void testRemoveHeadNode() {
        list.add(node1);
        list.add(node2);
        list.add(node3);
        list.add(node4);

        // Remove the head node
        list.remove(node1);
        list.remove(node2);
        list.remove(node3);
        assertEquals("104", list.getFirstOrder().id,
                "The second node should become the new head after the head is removed.");
    }

    @Test
    void testRemoveMiddleNode() {
        list.add(node1);
        list.add(node2);
        list.add(node3);

        // Remove a middle node
        list.remove(node2);

        // The head is still 1
        assertEquals("101", list.getFirstOrder().id);

        // After removing the head, the next one must be 3
        list.remove(node1);
        assertEquals("103", list.getFirstOrder().id,
                "The previous and next nodes must be correctly connected after a middle node is removed.");
    }

    @Test
    void testRemoveTailNode() {
        list.add(node1);
        list.add(node2);

        // Remove the tail node
        list.remove(node2);
        assertEquals("101", list.getFirstOrder().id);

        // Add new nodes again to verify the tail pointer is correct
        list.add(node3);
        list.add(node4);

        list.remove(node1);
        list.remove(node3);

        assertEquals("104", list.getFirstOrder().id, "The new added nodes must be properly linked.");
    }
}