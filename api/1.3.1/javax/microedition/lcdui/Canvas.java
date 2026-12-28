package javax.microedition.lcdui;

/**
 * The public part of the MIDP class, for compiling versions 1.3.1 and 1.1.8 and the 128x128
 * and Nokia builds of 1.1.3 only.
 *
 * GameScreen.getWidth of those versions refers to Canvas.getWidth. In the MIDP 2.0 API of the
 * Wireless Toolkit only Displayable has that method, so the original was compiled with the
 * API classes of some other phone SDK. This class only has to declare the method; nothing
 * of it is packaged or run.
 */
public abstract class Canvas extends Displayable {
    public static final int UP = 1;
    public static final int DOWN = 6;
    public static final int LEFT = 2;
    public static final int RIGHT = 5;
    public static final int FIRE = 8;
    public static final int GAME_A = 9;
    public static final int GAME_B = 10;
    public static final int GAME_C = 11;
    public static final int GAME_D = 12;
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

    protected Canvas() {
    }

    // The method that makes the difference
    public native int getWidth();

    public native int getHeight();

    public native boolean isDoubleBuffered();

    public native boolean hasPointerEvents();

    public native boolean hasPointerMotionEvents();

    public native boolean hasRepeatEvents();

    public native int getKeyCode(int gameAction);

    public native String getKeyName(int keyCode);

    public native int getGameAction(int keyCode);

    public native void setFullScreenMode(boolean on);

    protected native void keyPressed(int keyCode);

    protected native void keyRepeated(int keyCode);

    protected native void keyReleased(int keyCode);

    protected native void pointerPressed(int x, int y);

    protected native void pointerReleased(int x, int y);

    protected native void pointerDragged(int x, int y);

    public final native void repaint(int x, int y, int width, int height);

    public final native void repaint();

    public final native void serviceRepaints();

    protected native void showNotify();

    protected native void hideNotify();

    protected abstract void paint(Graphics g);

    protected native void sizeChanged(int width, int height);
}
