import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/**
 * A sprite with timed animation sequences. Its frames come either from separate
 * Image strips or from raw palettized pixels stored in the sprite file itself.
 */
public class AnimatedSprite extends Sprite {
    static final int FILE_TYPE = 4096;

    int frame;
    int[] frameWidths;
    int[] frameHeights;
    /** Frames in each image; named like an array in GameScreen, see there. */
    int[] numbers;
    int offsetX;
    int offsetY;
    Image[] images;
    public int[] palette;
    public int[] originalPalette;
    public int[][] palettes;
    public byte[][] pixels;
    /** 8.8 fixed point; 256 is full size. */
    int scale = 256;
    boolean flipX;
    boolean flipY;
    /** True if frames are raw pixels instead of Images. */
    boolean rawPixels;
    public boolean sharedPalette;
    /** Per palette: true if it has at most 16 colours and pixels are packed two per byte. */
    public boolean[] packed;
    int collisionX;
    int collisionY;
    int collisionWidth;
    int collisionHeight;
    boolean[] looping = new boolean[0];
    boolean[][] stepFlipX;
    boolean[][] stepFlipY;
    byte[][] stepImage;
    short[][] stepDuration;
    short[][] stepOffsetX;
    short[][] stepOffsetY;
    short[][] stepFrame;
    int sequence;
    int step;
    int elapsed;

    void init() {
    }

    public void setSingleImage(Image image, int frameWidth, int frameHeight) {
        allocateImages(1);
        setImage(0, image, frameWidth, image.getWidth() / frameWidth, frameHeight);
    }

    // Removed from the shipped class as unused. Only the order in which it
    // touches the fields is known, from the constant pool.
    void copyImages(AnimatedSprite image) {
        images = image.images;
        frameWidths = image.frameWidths;
        frameHeights = image.frameHeights;
        numbers = image.numbers;
        if (image.collisionWidth != 0 && image.collisionHeight != 0) {
            defineCollisionRectangle(image.collisionX, image.collisionY, image.collisionWidth, image.collisionHeight);
        }
        palette = image.palette;
        originalPalette = image.originalPalette;
        palettes = image.palettes;
        pixels = image.pixels;
        scale = image.scale;
        rawPixels = image.rawPixels;
        sharedPalette = image.sharedPalette;
        packed = image.packed;
    }

    protected void allocateImages(int images) {
        this.images = new Image[images];
        frameWidths = new int[images];
        frameHeights = new int[images];
        numbers = new int[images];
    }

    protected void setImage(int index, Image image, int frameWidth, int frameCount, int frameHeight) {
        super.setImage(image, frameWidth, frameHeight);
        images[index] = image;
        frameWidths[index] = frameWidth;
        frameHeights[index] = frameHeight;
        numbers[index] = frameCount;
    }

    public void setFrame(int index) {
        frame = index;
        if (!rawPixels) {
            super.setFrame(index);
        }
    }

    public synchronized void draw(GameScreen screen, Graphics g, int x, int y) {
        if (!isVisible()) {
            return;
        }
        int clipX = g.getClipX();
        int clipY = g.getClipY();
        int clipWidth = g.getClipWidth();
        int clipHeight = g.getClipHeight();
        x += getX() + offsetX;
        y += getY() + offsetY;
        if (rawPixels) {
            int w = frameWidths[frame];
            int h = frameHeights[frame];
            int scaledWidth = w * scale >> 8;
            int scaledHeight = h * scale >> 8;
            int left = x;
            int top = y;
            int right = x + scaledWidth;
            int bottom = y + scaledHeight;
            int clipRight = clipX + clipWidth;
            int clipBottom = clipY + clipHeight;
            if (left < clipX) {
                left = clipX;
            }
            if (top < clipY) {
                top = clipY;
            }
            if (right > clipRight) {
                right = clipRight;
            }
            if (bottom > clipBottom) {
                bottom = clipBottom;
            }
            if (left >= right || top >= bottom) {
                return;
            }
            if (scale == 256) {
                screen.drawPacked(g, pixels[frame], packed[sharedPalette ? 0 : frame], w, h,
                        sharedPalette ? palette : palettes[frame], x, y, flipX, flipY,
                        left, top, right, bottom);
            } else {
                screen.drawPackedScaled(g, pixels[frame], packed[sharedPalette ? 0 : frame], w, h,
                        sharedPalette ? palette : palettes[frame], x, y, scaledWidth, scaledHeight, flipX, flipY,
                        left, top, right, bottom);
            }
        } else {
            int oldX = getX();
            int oldY = getY();
            setPosition(x, y);
            super.paint(g);
            setPosition(oldX, oldY);
        }
    }

