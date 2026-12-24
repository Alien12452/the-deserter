package javax.microedition.lcdui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicBoolean;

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

    /** What the game draws on. It keeps its contents, since the game often redraws only a part. */
    private final BufferedImage back = new BufferedImage(View.WIDTH, View.HEIGHT, BufferedImage.TYPE_INT_RGB);
    /** The last finished frame, which is what the window shows. */
    private final BufferedImage front = new BufferedImage(View.WIDTH, View.HEIGHT, BufferedImage.TYPE_INT_RGB);
    private final AtomicBoolean dirty = new AtomicBoolean();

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

    /** Wait until the last repaint is done. */
    public void serviceRepaints() {
        if (dirty.get() && isShown()) {
            EventLoop.run(this::paintIfNeeded);
        }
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
        synchronized (front) {
            Graphics2D copy = front.createGraphics();
            copy.drawImage(back, 0, 0, null);
            copy.dispose();
        }
        View.refresh();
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
