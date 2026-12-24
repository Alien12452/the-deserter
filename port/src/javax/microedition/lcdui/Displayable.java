package javax.microedition.lcdui;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import port.EventLoop;
import port.View;

/** Something that can fill the screen: the game itself, or one of the menus. */
public abstract class Displayable {
    final List<Command> commands = new CopyOnWriteArrayList<>();
    private volatile CommandListener listener;
    private volatile String title;

    public int getWidth() {
        return View.WIDTH;
    }

    public int getHeight() {
        return View.HEIGHT;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        View.refresh();
    }

    public void addCommand(Command command) {
        if (!commands.contains(command)) {
            commands.add(command);
        }
        View.refresh();
    }

    public void removeCommand(Command command) {
        commands.remove(command);
        View.refresh();
    }

    public void setCommandListener(CommandListener listener) {
        this.listener = listener;
    }

    /** Tell the game that a command was chosen. */
    void fire(Command command) {
        CommandListener target = listener;
        if (command != null && target != null) {
            EventLoop.post(() -> target.commandAction(command, this));
        }
    }

    public boolean isShown() {
        return Display.current() == this;
    }

    protected void showNotify() {
    }

    protected void hideNotify() {
    }

    /** A key went down; repeated is true while it is held. Runs on the event loop. */
    public abstract void handleKey(int keyCode, boolean repeated);

    public void handleKeyRelease(int keyCode) {
    }

    /** A character was typed; only text boxes care. */
    public void handleCharacter(char c) {
    }
}
