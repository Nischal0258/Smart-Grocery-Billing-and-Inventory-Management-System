import java.util.LinkedList;
import java.util.Queue;

/**
 * Minimal standalone demo of the Producer-Consumer problem using wait() and notify().
 */
public class ProducerConsumerDemo {

    static class SharedBuffer {
        private final Queue<Integer> queue = new LinkedList<>();
        private final int capacity;

        SharedBuffer(int capacity) {
            this.capacity = capacity;
        }

        public synchronized void produce(int item) throws InterruptedException {
            while (queue.size() == capacity) {
                System.out.println("Buffer FULL  -> Producer waiting...");
                wait();
            }
            queue.add(item);
            System.out.println("Produced: " + item + " (buffer size = " + queue.size() + ")");
            notifyAll();
        }

        public synchronized int consume() throws InterruptedException {
            while (queue.isEmpty()) {
                System.out.println("Buffer EMPTY -> Consumer waiting...");
                wait();
            }
            int item = queue.remove();
            System.out.println("Consumed: " + item + " (buffer size = " + queue.size() + ")");
            notifyAll();
            return item;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        SharedBuffer buffer = new SharedBuffer(3);

        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    buffer.produce(i);
                    Thread.sleep(60);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        Thread consumer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    buffer.consume();
                    Thread.sleep(140);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
        System.out.println("Done: All 5 items produced and consumed safely.");
    }
}
