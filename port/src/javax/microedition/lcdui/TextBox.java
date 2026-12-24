package javax.microedition.lcdui;

import java.awt.FontMetrics;
import java.awt.Graphics2D;

import port.View;

/** One line of text to fill in; the game asks for the player's name with this. */
public class TextBox extends Screen {
    private static final int HEIGHT = 24;

    private final int maxSize;
    private String text;

    public TextBox(String title, String text, int maxSize, int constraints) {
        super(title);
        this.maxSize = maxSize;
        setString(text);
    }

    public synchronized String getString() {
        return text;
    }

    public synchronized void setString(String text) {
        this.text = text == null ? "" : text;
        View.refresh();
    }

    @Override
    void paintContent(Graphics2D g) {
        g.setColor(PANEL);
        g.fillRect(MARGIN, TOP, View.WIDTH - 2 * MARGIN, HEIGHT);
        g.setColor(TEXT);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, MARGIN + 6, TOP + (HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2);
        g.fillRect(MARGIN + 7 + metrics.stringWidth(text), TOP + 5, 1, HEIGHT - 10);
    }

    @Override
    public synchronized void handleCharacter(char c) {
        if (c == '\b') {
            if (!text.isEmpty()) {
                setString(text.substring(0, text.length() - 1));
            }
        } else if (!Character.isISOControl(c) && text.length() < maxSize) {
            setString(text + c);
        }
    }
}
