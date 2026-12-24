package javax.microedition.lcdui;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;

import port.Keys;
import port.View;

/** A menu. All lists in the game are IMPLICIT: choosing an entry acts at once. */
public class List extends Screen {
    public static final int IMPLICIT = 3;
    /** Sent to the listener when an entry is chosen. */
    public static final Command SELECT_COMMAND = new Command("", Command.SCREEN, 0);

    private static final int ROW = 22;

    private record Entry(String text, Image icon) {
    }

    private final ArrayList<Entry> entries = new ArrayList<>();
    private int selected;

    public List(String title, int type) {
        super(title);
    }

    public List(String title, int type, String[] texts, Image[] icons) {
        super(title);
        for (int i = 0; i < texts.length; i++) {
            append(texts[i], icons == null ? null : icons[i]);
        }
    }

    public synchronized int append(String text, Image icon) {
        entries.add(new Entry(text, icon));
        View.refresh();
        return entries.size() - 1;
    }

    public synchronized void set(int index, String text, Image icon) {
        entries.set(index, new Entry(text, icon));
        View.refresh();
    }

    /** This has to be the same object that was added, since the game compares them with ==. */
    public synchronized String getString(int index) {
        return entries.get(index).text;
    }

    public synchronized int getSelectedIndex() {
        return entries.isEmpty() ? -1 : selected;
    }

    public synchronized boolean isSelected(int index) {
        return index == getSelectedIndex();
    }

    @Override
    void paintContent(Graphics2D g) {
        FontMetrics metrics = g.getFontMetrics();
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            int y = TOP + i * ROW;
            g.setColor(i == selected ? SELECTED : PANEL);
            g.fillRect(MARGIN, y, View.WIDTH - 2 * MARGIN, ROW - 2);
            int x = MARGIN + 5;
            if (entry.icon != null) {
                g.drawImage(entry.icon.getPixels(), x, y + (ROW - 2 - entry.icon.getHeight()) / 2, null);
                x += entry.icon.getWidth() + 6;
            }
            g.setColor(TEXT);
            g.drawString(entry.text, x, y + (ROW - 2 + metrics.getAscent() - metrics.getDescent()) / 2);
        }
    }

    @Override
    public synchronized void handleKey(int keyCode, boolean repeated) {
        if (keyCode == Keys.UP || keyCode == Keys.DOWN) {
            if (!entries.isEmpty()) {
                selected = Math.floorMod(selected + (keyCode == Keys.UP ? -1 : 1), entries.size());
                View.refresh();
            }
        } else if (keyCode == Keys.SELECT) {
            if (!repeated && !entries.isEmpty()) {
                fire(SELECT_COMMAND);
            }
        } else {
            super.handleKey(keyCode, repeated);
        }
    }

    @Override
    public synchronized void handleClick(int x, int y) {
        int row = Math.floorDiv(y - TOP, ROW);
        if (row >= 0 && row < entries.size()) {
            selected = row;
            View.refresh();
            fire(SELECT_COMMAND);
        } else {
            super.handleClick(x, y);
        }
    }
}
