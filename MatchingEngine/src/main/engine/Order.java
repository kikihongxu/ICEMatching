package engine;

public class Order {
    final String id;
    final String product;
    final Side side;
    long price;
    long timeStamp;

    public Order(String id,
                 String product,
                 Side side,
                 long price,
                 long timeStamp){
        this.id = id;
        this.product = product;
        this.side = side;
        this.price = price;
        this.timeStamp = timeStamp;
    }
}


class OrderNode{
    Order order;

    OrderNode prev;
    OrderNode next;

    public OrderNode(Order order){
        this.order = order;
        prev = null;
        next = null;
    }
}
