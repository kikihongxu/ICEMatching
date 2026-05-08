package engine;

import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;

public class RingBuffer {
    private final int size;
    private final Event[] buffer;
    private final AtomicIntegerArray completedArray;
    private final AtomicLong nextWriteNum = new AtomicLong(0);
    private final AtomicLong publishedWriteNum = new AtomicLong(-1);
    private final AtomicLong readNum = new AtomicLong(0);

    public RingBuffer(int size){
        this.size = size;
        buffer = new Event[size];
        completedArray = new AtomicIntegerArray(size);

        for (int i = 0; i < size; i++){
            buffer[i] = new Event();
            completedArray.set(i, 0);
        }
    }

    public long claimWriteNum() {
        return nextWriteNum.getAndIncrement();
    }

    public Event getEvent(long num){
        int index = (int) (num % size);
        return buffer[index];
    }

    public void publishNum(long num){
        int index = (int) (num % size);
        completedArray.set(index, 1);

        while(true){
            long currNum = publishedWriteNum.get();
            long nextNum = currNum + 1;
            int nextIndex = (int)(nextNum % size);

            if (completedArray.get(nextIndex) == 0){
                break;
            }

            if (publishedWriteNum.compareAndSet(currNum, nextNum)){
                completedArray.set(nextIndex, 0);
            }
        }
    }

    public Event poll(){
        if (readNum.get() <= publishedWriteNum.get()){
            int index = (int) (readNum.get() % size);
            Event event = buffer[index];
            readNum.getAndIncrement();
            return event;
        }
        return null;
    }
}
