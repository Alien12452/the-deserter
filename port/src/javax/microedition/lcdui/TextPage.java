package javax.microedition.lcdui;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;

import port.Keys;
import port.View;

/** A page of text that can be scrolled; forms and alerts are both this. */
abstract class TextPage extends Screen {
    private static final int LINE = 15;
    private static final int PADDING = 5;
    private static final int VISIBLE = (BOTTOM - TOP - 2 * PADDING) / LINE;

    /** The first visible line. */
    private int position;

    TextPage(String title) {
        super(title);
    }

    abstract String text();

    @Override
    void paintContent(Graphics2D g) {
        g.setColor(PANEL);
        g.fillRect(MARGIN, TOP, View.WIDTH - 2 * MARGIN, BOTTOM - TOP);
        FontMetrics metrics = g.getFontMetrics();
        ArrayList<String> lines = wrap(text(), metrics, View.WIDTH - 2 * MARGIN - 2 * PADDING - 4);
        position = Math.max(0, Math.min(position, lines.size() - VISIBLE));
        g.setColor(TEXT);
        for (int i = 0; i < VISIBLE && position + i < lines.size(); i++) {
            g.drawString(lines.get(position + i), MARGIN + PADDING, TOP + PADDING + i * LINE + metrics.getAscent());
        }
        if (lines.size() > VISIBLE) {
            int height = BOTTOM - TOP;
            g.setColor(SELECTED);
            g.fillRect(View.WIDTH - MARGIN - 3, TOP + height * position / lines.size(), 3,
                    height * VISIBLE / lines.size());
        }
    }

    private static ArrayList<String> wrap(String text, FontMetrics metrics, int width) {
        ArrayList<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                if (line.length() > 0 && metrics.stringWidth(line + " " + word) > width) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                if (line.length() > 0) {
                    line.append(' ');
                }
                line.append(word);
            }
            lines.add(line.toString());
        }
        return lines;
    }

    /** Move by a number of lines; painting keeps it within the text. */
    public synchronized void scroll(int lines) {
        position += lines;
        View.refresh();
    }

    @Override
    protected synchronized void showNotify() {
        position = 0;
    }

    @Override
    public synchronized void handleKey(int keyCode, boolean repeated) {
        switch (keyCode) {
            case Keys.UP -> scroll(-1);
            case Keys.DOWN -> scroll(1);
            case Keys.LEFT -> scroll(1 - VISIBLE);
            case Keys.RIGHT -> scroll(VISIBLE - 1);
            default -> super.handleKey(keyCode, repeated);
        }
    }
}
