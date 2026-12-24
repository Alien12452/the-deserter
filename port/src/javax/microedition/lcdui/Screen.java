package javax.microedition.lcdui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

import port.Keys;
import port.View;

/**
 * A menu or text page outside the game. A phone draws these in its own style, so the
 * port has its own as well, in the colours of the game.
 *
 * Sizes are in pixels of the phone; the window scales them up, so text stays sharp.
 * The window paints while the game changes things, so both lock the screen.
 */
public abstract class Screen extends Displayable {
    static final Color BACKGROUND = new Color(0x22211F);
    static final Color PANEL = new Color(0x3F3E39);
    static final Color HEADER = new Color(0x504040);
    static final Color SELECTED = new Color(0x206020);
    static final Color TEXT = new Color(0x20F03A);
    static final Font FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    static final Font BOLD = FONT.deriveFont(Font.BOLD, 13f);

    static final int MARGIN = 8;
    static final int HEADER_HEIGHT = 30;
    static final int FOOTER_HEIGHT = 20;
    /** The part between the title and the commands. */
    static final int TOP = HEADER_HEIGHT + 2 * MARGIN;
    static final int BOTTOM = View.HEIGHT - FOOTER_HEIGHT - 4;

    Screen(String title) {
        setTitle(title);
    }

    abstract void paintContent(Graphics2D g);

    public final synchronized void paintScreen(Graphics2D g) {
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, View.WIDTH, View.HEIGHT);
        g.setColor(HEADER);
        g.fillRect(MARGIN, MARGIN, View.WIDTH - 2 * MARGIN, HEADER_HEIGHT);
        g.setColor(TEXT);
        g.setFont(BOLD);
        String title = getTitle() == null ? "" : getTitle();
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(title, (View.WIDTH - metrics.stringWidth(title)) / 2,
                MARGIN + (HEADER_HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2);
        g.setFont(FONT);
        metrics = g.getFontMetrics();
        Command positive = findCommand(false);
        Command negative = findCommand(true);
        if (positive != null) {
            g.drawString(positive.getLabel(), MARGIN, View.HEIGHT - 8);
        }
        if (negative != null) {
            g.drawString(negative.getLabel(),
                    View.WIDTH - MARGIN - metrics.stringWidth(negative.getLabel()), View.HEIGHT - 8);
        }
        paintContent(g);
    }

    Command findCommand(boolean negative) {
        for (Command command : commands) {
            if (command.isNegative() == negative) {
                return command;
            }
        }
        return null;
    }

    @Override
    public synchronized void handleKey(int keyCode, boolean repeated) {
        if (!repeated && (keyCode == Keys.SELECT || keyCode == Keys.LEFT_SOFT)) {
            fire(findCommand(false));
        } else if (!repeated && keyCode == Keys.RIGHT_SOFT) {
            fire(findCommand(true));
        }
    }

    /** A click, in phone pixels; the commands at the bottom work like buttons. */
    public synchronized void handleClick(int x, int y) {
        if (y >= View.HEIGHT - FOOTER_HEIGHT) {
            fire(findCommand(x >= View.WIDTH / 2));
        }
    }
}
