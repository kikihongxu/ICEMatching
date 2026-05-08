package engine;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatchingEngine{
    public static final long PRICE_MULTIPLIER = 100L;

    private final Map<String,OrderBook> orderBookMap;
    private long timeStamp = 0;
    private final RingBuffer ringBuffer;
    private final ExecutorService executor;

    public MatchingEngine(int bufferSize){
        orderBookMap = new HashMap<>();
        timeStamp = 0;
        ringBuffer = new RingBuffer(bufferSize);
        executor = Executors.newSingleThreadExecutor( r -> {
            return new Thread(r,"Matching-Engine-Thread");
        });
    }

    // Public API (submit, update)
    public void submit(String id,
                       String product,
                       Side side,
                       double price){
        long priceLong = Math.round(price * PRICE_MULTIPLIER);
        submitInternal(id, product, side, priceLong);
    }

    private void submitInternal(String id,
                               String product,
                               Side side,
                               long price){
        long num = ringBuffer.claimWriteNum();
        Event event = ringBuffer.getEvent(num);

        event.type = EventType.SUBMIT;
        event.id = id;
        event.product = product;
        event.side = side;
        event.price = price;

        ringBuffer.publishNum(num);
    }

    public void update(String id, String product, double newPrice){
        long newPriceLong = Math.round(newPrice * PRICE_MULTIPLIER);
        updateInternal(id, product, newPriceLong);
    }

    private void updateInternal(String id, String product, long newPrice){

        long num = ringBuffer.claimWriteNum();
        Event event = ringBuffer.getEvent(num);

        event.type = EventType.UPDATE;
        event.id = id;
        event.product = product;
        event.newPrice = newPrice;

        ringBuffer.publishNum(num);
    }

    public void withdraw(String id, String product){
        long num = ringBuffer.claimWriteNum();
        Event event = ringBuffer.getEvent(num);

        event.type = EventType.WITHDRAW;
        event.id = id;
        event.product = product;

        ringBuffer.publishNum(num);
    }

    // Matching logic
    public void start(){
        // Single consumer thread
        executor.submit(new Task(ringBuffer));
    }

    private long getTimeStamp(){
        return timeStamp++;
    }

    private void matchOrder(Order order, OrderBook orderBook){
        if(order.side == Side.ASK){
            matchOrderAsk(order, orderBook);
        }
        else{
            matchOrderBid(order, orderBook);
        }
    }

    private void matchOrderAsk(Order ask, OrderBook orderBook){
        if (!orderBook.bidOrders.isEmpty()){
            long highestPrice = orderBook.bidOrders.firstKey();
            if (ask.price <= highestPrice){
                OrderNodeList bidList = orderBook.bidOrders.get(highestPrice);
                Order bid = bidList.getFirstOrder();

                logging(bid, ask);

                orderBook.removeOrder(bid.id);
                return;
            }
        }
        orderBook.addOrder(ask);
    }

    private void matchOrderBid(Order bid, OrderBook orderBook){
        if(!orderBook.askOrders.isEmpty()){
            long lowestPrice = orderBook.askOrders.firstKey();
            if (bid.price >= lowestPrice){
                OrderNodeList askList = orderBook.askOrders.get(lowestPrice);
                Order ask = askList.getFirstOrder();

                logging(bid, ask);

                orderBook.removeOrder(ask.id);
                return;
            }
        }

        orderBook.addOrder(bid);
    }

    private void logging(Order bid, Order ask){
        double bidPrice = (double) bid.price / PRICE_MULTIPLIER;
        double askPrice = (double) ask.price / PRICE_MULTIPLIER;

        System.out.printf(
                "Trade completed: Product = %s bidPrice = %.2f askPrice = %.2f bitTimeStamp = %d askTimeStamp = %d%n",
                bid.product, bidPrice, askPrice, bid.timeStamp, ask.timeStamp);
    }

    // Consumer task
    private class Task implements Runnable{
        RingBuffer ringBuffer;

        public Task(RingBuffer ringBuffer){
            this.ringBuffer = ringBuffer;
        }

        @Override
        public void run(){
            while(!Thread.currentThread().isInterrupted()){
                try{
                    Event event = ringBuffer.poll();
                    if (event == null){
                        continue;
                    }

                    if (event.type == EventType.SUBMIT){
                        executeSubmit(event);
                    }
                    else if (event.type == EventType.UPDATE){
                        executeUpdate(event);
                    }
                    else if (event.type == EventType.WITHDRAW){
                        executeWithdraw(event);
                    }
                }catch (Exception e){
                    System.out.println("There is an error in matching process");
                    e.printStackTrace();
                }
            }
        }

        private void executeSubmit(Event event) {
            Order order = new Order(event.id,
                    event.product, event.side,
                    event.price, getTimeStamp());

            OrderBook orderBook = orderBookMap.computeIfAbsent(
                    event.product, k->new OrderBook());

            matchOrder(order, orderBook);
        }

        private void executeUpdate(Event event){
            OrderBook orderBook = orderBookMap.get(event.product);
            if (orderBook == null){
                return;
            }

            Order order = orderBook.idToOrderNodeMap.get(event.id).order;
            if (order == null){
                return;
            }

            orderBook.removeOrder(order.id);

            order.price = event.newPrice;
            order.timeStamp = getTimeStamp();

            matchOrder(order, orderBook);
        }

        private void executeWithdraw(Event event){
            OrderBook  orderBook = orderBookMap.get(event.product);
            if (orderBook != null){
                Order order = orderBook.idToOrderNodeMap.get(event.id).order;
                if (order != null){
                    orderBook.removeOrder(order.id);
                }
            }
        }
    }
}