    void selectImage(int index) {
        if (!rawPixels) {
            int x = getX();
            int y = getY();
            super.setImage(images[index], frameWidths[index], frameHeights[index]);
            setPosition(x, y);
        }
    }

    void setOffset(int x, int y) {
        offsetX = x;
        offsetY = y;
    }

    void setFlip(boolean x, boolean y) {
        flipX = x;
        flipY = y;
        if (!rawPixels) {
            int oldX = getX();
            int oldY = getY();
            if (x) {
                setTransform(TRANS_MIRROR);
            } else if (y) {
                setTransform(TRANS_MIRROR_ROT180);
            } else {
                setTransform(TRANS_NONE);
            }
            setPosition(oldX, oldY);
        }
    }

    /** Expand 4-bit-per-channel colours to 8 bits per channel. */
    int[] convertPalette(int[] out, short[] raw) {
        if (raw == null) {
            return null;
        }
        if (out == null) {
            out = new int[raw.length];
        }
        int c;
        for (int i = 0; i < raw.length; i++) {
            c = raw[i];
            out[i] = (c & 0xF000) << 16 | (c & 0xF000) << 12 | (c & 0xF00) << 12 | (c & 0xF0) << 8 | (c & 0xF) << 4;
        }
        return out;
    }

    // Removed from the shipped class as unused; reconstructed as above.
    void setPalette(short[] raw) {
        palette = convertPalette(palette, raw);
    }

    void setRawPixels(boolean x) throws IOException {
        rawPixels = x;
    }

    void setSharedPalette(boolean x) {
        sharedPalette = x;
    }

    void readPixels(DataInputStream in) throws IOException {
        int colors;
        int w;
        int h;
        int count;
        int sharedColors = 0;
        short[] raw;
        if (sharedPalette) {
            sharedColors = in.readByte() & 0xFF;
            if (sharedColors == 0) {
                sharedColors = 256;
            }
            packed = new boolean[] {sharedColors <= 16};
            short[] shared;
            if (packed[0]) {
                shared = new short[(sharedColors << 4) + 1];
            } else {
                shared = new short[sharedColors];
            }
            for (int j = 0; j < sharedColors; j++) {
                shared[j] = in.readShort();
                if (packed[0]) {
                    shared[j << 4] = shared[j];
                }
            }
            originalPalette = palette = convertPalette(null, shared);
        }
        count = in.readShort();
        pixels = new byte[count][];
        if (!sharedPalette) {
            packed = new boolean[count];
            palettes = new int[count][];
        }
        frameWidths = new int[count];
        frameHeights = new int[count];
        for (int i = 0; i < count; i++) {
            w = frameWidths[i] = in.readByte() & 0xFF;
            h = frameHeights[i] = in.readByte() & 0xFF;
            if (!sharedPalette) {
                colors = in.readByte() & 0xFF;
                if (colors == 0) {
                    colors = 256;
                }
                packed[i] = colors <= 16;
                if (packed[i]) {
                    raw = new short[(colors << 4) + 1];
                } else {
                    raw = new short[colors];
                }
                for (int j = 0; j < colors; j++) {
                    raw[j] = in.readShort();
                    if (packed[i]) {
                        raw[j << 4] = raw[j];
                    }
                }
                palettes[i] = convertPalette(null, raw);
            } else {
                colors = sharedColors;
            }
            if (colors <= 16) {
                pixels[i] = new byte[(w + 1) / 2 * h];
            } else {
                pixels[i] = new byte[w * h];
            }
            in.readFully(pixels[i]);
        }
    }

    public void defineCollisionRectangle(int x, int y, int width, int height) {
        super.defineCollisionRectangle(x, y, width, height);
        collisionX = x;
        collisionY = y;
        collisionWidth = width;
        collisionHeight = height;
    }

    AnimatedSprite() {
        super(Image.createImage(1, 1));
        init();
    }

    public AnimatedSprite(Image image, int width, int height) {
        super(Image.createImage(1, 1));
        setSingleImage(image, width, height);
    }

    // Removed from the shipped class as unused; reconstructed as above.
    public AnimatedSprite(AnimatedSprite image) {
        super(Image.createImage(1, 1));
        copyImages(image);
        looping = image.looping;
        stepImage = image.stepImage;
        stepFrame = image.stepFrame;
        stepOffsetX = image.stepOffsetX;
        stepOffsetY = image.stepOffsetY;
        stepDuration = image.stepDuration;
        stepFlipX = image.stepFlipX;
        stepFlipY = image.stepFlipY;
        advance(0);
    }

