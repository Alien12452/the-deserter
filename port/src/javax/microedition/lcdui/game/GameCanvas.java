package javax.microedition.lcdui.game;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;

/** Version 1.7.3 draws in paint like with any canvas; the others draw when they like, and then flush. */
public abstract class GameCanvas extends Canvas {
    protected GameCanvas(boolean suppressKeyEvents) {
    }

    protected Graphics getGraphics() {
        return createGraphics();
    }

    public void flushGraphics() {
        showFrame();
    }

    /** What was drawn is kept, so there is nothing to do. */
    @Override
    public void paint(Graphics g) {
    }
}
