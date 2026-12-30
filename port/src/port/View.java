package port;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.Screen;
import javax.swing.JPanel;
import javax.swing.Timer;

/** The screen of the phone in the window, and its keys. */
public final class View extends JPanel {
    /** The size depends on the version, so the game has to be open before this class is used. */
    public static final int WIDTH = Resources.version().width();
    public static final int HEIGHT = Resources.version().height();

    /** X11 reports a held key as many short presses; a release only counts after this many milliseconds. */
    private static final int RELEASE_DELAY = 30;

    private static volatile View instance;

    /** The keys that are down, and the timer of those that may have been released. */
    private final Map<Integer, Timer> held = new HashMap<>();

    public View(int scale) {
        setPreferredSize(new Dimension(WIDTH * scale, HEIGHT * scale));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                press(e);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                release(e);
            }

            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                send(current -> current.handleCharacter(c));
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                // The releases will go to another window
                for (int keyCode : held.keySet().toArray(new Integer[0])) {
                    finishRelease(keyCode);
                }
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int x = (int) Math.floor((e.getX() - left()) / scale());
                int y = (int) Math.floor((e.getY() - top()) / scale());
                if (x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT) {
                    send(current -> {
                        if (current instanceof Screen screen) {
                            screen.handleClick(x, y);
                        }
                    });
                }
            }
        };
        addMouseListener(mouse);
        addMouseWheelListener(e -> {
            int lines = 3 * e.getWheelRotation();
            send(current -> {
                if (current instanceof Form form) {
                    form.scroll(lines);
                }
            });
        });
        instance = this;
    }

    /** Something changed; paint the window again. */
    public static void refresh() {
        View view = instance;
        if (view != null) {
            view.repaint();
        }
    }

    private static void send(java.util.function.Consumer<Displayable> action) {
        EventLoop.post(() -> {
            Displayable current = Display.current();
            if (current != null) {
                action.accept(current);
            }
        });
    }

    // ---- Painting ----

    /** Whole numbers only, so that all pixels have the same size; less than 1 if the window is tiny. */
    private double scale() {
        double fit = Math.min((double) getWidth() / WIDTH, (double) getHeight() / HEIGHT);
        return fit >= 1 ? Math.floor(fit) : Math.max(fit, 0.1);
    }

    private int left() {
        return (int) (getWidth() - WIDTH * scale()) / 2;
    }

    private int top() {
        return (int) (getHeight() - HEIGHT * scale()) / 2;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        Displayable current = Display.current();
        if (current instanceof Canvas canvas) {
            canvas.drawFrame(g, left(), top(), (int) (WIDTH * scale()), (int) (HEIGHT * scale()));
        } else if (current instanceof Screen screen) {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.translate(left(), top());
            g.scale(scale(), scale());
            g.clipRect(0, 0, WIDTH, HEIGHT);
            screen.paintScreen(g);
        }
        g.dispose();
    }

    // ---- Keys ----

    /** The key of the phone, or 0. */
    private static int keyCode(KeyEvent e) {
        return switch (e.getKeyCode()) {
            case KeyEvent.VK_UP, KeyEvent.VK_KP_UP -> Keys.UP;
            case KeyEvent.VK_DOWN, KeyEvent.VK_KP_DOWN -> Keys.DOWN;
            case KeyEvent.VK_LEFT, KeyEvent.VK_KP_LEFT -> Keys.LEFT;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_KP_RIGHT -> Keys.RIGHT;
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> Keys.SELECT;
            case KeyEvent.VK_ESCAPE -> Keys.RIGHT_SOFT;
            case KeyEvent.VK_MULTIPLY -> Canvas.KEY_STAR;
            default -> {
                if (e.getKeyCode() >= KeyEvent.VK_0 && e.getKeyCode() <= KeyEvent.VK_9) {
                    yield Canvas.KEY_NUM0 + e.getKeyCode() - KeyEvent.VK_0;
                }
                if (e.getKeyCode() >= KeyEvent.VK_NUMPAD0 && e.getKeyCode() <= KeyEvent.VK_NUMPAD9) {
                    yield Canvas.KEY_NUM0 + e.getKeyCode() - KeyEvent.VK_NUMPAD0;
                }
                yield 0;
            }
        };
    }

    private void press(KeyEvent e) {
        int keyCode = keyCode(e);
        if (keyCode == 0) {
            return;
        }
        // Space is a letter in the player's name
        if (e.getKeyCode() == KeyEvent.VK_SPACE && Display.current() instanceof javax.microedition.lcdui.TextBox) {
            return;
        }
        boolean repeated = held.containsKey(keyCode);
        Timer release = held.put(keyCode, null);
        if (release != null) {
            release.stop();
        }
        send(current -> current.handleKey(keyCode, repeated));
    }

    private void release(KeyEvent e) {
        int keyCode = keyCode(e);
        if (held.containsKey(keyCode) && held.get(keyCode) == null) {
            Timer timer = new Timer(RELEASE_DELAY, event -> finishRelease(keyCode));
            timer.setRepeats(false);
            held.put(keyCode, timer);
            timer.start();
        }
    }

    private void finishRelease(int keyCode) {
        Timer timer = held.remove(keyCode);
        if (timer != null) {
            timer.stop();
        }
        send(current -> current.handleKeyRelease(keyCode));
    }
}
