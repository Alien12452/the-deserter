package port;

/** Key codes of a phone, other than the digits, * and #. GameScreen.keyCodes expects these. */
public final class Keys {
    public static final int UP = -1;
    public static final int DOWN = -2;
    public static final int LEFT = -3;
    public static final int RIGHT = -4;
    public static final int SELECT = -5;
    public static final int LEFT_SOFT = -6;
    /** Opens the menu in the game, and goes back in menus. */
    public static final int RIGHT_SOFT = -7;

    private Keys() {
    }
}
