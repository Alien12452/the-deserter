import java.io.IOException;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.GameCanvas;

/** Placeholder for c.class: only what the decompiled classes call. */
public class GameScreen extends GameCanvas {
    public GameScreen(DeserterMidlet midlet) throws IOException { super(false); }
    public void drawPacked(Graphics g, byte[] pixels, boolean packed, int w, int h, int[] palette,
            int x, int y, boolean flipX, boolean flipY, int left, int top, int right, int bottom) {}
    public void drawPackedScaled(Graphics g, byte[] pixels, boolean packed, int w, int h, int[] palette,
            int x, int y, int dw, int dh, boolean flipX, boolean flipY, int left, int top, int right, int bottom) {}
    public Image loadImage(int id) throws IOException { return null; }
    public boolean[] getSettings() { return null; }
    public void setSettings(boolean[] settings) {}
    public void show(Displayable displayable) {}
    public void prepare() {}
    public void start() {}
    public void stop() {}
    public void release() {}
    public void showNotify() {}
    public void hideNotify() {}
}
