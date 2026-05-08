package engine;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public class OrderBook {
    TreeMap<Long, OrderNodeList> bidOrders;
    TreeMap<Long,OrderNodeList> askOrders;
    Map<String, OrderNode> idToOrderNodeMap;

    public OrderBook(){
        bidOrders = new TreeMap<>(Comparator.reverseOrder());
        askOrders =  new TreeMap<>();
        idToOrderNodeMap = new HashMap<>();
    }

    public void addOrder(Order order){
        OrderNode node = new OrderNode(order);
        idToOrderNodeMap.put(order.id, node);

        TreeMap<Long, OrderNodeList> orders =
                order.side == Side.ASK ? askOrders : bidOrders;

        orders.computeIfAbsent(
                order.price, k-> new OrderNodeList()).add(node);
    }

    public void removeOrder(String id){
        OrderNode node = idToOrderNodeMap.remove(id);
        if (node != null){
            Order order = node.order;
            TreeMap<Long, OrderNodeList> orders =
                    order.side == Side.ASK ? askOrders : bidOrders;

            OrderNodeList list = orders.get(order.price);
            if (list != null){
                list.remove(node);

                if (list.isEmpty()){
                    orders.remove(order.price);
                }
            }
        }
    }
}

class OrderNodeList{
    private final OrderNode head;
    private final OrderNode tail;

    public OrderNodeList(){
        head = new OrderNode(null);
        tail = new OrderNode(null);
        head.next = tail;
        tail.prev = head;
    }

    public void add(OrderNode node){
        OrderNode last = tail.prev;

        last.next = node;
        node.prev = last;

        node.next = tail;
        tail.prev = node;
    }

    public Order getFirstOrder(){
        if (isEmpty()){
            return null;
        }
        return head.next.order;
    }

    public void remove(OrderNode order){
        OrderNode prevNode = order.prev;
        OrderNode nextNode = order.next;

        prevNode.next = nextNode;
        nextNode.prev = prevNode;

        order.prev = null;
        order.next = null;
    }

    public boolean isEmpty(){
        return head.next == tail;
    }
}



