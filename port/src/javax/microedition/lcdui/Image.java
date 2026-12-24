package javax.microedition.lcdui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import port.Resources;

public class Image {
    final BufferedImage pixels;

    private Image(BufferedImage pixels) {
        this.pixels = pixels;
    }

    /** An empty image to draw on; it starts out white. */
    public static Image createImage(int width, int height) {
        BufferedImage pixels = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = pixels.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return new Image(pixels);
    }

    /** Load a file of the game. The game tries many that do not exist. */
    public static Image createImage(String name) throws IOException {
        try (InputStream in = Resources.open(name)) {
            if (in == null) {
                throw new IOException("No such file: " + name);
            }
            return decode(in);
        }
    }

    public static Image createImage(byte[] data, int offset, int length) {
        try {
            return decode(new ByteArrayInputStream(data, offset, length));
        } catch (IOException e) {
            throw new IllegalArgumentException("Not an image", e);
        }
    }

    private static Image decode(InputStream in) throws IOException {
        BufferedImage source = ImageIO.read(in);
        if (source == null) {
            throw new IOException("Not an image");
        }
        // One pixel format for everything is the fastest to draw
        BufferedImage pixels = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixels.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return new Image(pixels);
    }

    public Graphics getGraphics() {
        return new Graphics(pixels);
    }

    public int getWidth() {
        return pixels.getWidth();
    }

    public int getHeight() {
        return pixels.getHeight();
    }

    /** For the port's own menus. */
    public BufferedImage getPixels() {
        return pixels;
    }
}
