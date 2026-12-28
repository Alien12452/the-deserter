//#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
//#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.7.3
import javax.microedition.lcdui.game.Sprite;
//#endif

/**
 * A sprite with timed animation sequences. Its frames come either from separate
 * Image strips or from raw palettized pixels stored in the sprite file itself.
 *
 * A sprite has several sequences, and each one is a list of steps. A step says which
 * image and frame to show, where, for how long, and whether it is mirrored. advance
 * moves on to the next step in time.
 *
 * As in GameScreen, some code is odd because it has to compile to the original bytes.
 */
//#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
//# public class AnimatedSprite {
//#else
public class AnimatedSprite extends Sprite {
//#endif
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.7.3
    /** The only type of sprite file that load accepts. */
    static final int FILE_TYPE = SpriteFile.TYPE;
    //#endif

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# // What to draw, taken from the current step
    //# int image;
    //# int frame;
    //#
    //# // Position
    //# int x;
    //# int y;
    //#else
    // What to draw, taken from the current step
    int frame;
    //#endif

    // Frames; one entry per image, or per frame with raw pixels
    int[] frameWidths;
    int[] frameHeights;
    /** Frames in each image; named like an array in GameScreen, see there. */
    int[] numbers;
    /** Added to the position of the sprite. */
    int offsetX;
    int offsetY;
    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# boolean visible = true;
    //# Image[] images;
    //# /** Size of the current image. */
    //# int width;
    //# int height;
    //# /** Always false, since this version has no raw pixels. */
    //# boolean rawPixels;
    //#else
    Image[] images;
    /** Used by all frames if sharedPalette is set. */
    public int[] palette;
    public int[] originalPalette;
    /** One for each frame otherwise. */
    public int[][] palettes;
    public byte[][] pixels;
    /** 8.8 fixed point; nothing changes it in this version. */
    int scale = Scale.FULL;
    boolean flipX;
    boolean flipY;
    /** True if frames are raw pixels instead of Images. */
    boolean rawPixels;
    public boolean sharedPalette;
    /** For each palette: it has at most 16 colours, so there are two pixels per byte. */
    public boolean[] packed;
    int collisionX;
    int collisionY;
    int collisionWidth;
    int collisionHeight;
    //#endif

    // Sequences; the first index is the sequence, the second the step
    boolean[] looping = new boolean[0];
    boolean[][] stepFlipX;
    boolean[][] stepFlipY;
    byte[][] stepImage;
    /** In milliseconds. */
    short[][] stepDuration;
    short[][] stepOffsetX;
    short[][] stepOffsetY;
    short[][] stepFrame;

    int sequence;
    int step;
    /** Milliseconds since the step began. */
    int elapsed;
    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# /** The only type of sprite file that load accepts. */
    //# static final int FILE_TYPE = SpriteFile.TYPE;
    //#endif

    // ---- Images ----

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# public void init() {
    //# }
    //#else
    void init() {
    }
    //#endif

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# // Removed from the shipped class as unused. Only the order in which it
    //# // touches the fields is known, from the constant pool.
    //# public void setSingleImage(Image image, int frameWidth, int frameHeight) {
    //#     images = new Image[] {image};
    //#     frameWidths = new int[] {frameWidth};
    //#     frameHeights = new int[] {frameHeight};
    //#     width = frameWidth;
    //#     height = frameHeight;
    //#     numbers = new int[] {image.getWidth() / frameWidth};
    //#     rawPixels = false;
    //# }
    //#else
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
    //#endif

    protected void allocateImages(int images) {
        this.images = new Image[images];
        frameWidths = new int[images];
        frameHeights = new int[images];
        numbers = new int[images];
    }

    /** Set one of the images. The name is original; Sprite has a method with the same one. */
    protected void setImage(int index, Image image, int frameWidth, int frameCount, int frameHeight) {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.7.3
        super.setImage(image, frameWidth, frameHeight);
        //#endif
        images[index] = image;
        frameWidths[index] = frameWidth;
        frameHeights[index] = frameHeight;
        numbers[index] = frameCount;
    }

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# public void setFrame(int newFrame) {
    //#     frame = newFrame;
    //# }
    //#else
    public void setFrame(int index) {
        frame = index;
        if (!rawPixels) {
            super.setFrame(index);
        }
    }
    //#endif

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# public void setVisible(boolean on) {
    //#     visible = on;
    //# }
    //#
    //# public boolean isVisible() {
    //#     return visible;
    //# }
    //#endif

    // ---- Drawing ----

