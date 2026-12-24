package javax.microedition.lcdui;

public class Command {
    public static final int SCREEN = 1;
    public static final int BACK = 2;
    public static final int CANCEL = 3;
    public static final int OK = 4;
    public static final int HELP = 5;
    public static final int STOP = 6;
    public static final int EXIT = 7;
    public static final int ITEM = 8;

    private final String label;
    private final int type;

    public Command(String label, int type, int priority) {
        this.label = label;
        this.type = type;
    }

    public String getLabel() {
        return label;
    }

    /** True if this leaves the screen; such commands go on the right and on the escape key. */
    boolean isNegative() {
        return type == BACK || type == CANCEL || type == STOP || type == EXIT;
    }
}
