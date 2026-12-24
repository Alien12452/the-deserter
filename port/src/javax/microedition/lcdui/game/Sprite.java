package javax.microedition.lcdui.game;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Frames cut from one image. Only mirroring is here, since the game never rotates. */
public class Sprite extends Layer {
    public static final int TRANS_NONE = 0;
    /** Upside down: mirrored and then turned by 180 degrees. */
    public static final int TRANS_MIRROR_ROT180 = 1;
    public static final int TRANS_MIRROR = 2;

    private Image image;
    private int frameWidth;
    private int frameHeight;
    private int frame;
    private int transform;

    public Sprite(Image image) {
        setImage(image, image.getWidth(), image.getHeight());
    }

    public void setImage(Image image, int frameWidth, int frameHeight) {
        if (frameWidth < 1 || frameHeight < 1 || image.getWidth() % frameWidth != 0
                || image.getHeight() % frameHeight != 0) {
            throw new IllegalArgumentException("Image does not divide into frames");
        }
        this.image = image;
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
        if (frame >= countFrames()) {
            frame = 0;
        }
    }

    private int countFrames() {
        return image.getWidth() / frameWidth * (image.getHeight() / frameHeight);
    }

    public void setFrame(int index) {
        if (index < 0 || index >= countFrames()) {
            throw new IndexOutOfBoundsException(index);
        }
        frame = index;
    }

    /** On a phone this can also move the sprite, but the game always puts it back. */
    public void setTransform(int transform) {
        if (transform < TRANS_NONE || transform > TRANS_MIRROR) {
            throw new IllegalArgumentException("Unsupported transform " + transform);
        }
        this.transform = transform;
    }

    /** The game never checks for collisions. */
    public void defineCollisionRectangle(int x, int y, int width, int height) {
    }

    public void paint(Graphics g) {
        if (isVisible()) {
            int columns = image.getWidth() / frameWidth;
            g.drawFrame(image, frame % columns * frameWidth, frame / columns * frameHeight, frameWidth, frameHeight,
                    getX(), getY(), transform == TRANS_MIRROR, transform == TRANS_MIRROR_ROT180);
        }
    }
}