    /** Draw the current frame at an offset, usually the corner of the scene. */
    public synchronized void draw(GameScreen screen, Graphics g, int x, int y) {
        //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
        //# if (!visible) {
        //#else
        if (!isVisible()) {
        //#endif
            return;
        }
        int clipX = g.getClipX();
        int clipY = g.getClipY();
        int clipWidth = g.getClipWidth();
        int clipHeight = g.getClipHeight();
        //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
        //# x += this.x + offsetX;
        //# y += this.y + offsetY;
        //# Image picture = images[image];
        //# int frameWidth = frameWidths[image];
        //# int frameHeight = frameHeights[image];
        //# int left = frame % numbers[image] * frameWidth;
        //# int top = frame / numbers[image] * frameHeight;
        //# // Clip to one frame, and move the image so that this frame is in the right place
        //# g.clipRect(x, y, frameWidth, frameHeight);
        //# g.drawImage(picture, x - left, y - top, Graphics.TOP | Graphics.LEFT);
        //# g.setClip(clipX, clipY, clipWidth, clipHeight);
        //#else
        x += getX() + offsetX;
        y += getY() + offsetY;
        if (rawPixels) {
            int fullWidth = frameWidths[frame];
            int fullHeight = frameHeights[frame];
            int scaledWidth = fullWidth * scale >> 8;
            int scaledHeight = fullHeight * scale >> 8;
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
            if (scale == Scale.FULL) {
                // Raw frames each have their own pixels, but may share the first palette
                screen.drawPacked(g, pixels[frame], packed[sharedPalette ? 0 : frame], fullWidth, fullHeight,
                        sharedPalette ? palette : palettes[frame], x, y, flipX, flipY,
                        left, top, right, bottom);
            } else {
                //#if 1.1.3-132x176 1.7.3
                screen.drawPacked(g, pixels[frame], packed[sharedPalette ? 0 : frame], fullWidth, fullHeight,
                //#else
                //# screen.drawPackedScaled(g, pixels[frame], packed[sharedPalette ? 0 : frame], fullWidth, fullHeight,
                //#endif
                        sharedPalette ? palette : palettes[frame], x, y, scaledWidth, scaledHeight, flipX, flipY,
                        left, top, right, bottom);
            }
        } else {
            // Sprite draws at its own position, so move it for a moment
            int oldX = getX();
            int oldY = getY();
            setPosition(x, y);
            super.paint(g);
            setPosition(oldX, oldY);
        }
        //#endif
    }

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# void setRawPixels(boolean on) throws IOException {
    //#     if (on) {
    //#         throw new IOException("Palettized sprites not supported on MIDP 1.0");
    //#     }
    //# }
    //#
    //# void setSharedPalette(boolean on) {
    //# }
    //#
    //# void readPixels(DataInputStream in) {
    //# }
    //#endif

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# void selectImage(int newImage) {
    //#     image = newImage;
    //#     if (!rawPixels) {
    //#         width = frameWidths[newImage];
    //#         height = frameHeights[newImage];
    //#     }
    //# }
    //#else
    /** Change the image and keep the position. */
    void selectImage(int index) {
        if (!rawPixels) {
            int x = getX();
            int y = getY();
            super.setImage(images[index], frameWidths[index], frameHeights[index]);
            setPosition(x, y);
        }
    }
    //#endif

    void setOffset(int x, int y) {
        offsetX = x;
        offsetY = y;
    }

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# /** This version cannot mirror. */
    //# void setFlip(boolean x, boolean y) {
    //# }
    //#else
    /** Mirror the sprite. An Image can only be mirrored one way, and x goes first. */
    void setFlip(boolean x, boolean y) {
        flipX = x;
        flipY = y;
        if (!rawPixels) {
            // setTransform can move the sprite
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
    //#endif

    // ---- Raw pixels ----

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.7.3
    /** Turn colours with 4 bits each for alpha, red, green and blue into ones with 8 bits. */
    int[] convertPalette(int[] out, short[] raw) {
        if (raw == null) {
            return null;
        }
        if (out == null) {
            out = new int[raw.length];
        }
        int color;
        for (int i = 0; i < raw.length; i++) {
            color = raw[i];
            out[i] = (color & 0xF000) << 16 | (color & 0xF000) << 12
                    | (color & 0xF00) << 12 | (color & 0xF0) << 8 | (color & 0xF) << 4;
        }
        return out;
    }

    // Removed from the shipped class as unused; reconstructed as above.
    void setPalette(short[] raw) {
        palette = convertPalette(palette, raw);
    }

    void setRawPixels(boolean on) throws IOException {
        rawPixels = on;
    }

    void setSharedPalette(boolean on) {
        sharedPalette = on;
    }

    /**
     * Read the palettes and pixels of all frames. With 16 colours or fewer, colour n is also
     * stored at n * 16. That way the upper half of a byte is an index as it is, which saves a
     * shift for every pixel in GameScreen.drawPacked. A count of 0 means 256 colours.
     */
    void readPixels(DataInputStream in) throws IOException {
        int colors;
        int fullWidth;
        int fullHeight;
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
            fullWidth = frameWidths[i] = in.readByte() & 0xFF;
            fullHeight = frameHeights[i] = in.readByte() & 0xFF;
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
                pixels[i] = new byte[(fullWidth + 1) / 2 * fullHeight];
            } else {
                pixels[i] = new byte[fullWidth * fullHeight];
            }
            in.readFully(pixels[i]);
        }
    }

    /** Sprite has no way to ask for the rectangle, so keep a copy. */
    public void defineCollisionRectangle(int x, int y, int width, int height) {
        super.defineCollisionRectangle(x, y, width, height);
        collisionX = x;
        collisionY = y;
        collisionWidth = width;
        collisionHeight = height;
    }
    //#endif

