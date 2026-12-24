package javax.microedition.lcdui;

/** A message with an OK button. A phone would also close it by itself after a while. */
public class Alert extends TextPage {
    private static final Command DISMISS = new Command("OK", Command.OK, 0);

    private final String text;
    /** What to show afterwards; Display sets this. */
    volatile Displayable next;

    public Alert(String title, String text, Image image, AlertType type) {
        super(title);
        this.text = text;
        addCommand(DISMISS);
    }

    @Override
    String text() {
        return text == null ? "" : text;
    }

    /** The game never waits for an alert, so this only goes on to the next screen. */
    @Override
    void fire(Command command) {
        if (command == DISMISS) {
            Display.getDisplay(null).setCurrent(next);
        }
    }
}
