package javax.microedition.lcdui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;

import port.EventLoop;
import port.View;

public abstract class Canvas extends Displayable {
    public static final int KEY_NUM0 = 48;
    public static final int KEY_NUM1 = 49;
    public static final int KEY_NUM2 = 50;
    public static final int KEY_NUM3 = 51;
    public static final int KEY_NUM4 = 52;
    public static final int KEY_NUM5 = 53;
    public static final int KEY_NUM6 = 54;
    public static final int KEY_NUM7 = 55;
    public static final int KEY_NUM8 = 56;
    public static final int KEY_NUM9 = 57;
    public static final int KEY_STAR = 42;
    public static final int KEY_POUND = 35;

    /** The shortest time between two frames, in nanoseconds: 60 per second. */
    private static final long FRAME_TIME = 1_000_000_000L / 60;

    /** What the game draws on. It keeps its contents, since the game often redraws only a part. */
    private final BufferedImage back = new BufferedImage(View.WIDTH, View.HEIGHT, BufferedImage.TYPE_INT_RGB);
    /** The last finished frame, which is what the window shows. */
    private final BufferedImage front = new BufferedImage(View.WIDTH, View.HEIGHT, BufferedImage.TYPE_INT_RGB);
    private final AtomicBoolean dirty = new AtomicBoolean();
    /** When the next frame may follow, in the time of System.nanoTime(). */
    private long nextFrame = System.nanoTime();

    protected abstract void paint(Graphics g);

    protected void keyPressed(int keyCode) {
    }

    protected void keyReleased(int keyCode) {
    }

    /** The game always has the whole window. */
    public void setFullScreenMode(boolean on) {
    }

    public void repaint() {
        dirty.set(true);
        EventLoop.post(this::paintIfNeeded);
    }

    /**
     * Wait until the last repaint is done, and until it is time for the next frame. The game
     * draws without a pause, since a phone was slow enough by itself; here that would be
     * thousands of frames per second, which keeps the graphics card busy for nothing.
     */
    public void serviceRepaints() {
        if (isShown()) {
            EventLoop.run(this::paintIfNeeded);
            waitForNextFrame();
        }
    }

    private synchronized void waitForNextFrame() {
        long wait = nextFrame - System.nanoTime();
        if (wait > 0) {
            LockSupport.parkNanos(wait);
        }
        // After a slow frame, go on from now instead of catching up
        nextFrame = Math.max(nextFrame + FRAME_TIME, System.nanoTime());
    }

    private void paintIfNeeded() {
        if (!isShown() || !dirty.getAndSet(false)) {
            return;
        }
        Graphics g = new Graphics(back);
        try {
            paint(g);
        } finally {
            g.dispose();
        }
        copyFrame();
    }

    private void copyFrame() {
        synchronized (front) {
            Graphics2D copy = front.createGraphics();
            copy.drawImage(back, 0, 0, null);
            copy.dispose();
        }
        View.refresh();
    }

    /** For GameCanvas: something to draw with outside of paint. */
    protected final Graphics createGraphics() {
        return new Graphics(back);
    }

    /** For GameCanvas: show what was drawn, and wait like serviceRepaints. */
    protected final void showFrame() {
        if (isShown()) {
            copyFrame();
        }
        waitForNextFrame();
    }

    /** Draw the last frame in the window. */
    public void drawFrame(Graphics2D g, int x, int y, int width, int height) {
        synchronized (front) {
            g.drawImage(front, x, y, width, height, null);
        }
    }

    @Override
    public void handleKey(int keyCode, boolean repeated) {
        // The game has no use for repeats: a phone reports them separately, and it ignores those
        if (!repeated) {
            keyPressed(keyCode);
        }
    }

    @Override
    public void handleKeyRelease(int keyCode) {
        keyReleased(keyCode);
    }
}
