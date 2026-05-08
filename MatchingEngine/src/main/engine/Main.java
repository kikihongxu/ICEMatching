//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
//


import engine.MatchingEngine;
import engine.Side;

void main() throws InterruptedException {
    MatchingEngine engine = new MatchingEngine(1024);
    engine.start();
    try{

        Thread t1 = new Thread(() -> {
            engine.submit("101", "GOOG", Side.BID, 100);
            engine.submit("102", "GOOG", Side.ASK, 101);
        });

        Thread t2 = new Thread(() -> {
            engine.submit("103", "GOOG", Side.ASK, 100);
        });

        t1.start();
        t2.start();

        Thread.sleep(100);

        engine.submit("104", "GOOG", Side.BID, 99);
        engine.update("104","GOOG", 101);

        engine.submit("105", "NVDA", Side.BID, 30000);
        engine.withdraw("105", "NVDA");
    }catch (Exception e){
        e.printStackTrace();
    }
}