    public static AnimatedSprite load(GameScreen screen, int id) throws IOException {
        AnimatedSprite sprite = null;
        InputStream stream = "".getClass().getResourceAsStream(DeserterMidlet.resourceName(id, "sex"));
        if (stream == null) {
            stream = DeserterMidlet.openResource(id);
        }
        DataInputStream in = new DataInputStream(stream);
        int version = in.readInt();
        sprite = new AnimatedSprite();
        int imageCount = 0;
        int[] imageInfo = null;
        int type = in.readShort();
        int count;
        int width;
        boolean rawPixels;
        Image image;
        if (type == FILE_TYPE) {
            rawPixels = in.readBoolean();
            sprite.setRawPixels(rawPixels);
            sprite.setSharedPalette(in.readBoolean());
            if (!rawPixels) {
                imageCount = count = in.readByte() & 0xFF;
                imageInfo = new int[3 * imageCount];
                sprite.allocateImages(count);
                for (int i = 0; i < count; i++) {
                    imageInfo[i * 3 + 0] = in.readByte() & 0xFF;
                    imageInfo[i * 3 + 1] = in.readByte() & 0xFF;
                    imageInfo[i * 3 + 2] = in.readByte() & 0xFF;
                }
            } else {
                sprite.readPixels(in);
            }
            count = in.readByte() & 0xFF;
            sprite.allocateSequences(count);
            for (int i = 0; i < count; i++) {
                sprite.looping[i] = in.readBoolean();
                int steps = in.readByte() & 0xFF;
                sprite.allocateSteps(i, steps);
                for (int j = 0; j < steps; j++) {
                    sprite.stepImage[i][j] = in.readByte();
                    sprite.stepFrame[i][j] = (short) (in.readByte() & 0xFF);
                    sprite.stepOffsetX[i][j] = in.readShort();
                    sprite.stepOffsetY[i][j] = in.readShort();
                    sprite.stepDuration[i][j] = in.readShort();
                    sprite.stepFlipX[i][j] = in.readBoolean();
                    sprite.stepFlipY[i][j] = in.readBoolean();
                }
            }
            stream = null;
            in = null;
            System.gc();
            if (!rawPixels) {
                for (int i = 0; i < imageCount; i++) {
                    image = screen.loadImage(imageInfo[i * 3 + 0]);
                    width = imageInfo[i * 3 + 1];
                    sprite.setImage(i, image, width, image.getWidth() / width, imageInfo[i * 3 + 2]);
                }
            }
            if (count > 0) {
                sprite.advance(0);
            }
        }
        return sprite;
    }

    void allocateSequences(int count) {
        looping = new boolean[count];
        stepImage = new byte[count][];
        stepFrame = new short[count][];
        stepOffsetX = new short[count][];
        stepOffsetY = new short[count][];
        stepDuration = new short[count][];
        stepFlipX = new boolean[count][];
        stepFlipY = new boolean[count][];
    }

    void allocateSteps(int index, int count) {
        stepImage[index] = new byte[count];
        stepFrame[index] = new short[count];
        stepOffsetX[index] = new short[count];
        stepOffsetY[index] = new short[count];
        stepDuration[index] = new short[count];
        stepFlipX[index] = new boolean[count];
        stepFlipY[index] = new boolean[count];
    }

    /** Advance the animation by the given time and apply the step it lands on. */
    public synchronized void advance(long time) {
        if (stepImage == null) {
            return;
        }
        elapsed += time;
        while (elapsed >= stepDuration[sequence][step]) {
            elapsed -= stepDuration[sequence][step];
            if (++step == stepFrame[sequence].length) {
                if (looping[sequence]) {
                    step %= stepFrame[sequence].length;
                } else {
                    step--;
                }
            }
        }
        selectImage(stepImage[sequence][step] & 0xFF);
        setFrame(stepFrame[sequence][step]);
        setOffset(stepOffsetX[sequence][step], stepOffsetY[sequence][step]);
        setFlip(stepFlipX[sequence][step], stepFlipY[sequence][step]);
    }

    public synchronized void setSequence(int index) {
        sequence = index;
        step = elapsed = 0;
        advance(0);
    }

    public void setStep(int index) {
        step = index;
        elapsed = 0;
        advance(0);
    }

    // Removed from the shipped class as unused; only its descriptor is known.
    void paintAt(Graphics g) {
        super.paint(g);
    }

    public int getStepCount() {
        return stepFrame[sequence].length;
    }

    public boolean isFinished() {
        return !looping[sequence] && step == stepFrame[sequence].length - 1;
    }
}
