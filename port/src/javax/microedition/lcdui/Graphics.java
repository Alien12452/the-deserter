package javax.microedition.lcdui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** The MIDP drawing calls that the game uses, on top of Java2D. */
public class Graphics {
    public static final int HCENTER = 1;
    public static final int VCENTER = 2;
    public static final int LEFT = 4;
    public static final int RIGHT = 8;
    public static final int TOP = 16;
    public static final int BOTTOM = 32;

    private final Graphics2D g;
    private int clipX;
    private int clipY;
    private int clipWidth;
    private int clipHeight;

    Graphics(BufferedImage target) {
        g = target.createGraphics();
        setClip(0, 0, target.getWidth(), target.getHeight());
        setColor(0);
    }

    void dispose() {
        g.dispose();
    }

    /** The game reads the translation but never sets one. */
    public int getTranslateX() {
        return 0;
    }

    public int getTranslateY() {
        return 0;
    }

    public void setClip(int x, int y, int width, int height) {
        clipX = x;
        clipY = y;
        clipWidth = Math.max(0, width);
        clipHeight = Math.max(0, height);
        g.setClip(clipX, clipY, clipWidth, clipHeight);
    }

    /** Make the clip area smaller: only what is in both stays. */
    public void clipRect(int x, int y, int width, int height) {
        int left = Math.max(clipX, x);
        int top = Math.max(clipY, y);
        int right = Math.min(clipX + clipWidth, x + width);
        int bottom = Math.min(clipY + clipHeight, y + height);
        setClip(left, top, right - left, bottom - top);
    }

    public int getClipX() {
        return clipX;
    }

    public int getClipY() {
        return clipY;
    }

    public int getClipWidth() {
        return clipWidth;
    }

    public int getClipHeight() {
        return clipHeight;
    }

    public void setColor(int rgb) {
        g.setColor(new Color(rgb & 0xFFFFFF));
    }

    public void setColor(int red, int green, int blue) {
        g.setColor(new Color(red, green, blue));
    }

    public void drawLine(int x1, int y1, int x2, int y2) {
        g.drawLine(x1, y1, x2, y2);
    }

    public void drawRect(int x, int y, int width, int height) {
        g.drawRect(x, y, width, height);
    }

    public void fillRect(int x, int y, int width, int height) {
        g.fillRect(x, y, width, height);
    }

    /** The anchor says which point of the image is at x, y; 0 means the top left corner. */
    public void drawImage(Image image, int x, int y, int anchor) {
        if ((anchor & HCENTER) != 0) {
            x -= image.getWidth() / 2;
        } else if ((anchor & RIGHT) != 0) {
            x -= image.getWidth();
        }
        if ((anchor & VCENTER) != 0) {
            y -= image.getHeight() / 2;
        } else if ((anchor & BOTTOM) != 0) {
            y -= image.getHeight();
        }
        g.drawImage(image.pixels, x, y, null);
    }

    public void drawRGB(int[] data, int offset, int scanLength, int x, int y, int width, int height,
            boolean processAlpha) {
        BufferedImage image = new BufferedImage(width, height,
                processAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, width, height, data, offset, scanLength);
        g.drawImage(image, x, y, null);
    }

    /** Draw one frame of a strip, mirrored if asked; used by Sprite. */
    public void drawFrame(Image image, int frameX, int frameY, int width, int height, int x, int y,
            boolean flipX, boolean flipY) {
        int left = flipX ? frameX + width : frameX;
        int right = flipX ? frameX : frameX + width;
        int top = flipY ? frameY + height : frameY;
        int bottom = flipY ? frameY : frameY + height;
        g.drawImage(image.pixels, x, y, x + width, y + height, left, top, right, bottom, null);
    }
}