    // ---- Creating and loading ----

    AnimatedSprite() {
        //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
        //# init();
        //#else
        super(Image.createImage(1, 1));
        init();
        //#endif
    }

    //#if 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
    //# // Removed from the shipped class as unused; reconstructed as above.
    //# public AnimatedSprite(AnimatedSprite image) {
    //#     images = image.images;
    //#     frameWidths = image.frameWidths;
    //#     frameHeights = image.frameHeights;
    //#     numbers = image.numbers;
    //#     looping = image.looping;
    //#     stepImage = image.stepImage;
    //#     stepFrame = image.stepFrame;
    //#     stepOffsetX = image.stepOffsetX;
    //#     stepOffsetY = image.stepOffsetY;
    //#     stepDuration = image.stepDuration;
    //#     stepFlipX = image.stepFlipX;
    //#     stepFlipY = image.stepFlipY;
    //#     advance(0);
    //# }
    //#else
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
    //#endif

    /**
     * Load a sprite from its own file or from the archive. The file has a version, the type,
     * two flags, the images or the pixels, and then the sequences with their steps.
     */
    public static AnimatedSprite load(GameScreen screen, int id) throws IOException {
        AnimatedSprite sprite = null;
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
        //# InputStream stream = DeserterMidlet.openResource(id);
        //# if (stream == null) {
        //#     stream = "".getClass().getResourceAsStream("/_" + Integer.toHexString(id).toUpperCase() + ".sex");
        //# }
        //# if (stream == null) {
        //#     throw new IOException("SpriteObject 0x" + Integer.toHexString(id) + " not found!");
        //# }
        //#else
        InputStream stream = "".getClass().getResourceAsStream(DeserterMidlet.resourceName(id, "sex"));
        if (stream == null) {
            stream = DeserterMidlet.openResource(id);
        }
        //#endif
        DataInputStream in = new DataInputStream(stream);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1 1.1.3-128x128 1.1.5-176x182
        //# int version = in.readInt();
        //# if (version != SpriteFile.VERSION) {
        //#     throw new IOException("Old SOB format is not supported!");
        //# }
        //#else
        // Read but not checked
        int version = in.readInt();
        //#endif
        sprite = new AnimatedSprite();
        int imageCount = 0;
        int[] imageInfo = null;
        int type = in.readShort();
        int count;
        int width;
        boolean rawPixels;
        Image image;
        if (type == SpriteFile.TYPE) {
            rawPixels = in.readBoolean();
            sprite.setRawPixels(rawPixels);
            sprite.setSharedPalette(in.readBoolean());
            if (!rawPixels) {
                imageCount = count = in.readByte() & 0xFF;
                imageInfo = new int[ImageInfo.SIZE * imageCount];
                sprite.allocateImages(count);
                for (int i = 0; i < count; i++) {
                    imageInfo[i * ImageInfo.SIZE + ImageInfo.ID] = in.readByte() & 0xFF;
                    imageInfo[i * ImageInfo.SIZE + ImageInfo.FRAME_WIDTH] = in.readByte() & 0xFF;
                    imageInfo[i * ImageInfo.SIZE + ImageInfo.FRAME_HEIGHT] = in.readByte() & 0xFF;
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
                    image = screen.loadImage(imageInfo[i * ImageInfo.SIZE + ImageInfo.ID]);
                    width = imageInfo[i * ImageInfo.SIZE + ImageInfo.FRAME_WIDTH];
                    // The frames are side by side
                    sprite.setImage(i, image, width, image.getWidth() / width,
                            imageInfo[i * ImageInfo.SIZE + ImageInfo.FRAME_HEIGHT]);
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

    // ---- Animation ----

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
                    // Stay on the last step
                    step--;
                }
            }
        }
        selectImage(stepImage[sequence][step] & 0xFF);
        setFrame(stepFrame[sequence][step]);
        setOffset(stepOffsetX[sequence][step], stepOffsetY[sequence][step]);
        setFlip(stepFlipX[sequence][step], stepFlipY[sequence][step]);
    }

    /** Start a sequence from its first step. */
    public synchronized void setSequence(int index) {
        sequence = index;
        step = elapsed = 0;
        advance(0);
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176
    //# // Removed from the shipped class as unused; only its descriptor is known.
    //# void paintAt(Graphics g) {
    //#     super.paint(g);
    //# }
    //#
    //# public int getStep() {
    //#     return step;
    //# }
    //#endif

    //#if 1.1.3-128x128 1.1.5-176x182
    //# public int getStep() {
    //#     return step;
    //# }
    //#
    //#endif
    public void setStep(int index) {
        step = index;
        elapsed = 0;
        advance(0);
    }

    //#if 1.7.3
    // Removed from the shipped class as unused; only its descriptor is known.
    void paintAt(Graphics g) {
        super.paint(g);
    }
    //#endif

    /** Steps in the current sequence. */
    public int getStepCount() {
        return stepFrame[sequence].length;
    }

    /** The last step was reached; never true for a sequence that repeats. */
    public boolean isFinished() {
        return !looping[sequence] && step == stepFrame[sequence].length - 1;
    }
}
//#endif
