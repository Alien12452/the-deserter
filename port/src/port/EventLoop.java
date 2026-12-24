package port;

import java.util.concurrent.LinkedBlockingQueue;

/**
 * The thread that calls into the game: keys, commands and painting, one at a time.
 * A phone promises this order, and the game relies on it. It is not the thread of the
 * window, because some of these calls sleep or wait for others.
 */
public final class EventLoop {
    private static final LinkedBlockingQueue<Runnable> QUEUE = new LinkedBlockingQueue<>();
    private static final Thread THREAD = new Thread(EventLoop::loop, "event-loop");

    static {
        THREAD.setDaemon(true);
        THREAD.start();
    }

    private EventLoop() {
    }

    private static void loop() {
        while (true) {
            try {
                QUEUE.take().run();
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException | Error e) {
                e.printStackTrace();
            }
        }
    }

    public static void post(Runnable task) {
        QUEUE.add(task);
    }

    /** Run something and wait for it. */
    public static void run(Runnable task) {
        if (Thread.currentThread() == THREAD) {
            task.run();
            return;
        }
        Thread caller = Thread.currentThread();
        var done = new java.util.concurrent.CountDownLatch(1);
        post(() -> {
            try {
                task.run();
            } finally {
                done.countDown();
            }
        });
        try {
            done.await();
        } catch (InterruptedException e) {
            caller.interrupt();
        }
    }
}
