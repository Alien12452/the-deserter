package javax.microedition.lcdui;

import javax.microedition.midlet.MIDlet;

import port.EventLoop;
import port.View;

public class Display {
    private static final Display INSTANCE = new Display();
    private static volatile Displayable current;

    private Display() {
    }

    public static Display getDisplay(MIDlet midlet) {
        return INSTANCE;
    }

    /** What is on the screen, for the window. */
    public static Displayable current() {
        return current;
    }

    public Displayable getCurrent() {
        return current;
    }

    public void setCurrent(Displayable next) {
        if (next instanceof Alert alert && current != alert) {
            alert.next = current;
        }
        change(next);
    }

    /** Show an alert, and then something else once it is dismissed. */
    public void setCurrent(Alert alert, Displayable next) {
        alert.next = next;
        change(alert);
    }

    private static void change(Displayable next) {
        Displayable previous;
        synchronized (INSTANCE) {
            previous = current;
            if (next == null || next == previous) {
                return;
            }
            current = next;
        }
        EventLoop.post(() -> {
            if (previous != null) {
                previous.hideNotify();
            }
            next.showNotify();
        });
        if (next instanceof Canvas canvas) {
            canvas.repaint();
        }
        View.refresh();
    }

    public boolean vibrate(int duration) {
        return false;
    }
}
