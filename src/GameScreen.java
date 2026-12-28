import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Vector;

//#if 1.7.3
import javax.microedition.lcdui.Alert;
//#endif
import javax.microedition.lcdui.AlertType;
//#if 1.1.3-128x128 1.1.5-176x182
//# import javax.microedition.lcdui.Canvas;
//#endif
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
//#if 1.1.3-nokia
//# import javax.microedition.lcdui.Font;
//#endif
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Item;
import javax.microedition.lcdui.List;
//#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1 1.7.3
import javax.microedition.lcdui.game.GameCanvas;
//#endif
//#if 1.1.3-nokia
//# import com.nokia.mid.sound.Sound;
//# import com.nokia.mid.sound.SoundListener;
//# import com.nokia.mid.ui.DirectGraphics;
//# import com.nokia.mid.ui.DirectUtils;
//# import com.nokia.mid.ui.FullCanvas;
//#else
import javax.microedition.media.Manager;
import javax.microedition.media.MediaException;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;
import javax.microedition.media.control.VolumeControl;
//#endif
//#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
//# import javax.microedition.rms.RecordStore;
//#endif

/**
 * The game itself: loading screen, menus, sound, saved game, the script
 * interpreter that drives the story, and the in-game display and controls.
 *
 * The state (STATE_*) says which screen is up: the loading screen, a menu or the game.
 * While it is STATE_GAME, the mode (MODE_*) says what the game is waiting for. gameThread
 * calls update and then refresh for every frame, and key presses arrive in handleAction.
 *
 * The story is in the scripts. Choosing an entry of a menu triggers an event such as
 * "on_look", and interpret runs the part of the current script for that event.
 *
 * The code has to compile to the original bytes, so some of it is odd on purpose. See
 * docs/pipeline.md before changing names of fields, parameters or local variables.
 * Constants.java has the names for the numbers used here.
 */
//#if 1.1.3-nokia
//# public class GameScreen extends FullCanvas implements SoundListener, Runnable, CommandListener {
//#elif 1.1.3-128x128 1.1.5-176x182
//# public class GameScreen extends Canvas implements PlayerListener, Runnable, CommandListener {
//#else
public class GameScreen extends GameCanvas implements PlayerListener, Runnable, CommandListener {
//#endif
    //#if 1.1.3-128x128 1.1.5-176x182
    //# // Four removed fields, one here and three below, left only their places in the constant pool.
    //# // Their types are known; that they were constants, and their names, are guesses.
    //# static final boolean UNKNOWN_FLAG = false;
    //#endif
    public DeserterMidlet midlet;
    //#if 1.1.3-nokia
    //# // Pixel buffer as in the other versions, but nothing uses it here
    //# public short[] pixels;
    //# public int bufferWidth;
    //# public int bufferHeight;
    //# public int bufferX;
    //# public int bufferY;
    //# public boolean bufferChanged;
    //# public boolean useLinePixels = true;
    //# static final int TRANSPARENT = 0;
    //#endif
    //#if 1.1.3-128x128 1.1.5-176x182
    //# static final int UNKNOWN1 = 0;
    //# static final int UNKNOWN3 = 0;
    //# static final int UNKNOWN4 = 0;
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1 1.7.3
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
    //# private Graphics graphics;
    //#else
    // Unused and removed from the shipped class.
    public Graphics graphics;
    //#endif

    // Pixel buffer for sprites that are not stored as images
    public int[] pixels;
    public int[] linePixels;
    public int bufferWidth;
    public int bufferHeight;
    public int bufferX;
    public int bufferY;
    public boolean bufferChanged;
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
    //# public boolean useLinePixels = true;
    //#else
    protected boolean useLinePixels = true;
    //#endif
    /** Palette entries with this value are not drawn. */
    static final int TRANSPARENT = 0;
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
    //# // Two removed fields, this one and UNKNOWN2, left only their places in the constant pool.
    //# // Their types and names are guesses.
    //# static final int UNKNOWN1 = 0;
    //#endif
    //#endif

    private static final int[] KEY_FLAGS = {
        1, 1 << 1, 1 << 2, 1 << 3, 1 << 4, 1 << 5, 1 << 6, 1 << 7, 1 << 8, 1 << 9,
        1 << 10, 1 << 11, 1 << 12, 1 << 13, 1 << 14, 1 << 15, 1 << 16, 1 << 17, 1 << 18, 1 << 19,
        1 << 20, 1 << 21, 1 << 22, 1 << 23, 1 << 24
    };

    // Loading screen and game loop
    protected Thread gameThread;
    private int frameDelay;
    public static boolean finished;
    static public boolean resumed;
    public byte[] loadingData;
    static final int STATE_MENU = 1;
    static final int STATE_GAME = 2;
    static final int STATE_SCORES = 3;
    static final int STATE_HELP = 4;
    static final int STATE_ABOUT = 5;
    static final int STATE_OPTIONS = 6;
    static final int STATE_LOADING = 7;
    /** The menu, with a game in progress. */
    static final int STATE_PAUSED = 8;
    static final int STATE_QUIT = 9;
    Thread loadingThread;
    public Image splash;
    public Image barBackground;
    public Image arrowBackground;
    public int progress;
    boolean loaded;
    int state = STATE_LOADING;
    int previousState = STATE_LOADING;
    boolean started;
    protected int foreground;
    protected int barX;
    protected int barY;
    protected int barWidth;
    protected int barHeight;
    protected int background;
    int arrowX;
    int arrowY;
    //#if 1.1.5 1.1.8 1.1.5-176x182 1.3.1 1.7.3
    int arrowWidth;
    int arrowHeight;
    //#endif
    boolean blink;

    // Keys
    private int[] keyCodes = {
        KEY_NUM0, KEY_NUM1, KEY_NUM2, KEY_NUM3, KEY_NUM4, KEY_NUM5, KEY_NUM6, KEY_NUM7, KEY_NUM8, KEY_NUM9,
        KEY_STAR, KEY_POUND, 0, -12, 0, 0, -3, -4, -1, -2, -5, -5, KEY_STAR, KEY_NUM0, KEY_POUND
    };
    private int[] numberActions = {
        Button.NUM0_2, Button.UP | Button.LEFT, Button.UP, Button.UP | Button.RIGHT,
        Button.LEFT, Button.SELECT, Button.RIGHT, Button.DOWN | Button.LEFT,
        Button.DOWN, Button.DOWN | Button.RIGHT, Button.STAR2, Button.POUND2
    };
    Command backCommand;
    Command startCommand;

    // Settings. The options are indices into settings, or -1 if there is no such option
    protected int soundOption = -1;
    protected int musicOption = -1;
    protected int vibrationOption = -1;
    protected int backlightOption = -1;
    String[] extraOptions;
    boolean[] settings;
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# private Vector unusedNames = new Vector();
    //#else
    // Unused and removed from the shipped class.
    Vector cheatNames;
    /** The last keys, four bits each, to compare with cheats. */
    private int typedDigits;
    /** Cheat codes; there are none in this version. */
    private int[] cheats;
    private int cheatCount;
    //#endif
    long elapsedTime;
    long lastTime;
    boolean visible;
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# /** What is on the screen; nothing uses it. */
    //# Displayable shown;
    //#endif
    /** Bits from Button. */
    protected long heldKeys;
    protected long pressedKeys;
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //# static final int UNKNOWN2 = 0;
    //#endif
    /** The state when the game was hidden, or -1. */
    int hiddenState;
    //#if 1.1.8 1.3.1
    //# static final int UNKNOWN2 = 0;
    //#endif

    // Sound
    //#if 1.1.3-nokia
    //# Sound[] sounds;
    //# short[] soundIds;
    //# boolean[] soundDisposable;
    //# /** Removed as unused; the constant pool shows only the type. */
    //# short soundCount;
    //#else
    static final String[] SOUND_EXTENSIONS = {"mid", "wav", "amr", "mmf", "spf", "mp3"};
    static final String[] SOUND_TYPES = {
        "audio/midi", "audio/x-wav", "audio/amr", "audio/mmf", "audio/x-smaf", "audio/mp3"
    };
    Player[] players;
    InputStream[] soundStreams;
    int[] soundTypes;
    short[] soundIds;
    short[] soundUses;
    boolean[] soundDisposable;
    int soundCapacity;
    int soundCount;
    public int maxPrefetched;
    public int prefetched;
    public int maxSoundBytes;
    public int soundBytes;
    boolean keepPlayers;
    boolean soundPlaying;
    //#if 1.7.3
    int loopsLeft;
    //#endif
    //#endif

    // Menus
    String startLabel;
    String newGameLabel;
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# String resumeLabel;
    //#endif
    String helpLabel;
    String aboutLabel;
    String scoresLabel;
    String optionsLabel;
    String quitLabel;
    public Command formBackCommand;
    public Command okCommand;
    public Command cancelCommand;
    public Command menuCommand;
    //#if 1.1.5 1.1.3-132x176 1.1.3-128x128 1.7.3
    public Command quitCommand;
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //# // Only something removed used it. Its type and name are guesses.
    //# Command unusedCommand;
    //#endif
    Form aboutForm;
    Form helpForm;
    Form confirmForm;
    List optionsList;
    public List menuList;
    Image[] menuIcons;
    //#if 1.7.3
    String selectedLabel;
    //#endif
    Thread menuThread;
    int nextState;
    //#if 1.1.3-nokia
    //# /** The same as midlet. */
    //# DeserterMidlet owner;
    //#
    //# // The adventure. This version has its own code for all of it, with smaller types.
    //# byte[] script;
    //# byte[] inventoryCounts = new byte[2];
    //# /** One more than the first visible line of longTextLines. */
    //# short textLine;
    //# short itemMenuX;
    //# short itemMenuY;
    //# short scriptPosition;
    //# int[] roomOffsets;
    //# int[] objectOffsets;
    //# short[] menuX;
    //# int backgroundId;
    //# int actionMenuWidth;
    //# /** A loop counter that is a field, like line below. */
    //# int counter;
    //# int chosenAction;
    //# int highlighted;
    //# int actionDone;
    //# int actionMenuX;
    //# /** Position of a script, and which file it is in; see loadScript. */
    //# int scriptOffset;
    //# /** What to do if a script has nothing for the event; see Reaction. */
    //# int reaction;
    //# // Removed fields that left only their places in the constant pool: five here and one
    //# // below. That they were constants, and their names, are guesses.
    //# static final int UNKNOWN3 = 0;
    //# static final int UNKNOWN4 = 0;
    //# static final int UNKNOWN5 = 0;
    //# static final int UNKNOWN6 = 0;
    //# static final int UNKNOWN7 = 0;
    //# byte line;
    //# byte visibleItems;
    //# byte argumentIndex = -1;
    //# /** The timer that has just fired. The original name; the constant pool shows it. */
    //# byte h = -1;
    //# /** Whose inventory is in use. */
    //# byte character;
    //# /** The last key as one of Input, or 0 when it has been handled. */
    //# byte key;
    //# /** The same, but kept until the next key. */
    //# byte lastKey;
    //# byte firstItem;
    //# byte eventCount;
    //# byte firstRoom;
    //# byte roomCount;
    //# byte objectCount;
    //# static final int UNKNOWN8 = 0;
    //# /** Number of script variables. The name is original too. */
    //# byte k;
    //# byte loadedScript;
    //# byte mode;
    //# /** The mode to go back to after a script. */
    //# byte returnMode;
    //# // What the game is doing; see update()
    //# /** Only used within one step, when a text was closed early. */
    //# static final int MODE_DONE = 0;
    //# /** An action is over; back to the menus. */
    //# static final int MODE_READY = 2;
    //# /** Choosing a menu. */
    //# static final int MODE_MENU = 3;
    //# /** A menu is open. */
    //# static final int MODE_ITEMS = 5;
    //# /** An entry was chosen. */
    //# static final int MODE_ITEM_CHOSEN = 6;
    //# /** Showing a long text. */
    //# static final int MODE_TEXT = 10;
    //# static final int MODE_TEXT_UNUSED = 11;
    //# /** A script has set a new long text. */
    //# static final int MODE_NEW_TEXT = 12;
    //# /** Opening the chosen menu. */
    //# static final int MODE_OPEN_ITEMS = 14;
    //# /** Choosing what to do with an object of the inventory. */
    //# static final int MODE_ACTIONS = 17;
    //# /** An object of the inventory was chosen. */
    //# static final int MODE_OBJECT_CHOSEN = 19;
    //# /** Choosing what to use the object with or talk about it to. */
    //# static final int MODE_TARGETS = 20;
    //# /** Start of the game: ask about a saved game if there is one. */
    //# static final int MODE_START = 22;
    //# /** Asking whether to continue the saved game. */
    //# static final int MODE_ASK_CONTINUE = 23;
    //# /** The story is over. */
    //# static final int MODE_WON = 24;
    //# /** The final text is up, and nothing follows it. */
    //# static final int MODE_THE_END = 25;
    //# /** The end of the text was reached. */
    //# static final int MODE_TEXT_READ = 28;
    //# /** Asking whether a new game may replace the saved one. */
    //# static final int MODE_ASK_OVERWRITE = 29;
    //# static final int MODE_UNUSED = 31;
    //# /** A script has just run or was interrupted. */
    //# static final int MODE_SCRIPT = 32;
    //# static final int MODE_ANIMATION = 33;
    //# byte itemCount;
    //# /** The highlighted entry of the open menu. */
    //# byte selection;
    //# /** The current menu; see Menu. */
    //# byte menu;
    //# /** 1 if a long text waits to be shown. */
    //# byte textPending;
    //# boolean firstPaint = true;
    //# /** The end of the long text is visible. */
    //# boolean textDone;
    //# boolean textHidden;
    //# boolean itemsOpen;
    //# boolean introduction;
    //# boolean itemsPainted;
    //# String event;
    //# String caption;
    //# String[] message;
    //# String[] menuNames = new String[7];
    //# String[] objectNames;
    //# String[] eventNames;
    //# String[] roomNames;
    //# StringBuffer[] textLines;
    //# /** The entries of the open menu. */
    //# StringBuffer[] items = new StringBuffer[Limit.INVENTORY];
    //# Vector longTextLines;
    //# Vector messageLines;
    //# Vector targets;
    //# Image frameImage;
    //# Image backgroundImage;
    //# Image menuImage;
    //# Image arrowsImage;
    //# Font font;
    //# String[] actionNames;
    //# int itemMenuWidth;
    //# int itemWidth;
    //# // Used by wrapText
    //# int textLength;
    //# int textPosition;
    //# int breaks;
    //# int lineWidth;
    //# int lineStart;
    //# int lineLength;
    //# short[] lineBreaks = new short[25];
    //# /** The current character in wrapText. The original name again. */
    //# char c;
    //# StringBuffer lineBuffer = new StringBuffer();
    //# boolean lineComplete;
    //#
    //# // Script interpreter
    //# /** What the event is about; see Argument. */
    //# String[] arguments;
    //# /** The next instruction in script. */
    //# int codePosition;
    //# int stackPosition;
    //# /** ScriptKind.ROOM or ScriptKind.OBJECT; also the index into numbers and scriptNames. */
    //# int scriptKind;
    //# byte[] stack;
    //# StringBuffer[] lookItems = new StringBuffer[Limit.MENU_ITEMS];
    //# StringBuffer[] useItems = new StringBuffer[Limit.MENU_ITEMS];
    //# StringBuffer[] walkItems = new StringBuffer[Limit.MENU_ITEMS];
    //# StringBuffer[] takeItems = new StringBuffer[Limit.MENU_ITEMS];
    //# StringBuffer[] talkItems = new StringBuffer[Limit.MENU_ITEMS];
    //# StringBuffer[][] inventory = new StringBuffer[2][Limit.INVENTORY];
    //# /** Entries per menu: look, use, take, walk, talk, inventory. */
    //# byte[] itemCounts = new byte[Menu.COUNT];
    //# StringBuffer messageText = new StringBuffer();
    //# StringBuffer longText = new StringBuffer();
    //# byte[] stateBytes;
    //# String savedState;
    //# StringBuffer inventoryText = new StringBuffer();
    //# String savedInventory;
    //# StringBuffer nextRoom = new StringBuffer();
    //# ScriptValue[] variables;
    //# byte[] timerDelays = new byte[Limit.TIMERS];
    //# long[] timerStarts = new long[Limit.TIMERS];
    //# String[] timerEvents = new String[Limit.TIMERS];
    //# byte timerCount;
    //# boolean gameWon;
    //# /** True until the script reaches its end, even while it waits for a text. */
    //# boolean scriptRunning;
    //# /** Always 0; scripts cannot add pictures in this version. */
    //# byte pictureCount;
    //# /** Loop counters and a digit that are fields. */
    //# int position;
    //# int digit;
    //# int position2;
    //# StringBuffer savedItem = new StringBuffer();
    //# boolean found;
    //# boolean eventFound;
    //# boolean timerSet;
    //# String[] pictureNames = new String[Limit.PICTURES];
    //# Image[] pictures = new Image[Limit.PICTURES];
    //# short[] pictureX = new short[Limit.PICTURES];
    //# short[] pictureY = new short[Limit.PICTURES];
    //# byte[] pictureLayer = new byte[Limit.PICTURES];
    //# boolean[] pictureVisible = new boolean[Limit.PICTURES];
    //# String[] scriptEvents = new String[Limit.SCRIPT_EVENTS];
    //# /** Start of each event in the script, relative to the start of the script. */
    //# short[] eventOffsets = new short[Limit.SCRIPT_EVENTS];
    //# byte eventIndex;
    //# String[] scriptNames = new String[2];
    //# /** Where each script starts. */
    //# int[] numbers = new int[2];
    //# byte room;
    //#
    //# /** Removed from the shipped class with setActive and isActive, which are all that used it. */
    //# boolean active;
    //# static final int VARIABLES = 95;
    //# static final int TEXT_LINES = 4;
    //# static final int UNKNOWN9 = 0;
    //#
    //#else
    //#if 1.1.3-132x176 1.1.3-128x128
    //# /** The same as midlet. */
    //# public DeserterMidlet owner;
    //#endif
    int loadedScript;

    // The adventure: texts, rooms and objects
    static final int VARIABLES = 103;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public Vector messageLines = new Vector();
    //#else
    public Vector messageLines;
    //#endif
    public String caption;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public int[] itemWidths = new int[Menu.COUNT];
    //#else
    public int[] itemWidths;
    //#endif
    public String[] objectNames;
    public String[] message;
    public String[] eventNames;
    public int[] roomOffsets;
    public int[] objectOffsets;
    public String event;
    /** Entries per menu: look, use, take, walk, talk, inventory. */
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public byte[] itemCounts = new byte[Menu.COUNT];
    //# public StringBuffer[] lookItems = new StringBuffer[Limit.MENU_ITEMS];
    //# public StringBuffer[] useItems = new StringBuffer[Limit.MENU_ITEMS];
    //# public StringBuffer[] walkItems = new StringBuffer[Limit.MENU_ITEMS];
    //# public StringBuffer[] takeItems = new StringBuffer[Limit.MENU_ITEMS];
    //# public StringBuffer[] talkItems = new StringBuffer[Limit.MENU_ITEMS];
    //# public StringBuffer[][] inventory = new StringBuffer[2][Limit.INVENTORY];
    //#else
    public byte[] itemCounts;
    public StringBuffer[] lookItems;
    public StringBuffer[] useItems;
    public StringBuffer[] walkItems;
    public StringBuffer[] takeItems;
    public StringBuffer[] talkItems;
    public StringBuffer[][] inventory;
    //#endif
    /** What to do if a script has nothing for the event; see Reaction. */
    public byte reaction;
    /** 1 if a long text waits to be shown. */
    public byte textPending;
    /** The sprite that the script waits for, or -1. */
    public byte awaitedSprite = -1;
    /** Whose inventory is in use. */
    public byte character;
    public byte spritesLoaded;
    //#if 1.1.8 1.3.1
    //# static final int TEXT_LINES = 4;
    //#elif 1.1.8-128x128 1.1.5-176x182 1.1.3-128x128
    //# static final int TEXT_LINES = 5;
    //#elif 1.1.3-132x176
    //# static final int TEXT_LINES = 11;
    //#else
    static final int TEXT_LINES = 9;
    //#endif
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public int scriptPosition;
    //#else
    public int scriptPosition = 0;
    //#endif
    public int variableCount;
    /** The highlighted entry of the open menu. */
    public int selection;
    /** The current menu; see Menu. */
    public int menu;
    public int itemCount;
    public int roomCount;
    public int objectCount;
    /** Position of a script, and which file it is in; see loadScript. */
    public int scriptOffset;
    public int eventCount;
    public int backgroundId;
    public int timerIndex;
    public Image backgroundImage;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128 1.1.8 1.3.1
    //# /** Removed from the shipped class with setActive and isActive, which are all that used it. */
    //# boolean active;
    //#endif
    /** The entries of the open menu. */
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public StringBuffer[] items = new StringBuffer[Limit.INVENTORY];
    //#else
    public StringBuffer[] items;
    //#endif
    public boolean itemsChanged;
    public boolean messagePending;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# /** Never true in this version. */
    //# public boolean itemAdded;
    //#endif
    public boolean sceneChanged;
    public boolean captionChanged;
    //#if 1.7.3
    public boolean itemAdded;
    //#endif
    //#if 1.3.1 1.7.3
    public boolean backgroundChanged;
    //#endif
    public int spriteCount;
    public int widestItem;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public boolean[] spritePaused = new boolean[Limit.SPRITES];
    //#else
    public boolean[] spritePaused;
    //#endif
    public AnimatedSprite[] sprites;
    /** Index into sprites for the numbers that scripts use. */
    public byte[] spriteIndex;
    public byte[] spriteSequence;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public String[] pictureNames = new String[Limit.PICTURES];
    //#else
    public String[] pictureNames;
    //#endif
    public Image[] pictures;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public short[] pictureIds = new short[Limit.PICTURES];
    //# public short[] pictureX = new short[Limit.PICTURES];
    //# public short[] pictureY = new short[Limit.PICTURES];
    //# /** Pictures are drawn from layer 1 upwards. */
    //# public byte[] pictureLayer = new byte[Limit.PICTURES];
    //# /** 1 if the picture is drawn over the sprites. */
    //# public byte[] pictureInFront = new byte[Limit.PICTURES];
    //# public boolean[] pictureVisible = new boolean[Limit.PICTURES];
    //#else
    public short[] pictureIds;
    public short[] pictureX;
    public short[] pictureY;
    /** Pictures are drawn from layer 1 upwards. */
    public byte[] pictureLayer;
    /** 1 if the picture is drawn over the sprites. */
    public byte[] pictureInFront;
    public boolean[] pictureVisible;
    //#endif

    // Script interpreter
    public byte[] script;
    /** What the event is about; see Argument. */
    public String[] arguments;
    public String[] roomNames;
    /** The next instruction in script. */
    int codePosition;
    int stackPosition;
    /** ScriptKind.ROOM or ScriptKind.OBJECT; also the index into numbers and scriptNames. */
    public int scriptKind;
    public byte[] stack;
    /** Holds one value between instructions. */
    ScriptValue register;
    /** The operands and result of the current instruction. */
    ScriptValue second;
    ScriptValue first;
    ScriptValue result;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public byte[] inventoryCounts = new byte[2];
    //# public StringBuffer messageText = new StringBuffer();
    //# public StringBuffer longText = new StringBuffer();
    //# public StringBuffer inventoryText = new StringBuffer();
    //#else
    public byte[] inventoryCounts;
    public StringBuffer messageText;
    public StringBuffer longText;
    public StringBuffer inventoryText;
    //#endif
    public String savedState;
    public String savedInventory;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public StringBuffer nextRoom = new StringBuffer();
    //#else
    public StringBuffer nextRoom;
    //#endif
    public byte[] stateBytes;
    public byte[] byteVariables;
    /** Type of each script variable; the value is in byteVariables or booleanVariables. */
    public byte[] variableTypes;
    public boolean[] booleanVariables;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public byte[] timerDelays = new byte[Limit.TIMERS];
    //# public long[] timerStarts = new long[Limit.TIMERS];
    //# public String[] timerEvents = new String[Limit.TIMERS];
    //#else
    public byte[] timerDelays;
    public long[] timerStarts;
    public String[] timerEvents;
    //#endif
    public byte timerCount;
    public boolean gameWon = false;
    /** True until the script reaches its end, even while it waits for a text or an animation. */
    public boolean scriptRunning = false;
    public byte pictureCount = 0;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128 1.1.8 1.3.1
    //# /** Loop counters and a digit that are fields. */
    //# public int position;
    //# public int digit;
    //# public int position2;
    //# public StringBuffer savedItem = new StringBuffer();
    //# boolean found;
    //#else
    public StringBuffer savedItem = new StringBuffer();
    //#endif
    boolean eventFound;
    boolean timerSet = false;
    public String[] scriptEvents;
    /** Start of each event in the script, relative to the start of the script. */
    public short[] eventOffsets;
    public byte eventIndex;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public String[] scriptNames = new String[2];
    //#else
    public String[] scriptNames;
    //#endif

    // What the game is doing; see update()
    /** Only used within one step, when a text was closed early. */
    static final int MODE_DONE = 0;
    /** An action is over; back to the menus. */
    static final int MODE_READY = 2;
    /** Choosing a menu. */
    static final int MODE_MENU = 3;
    /** A menu is open. */
    static final int MODE_ITEMS = 5;
    /** An entry was chosen. */
    static final int MODE_ITEM_CHOSEN = 6;
    /** Showing a long text. */
    static final int MODE_TEXT = 10;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# static final int MODE_TEXT_UNUSED = 11;
    //#elif 1.1.8 1.3.1
    //# /** Choosing what to do with an object of the inventory. */
    //# static final int MODE_ACTIONS = 17;
    //#else
    /** Opening the chosen menu. */
    static final int MODE_OPEN_ITEMS = 14;
    //#endif
    //#if 1.1.3-132x176 1.1.3-128x128
    //# /** Choosing what to use the object with or talk about it to. */
    //# static final int MODE_TARGETS = 20;
    //# /** Start of the game: ask about a saved game if there is one. */
    //# static final int MODE_START = 22;
    //# /** Asking whether to continue the saved game. */
    //# static final int MODE_ASK_CONTINUE = 23;
    //# /** The story is over. */
    //# static final int MODE_WON = 24;
    //# /** The final text is up, and nothing follows it. */
    //# static final int MODE_THE_END = 25;
    //# /** The end of the text was reached. */
    //# static final int MODE_TEXT_READ = 28;
    //# /** Asking whether a new game may replace the saved one. */
    //# static final int MODE_ASK_OVERWRITE = 29;
    //# /** A script has just run or was interrupted. */
    //# static final int MODE_SCRIPT = 32;
    //# /** Waiting for an animation. */
    //# static final int MODE_ANIMATION = 33;
    //# /** The final text was just set. */
    //# static final int MODE_WON_TEXT = 34;
    //#endif
    /** A script has set a new long text. */
    static final int MODE_NEW_TEXT = 12;
    // The constants with one letter were removed from the shipped class. Their names are probably
    // real: these letters stayed in this place in the constant pool, because something else had
    // the same name or got it from RetroGuard.
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128 1.1.8 1.3.1
    //# /** Opening the chosen menu. */
    //# static final int MODE_OPEN_ITEMS = 14;
    //#else
    static final int h = 0;
    //#endif
    //#if 1.1.8 1.3.1
    //# static final int i = 0;
    //#else
    /** Choosing what to do with an object of the inventory. */
    static final int MODE_ACTIONS = 17;
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# static final int MODE_BLANK = 18;
    //#else
    static final int j = 0;
    //#endif
    /** An object of the inventory was chosen. */
    static final int MODE_OBJECT_CHOSEN = 19;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# static final int h = 0;
    //# static final int i = 0;
    //# static final int j = 0;
    //# static final int k = 0;
    //#endif
    static final int l = 0;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128 1.1.8 1.3.1
    //# static final int z = 0;
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# static final int c = 0;
    //#endif
    //#if 1.1.8 1.3.1 1.7.3
    /** Choosing what to use the object with or talk about it to. */
    static final int MODE_TARGETS = 20;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128 1.1.8 1.3.1
    //# /** Start of the game: ask about a saved game if there is one. */
    //# static final int MODE_START = 22;
    //# /** Asking whether to continue the saved game. */
    //# static final int MODE_ASK_CONTINUE = 23;
    //#endif
    /** The story is over. */
    static final int MODE_WON = 24;
    /** The final text is up, and nothing follows it. */
    static final int MODE_THE_END = 25;
    /** The end of the text was reached. */
    static final int MODE_TEXT_READ = 28;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128 1.1.8 1.3.1
    //# /** Asking whether a new game may replace the saved one. */
    //# static final int MODE_ASK_OVERWRITE = 29;
    //#else
    static final int MODE_UNUSED_29 = 29;
    //#endif
    /** A script has just run or was interrupted. */
    static final int MODE_SCRIPT = 32;
    /** Waiting for an animation. */
    static final int MODE_ANIMATION = 33;
    /** The final text was just set. */
    static final int MODE_WON_TEXT = 34;
    //#endif

    /** Where each script starts. The original name is unknown, but another class used it too. */
    //#if 1.1.3-132x176 1.1.3-128x128
    //# public int[] numbers = new int[2];
    //#else
    public int[] numbers;
    //#endif
    public int room;

    // In-game display
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
    /** The same as midlet. */
    public DeserterMidlet owner;
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# short[] menuX;
    //# /** One more than the first visible line of longTextLines. */
    //# int textLine;
    //# int firstItem;
    //# int line;
    //# int actionMenuWidth;
    //# /** A loop counter that is a field, like line above. */
    //# int counter;
    //# int chosenAction;
    //# int highlighted;
    //# int actionDone;
    //# int actionMenuX;
    //# int mode;
    //# /** The mode to go back to after a script. */
    //# int returnMode;
    //# byte argumentIndex = -1;
    //# byte keyUp;
    //# /** Set to 0 for every room, but nothing uses it. */
    //# byte unusedCount;
    //# byte firstRoom;
    //# int visibleItems;
    //# long now;
    //# /** Bits of the keys that are down, or 0 when they have been handled. */
    //# long keyBits;
    //# /** When update last looked at the timers. */
    //# long lastTimerCheck;
    //# /** The last key as one of Input. action is the same, but is used up by update. */
    //# long key;
    //# long action;
    //# /** The end of the long text is visible. */
    //# boolean textDone;
    //# boolean textHidden;
    //# boolean itemsOpen;
    //# boolean introduction;
    //#if 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# /** Show that the next room is being loaded. */
    //# boolean loadingRoom;
    //#endif
    //# boolean itemsPainted;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# String[] menuNames = new String[7];
    //#else
    //# String[] menuNames;
    //#endif
    //# StringBuffer[] textLines;
    //# Vector longTextLines;
    //# Vector targets;
    //# Image frameImage;
    //# Image mulderImage;
    //# Image scullyImage;
    //# Image fontImage;
    //# Image menuImage;
    //# Image arrowsImage;
    //# String[] actionNames;
    //# int itemMenuWidth;
    //# int itemMenuX;
    //# int itemMenuY;
    //# /** The step of each sprite when it was last drawn. */
    //#if 1.1.3-132x176 1.1.3-128x128
    //# int[] lastSteps = new int[Limit.SPRITES];
    //#else
    //# int[] lastSteps;
    //#endif
    //# // Used by drawText
    //# int cellWidth;
    //# int index;
    //# int column;
    //# int offset;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182
    //# /** The characters in fontImage, 22 in a row. */
    //# String fontCharacters = " ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz\u00c4\u00d6\u00dc\u00e4\u00f6\u00fc\u00df.,;-+!?\"'><$():/1234567890*&";
    //#endif
    //# // Used by wrapText
    //# int textLength;
    //# int textPosition;
    //# int breaks;
    //# int lineWidth;
    //# int lineStart;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# int[] lineBreaks = new int[20];
    //#else
    //# int[] lineBreaks;
    //#endif
    //# char letter;
    //#if 1.1.3-132x176 1.1.3-128x128
    //# StringBuffer lineBuffer = new StringBuffer();
    //#else
    //# StringBuffer lineBuffer;
    //#endif
    //# boolean lineComplete;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182
    //#
    //# // The other values of mode. The constant pool suggests that they came last in these versions.
    //# /** Choosing what to use the object with or talk about it to. */
    //# static final int MODE_TARGETS = 20;
    //# /** Start of the game: ask about a saved game if there is one. */
    //# static final int MODE_START = 22;
    //# /** Asking whether to continue the saved game. */
    //# static final int MODE_ASK_CONTINUE = 23;
    //# /** The story is over. */
    //# static final int MODE_WON = 24;
    //# /** The final text is up, and nothing follows it. */
    //# static final int MODE_THE_END = 25;
    //# /** The end of the text was reached. */
    //# static final int MODE_TEXT_READ = 28;
    //# /** Asking whether a new game may replace the saved one. */
    //# static final int MODE_ASK_OVERWRITE = 29;
    //# /** A script has just run or was interrupted. */
    //# static final int MODE_SCRIPT = 32;
    //# /** Waiting for an animation. */
    //# static final int MODE_ANIMATION = 33;
    //# /** The final text was just set. */
    //# static final int MODE_WON_TEXT = 34;
    //#endif
    //#else
    //#if 1.1.8
    //# /** Where update is, for debugging; nothing shows it. */
    //# int progressCode;
    //#endif
    /** One more than the first visible line of longTextLines. */
    int textLine;
    short[] lineBreaks = new short[25];
    short[] menuX;
    int actionMenuWidth;
    /** A loop counter that is a field, like line below. */
    int counter;
    int chosenAction;
    int highlighted;
    int actionDone;
    int actionMenuX;
    int firstItem;
    /** The mode to go back to after a script. */
    int returnMode;
    int visibleItems;
    int itemMenuX;
    int itemMenuY;
    byte argumentIndex = -1;
    byte shakeY;
    byte shakeX;
    byte keyUp;
    byte firstRoom;
    long frameTime;
    long lastPaint;
    //#if 1.1.8 1.3.1
    //# /** Bits of the keys that are down, or 0 when they have been handled. */
    //# long keyBits;
    //#else
    long unusedTime;
    //#endif
    /** The last key as one of Input. action is the same, but is used up by update. */
    long key;
    long action;
    //#if 1.1.8 1.3.1
    //# /** When the story ended; nothing uses it. */
    //# long wonTime;
    //#endif
    /** The end of the long text is visible. */
    boolean textDone;
    boolean textHidden;
    boolean itemsOpen;
    /** Also draw the upper part of the frame. */
    boolean paintAll = true;
    //#if 1.1.8 1.3.1
    //# boolean unusedFlag = true;
    //# boolean firstPaint = true;
    //# boolean introduction;
    //#else
    boolean firstPaint = true;
    boolean introduction;
    boolean savedGame;
    //#endif
    boolean itemsPainted;
    String[] menuNames = new String[7];
    StringBuffer[] textLines;
    Vector longTextLines;
    Vector targets;
    Image mulderImage;
    Image scullyImage;
    Image frameImage;
    Image fontImage;
    Image menuImage;
    Image arrowsImage;
    String[] actionNames;
    int itemMenuWidth;
    int mode;
    int line;
    /** The characters in fontImage, 22 in a row. */
    //#if 1.1.8
    //# String fontCharacters = " ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz\u00c4\u00d6\u00dc\u00e4\u00f6\u00fc\u00df.,;-+!?\"'><$():/1234567890*\u00e7\u00e2\u00e0\u00e1\u00ea\u00e8\u00e9\u00ee\u00f4\u00f2\u00f3\u00fb\u00f9\u00fa\u00ab\u00bb&";
    //#else
    String fontCharacters = " ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz\u00c4\u00d6\u00dc\u00e4\u00f6\u00fc\u00df.,;-+!?\"'><$():/1234567890*\u00e7\u00e2\u00e0\u00e1\u00ea\u00e8\u00e9\u00ee\u00f4\u00f2\u00f3\u00fb\u00f9\u00fa\u00ab\u00bb&\u00f1\u00ed\u00a1\u00bf_\u00ba\u00c9\u00ec\u00c8\u00c0\u00ef\u00c7\u00ca";
    //#endif
    byte[][] unusedData = new byte[5][];
    //#endif
    //#endif

    //#if 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia
    //# // ---- Drawing on the screen ----
    //#
    //# public void initBuffer(DeserterMidlet midlet) {
    //#     this.midlet = midlet;
    //# }
    //#
    //# public void refresh() {
    //#     repaint();
    //#     serviceRepaints();
    //# }
    //#
    //#endif
    //#if 1.1.3-nokia
    //# public void paint(Graphics g) {
    //#     try {
    //#         g.setClip(0, 0, getWidth(), getHeight());
    //#         draw(g);
    //#     } catch (Exception e) {
    //#         midlet.showAlert("paintFrame: " + e);
    //#     }
    //# }
    //#
    //# // ---- Pixel buffer ----
    //#
    //# // Removed from the shipped class as unused: from here to getHeight. The constant pool shows that
    //# // the pixels were shorts, the format of the Nokia API, and that something here used
    //# // useLinePixels, 65536 and 65535. The code is that of the other versions.
    //#
    //# public void refresh(Graphics g) {
    //#     if (bufferChanged) {
    //#         g.setClip(bufferX, bufferY, bufferWidth, bufferHeight);
    //#         DirectUtils.getDirectGraphics(g).drawPixels(pixels, true, 0, bufferWidth, bufferX, bufferY,
    //#                 bufferWidth, bufferHeight, 0, DirectGraphics.TYPE_USHORT_4444_ARGB);
    //#         clearBuffer();
    //#     }
    //# }
    //#
    //# public void clearBuffer() {
    //#     for (int i = 0; i < pixels.length; i++) {
    //#         pixels[i] = TRANSPARENT;
    //#     }
    //#     bufferChanged = false;
    //# }
    //#
    //# protected void allocateBuffer() {
    //#     if (pixels == null) {
    //#         pixels = new short[bufferWidth * (useLinePixels ? bufferHeight + 1 : bufferHeight)];
    //#     }
    //# }
    //#
    //# /** Copy an indexed-colour picture into the pixel buffer; packed ones have two pixels per byte. */
    //# public void drawPacked(Graphics g, byte[] data, boolean packed, int width, int height, short[] palette,
    //#         int x, int y, boolean flipX, boolean flipY, int left, int top, int right, int bottom) {
    //#     int to;
    //#     int toSkip;
    //#     int from;
    //#     int firstRow = 0;
    //#     int firstColumn = 0;
    //#     int fromSkip;
    //#     int a;
    //#     int fullWidth = width;
    //#     int fullHeight = height;
    //#     short color;
    //#     x += g.getTranslateX();
    //#     y += g.getTranslateY();
    //#     x -= bufferX;
    //#     y -= bufferY;
    //#     left -= bufferX;
    //#     top -= bufferY;
    //#     right -= bufferX;
    //#     bottom -= bufferY;
    //#     if (left < 0) {
    //#         left = 0;
    //#     }
    //#     if (right > bufferWidth) {
    //#         right = bufferWidth;
    //#     }
    //#     if (top < 0) {
    //#         top = 0;
    //#     }
    //#     if (bottom > bufferHeight) {
    //#         bottom = bufferHeight;
    //#     }
    //#     if (y < top) {
    //#         if ((height += y - top) <= 0) {
    //#             return;
    //#         }
    //#         firstRow = -(y - top);
    //#         y = top;
    //#     }
    //#     if (y + height > bottom) {
    //#         if ((height = bottom - y) <= 0) {
    //#             return;
    //#         }
    //#     }
    //#     if (x < left) {
    //#         if ((width += x - left) <= 0) {
    //#             return;
    //#         }
    //#         firstColumn = -(x - left);
    //#         x = left;
    //#     }
    //#     if (x + width > right) {
    //#         if ((width = right - x) <= 0) {
    //#             return;
    //#         }
    //#     }
    //#     to = y * bufferWidth + x;
    //#     toSkip = bufferWidth - width;
    //#     allocateBuffer();
    //#     if (flipY) {
    //#         firstRow = fullHeight - 1 - firstRow;
    //#     }
    //#     if (flipX) {
    //#         firstColumn = fullWidth - 1 - firstColumn;
    //#     }
    //#     if (packed) {
    //#         boolean oddStart = (firstColumn & 1) == 1;
    //#         boolean oddEnd = (firstColumn + width & 1) == 1;
    //#         fullWidth = fullWidth + 1 >> 1;
    //#         if (!flipX) {
    //#             width = (firstColumn & 1) + width + 1 >> 1;
    //#             if (!flipY) {
    //#                 fromSkip = fullWidth - width;
    //#             } else {
    //#                 fromSkip = -fullWidth - width;
    //#             }
    //#         } else {
    //#             width = 1 - (firstColumn & 1) + width + 1 >> 1;
    //#             fromSkip = fullWidth + width;
    //#             oddStart = !oddStart;
    //#             oddEnd = !oddEnd;
    //#         }
    //#         from = firstRow * fullWidth + (firstColumn >> 1);
    //#         if (oddStart) {
    //#             width--;
    //#         }
    //#         if (oddEnd) {
    //#             width--;
    //#         }
    //#         if (!flipX) {
    //#             for (int i = height; i > 0; i--) {
    //#                 if (oddStart) {
    //#                     a = data[from++];
    //#                     if ((color = palette[a & 0x0F]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 for (int j = width; j > 0; j--) {
    //#                     a = data[from++];
    //#                     if ((color = palette[a & 0xF0]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                     if ((color = palette[a & 0x0F]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 if (oddEnd) {
    //#                     a = data[from++];
    //#                     if ((color = palette[a & 0xF0]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 to += toSkip;
    //#                 from += fromSkip;
    //#             }
    //#         } else {
    //#             for (int i = height; i > 0; i--) {
    //#                 if (oddStart) {
    //#                     a = data[from--];
    //#                     if ((color = palette[a & 0xF0]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 for (int j = width; j > 0; j--) {
    //#                     a = data[from--];
    //#                     if ((color = palette[a & 0x0F]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                     if ((color = palette[a & 0xF0]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 if (oddEnd) {
    //#                     a = data[from--];
    //#                     if ((color = palette[a & 0x0F]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 to += toSkip;
    //#                 from += fromSkip;
    //#             }
    //#         }
    //#     } else {
    //#         if (!flipX) {
    //#             if (!flipY) {
    //#                 fromSkip = fullWidth - width;
    //#             } else {
    //#                 fromSkip = -fullWidth - width;
    //#             }
    //#         } else {
    //#             fromSkip = fullWidth + width;
    //#         }
    //#         from = firstRow * fullWidth + firstColumn;
    //#         if (!flipX) {
    //#             for (int i = height; i > 0; i--) {
    //#                 for (int j = width; j > 0; j--) {
    //#                     if ((color = palette[data[from++]]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 to += toSkip;
    //#                 from += fromSkip;
    //#             }
    //#         } else {
    //#             for (int i = height; i > 0; i--) {
    //#                 for (int j = width; j > 0; j--) {
    //#                     if ((color = palette[data[from--]]) != TRANSPARENT) {
    //#                         pixels[to] = color;
    //#                     }
    //#                     to++;
    //#                 }
    //#                 to += toSkip;
    //#                 from += fromSkip;
    //#             }
    //#         }
    //#     }
    //#     bufferChanged = true;
    //# }
    //#
    //# /** The same, stretched to another size. Positions in the picture are 16.16 fixed point. */
    //#
    //# public void drawPacked(Graphics g, byte[] data, boolean packed, int width, int height, short[] palette,
    //#
    //#         int x, int y, int toWidth, int toHeight, boolean flipX, boolean flipY,
    //#         int left, int top, int right, int bottom) {
    //#     int fromY = 0;
    //#     int rowStart;
    //#     int firstX = 0;
    //#     int fromX;
    //#     int to = 0;
    //#     int toSkip;
    //#     int stepY;
    //#     int stepX;
    //#     int j;
    //#     int i;
    //#     short color;
    //#     if (toWidth == 0 || toHeight == 0) {
    //#         return;
    //#     }
    //#     stepY = height * 65536 / toHeight;
    //#     stepX = width * 65536 / toWidth;
    //#     x += g.getTranslateX();
    //#     y += g.getTranslateY();
    //#     x -= bufferX;
    //#     y -= bufferY;
    //#     left -= bufferX;
    //#     top -= bufferY;
    //#     right -= bufferX;
    //#     bottom -= bufferY;
    //#     if (left < 0) {
    //#         left = 0;
    //#     }
    //#     if (right > bufferWidth) {
    //#         right = bufferWidth;
    //#     }
    //#     if (top < 0) {
    //#         top = 0;
    //#     }
    //#     if (bottom > bufferHeight) {
    //#         bottom = bufferHeight;
    //#     }
    //#     if (y < top) {
    //#         if ((toHeight += y - top) <= 0) {
    //#             return;
    //#         }
    //#         fromY += (top - y) * stepY;
    //#         y = top;
    //#     }
    //#     if (y + toHeight > bottom) {
    //#         if ((toHeight = bottom - y) <= 0) {
    //#             return;
    //#         }
    //#     }
    //#     if (x < left) {
    //#         if ((toWidth += x - left) <= 0) {
    //#             return;
    //#         }
    //#         firstX += (left - x) * stepX;
    //#         x = left;
    //#     }
    //#     if (x + toWidth > right) {
    //#         if ((toWidth = right - x) <= 0) {
    //#             return;
    //#         }
    //#     }
    //#     to = y * bufferWidth + x;
    //#     toSkip = bufferWidth - toWidth;
    //#     if (flipX) {
    //#         firstX = (width - 1 << 16) + 65535 - firstX;
    //#         stepX = -stepX;
    //#     } else if (flipY) {
    //#         fromY = (height - 1 << 16) + 65535 - fromY;
    //#         stepY = -stepY;
    //#     }
    //#     allocateBuffer();
    //#     if (packed) {
    //#         int rowBytes = width + 1 >> 1;
    //#         for (i = toHeight; i > 0; i--) {
    //#             rowStart = (fromY >> 16) * rowBytes;
    //#             fromX = firstX;
    //#             for (j = toWidth; j > 0; j--) {
    //#                 if ((fromX & 65536) == 0) {
    //#                     color = palette[data[rowStart + (fromX >> 17)] & 0xF0];
    //#                 } else {
    //#                     color = palette[data[rowStart + (fromX >> 17)] & 0x0F];
    //#                 }
    //#                 if (color != TRANSPARENT) {
    //#                     pixels[to] = color;
    //#                 }
    //#                 to++;
    //#                 fromX += stepX;
    //#             }
    //#             fromY += stepY;
    //#             to += toSkip;
    //#         }
    //#     } else {
    //#         for (i = toHeight; i > 0; i--) {
    //#             rowStart = (fromY >> 16) * width;
    //#             fromX = firstX;
    //#             for (j = toWidth; j > 0; j--) {
    //#                 if ((color = palette[data[rowStart + (fromX >> 16)]]) != TRANSPARENT) {
    //#                     pixels[to] = color;
    //#                 }
    //#                 to++;
    //#                 fromX += stepX;
    //#             }
    //#             fromY += stepY;
    //#             to += toSkip;
    //#         }
    //#     }
    //#     bufferChanged = true;
    //# }
    //#
    //# public int getHeight() {
    //#     return Layout.HEIGHT;
    //# }
    //#elif 1.1.3-128x128 1.1.5-176x182
    //# // The constant pool shows that this parameter was not called g. The name is a guess.
    //# public void paint(Graphics graphics) {
    //#     try {
    //#         graphics.setClip(0, 0, getWidth(), getHeight());
    //#         draw(graphics);
    //#     } catch (Exception e) {
    //#     }
    //# }
    //#
    //#else
    // ---- Pixel buffer ----

    //#if 1.1.5 1.1.8-128x128
    //# // Removed from the shipped class as unused. The constant pool suggests that a removed method
    //# // with a type of its own came first; everything else about it is a guess.
    //# public void createBuffer(DeserterMidlet midlet, int frameDelay) {
    //# }
    //#
    //#endif
    public void initBuffer(DeserterMidlet midlet) {
        this.midlet = midlet;
        setFullScreenMode(true);
        setBufferBounds(0, 0, getWidth(), getHeight());
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
        //# graphics = getGraphics();
        //#endif
    }

    public void refresh() {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
        //# try {
        //#     draw(graphics);
        //#     flushGraphics();
        //# } catch (Exception e) {
        //#     graphics = getGraphics();
        //# }
        //#else
        repaint();
        serviceRepaints();
        //#endif
    }

    //#if 1.3.1 1.7.3
    public void paint(Graphics g) {
    //#endif
        //#if 1.7.3
        try {
            draw(g);
        } catch (Exception e) {
        }
        //#endif
    //#if 1.3.1 1.7.3
    }
    //#endif

    public void setBufferBounds(int x, int y, int width, int height) {
        bufferX = x;
        bufferY = y;
        if (width != bufferWidth || height != bufferHeight) {
            pixels = linePixels = null;
        }
        bufferWidth = width;
        bufferHeight = height;
    }

    // Removed from the shipped class as unused; it used the flag and set the clip area.
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176
    //# public void refresh(Graphics g) {
    //#     if (bufferChanged) {
    //#         g.setClip(bufferX, bufferY, bufferWidth, bufferHeight);
    //#         g.drawRGB(pixels, 0, bufferWidth, bufferX, bufferY, bufferWidth, bufferHeight, true);
    //#     }
    //# }
    //#else
    // The constant pool suggests that it had the same name as one of the removed constants.
    //#if 1.7.3
    public void h(Graphics g) {
    //#else
    //# public void i(Graphics g) {
    //#endif
        if (bufferChanged) {
            g.setClip(bufferX, bufferY, bufferWidth, bufferHeight);
            g.drawRGB(pixels, 0, bufferWidth, bufferX, bufferY, bufferWidth, bufferHeight, true);
            clearBuffer();
        }
    }
    //#endif

    //#if 1.1.8 1.3.1
    //# // Removed from these versions, and named like a removed constant too.
    //# protected void j() {
    //#else
    protected void allocateBuffer() {
    //#endif
        if (pixels == null) {
            pixels = new int[bufferWidth * (bufferHeight + 1)];
            if (useLinePixels) {
                linePixels = new int[bufferWidth];
            }
        }
    }

    // Removed from the shipped class as unused; it called System.arraycopy.
    public void clearBuffer() {
        for (int i = 0; i < bufferHeight; i++) {
            System.arraycopy(linePixels, 0, pixels, i * bufferWidth, bufferWidth);
        }
        bufferChanged = false;
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.7.3
    /** Copy an indexed-colour picture into the pixel buffer; packed ones have two pixels per byte. */
    public void drawPacked(Graphics g, byte[] data, boolean packed, int width, int height, int[] palette,
            int x, int y, boolean flipX, boolean flipY, int left, int top, int right, int bottom) {
        int to;
        int toSkip;
        int from;
        int firstRow = 0;
        int firstColumn = 0;
        int fromSkip;
        int a;
        int fullWidth = width;
        int fullHeight = height;
        int color;
        x += g.getTranslateX();
        y += g.getTranslateY();
        x -= bufferX;
        y -= bufferY;
        left -= bufferX;
        top -= bufferY;
        right -= bufferX;
        bottom -= bufferY;
        if (left < 0) {
            left = 0;
        }
        if (right > bufferWidth) {
            right = bufferWidth;
        }
        if (top < 0) {
            top = 0;
        }
        if (bottom > bufferHeight) {
            bottom = bufferHeight;
        }
        if (y < top) {
            if ((height += y - top) <= 0) {
                return;
            }
            firstRow = -(y - top);
            y = top;
        }
        if (y + height > bottom) {
            if ((height = bottom - y) <= 0) {
                return;
            }
        }
        if (x < left) {
            if ((width += x - left) <= 0) {
                return;
            }
            firstColumn = -(x - left);
            x = left;
        }
        if (x + width > right) {
            if ((width = right - x) <= 0) {
                return;
            }
        }
        to = y * bufferWidth + x;
        toSkip = bufferWidth - width;
        allocateBuffer();
        if (flipY) {
            firstRow = fullHeight - 1 - firstRow;
        }
        if (flipX) {
            firstColumn = fullWidth - 1 - firstColumn;
        }
        if (packed) {
            boolean oddStart = (firstColumn & 1) == 1;
            boolean oddEnd = (firstColumn + width & 1) == 1;
            fullWidth = fullWidth + 1 >> 1;
            if (!flipX) {
                width = (firstColumn & 1) + width + 1 >> 1;
                if (!flipY) {
                    fromSkip = fullWidth - width;
                } else {
                    fromSkip = -fullWidth - width;
                }
            } else {
                width = 1 - (firstColumn & 1) + width + 1 >> 1;
                fromSkip = fullWidth + width;
                oddStart = !oddStart;
                oddEnd = !oddEnd;
            }
            from = firstRow * fullWidth + (firstColumn >> 1);
            if (oddStart) {
                width--;
            }
            if (oddEnd) {
                width--;
            }
            if (!flipX) {
                for (int i = height; i > 0; i--) {
                    if (oddStart) {
                        a = data[from++];
                        if ((color = palette[a & 0x0F]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    for (int j = width; j > 0; j--) {
                        a = data[from++];
                        if ((color = palette[a & 0xF0]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                        if ((color = palette[a & 0x0F]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    if (oddEnd) {
                        a = data[from++];
                        if ((color = palette[a & 0xF0]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    to += toSkip;
                    from += fromSkip;
                }
            } else {
                for (int i = height; i > 0; i--) {
                    if (oddStart) {
                        a = data[from--];
                        if ((color = palette[a & 0xF0]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    for (int j = width; j > 0; j--) {
                        a = data[from--];
                        if ((color = palette[a & 0x0F]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                        if ((color = palette[a & 0xF0]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    if (oddEnd) {
                        a = data[from--];
                        if ((color = palette[a & 0x0F]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    to += toSkip;
                    from += fromSkip;
                }
            }
        } else {
            if (!flipX) {
                if (!flipY) {
                    fromSkip = fullWidth - width;
                } else {
                    fromSkip = -fullWidth - width;
                }
            } else {
                fromSkip = fullWidth + width;
            }
            from = firstRow * fullWidth + firstColumn;
            if (!flipX) {
                for (int i = height; i > 0; i--) {
                    for (int j = width; j > 0; j--) {
                        if ((color = palette[data[from++]]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    to += toSkip;
                    from += fromSkip;
                }
            } else {
                for (int i = height; i > 0; i--) {
                    for (int j = width; j > 0; j--) {
                        if ((color = palette[data[from--]]) != TRANSPARENT) {
                            pixels[to] = color;
                        }
                        to++;
                    }
                    to += toSkip;
                    from += fromSkip;
                }
            }
        }
        bufferChanged = true;
    }

    /** The same, stretched to another size. Positions in the picture are 16.16 fixed point. */
    //#if 1.1.3-132x176 1.7.3
    public void drawPacked(Graphics g, byte[] data, boolean packed, int width, int height, int[] palette,
    //#else
    //# public void drawPackedScaled(Graphics g, byte[] data, boolean packed, int width, int height, int[] palette,
    //#endif
            int x, int y, int toWidth, int toHeight, boolean flipX, boolean flipY,
            int left, int top, int right, int bottom) {
        int fromY = 0;
        int rowStart;
        int firstX = 0;
        int fromX;
        int to = 0;
        int toSkip;
        int stepY;
        int stepX;
        int j;
        int i;
        int color;
        if (toWidth == 0 || toHeight == 0) {
            return;
        }
        stepY = height * 65536 / toHeight;
        stepX = width * 65536 / toWidth;
        x += g.getTranslateX();
        y += g.getTranslateY();
        x -= bufferX;
        y -= bufferY;
        left -= bufferX;
        top -= bufferY;
        right -= bufferX;
        bottom -= bufferY;
        if (left < 0) {
            left = 0;
        }
        if (right > bufferWidth) {
            right = bufferWidth;
        }
        if (top < 0) {
            top = 0;
        }
        if (bottom > bufferHeight) {
            bottom = bufferHeight;
        }
        if (y < top) {
            if ((toHeight += y - top) <= 0) {
                return;
            }
            fromY += (top - y) * stepY;
            y = top;
        }
        if (y + toHeight > bottom) {
            if ((toHeight = bottom - y) <= 0) {
                return;
            }
        }
        if (x < left) {
            if ((toWidth += x - left) <= 0) {
                return;
            }
            firstX += (left - x) * stepX;
            x = left;
        }
        if (x + toWidth > right) {
            if ((toWidth = right - x) <= 0) {
                return;
            }
        }
        to = y * bufferWidth + x;
        toSkip = bufferWidth - toWidth;
        if (flipX) {
            firstX = (width - 1 << 16) + 65535 - firstX;
            stepX = -stepX;
        } else if (flipY) {
            fromY = (height - 1 << 16) + 65535 - fromY;
            stepY = -stepY;
        }
        allocateBuffer();
        if (packed) {
            int rowBytes = width + 1 >> 1;
            for (i = toHeight; i > 0; i--) {
                rowStart = (fromY >> 16) * rowBytes;
                fromX = firstX;
                for (j = toWidth; j > 0; j--) {
                    if ((fromX & 65536) == 0) {
                        color = palette[data[rowStart + (fromX >> 17)] & 0xF0];
                    } else {
                        color = palette[data[rowStart + (fromX >> 17)] & 0x0F];
                    }
                    if (color != TRANSPARENT) {
                        pixels[to] = color;
                    }
                    to++;
                    fromX += stepX;
                }
                fromY += stepY;
                to += toSkip;
            }
        } else {
            for (i = toHeight; i > 0; i--) {
                rowStart = (fromY >> 16) * width;
                fromX = firstX;
                for (j = toWidth; j > 0; j--) {
                    if ((color = palette[data[rowStart + (fromX >> 16)]]) != TRANSPARENT) {
                        pixels[to] = color;
                    }
                    to++;
                    fromX += stepX;
                }
                fromY += stepY;
                to += toSkip;
            }
        }
        bufferChanged = true;
    }

    //#if 1.7.3
    // Removed from the shipped class as unused. The constant pool suggests that it had the same name
    // as one of the removed constants, and that something here used AnimatedSprite. The rest is a guess.
    public void l(Graphics g, AnimatedSprite sprite, int x, int y) {
    }
    //#endif

    //#endif
    //#endif
    // ---- Settings ----

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
    public int getWidth() {
        //#if 1.1.5-176x182
        //# return Layout.WIDTH;
        //#else
        return super.getWidth();
        //#endif
    }
    //#endif

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1 1.7.3
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
    //# // Removed from the shipped class as unused; it got the display.
    //# public void vibrate(long duration) {
    //#     Display.getDisplay(midlet).vibrate((int) duration);
    //#else
    // Removed from the shipped class as unused; it read the setting and got the display.
    public void vibrate(long duration) {
        if (midlet.vibrationOn) {
            Display.getDisplay(midlet).vibrate((int) duration);
        }
    //#endif
    }
    //#endif

    /** Vibration and backlight are not implemented in this build. */
    public void setDevice(int device, boolean on) {
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# public void initKeys(DeserterMidlet midlet) throws IOException {
    //#else
    public void initKeys(DeserterMidlet midlet) {
    //#endif
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
        //# int x, y, i; // red, green and blue; the original reused names from elsewhere
        //#else
        int unused1, unused2, unused3; // room the original reserves; version 1.1.8 has colours here
        //#endif
        initBuffer(midlet);
        loadingData = DeserterMidlet.loadResource(Resource.LOADING_DATA);
        barX = getWidth() / 3;
        barY = getHeight() - 20;
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia
        //# barWidth = getWidth() / 3;
        //#else
        barWidth = 40;
        //#endif
        barHeight = 6;
        //#if 1.1.5 1.1.5-176x182 1.1.8-128x128 1.1.3-132x176 1.1.8
        //# x = 0;
        //# y = 0;
        //# i = 0;
        //# foreground = 0 | x << 16 | y << 8 | i;
        //# x = 255;
        //# y = 255;
        //# i = 255;
        //# background = 0 | x << 16 | y << 8 | i;
        //#else
        foreground = Color.WHITE;
        background = Color.BLACK;
        //#endif
        //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia
        //# arrowX = getWidth() - 10;
        //# arrowY = getHeight() - 7;
        //#else
        arrowWidth = 10;
        arrowHeight = 7;
        arrowX = getWidth() - arrowWidth;
        arrowY = getHeight() - arrowHeight;
        //#endif
        //#if 1.1.3-132x176
        //# // The codes of Siemens phones
        //# keyCodes[14] = -4;
        //# keyCodes[15] = -1;
        //# keyCodes[16] = -61;
        //# keyCodes[17] = -62;
        //# keyCodes[18] = -59;
        //# keyCodes[19] = -60;
        //# keyCodes[20] = -26;
        //#elif 1.1.5-176x182
        //# // Like the codes of Motorola phones, but positive
        //# keyCodes[14] = 22;
        //# keyCodes[15] = 21;
        //# keyCodes[16] = 2;
        //# keyCodes[17] = 5;
        //# keyCodes[18] = 1;
        //# keyCodes[19] = 6;
        //# keyCodes[20] = 20;
        //# keyCodes[21] = 23;
        //#elif 1.1.3-128x128
        //# keyCodes[14] = KEY_POUND;
        //# keyCodes[15] = KEY_STAR;
        //#elif 1.1.5 1.1.8-128x128 1.1.3-nokia 1.1.8 1.3.1
        //# keyCodes[14] = -7;
        //# keyCodes[15] = -6;
        //#else
        numberActions[0] = Button.NUM0_2;
        numberActions[1] = Button.UP | Button.LEFT;
        numberActions[2] = Button.UP;
        numberActions[3] = Button.UP | Button.RIGHT;
        numberActions[4] = Button.LEFT;
        numberActions[5] = Button.SELECT;
        numberActions[6] = Button.RIGHT;
        numberActions[7] = Button.DOWN | Button.LEFT;
        numberActions[8] = Button.DOWN;
        numberActions[9] = Button.DOWN | Button.RIGHT;
        numberActions[10] = Button.STAR2;
        numberActions[11] = Button.POUND2;
        keyCodes[0] = KEY_NUM0;
        keyCodes[1] = KEY_NUM1;
        keyCodes[2] = KEY_NUM2;
        keyCodes[3] = KEY_NUM3;
        keyCodes[4] = KEY_NUM4;
        keyCodes[5] = KEY_NUM5;
        keyCodes[6] = KEY_NUM6;
        keyCodes[7] = KEY_NUM7;
        keyCodes[8] = KEY_NUM8;
        keyCodes[9] = KEY_NUM9;
        keyCodes[10] = KEY_STAR;
        keyCodes[11] = KEY_POUND;
        keyCodes[12] = 0;
        keyCodes[13] = -11;
        keyCodes[14] = -7;
        keyCodes[15] = -6;
        keyCodes[16] = -3;
        keyCodes[17] = -4;
        keyCodes[19] = -2;
        keyCodes[20] = -5;
        keyCodes[21] = -8;
        keyCodes[22] = KEY_STAR;
        keyCodes[23] = KEY_NUM0;
        keyCodes[24] = KEY_POUND;
        cheatCount = 0;
        cheats = new int[10];
        //#endif
        createSettings();
    }

    //#if 1.1.3-nokia
    //# /** There are no settings in this version, so all options stay -1. */
    //#else
    /** Vibration and backlight have no setting in this version, so their options stay -1. */
    //#endif
    int createSettings() {
        int count = 0;
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
        soundOption = count++;
        //#endif
        //#if 1.7.3
        musicOption = count++;
        //#endif
        if (extraOptions != null) {
            count += extraOptions.length;
        }
        settings = new boolean[count];
        return count;
    }

    public boolean[] getSettings() {
        return settings;
    }

    //#if 1.7.3
    // Removed from the shipped class as unused; it used an array of another class that shares its
    // name with a later array here. The constant pool suggests that it had the same name as one of
    // the removed constants. Everything else about it is a guess.
    int[] h(AnimatedSprite data) {
        return data.numbers;
    }

    //#endif
    /** Settings are saved as one digit each, 1 for on. */
    void loadSettings() {
        String data = midlet.getSetting("cfg");
        if (data == null) {
            data = "1111";
        }
        for (int i = 0; i < Math.min(data.length(), settings.length); i++) {
            settings[i] = data.charAt(i) == '1';
        }
        setSettings(settings);
    }

    /** Save the settings. The odd name is the original one. */
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //#if 1.1.8-128x128
    //# void set() {
    //#     String digits = "";
    //#     for (int i = 0; i < settings.length; i++) {
    //#         digits = digits + (settings[i] ? '1' : '0');
    //#     }
    //#     midlet.putSetting("cfg", digits, true);
    //# }
    //#else
    //# void set() {
    //#     String data = "";
    //#     for (int i = 0; i < settings.length; i++) {
    //#         data = data + (settings[i] ? '1' : '0');
    //#     }
    //#     midlet.putSetting("cfg", data, true);
    //# }
    //#endif
    //#
    //# // Removed from the shipped class as unused. Only its place in the constant pool is known.
    //# public void saveSettings() {
    //#     set();
    //#else
    void set() {
        StringBuffer text = new StringBuffer();
        for (int i = 0; i < settings.length; i++) {
            text.append(settings[i] ? '1' : '0');
        }
        midlet.putSetting("cfg", text.toString(), true);
    //#endif
    }

    public void setSettings(boolean[] data) {
        for (int i = data.length - 1; i >= 0; i--) {
            changeOption(i, data[i]);
        }
    }

    public void setOption(int option, boolean on) {
        settings[option] = on;
        if (option == soundOption) {
            midlet.soundOn = on;
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
            //# if (on && musicOption != -1 && midlet.musicOn) {
            //#     changeOption(musicOption, false);
            //#else
            // This and the same below do nothing, but are in the original
            if (on && musicOption != -1) {
            //#endif
            }
            if (!on) {
                stopSounds(1);
            }
        } else if (option == musicOption) {
            midlet.musicOn = on;
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
            //# if (on && soundOption != -1 && midlet.soundOn) {
            //#     changeOption(soundOption, false);
            //#else
            if (on && soundOption != -1) {
            //#endif
            }
            if (!on) {
                stopSounds(0);
            }
        } else if (option == vibrationOption) {
            midlet.vibrationOn = on;
        } else if (option == backlightOption) {
            midlet.backlightOn = on;
            setDevice(0, on);
        }
    }

    public boolean getOption(int option) {
        return settings[option];
    }

    // ---- Loading screen and main loop ----

    public Image loadImage(int id) throws IOException {
        try {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
        //#     return Image.createImage("/_" + Integer.toHexString(id).toUpperCase() + ".png");
        //# } catch (Exception e) {
        //#     byte[] imageData = DeserterMidlet.loadResource(id);
        //#     if (imageData != null) {
        //#         return Image.createImage(imageData, 0, imageData.length);
        //#     }
        //#     throw new IOException();
        //# }
        //#else
            Image image = Image.createImage(DeserterMidlet.resourceName(id, "png"));
            if (image != null) {
                return image;
            }
        } catch (Exception e) {
        }
        byte[] imageData = DeserterMidlet.loadResource(id);
        if (imageData != null) {
            return Image.createImage(imageData, 0, imageData.length);
        }
        throw new IOException();
        //#endif
    }

    /** Body of the loading thread and of the game thread. */
    public void runThread() {
        Thread thread = Thread.currentThread();
        if (thread == loadingThread) {
            if (state == STATE_QUIT) {
                try {
                    //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia
                    //#if 1.1.3-nokia
                    //# splash = loadImage(Resource.SPLASH);
                    //#else
                    //# splash = loadImage(Resource.LOGO);
                    //#endif
                    //# refresh();
                    //#endif
                    Thread.sleep(4000);
                    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182
                    //# midlet.destroyApp(true);
                    //#else
                    quit();
                    //#endif
                    return;
                } catch (Exception e) {
                }
            }
            if (!loaded) {
                loadSplash();
                try {
                    loadGame();
                    loaded = true;
                } catch (Exception e) {
                }
                if (startCommand != null) {
                    addCommand(startCommand);
                }
            }
            int i = 0;
            while (Thread.currentThread() == loadingThread) {
                try {
                    Thread.sleep(250);
                } catch (Exception e) {
                }
                blink = !blink;
                refresh();
            }
        } else if (thread == gameThread) {
            synchronized (this) {
                // Not needed after loading
                barBackground = arrowBackground = null;
                System.gc();
            }
            runGame();
        }
    }

    public void setProgress(int percent) {
        progress = percent;
        refresh();
    }

    //#if 1.1.3-128x128
    //# // Removed from the shipped class as unused. The constant pool shows that a removed member had
    //# // this name and that there was room for two names here. Everything else is a guess.
    //# public void g(int amount) {
    //#     int half = amount / 2;
    //# }
    //#
    //#endif
    public void paintOther(Graphics g) {
    }

    /** The splash image in the middle of the screen. */
    private final void paintSplash(Graphics g) {
        //#if 1.1.5 1.1.8 1.1.5-176x182
        //# g.setColor(foreground);
        //# g.fillRect(0, 0, getWidth(), getHeight());
        //# if (splash != null) {
        //#elif 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia
        //# if (splash != null) {
        //#     g.setColor(foreground);
        //#     g.fillRect(0, 0, getWidth(), getHeight());
        //#else
        g.setColor(background);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (splash != null) {
        //#endif
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.1.5-176x182 1.3.1
            //# g.drawImage(splash, 0, 0, Graphics.TOP | Graphics.LEFT);
            //#else
            g.drawImage(splash, (getWidth() - splash.getWidth()) / 2, (getHeight() - splash.getHeight()) / 2,
                    Graphics.TOP | Graphics.LEFT);
            //#endif
        }
    }

    public synchronized void paintState(Graphics g) {
        g.setClip(0, 0, getWidth(), getHeight());
        if (state == STATE_LOADING) {
            if (splash != null) {
                paintSplash(g);
                //#if 1.1.3-nokia
                //# splash = null;
                //#endif
            }
            if (loaded) {
                if (barBackground != null) {
                    g.drawImage(barBackground, barX, barY, Graphics.TOP | Graphics.LEFT);
                }
                //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
                //# paintArrow(g);
                //#else
                paintLoaded(g);
                //#endif
            } else if (progress > 0) {
                g.setColor(foreground);
                g.fillRect(barX, barY, (progress - 1) * barWidth / 100, barHeight);
                g.setColor(background);
                g.drawRect(barX, barY, barWidth - 1, barHeight - 1);
            }
        } else if (state == STATE_QUIT) {
            paintSplash(g);
        } else {
            paintOther(g);
        }
    }

    /** The blinking arrow that says the game is ready. */
    public void paintArrow(Graphics g) {
        if (blink && backCommand == null) {
            for (int i = 0; i < 5; i++) {
                g.setColor(background);
                g.drawLine(arrowX + i + 1, arrowY + i + 1, arrowX + 9 - i, arrowY + i + 1);
                g.setColor(foreground);
                g.drawLine(arrowX + i, arrowY + i, arrowX + 8 - i, arrowY + i);
            }
        } else if (arrowBackground != null) {
            g.drawImage(arrowBackground, arrowX, arrowY, Graphics.TOP | Graphics.LEFT);
        }
    }

    //#if 1.1.3-nokia
    //# /** Show the title. Keep what is behind the bar and the arrow, to erase them. */
    //#else
    /** Show the logo, then the title. Keep what is behind the bar and the arrow, to erase them. */
    //#endif
    public void loadSplash() {
        try {
            //#if 1.1.3-nokia
            //# splash = loadImage(Resource.SPLASH);
            //#else
            splash = loadImage(Resource.LOGO);
            //#endif
            refresh();
            Thread.sleep(4000);
        } catch (Exception e) {
        }
        try {
            //#if 1.1.3-nokia
            //# if (splash == null) {
            //#     splash = loadImage(Resource.SPLASH);
            //# }
            //#else
            splash = loadImage(Resource.SPLASH);
            //#endif
            barBackground = Image.createImage(barWidth, barHeight);
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182
            //# barBackground.getGraphics().drawImage(splash, (getWidth() - splash.getWidth()) / 2 - barX,
            //#else
            Graphics g = barBackground.getGraphics();
            g.setColor(background);
            g.fillRect(0, 0, barWidth, barHeight);
            g.drawImage(splash, (getWidth() - splash.getWidth()) / 2 - barX,
            //#endif
                    (getHeight() - splash.getHeight()) / 2 - barY, Graphics.TOP | Graphics.LEFT);
            //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia
            //# arrowBackground = Image.createImage(10, 10);
            //#else
            arrowBackground = Image.createImage(arrowWidth, arrowHeight);
            //#endif
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182
            //# arrowBackground.getGraphics().drawImage(splash, (getWidth() - splash.getWidth()) / 2 - arrowX,
            //#else
            g = arrowBackground.getGraphics();
            g.setColor(background);
            g.fillRect(0, 0, arrowWidth, arrowHeight);
            g.drawImage(splash, (getWidth() - splash.getWidth()) / 2 - arrowX,
            //#endif
                    (getHeight() - splash.getHeight()) / 2 - arrowY, Graphics.TOP | Graphics.LEFT);
            refresh();
        } catch (Exception e) {
        }
    }

    public int submitScore() {
        return midlet.submitScore(getScore());
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8
    //# // Removed from the shipped class, as nothing uses it yet
    //#endif
    public void resetTimer() {
        //#if 1.1.3-128x128 1.1.5-176x182
        //# // A guess; something removed called isRunning
        //# if (!isRunning()) {
        //#     return;
        //# }
        //#endif
        lastTime = System.currentTimeMillis();
    }
    //#endif

    /** The main loop, once per frame. */
    public void runGame() {
        lastTime = System.currentTimeMillis();
        if (hiddenState == STATE_GAME) {
            hiddenState = -1;
            if (!resumed) {
                setState(STATE_PAUSED);
                return;
            }
            resumed = false;
        }
        long passed;
        long time;
        while (Thread.currentThread() == gameThread) {
            time = System.currentTimeMillis();
            passed = (int) (time - lastTime);
            lastTime = time;
            elapsedTime += passed;
            blink = (elapsedTime / 250 & 1) == 0;
            if (finished) {
                setState(submitScore());
                previousState = STATE_MENU;
                return;
            }
            try {
                update(passed);
            } catch (Exception e) {
                return;
            }
            pressedKeys = 0;
            refresh();
            try {
                if (frameDelay > 0) {
                    Thread.sleep(Math.max(5, frameDelay - (System.currentTimeMillis() - time)));
                } else {
                    Thread.yield();
                }
            } catch (Exception e) {
            }
        }
    }

    // ---- Screens ----

    public int currentState() {
        return state;
    }

    //#if 1.1.3-128x128 1.1.5-176x182
    //# // The constant pool shows that some parameters here and in handleCommand had other names than
    //# // those of commandAction. The names are guesses.
    //# public void show(Displayable screen) {
    //#     Display display = Display.getDisplay(midlet);
    //#     shown = screen;
    //#     visible = screen == this;
    //#     if (display != null) {
    //#         display.setCurrent(screen);
    //#     }
    //# }
    //#else
    public void show(Displayable displayable) {
        Display display = Display.getDisplay(midlet);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-nokia 1.1.8 1.3.1
        //# shown = displayable;
        //#else
        if (display.getCurrent() == displayable) {
            return;
        }
        //#endif
        visible = displayable == this;
        if (display != null) {
            display.setCurrent(displayable);
        }
    }
    //#endif

    /** Switch to another screen. Some cases continue into the next one on purpose. */
    public void setState(int id) {
        previousState = state;
        stop();
        heldKeys = pressedKeys = 0;
        finished = false;
        switch (id) {
            case STATE_QUIT:
                //#if 1.1.5 1.1.8 1.1.5-176x182 1.3.1 1.7.3
                try {
                    splash = loadImage(Resource.LOGO);
                } catch (Exception e) {
                }
                state = id;
                refresh();
                //#endif
            case STATE_LOADING:
                show(this);
                loadingThread = new Thread(this);
                loadingThread.start();
                break;
            case STATE_MENU:
                if (startCommand != null) {
                    removeCommand(startCommand);
                    addCommand(backCommand);
                }
            case STATE_PAUSED:
                splash = null;
                createMenu();
                showMenu();
                break;
            case STATE_HELP:
                showHelp();
                break;
            case STATE_ABOUT:
                showAbout();
                break;
            case STATE_GAME:
                if (!started) {
                    if (!hasSavedGame()) {
                        newGame();
                    } else {
                        continueGame();
                    }
                //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182 1.3.1
                //# }
                //# previousState = STATE_PAUSED;
                //# showGame();
                //# started = true;
                //#endif
                //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182
                //# gameThread = new Thread(this);
                //# gameThread.start();
                //#elif 1.3.1
                //# startGameThread();
                //#else
                } else {
                    resumeGame();
                }
                previousState = STATE_PAUSED;
                started = true;
                startGameThread();
                showGame();
                //#endif
                break;
            case STATE_SCORES:
                showScores();
                break;
            case STATE_OPTIONS:
                showOptions();
        }
        state = id;
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# /** Empty in this version, like paintOther, actionReleased and menuSelected. */
    //# public void continueGame() {
    //#else
    /** Empty in this version, like cheat, paintOther, actionReleased and menuSelected. */
    public void resumeGame() {
    //#endif
    }

    public void actionPressed(long actions) {
        //#if 1.1.5-176x182
        //# // This build waits until the key is released
        //#else
        checkAction(actions);
        //#endif
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
    //# public void actionReleased(long released) {
    //#else
    public void actionReleased(long actions) {
    //#endif
        //#if 1.1.5-176x182
        //# checkAction(released);
        //#endif
    }

    /** Leave the loading screen with any key, and the game with back or the right soft key. */
    public void checkAction(long actions) {
        if (state == STATE_LOADING) {
            if (loaded) {
                setState(STATE_MENU);
            }
        } else if (state == STATE_GAME) {
            if ((actions & Button.RIGHT_SOFT) > 0 || (actions & Button.BACK) > 0) {
                setState(STATE_PAUSED);
            }
        }
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
    //# public long getHeldKeys() {
    //#     return heldKeys;
    //# }
    //#
    //#endif
    // ---- Keys ----

    /** The bits for a key; a number key also has those of a direction. */
    int getActions(int keyCode) {
        int actions = 0;
        for (int i = 0; i < keyCodes.length; i++) {
            if (keyCode == keyCodes[i]) {
                actions |= KEY_FLAGS[i];
            }
        }
        for (int i = 0; i < numberActions.length; i++) {
            if (keyCode == keyCodes[i]) {
                actions |= numberActions[i];
            }
        }
        return actions;
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# public void keyPressed(int keyCode) {
    //#     int actions = getActions(keyCode);
    //#     pressedKeys |= actions;
    //#     heldKeys |= actions;
    //#     if (actions != 0) {
    //#         handleAction(actions);
    //#     }
    //#else
    public void keyPressed(int keyCode) {
        int digit = 0;
        switch (keyCode) {
            case KEY_NUM0:
                digit = 0;
                break;
            case KEY_NUM1:
                digit = 1;
                break;
            case KEY_NUM2:
                digit = 2;
                break;
            case KEY_NUM3:
                digit = 3;
                break;
            case KEY_NUM4:
                digit = 4;
                break;
            case KEY_NUM5:
                digit = 5;
                break;
            case KEY_NUM6:
                digit = 6;
                break;
            case KEY_NUM7:
                digit = 7;
                break;
            case KEY_NUM8:
                digit = 8;
                break;
            case KEY_NUM9:
                digit = 9;
                break;
            case KEY_STAR:
                digit = 10;
                break;
            case KEY_POUND:
                digit = 11;
                break;
            default:
                typedDigits = 0;
        }
        typedDigits = typedDigits << 4 | digit;
        int typed = typedDigits & 0xFFFFFFFF;
        for (int i = 0; i < cheatCount; i++) {
            if (cheats[i] == typed) {
                cheat(i);
                typedDigits = 0;
                break;
            }
        }
        int actions = getActions(keyCode);
        pressedKeys |= actions;
        heldKeys |= actions;
        if (actions != 0) {
            handleAction(actions);
        }
    }

    public void cheat(int index) {
    //#endif
    }

    //#if 1.1.3-128x128 1.1.5-176x182
    //# // The constant pool shows that this parameter had another name. This one is a guess.
    //# public void keyReleased(int code) {
    //#     int actions = getActions(code);
    //#else
    public void keyReleased(int keyCode) {
        int actions = getActions(keyCode);
    //#endif
        heldKeys &= ~actions;
        if (actions != 0) {
            releaseAction(actions);
        }
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
    //# public void keyRepeated(int keyCode) {
    //# }
    //#endif

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1 1.7.3
    // Removed from the shipped class as unused; its body is a guess.
    public void clearKeys() {
        //#if 1.1.8 1.3.1
        //# if (!isRunning()) {
        //#     return;
        //# }
        //#endif
        heldKeys = pressedKeys = 0;
    }
    //#endif

    // ---- Starting and stopping ----

    //#if 1.3.1 1.7.3
    void startGameThread() {
        gameThread = new Thread(this);
        gameThread.setPriority(Thread.MIN_PRIORITY);
        gameThread.start();
    }

    //#endif
    public void start() {
        setState(previousState);
    }

    public void stop() {
        loadingThread = gameThread = null;
    }

    //#if 1.3.1 1.7.3
    public void quit() {
        midlet.destroyApp(true);
    }

    //#endif
    //#if 1.1.3-nokia
    //# public void showNotify() {
    //#else
    public void resume() {
    //#endif
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
        //# if (hiddenState == STATE_LOADING || hiddenState == STATE_QUIT) {
        //#     loadingThread = new Thread(this);
        //#     loadingThread.start();
        //#     hiddenState = -1;
        //# } else if (hiddenState == STATE_GAME && gameThread == null) {
        //#     gameThread = new Thread(this);
        //#     gameThread.start();
        //#elif 1.3.1
        //# if (loaded) {
        //#     if (hiddenState == STATE_LOADING || hiddenState == STATE_QUIT) {
        //#         loadingThread = new Thread(this);
        //#         loadingThread.start();
        //#         hiddenState = -1;
        //#     } else if (hiddenState == STATE_GAME && gameThread == null) {
        //#         startGameThread();
        //#     }
        //#else
        if (hiddenState == STATE_LOADING || hiddenState == STATE_QUIT) {
            loadingThread = new Thread(this);
            loadingThread.start();
            hiddenState = -1;
        } else if (hiddenState == STATE_GAME && gameThread == null) {
            startGameThread();
        //#endif
        }
    }

    public void hideNotify() {
        //#if 1.3.1
        //# if (loaded && visible) {
        //#else
        if (visible) {
        //#endif
            stop();
            hiddenState = state;
            visible = false;
        }
    }

    public String getString(int id) {
        return midlet.getString(id);
    }

    // The next two were removed from the shipped class as unused; only the descriptors are known.
    public void setActive(boolean on) {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
        //# active = on;
        //#else
        visible = on;
        //#endif
    }

    public boolean isActive() {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
        //# return active;
        //#else
        return visible;
        //#endif
    }

    //#if 1.1.3-128x128 1.1.5-176x182
    //# public void handleCommand(Command choice, Displayable screen) {
    //#     if (choice == backCommand || choice == startCommand) {
    //#else
    public void handleCommand(Command command, Displayable displayable) {
        if (command == backCommand || command == startCommand) {
    //#endif
            checkAction(Button.RIGHT_SOFT);
        }
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# // Removed from the shipped class as unused. The constant pool has room for four names here,
    //# // three in 1.3.1, and shows that it did not use Alert; the body only fills that room.
    //# public void showAlert(String title, String text) {
    //#     String heading = title;
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
    //#     String body = text;
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
    //#     // A guess; something removed used these two and showAlert, see isRunning
    //#     if (!isActive()) {
    //#         setActive(true);
    //#     }
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176
    //#     unusedCommand = null;
    //#endif
    //#if 1.7.3
    // Removed from the shipped class as unused; it called getString.
    public void showAlert(String title, int id) {
        // A guess; something removed used these two and showAlert, see isRunning
        if (!isActive()) {
            setActive(true);
        }
        Alert alert = new Alert(title, getString(id), null, AlertType.INFO);
        alert.setCommandListener(this);
        show(alert);
    //#endif
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1
    //# // Removed from the shipped class as unused; it used an array of another class that shares
    //# // its name with a later array here. Everything else about it is a guess.
    //# int[] getNumbers(AnimatedSprite data) {
    //#     return data.numbers;
    //# }
    //#
    //#endif
    // ---- Sound ----

    //#if 1.1.3-nokia
    //# /** There is no sound in this version: the arrays stay empty, and nothing plays any. */
    //# public void initSounds(DeserterMidlet midlet) throws IOException {
    //#     initKeys(midlet);
    //#     int capacity = 0;
    //#     sounds = new Sound[capacity];
    //#     soundIds = new short[capacity];
    //#     soundDisposable = new boolean[capacity];
    //# }
    //#
    //# public void soundStateChanged(Sound sound, int event) {
    //#     if (event == Sound.SOUND_STOPPED) {
    //#         int i;
    //#         for (i = 0; i < sounds.length && sounds[i] != sound; i++) {
    //#         }
    //#         if (i < sounds.length && soundDisposable[i]) {
    //#             soundDisposable[i] = false;
    //#             releaseSound(soundIds[i]);
    //#         }
    //#     }
    //# }
    //#
    //# private int findSound(int id) {
    //#     int i;
    //#     for (i = 0; i < soundIds.length && soundIds[i] != id; i++) {
    //#     }
    //#     if (i < soundIds.length) {
    //#         return i;
    //#     }
    //#     return -1;
    //# }
    //#
    //# // Removed from the shipped class as unused. The constant pool shows that something here used the
    //# // class String after findSound, and that removed code used three more methods or fields before
    //# // the constructor. The rest is a guess.
    //# private int loadSound(int id) {
    //#     int index = findSound(id);
    //#     if (index != -1 && sounds[index] == null) {
    //#         byte[] data = DeserterMidlet.loadResource(id);
    //#         String[] names = new String[1];
    //#         sounds[index] = new Sound(data, Sound.FORMAT_TONE);
    //#         sounds[index].setSoundListener(this);
    //#         if (sounds[index].getState() == Sound.SOUND_STOPPED) {
    //#             sounds[index].setGain(100);
    //#             sounds[index].play(1);
    //#         }
    //#     }
    //#     return index;
    //# }
    //#
    //# public void releaseSound(int id) {
    //#     int index = findSound(id);
    //#     if (index != -1) {
    //#         try {
    //#             sounds[index].release();
    //#             sounds[index] = null;
    //#         } catch (Exception e) {
    //#         }
    //#     }
    //# }
    //#
    //# public void stopSounds(int channel) {
    //#     try {
    //#         for (int i = 0; i < sounds.length; i++) {
    //#             if (sounds[i] != null) {
    //#                 sounds[i].stop();
    //#             }
    //#         }
    //#     } catch (Exception e) {
    //#     }
    //# }
    //#else
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
    //# public void initSounds(DeserterMidlet midlet) throws IOException {
    //#else
    public void initSounds(DeserterMidlet midlet) {
    //#endif
        initKeys(midlet);
        this.midlet = midlet;
        growSounds(5);
        //#if 1.1.8 1.3.1
        //# maxPrefetched = 5;
        //# keepPlayers = true;
        //# maxSoundBytes = 32768;
        //#else
        //#if 1.1.3-128x128
        //# maxPrefetched = 2;
        //#else
        maxPrefetched = 1;
        //#endif
        //#if 1.1.3-132x176
        //# keepPlayers = false;
        //#else
        keepPlayers = true;
        //#endif
        //#if 1.1.5-176x182
        //# maxSoundBytes = 65536;
        //#else
        maxSoundBytes = 32000;
        //#endif
        //#endif
    }

    // Removed from the shipped class as unused; it called the next method.
    public void playSound(int channel, int id) {
        playSound(channel, id, 1, false);
    }

    public void playSound(int channel, int id, int loops, boolean disposable) {
        playSound(channel, id, loops, disposable, 100);
    }

    /** Channel 0 is music, higher channels are sound effects and -1 is either. */
    public void playSound(int channel, int id, int loops, boolean disposable, int volume) {
        if (channel == 0 && !midlet.musicOn || channel >= 1 && !midlet.soundOn
                || !midlet.musicOn && !midlet.soundOn) {
            return;
        }
        //#if 1.1.3-132x176
        //# // Finish the current sound first, and do not keep any
        //# if (soundPlaying) {
        //#     return;
        //# }
        //# disposable = true;
        //#elif 1.1.5-176x182
        //# // Finish the current sound first
        //# if (soundPlaying) {
        //#     return;
        //# }
        //#endif
        try {
            //#if 1.1.5 1.1.8-128x128 1.1.3-128x128 1.1.5-176x182 1.7.3
            stopAllSounds();
            //#endif
            int index = loadSound(id);
            soundDisposable[index] = disposable;
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
            //# players[index].setLoopCount(loops);
            //# try {
            //#     ((VolumeControl) players[index].getControl("VolumeControl")).setLevel(volume);
            //# } catch (Exception e) {
            //#else
            loopsLeft = loops;
            players[index].setLoopCount(loops);
            if (volume < 100) {
                try {
                    ((VolumeControl) players[index].getControl("VolumeControl")).setLevel(volume);
                } catch (Exception e) {
                }
            //#endif
            }
            try {
                players[index].setMediaTime(0);
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
            //# } catch (MediaException e) {
            //#else
            } catch (Exception e) {
            //#endif
            }
            players[index].start();
            soundUses[index]++;
            soundPlaying = true;
        } catch (Exception e) {
        }
    }

    public void stopSounds(int channel) {
        //#if 1.7.3
        loopsLeft = 0;
        //#endif
        for (int i = 0; i < soundCount; i++) {
            if (players[i] != null) {
                try {
                    players[i].stop();
                } catch (MediaException e) {
                }
            }
        }
        soundPlaying = false;
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-128x128 1.1.5-176x182 1.7.3
    public void stopAllSounds() {
        stopSounds(0);
    }

    //#endif
    public void playerUpdate(Player player, String eventName, Object data) {
        if (eventName.equals(END_OF_MEDIA) || eventName.equals(STOPPED) || eventName.equals(DEVICE_UNAVAILABLE)
                || eventName.equals(CLOSED)) {
            int i;
            for (i = 0; i < soundCount && players[i] != player; i++) {
            }
            if (i < soundCount && soundDisposable[i]) {
                //#if 1.7.3
                if (eventName.equals(END_OF_MEDIA) && loopsLeft == -1) {
                    return;
                }
                if (--loopsLeft > 0) {
                    return;
                }
                //#endif
                soundDisposable[i] = false;
                releaseSound(soundIds[i]);
            }
            soundPlaying = false;
        }
    }

    //#if 1.7.3
    // Removed from the shipped class as unused. The constant pool suggests that a removed method
    // with one of our classes in its type was about here; everything else about it is a guess.
    void removeSprite(AnimatedSprite sprite) {
    }
    //#endif

    public int loadSound(int id) throws MediaException, IOException {
        int index = findSound(id);
        if (index == -1) {
            index = allocateSound();
            soundIds[index] = (short) id;
            soundUses[index] = 0;
        }
        if (soundStreams[index] == null) {
            byte[] soundData = DeserterMidlet.loadResource(id);
            int type;
            if (soundData != null) {
                type = midlet.getResourceType() - 3;
            } else {
                for (type = 0; type < SOUND_EXTENSIONS.length; type++) {
                    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                    //# soundData = DeserterMidlet.readFile("/_" + Integer.toHexString(id).toUpperCase()
                    //#         + "." + SOUND_EXTENSIONS[type]);
                    //#else
                    soundData = DeserterMidlet.readFile(DeserterMidlet.resourceName(id, SOUND_EXTENSIONS[type]));
                    //#endif
                    if (soundData != null) {
                        break;
                    }
                }
                if (soundData == null) {
                    throw new IOException();
                }
            }
            soundBytes += soundData.length;
            soundStreams[index] = new ByteArrayInputStream(soundData);
            soundTypes[index] = type;
        }
        soundStreams[index].reset();
        if (players[index] == null) {
            players[index] = Manager.createPlayer(soundStreams[index], SOUND_TYPES[soundTypes[index]]);
            players[index].addPlayerListener(this);
        }
        prefetchSound(index);
        return index;
    }

    public void releaseSound(int id) {
        int index = findSound(id);
        if (index != -1) {
            try {
                unloadSound(index, false);
                soundStreams[index] = null;
                soundIds[index] = 0;
                if (index == soundCount - 1) {
                    soundCount--;
                }
            } catch (Exception e) {
            }
        }
    }

    private void growSounds(int capacity) {
        Player[] oldPlayers = players;
        boolean[] oldDisposable = soundDisposable;
        short[] oldIds = soundIds;
        short[] oldUses = soundUses;
        InputStream[] oldStreams = soundStreams;
        int[] oldTypes = soundTypes;
        players = new Player[capacity];
        soundIds = new short[capacity];
        soundDisposable = new boolean[capacity];
        soundUses = new short[capacity];
        soundStreams = new InputStream[capacity];
        soundTypes = new int[capacity];
        if (oldPlayers != null) {
            System.arraycopy(oldPlayers, 0, players, 0, soundCount);
            System.arraycopy(oldDisposable, 0, soundDisposable, 0, soundCount);
            System.arraycopy(oldIds, 0, soundIds, 0, soundCount);
            System.arraycopy(oldUses, 0, soundUses, 0, soundCount);
            System.arraycopy(oldStreams, 0, soundStreams, 0, soundCount);
            System.arraycopy(oldTypes, 0, soundTypes, 0, soundCount);
        }
        soundCapacity = capacity;
    }

    private int findSound(int id) {
        int i;
        for (i = 0; i < soundCount && soundIds[i] != id; i++) {
        }
        if (i < soundCount) {
            return i;
        }
        return -1;
    }

    private int allocateSound() {
        int i;
        for (i = 0; i < soundCount && soundIds[i] > 0; i++) {
        }
        if (i == soundCount) {
            if (soundCount == soundCapacity) {
                growSounds(soundCapacity + 5);
            }
            soundCount++;
        }
        return i;
    }

    /** Prefetch a player, first unloading the least used ones to stay within the limits. */
    private void prefetchSound(int index) {
        int playerState = players[index].getState();
        if (playerState != Player.PREFETCHED && playerState != Player.STARTED) {
            while (prefetched >= maxPrefetched || soundBytes > maxSoundBytes) {
                int unused = -1;
                int otherState;
                int uses = Integer.MAX_VALUE;
                for (int i = 0; i < soundCount; i++) {
                    if (index != i && players[i] != null) {
                        otherState = players[i].getState();
                        if ((otherState == Player.PREFETCHED || otherState == Player.STARTED
                                || soundBytes > maxSoundBytes) && soundUses[i] < uses) {
                            unused = i;
                            uses = soundUses[i];
                        }
                    }
                }
                if (unused != -1) {
                    unloadSound(unused, keepPlayers);
                } else {
                    return;
                }
            }
            try {
                players[index].prefetch();
                prefetched++;
            } catch (Exception e) {
            }
        }
    }

    private void unloadSound(int index, boolean keepPlayer) {
        int playerState = players[index].getState();
        if (playerState == Player.PREFETCHED || playerState == Player.STARTED) {
            prefetched--;
        }
        if (soundBytes > maxSoundBytes) {
            keepPlayer = false;
        }
        if (keepPlayer) {
            try {
                players[index].stop();
                players[index].deallocate();
            } catch (Exception e) {
            }
        } else {
            players[index].close();
            players[index] = null;
        }
        if (soundBytes > maxSoundBytes) {
            try {
                soundStreams[index].reset();
                soundBytes -= soundStreams[index].available();
                soundStreams[index] = null;
            } catch (Exception e) {
            }
        }
    }
    //#endif

    // ---- Menus outside the game ----

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# public void initMenus(DeserterMidlet midlet) throws IOException {
    //#     initSounds(midlet);
    //#     createCommands();
    //#     resumeLabel = midlet.getString(Text.RESUME);
    //#else
    public void initMenus(DeserterMidlet midlet) {
        initSounds(midlet);
        createCommands();
    //#endif
        helpLabel = midlet.getString(Text.HELP);
        optionsLabel = midlet.getString(Text.OPTIONS);
        scoresLabel = midlet.getString(Text.HIGHSCORES);
        quitLabel = midlet.getString(Text.QUIT);
        newGameLabel = midlet.getString(Text.NEW_GAME);
        createConfirmForm();
        menuIcons = new Image[Icon.COUNT];
        for (int i = 0; i < menuIcons.length; i++) {
            menuIcons[i] = loadIcon(Resource.MENU_ICONS + i);
        }
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
        //# createHelp(midlet.getString(Text.HELP_TEXT));
        //#else
        String text = midlet.getString(Text.HELP_TEXT);
        String text2 = midlet.getString(Text.HELP_TEXT2);
        String text3 = midlet.getString(Text.HELP_TEXT3);
        if (text2 != null) {
            text += text2;
        }
        if (text3 != null) {
            text += text3;
        }
        createHelp(text);
        //#endif
        aboutLabel = midlet.getString(Text.ABOUT);
        aboutForm = new Form(midlet.getString(Text.ABOUT));
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
        //# // The string comes from the other class; that it goes through the object left a trace
        //# aboutForm.append(midlet.getString(Text.CREDITS) + midlet.getAppProperty("MIDlet-Version") + midlet.BUILD);
        //#else
        appendText(aboutForm, midlet.getString(Text.CREDITS) + midlet.getAppProperty("MIDlet-Version")
                + "\n(2005/02/07 17:58h)");
        //#endif
        aboutForm.setCommandListener(this);
        aboutForm.addCommand(formBackCommand);
    }

    public void createConfirmForm() {
        confirmForm = new Form(midlet.getString(Text.NEW_GAME));
        confirmForm.append(midlet.getString(Text.ARE_YOU_SURE));
        confirmForm.addCommand(okCommand);
        confirmForm.addCommand(cancelCommand);
        confirmForm.setCommandListener(this);
    }

    public void createCommands() {
        okCommand = new Command(midlet.getString(Text.OK), Command.OK, 0);
        cancelCommand = new Command(midlet.getString(Text.BACK), Command.BACK, 0);
        //#if 1.1.5 1.1.3-132x176 1.1.3-128x128
        //# formBackCommand = new Command(midlet.getString(Text.OK), Command.BACK, 0);
        //# // Reached by the key for going back; it has no name
        //# quitCommand = new Command("", Command.BACK, 0);
        //#else
        formBackCommand = new Command(midlet.getString(Text.BACK), Command.BACK, 0);
        //#endif
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182 1.3.1
    //# public void createMenu() {
    //#else
    public synchronized void createMenu() {
    //#endif
        boolean saved = hasSavedGame();
        menuList = new List(midlet.getString(Text.TITLE), List.IMPLICIT);
        startLabel = midlet.getString(started ? Text.RESUME : saved ? Text.CONTINUE : Text.START);
        menuList.append(startLabel, menuIcons[Icon.START]);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182 1.3.1
        //# Vector extra = getExtraItems();
        //# if (extra != null) {
        //#     for (int a = 0; a < extra.size() / 3; a++) {
        //#         int flags = ((Integer) extra.elementAt(a * 3 + 2)).intValue();
        //#         if (!started && (flags & 1) == 1 || started && (flags & 2) == 2) {
        //#             menuList.append((String) extra.elementAt(a * 3), (Image) extra.elementAt(a * 3 + 1));
        //#         }
        //#     }
        //#else
        if (saved || started) {
            menuList.append(newGameLabel, menuIcons[Icon.START]);
        //#endif
        }
        menuList.append(helpLabel, menuIcons[Icon.INFO]);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.8 1.1.5-176x182 1.3.1 1.7.3
        menuList.append(optionsLabel, menuIcons[Icon.OPTIONS]);
        //#endif
        menuList.append(aboutLabel, menuIcons[Icon.INFO]);
        menuList.append(quitLabel, menuIcons[Icon.QUIT]);
        menuList.setCommandListener(this);
        if (menuCommand != null) {
            menuList.addCommand(menuCommand);
        }
        //#if 1.1.5 1.1.3-132x176 1.1.3-128x128
        //# menuList.addCommand(quitCommand);
        //#endif
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# /** More entries for the menu: name, icon, and when to show it. There are none in this version. */
    //# public Vector getExtraItems() {
    //#     return null;
    //# }
    //#
    //# Image loadIcon(int id) {
    //#     try {
    //#         return loadImage(id);
    //#     } catch (Exception e) {
    //#         return null;
    //#     }
    //#else
    Image loadIcon(int id) {
        try {
            return loadImage(id);
        } catch (Exception e) {
            return null;
        }
    }

    public void showConfirm() {
        show(confirmForm);
    //#endif
    }

    public void showScores() {
        Form form = new Form(midlet.getString(Text.HIGHSCORES));
        StringBuffer text = new StringBuffer();
        for (int i = 0; i < midlet.scoreCount; i++) {
            text.append(i + 1);
            text.append(". ");
            text.append(midlet.scoreNames[i]);
            text.append(" ");
            text.append(midlet.scoreValues[i]);
            text.append("\n");
        }
        form.append(text.toString());
        form.addCommand(formBackCommand);
        form.setCommandListener(this);
        show(form);
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# public void createHelp(String text) {
    //#     helpForm = new Form(midlet.getString(Text.HELP));
    //#     helpForm.append(text);
    //#     helpForm.setCommandListener(this);
    //#     helpForm.addCommand(formBackCommand);
    //#else
    public void createHelp(String text) {
        helpForm = new Form(midlet.getString(Text.HELP));
        appendText(helpForm, text);
        helpForm.setCommandListener(this);
        helpForm.addCommand(formBackCommand);
    }

    void appendText(Form form, String text) {
        try {
            form.append(text);
        } catch (Exception e) {
        }
    //#endif
    }

    public void showMenu() {
        show(menuList);
    }

    public void showGame() {
        show(this);
    }

    public void showHelp() {
        //#if 1.7.3
        Item item = helpForm.get(0);
        helpForm.delete(0);
        helpForm.append(item);
        //#endif
        show(helpForm);
    }

    public void showAbout() {
        show(aboutForm);
    }

    public void showOptions() {
        optionsList = new List(midlet.getString(Text.OPTIONS), List.IMPLICIT);
        if (soundOption != -1) {
            optionsList.append(midlet.getString(Text.SOUND_EFFECTS), null);
        }
        if (musicOption != -1) {
            optionsList.append(midlet.getString(Text.MUSIC), null);
        }
        if (vibrationOption != -1) {
            optionsList.append(midlet.getString(Text.VIBRATION), null);
        }
        if (backlightOption != -1) {
            optionsList.append(midlet.getString(Text.BACKLIGHT), null);
        }
        if (extraOptions != null) {
            for (int i = 0; i < extraOptions.length; i++) {
                optionsList.append(extraOptions[i], null);
            }
        }
        optionsList.setCommandListener(this);
        optionsList.addCommand(formBackCommand);
        //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
        //# setSettings(settings);
        //# show(optionsList);
        //#else
        show(optionsList);
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
        }
        setSettings(settings);
        //#endif
    }

    /** Set an option and its icon in the options list. */
    public void changeOption(int option, boolean on) {
        setOption(option, on);
        if (optionsList != null) {
            String label = optionsList.getString(option);
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
            //# optionsList.set(option, label, on ? menuIcons[Icon.ON] : menuIcons[Icon.OFF]);
            //#else
            optionsList.set(option, label, menuIcons[on ? Icon.ON : Icon.OFF]);
            //#endif
        }
    }

    public void menuSelected(String label) {
    }

    /** Handle a choice in one of the menus outside the game. */
    public void commandAction(Command command, Displayable displayable) {
        handleCommand(command, displayable);
        //#if 1.7.3
        if (displayable == menuList) {
            selectedLabel = menuList.getString(menuList.getSelectedIndex());
        }
        if (displayable == menuList && selectedLabel == quitLabel
                || command == quitCommand && !started && state != STATE_LOADING) {
            previousState = state;
            selectedLabel = quitLabel;
            confirmForm.setTitle(quitLabel);
            show(confirmForm);
            return;
        }
        if (displayable == confirmForm && selectedLabel == quitLabel) {
            if (command == okCommand) {
                setState(STATE_QUIT);
            } else {
                setState(previousState);
                confirmForm.setTitle(midlet.getString(Text.NEW_GAME));
            }
            return;
        }
        //#endif
        if (command == formBackCommand || command == cancelCommand) {
            changeState(previousState);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182 1.3.1
        //# } else if (command == okCommand) {
        //#else
            return;
        }
        if (command == okCommand) {
        //#endif
            if (displayable == confirmForm) {
                newGame();
                //#if 1.3.1 1.7.3
                started = true;
                //#endif
                changeState(STATE_GAME);
            } else {
                setState(STATE_MENU);
            }
        }
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182 1.3.1
        //# if (displayable == optionsList && command == List.SELECT_COMMAND) {
        //#     int index = optionsList.getSelectedIndex();
        //#else
        if (displayable == optionsList) {
            int index = optionsList.getSelectedIndex();
            if (command != List.SELECT_COMMAND) {
                return;
            }
        //#endif
            changeOption(index, !getOption(index));
        } else if (displayable == menuList) {
            //#if 1.1.5 1.1.3-132x176 1.1.3-128x128
            //# if (command == quitCommand) {
            //#     if (started) {
            //#         changeState(STATE_GAME);
            //#     } else {
            //#         midlet.destroyApp(true);
            //#     }
            //#     return;
            //# }
            //#endif
            String label = menuList.getString(menuList.getSelectedIndex());
            if (label == startLabel) {
                changeState(STATE_GAME);
            } else if (label == newGameLabel) {
                previousState = STATE_MENU;
                //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.8 1.1.5-176x182 1.3.1
                //# show(confirmForm);
                //#else
                showConfirm();
                //#endif
            } else if (label == helpLabel) {
                changeState(STATE_HELP);
            } else if (label == scoresLabel) {
                changeState(STATE_SCORES);
            } else if (label == aboutLabel) {
                changeState(STATE_ABOUT);
            } else if (label == optionsLabel) {
                changeState(STATE_OPTIONS);
            } else if (label == quitLabel) {
                setState(STATE_QUIT);
            } else {
                menuSelected(label);
            }
        }
    }

    /** Change the state from another thread, so that the command handler can return. */
    void changeState(int id) {
        nextState = id;
        menuThread = new Thread(this);
        menuThread.start();
    }

    public void run() {
        if (Thread.currentThread() == menuThread) {
            setState(nextState);
        } else {
            runThread();
        }
    }

    // Removed from the shipped class as unused; its body is a guess.
    public boolean isRunning() {
        //#if 1.1.3-nokia
        //# // A guess; something removed called these three
        //# if (!isActive()) {
        //#     setActive(true);
        //# }
        //# showAlert(null, null);
        //#elif 1.1.3-128x128 1.1.5-176x182
        //# // A guess; something removed used these four. It cannot have been showAlert itself: there
        //# // are too few unused references before the strings of showScores.
        //# if (!isActive()) {
        //#     setActive(true);
        //# }
        //# showAlert(null, null);
        //# unusedCommand = null;
        //#elif 1.1.5 1.1.8-128x128
        //# // A guess; something removed called showAlert
        //# showAlert(null, null);
        //#elif 1.1.3-132x176 1.1.8 1.3.1
        //# // A guess; something removed called these two
        //# showAlert(null, null);
        //# getNumbers(null);
        //#else
        // A guess; something removed called these two
        showAlert(null, 0);
        removeSprite(null);
        //#endif
        return gameThread != null;
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# public void initMenu(DeserterMidlet midlet) throws IOException {
    //#else
    public void initMenu(DeserterMidlet midlet) {
    //#endif
        initMenus(midlet);
    }

    //#if 1.1.3-nokia
    //# public GameScreen(DeserterMidlet midlet) throws IOException {
    //#     initMenu(midlet);
    //#     owner = midlet;
    //# }
    //#
    //# // ---- Loading ----
    //#
    //# /** Load everything while the loading screen is up. */
    //# public void loadGame() throws IOException {
    //#     if (font == null) {
    //#         font = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN, Font.SIZE_SMALL);
    //#     }
    //#     arrowsImage = loadImage(Resource.ARROWS);
    //#     byte scriptFile = 0;
    //#     menuX = new short[Menu.COUNT];
    //#     setProgress(10);
    //#     actionNames = new String[4];
    //#     for (counter = 0; counter < Menu.COUNT; counter++) {
    //#         menuX[counter] = (short) (Layout.MENUS_X + counter * Layout.MENUS_STEP);
    //#         if (counter < 4) {
    //#             actionNames[counter] = midlet.getString(Text.OBJECT_MENU + counter);
    //#         }
    //#     }
    //#     script = owner.readSizedFile(this, "/_30.raw");
    //#     setProgress(20);
    //#     menuImage = loadImage(Resource.MENU);
    //#     targets = new Vector();
    //#     int nameLength;
    //#     // The first file starts with four counts, the object names, and where each script is
    //#     firstRoom = script[scriptPosition++];
    //#     roomCount = script[scriptPosition++];
    //#     objectCount = script[scriptPosition++];
    //#     k = script[scriptPosition++];
    //#     objectNames = new String[objectCount];
    //#     roomOffsets = new int[roomCount];
    //#     objectOffsets = new int[objectCount];
    //#     eventNames = new String[Limit.EVENTS];
    //#     roomNames = new String[roomCount];
    //#     for (counter = 0; counter < objectCount; counter++) {
    //#         nameLength = script[scriptPosition++];
    //#         objectNames[counter] = new String(script, scriptPosition, nameLength);
    //#         scriptPosition += nameLength;
    //#     }
    //#     for (counter = 0; counter < roomCount; counter++) {
    //#         roomOffsets[counter] = script[scriptPosition++] & 0xFF;
    //#         if ((script[scriptPosition] >> 6 & 3) != scriptFile && scriptFile < 4) {
    //#             scriptFile++;
    //#         }
    //#         if (scriptFile == 4 && (script[scriptPosition] >> 6 & 3) == 1) {
    //#             scriptFile = 5;
    //#         }
    //#         roomOffsets[counter] = roomOffsets[counter] | (script[scriptPosition++] & 0xFF) << 8;
    //#         if (scriptFile == 4) {
    //#             roomOffsets[counter] = roomOffsets[counter] | 0x10000;
    //#         }
    //#         if (scriptFile == 5) {
    //#             roomOffsets[counter] = roomOffsets[counter] | 0x100000;
    //#         }
    //#     }
    //#     for (counter = 0; counter < objectCount; counter++) {
    //#         objectOffsets[counter] = script[scriptPosition++] & 0xFF;
    //#         if ((script[scriptPosition] >> 6 & 3) != scriptFile && scriptFile < 4) {
    //#             scriptFile++;
    //#         }
    //#         if (scriptFile == 4 && (script[scriptPosition] >> 6 & 3) == 1) {
    //#             scriptFile = 5;
    //#         }
    //#         objectOffsets[counter] = objectOffsets[counter] | (script[scriptPosition++] & 0xFF) << 8;
    //#         if (scriptFile == 4) {
    //#             objectOffsets[counter] = objectOffsets[counter] | 0x10000;
    //#         }
    //#         if (scriptFile == 5) {
    //#             objectOffsets[counter] = objectOffsets[counter] | 0x100000;
    //#         }
    //#     }
    //#     setProgress(30);
    //#     textLines = new StringBuffer[TEXT_LINES];
    //#     for (counter = 0; counter < TEXT_LINES; counter++) {
    //#         textLines[counter] = new StringBuffer();
    //#         textLines[counter].setLength(0);
    //#     }
    //#     setProgress(40);
    //#     message = new String[2];
    //#     for (counter = 0; counter < 2; counter++) {
    //#         message[counter] = "";
    //#     }
    //#     longTextLines = new Vector();
    //#     messageLines = new Vector();
    //#     setProgress(60);
    //#     frameImage = loadImage(Resource.FRAME);
    //#     for (counter = 0; counter < roomCount; counter++) {
    //#         roomNames[counter] = midlet.getString(Text.ROOM_NAMES + counter);
    //#     }
    //#     setProgress(80);
    //#     for (counter = 0; counter < Limit.EVENTS; counter++) {
    //#         eventNames[counter] = midlet.getString(Text.EVENT_NAMES + counter);
    //#     }
    //#     for (counter = 0; counter < 7; counter++) {
    //#         menuNames[counter] = midlet.getString(Text.MENU_NAMES + counter);
    //#     }
    //#     stack = new byte[4096];
    //#     for (counter = 0; counter < Limit.INVENTORY; counter++) {
    //#         if (counter < Limit.MENU_ITEMS) {
    //#             if (counter < Menu.COUNT) {
    //#                 itemCounts[counter] = 0;
    //#             }
    //#             lookItems[counter] = new StringBuffer();
    //#             useItems[counter] = new StringBuffer();
    //#             walkItems[counter] = new StringBuffer();
    //#             takeItems[counter] = new StringBuffer();
    //#             talkItems[counter] = new StringBuffer();
    //#         }
    //#         inventory[Person.MULDER][counter] = new StringBuffer();
    //#         inventory[Person.SCULLY][counter] = new StringBuffer();
    //#         items[counter] = new StringBuffer();
    //#     }
    //#     variables = new ScriptValue[VARIABLES];
    //#     for (counter = 0; counter < VARIABLES; counter++) {
    //#         variables[counter] = new ScriptValue();
    //#     }
    //#     arguments = new String[4];
    //#     stateBytes = new byte[k + 2];
    //#     System.gc();
    //#     setProgress(100);
    //#     setProgress(0);
    //# }
    //#
    //# // ---- One step of the game ----
    //#
    //# /** One step of the game. handleAction has already moved the selection. */
    //# public void update(long elapsed) {
    //#     if (timerCount > 0 && textPending == 0 && !scriptRunning && mode != MODE_ACTIONS
    //#             && mode != MODE_OBJECT_CHOSEN && mode != MODE_TARGETS) {
    //#         for (h = 0; h < timerCount; h++) {
    //#             if (timerDelays[h] != 0
    //#                     && timerDelays[h] * 1000 < System.currentTimeMillis() - timerStarts[h]) {
    //#                 fireTimer();
    //#                 break;
    //#             }
    //#         }
    //#     }
    //#     switch (mode) {
    //#         case MODE_READY:
    //#             if (scriptRunning) {
    //#                 trigger("a");
    //#                 break;
    //#             }
    //#             if (gameWon) {
    //#                 mode = MODE_WON;
    //#                 break;
    //#             }
    //#             if (!itemsOpen) {
    //#                 textHidden = false;
    //#                 setTitle("");
    //#                 itemCount = selection = firstItem = 0;
    //#             }
    //#             returnMode = MODE_READY;
    //#             while (itemCounts[menu] == 0) {
    //#                 if (lastKey == Input.LEFT) {
    //#                     if (--menu < 0) {
    //#                         menu = Menu.INVENTORY;
    //#                     }
    //#                 } else if (++menu > Menu.INVENTORY) {
    //#                     menu = Menu.LOOK;
    //#                 }
    //#             }
    //#             setCaption(menuNames[1 + menu]);
    //#             mode = MODE_MENU;
    //#             break;
    //#         case MODE_ITEMS:
    //#             if (key == Input.SELECT) {
    //#                 key = 0;
    //#                 // To MODE_ITEM_CHOSEN
    //#                 mode++;
    //#             }
    //#             break;
    //#         case MODE_MENU:
    //#             if (nextRoom.length() > 0) {
    //#                 setCaption(menuNames[0]);
    //#                 enterRoom();
    //#             } else if (itemsOpen) {
    //#                 mode = MODE_OPEN_ITEMS;
    //#             }
    //#             break;
    //#         case MODE_OPEN_ITEMS:
    //#             key = 0;
    //#             mode = MODE_ITEMS;
    //#             switch (menu) {
    //#                 case Menu.LOOK:
    //#                     setItems(lookItems, itemCounts[Menu.LOOK]);
    //#                     event = "on_look";
    //#                     reaction = Reaction.NOTHING_FOUND;
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.USE:
    //#                     setItems(useItems, itemCounts[Menu.USE]);
    //#                     event = "on_use";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.TAKE:
    //#                     setItems(takeItems, itemCounts[Menu.TAKE]);
    //#                     event = "on_take";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.WALK:
    //#                     setItems(walkItems, itemCounts[Menu.WALK]);
    //#                     event = "on_walk";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.TALK:
    //#                     setItems(talkItems, itemCounts[Menu.TALK]);
    //#                     event = "on_talk";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.INVENTORY:
    //#                     setItems(inventory[character], inventoryCounts[character]);
    //#                     event = "inv";
    //#                     argumentIndex = Argument.SECOND_OBJECT;
    //#             }
    //#             break;
    //#         case MODE_ITEM_CHOSEN:
    //#             returnMode = mode;
    //#             itemsOpen = false;
    //#             setTitle(items[selection].toString());
    //#             if (event.equals("inv")) {
    //#                 mode = MODE_OBJECT_CHOSEN;
    //#             } else if (event != "") {
    //#                 if (argumentIndex != -1) {
    //#                     arguments[argumentIndex] = items[selection].toString();
    //#                     argumentIndex = -1;
    //#                 }
    //#                 trigger(event);
    //#             } else {
    //#                 mode = MODE_READY;
    //#             }
    //#             break;
    //#         case MODE_TEXT:
    //#             if (key == Input.CLOSE) {
    //#                 textDone = true;
    //#                 mode = MODE_DONE;
    //#             }
    //#             if (textDone) {
    //#                 longText.setLength(0);
    //#                 key = 0;
    //#                 textPending = 0;
    //#                 if (mode == MODE_DONE) {
    //#                     mode = MODE_READY;
    //#                     if (introduction) {
    //#                         introduction = false;
    //#                         enterRoom();
    //#                     }
    //#                 } else {
    //#                     setCaption(menuNames[0]);
    //#                     mode = returnMode = MODE_TEXT_READ;
    //#                 }
    //#             }
    //#             break;
    //#         case MODE_NEW_TEXT:
    //#             showText(longText.toString());
    //#             break;
    //#         case MODE_OBJECT_CHOSEN:
    //#             itemsOpen = false;
    //#             if (returnMode != MODE_TARGETS) {
    //#                 selectScript(inventory[character][selection].toString(), ScriptKind.OBJECT);
    //#             }
    //#             for (itemCount = 0; itemCount < actionNames.length; itemCount++) {
    //#                 items[itemCount].setLength(0);
    //#                 items[itemCount].append(actionNames[itemCount]);
    //#             }
    //#             mode = MODE_ACTIONS;
    //#             selection = firstItem = 0;
    //#             break;
    //#         case MODE_ACTIONS:
    //#             if (key == Input.SELECT) {
    //#                 returnMode = MODE_ACTIONS;
    //#                 chosenAction = selection;
    //#                 arguments[Argument.SECOND_OBJECT] = scriptNames[ScriptKind.OBJECT];
    //#                 arguments[Argument.OBJECT] = scriptNames[ScriptKind.OBJECT];
    //#                 targets.removeAllElements();
    //#                 switch (selection) {
    //#                     case ObjectMenu.LOOK:
    //#                         event = "inv_look";
    //#                         trigger(event);
    //#                         break;
    //#                     case ObjectMenu.TALK:
    //#                         event = "on_talkinv";
    //#                         if (itemCounts[Menu.TALK] >= 0) {
    //#                             for (counter = 0; counter < itemCounts[Menu.TALK]; counter++) {
    //#                                 targets.addElement(talkItems[counter]);
    //#                             }
    //#                         }
    //#                     case ObjectMenu.USE:
    //#                         if (selection == ObjectMenu.USE) {
    //#                             event = "on_useinv";
    //#                             if (itemCounts[Menu.USE] >= 0) {
    //#                                 for (counter = 0; counter < itemCounts[Menu.USE]; counter++) {
    //#                                     targets.addElement(useItems[counter]);
    //#                                 }
    //#                             }
    //#                         }
    //#                     case ObjectMenu.COMBINE:
    //#                         if (selection == ObjectMenu.COMBINE) {
    //#                             event = "inv_useinv";
    //#                             if (itemCounts[Menu.INVENTORY] >= 0) {
    //#                                 for (counter = 0; counter < itemCounts[Menu.INVENTORY]; counter++) {
    //#                                     if (!inventory[character][counter].toString()
    //#                                             .equals(scriptNames[ScriptKind.OBJECT])) {
    //#                                         targets.addElement(inventory[character][counter]);
    //#                                     }
    //#                                 }
    //#                             }
    //#                         }
    //#                         if (targets.size() > 0) {
    //#                             for (itemCount = 0; itemCount < targets.size(); itemCount++) {
    //#                                 items[itemCount].setLength(0);
    //#                                 items[itemCount].append(targets.elementAt(itemCount));
    //#                             }
    //#                             mode = MODE_TARGETS;
    //#                         }
    //#                 }
    //#                 key = selection = firstItem = 0;
    //#             }
    //#             break;
    //#         case MODE_TARGETS:
    //#             if (key == Input.SELECT) {
    //#                 for (counter = 0; counter < TEXT_LINES; counter++) {
    //#                     textLines[counter].setLength(0);
    //#                 }
    //#                 longTextLines.removeAllElements();
    //#                 returnMode = MODE_TARGETS;
    //#                 arguments[Argument.OBJECT] = targets.elementAt(selection).toString();
    //#                 if (event.equals("inv_useinv")) {
    //#                     reaction = Reaction.SWAP_OBJECTS;
    //#                     selectScript(targets.elementAt(selection).toString(), ScriptKind.OBJECT);
    //#                 } else {
    //#                     selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
    //#                 }
    //#                 if (!arguments[Argument.SECOND_OBJECT].equals("")) {
    //#                     trigger(event);
    //#                 }
    //#             }
    //#             break;
    //#         case MODE_START:
    //#             readSavedGame();
    //#             if (savedState != null) {
    //#                 itemCount = 2;
    //#                 items[0].setLength(0);
    //#                 items[1].setLength(0);
    //#                 items[0].append(midlet.getString(Text.CONTINUE_GAME));
    //#                 items[1].append(midlet.getString(Text.START_NEW_GAME));
    //#                 selection = 0;
    //#                 mode = MODE_ASK_CONTINUE;
    //#             } else {
    //#                 nextRoom.append(roomNames[firstRoom]);
    //#                 introduction = true;
    //#                 setTitle(getString(Text.WELCOME));
    //#                 showText(getString(Text.INTRODUCTION));
    //#             }
    //#             break;
    //#         case MODE_ASK_CONTINUE:
    //#             if (key == Input.SELECT) {
    //#                 switch (selection) {
    //#                     case 0:
    //#                         restoreGame();
    //#                         enterRoom();
    //#                         break;
    //#                     case 1:
    //#                         wrapText(longTextLines, midlet.getString(Text.OVERWRITE_QUESTION), Layout.TEXT_WIDTH);
    //#                         items[0].setLength(0);
    //#                         items[1].setLength(0);
    //#                         items[0].append(midlet.getString(Text.KEEP_GAME));
    //#                         items[1].append(midlet.getString(Text.OVERWRITE_GAME));
    //#                         selection = 0;
    //#                         mode = MODE_ASK_OVERWRITE;
    //#                 }
    //#                 key = 0;
    //#             }
    //#             break;
    //#         case MODE_ASK_OVERWRITE:
    //#             if (key == Input.SELECT) {
    //#                 switch (selection) {
    //#                     case 0:
    //#                         key = 0;
    //#                         mode = MODE_START;
    //#                         break;
    //#                     case 1:
    //#                         nextRoom.append(roomNames[firstRoom]);
    //#                         introduction = true;
    //#                         setTitle("Welcome");
    //#                         showText(owner.getString(Text.INTRODUCTION));
    //#                 }
    //#             }
    //#             break;
    //#         case MODE_WON:
    //#             setTitle(midlet.getString(Text.CONGRATULATIONS));
    //#             showText(midlet.getString(Text.THE_END));
    //#             key = 0;
    //#             setCaption("");
    //#             mode = MODE_THE_END;
    //#             break;
    //#         case MODE_SCRIPT:
    //#             if (!scriptRunning && (event.equals("inv_useinv") || event.equals("inv_look"))) {
    //#                 selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
    //#             }
    //#             if (textPending == 1) {
    //#                 mode = MODE_NEW_TEXT;
    //#             } else if (returnMode != MODE_TEXT_READ) {
    //#                 mode = MODE_READY;
    //#             } else {
    //#                 mode = MODE_TEXT_READ;
    //#             }
    //#     }
    //# }
    //#
    //# /** Run the event of a timer that has run out. */
    //# void fireTimer() {
    //#     if (h == timerCount - 1) {
    //#         timerCount--;
    //#     }
    //#     timerDelays[h] = 0;
    //#     trigger(timerEvents[h]);
    //#     h = -1;
    //# }
    //#
    //# // ---- Drawing the game ----
    //#
    //# /** Draw whatever is on: loading screen, or picture, menus and text. */
    //# public void draw(Graphics g) {
    //#     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#     if (currentState() != STATE_GAME) {
    //#         if (firstPaint) {
    //#             font = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN, Font.SIZE_SMALL);
    //#             firstPaint = false;
    //#         }
    //#         g.setFont(font);
    //#         paintState(g);
    //#         g.setColor(Color.BLACK);
    //#         if (currentState() == STATE_QUIT) {
    //#             g.fillRect(0, 38, 5, 59);
    //#             g.fillRect(0, 98, Layout.WIDTH, 30);
    //#             g.setColor(80, 255, 80);
    //#             for (line = 0; line < 3; line++) {
    //#                 g.drawString(getString(Text.QUIT_SCREEN + line),
    //#                         Layout.WIDTH / 2 - font.stringWidth(getString(Text.QUIT_SCREEN + line)) / 2,
    //#                         Layout.QUIT_Y + line * Layout.LINE, 0);
    //#             }
    //#         }
    //#         if (currentState() == STATE_LOADING && barBackground == null) {
    //#             g.setColor(Color.BLACK);
    //#             g.fillRect(0, 38, 5, 59);
    //#             g.fillRect(0, 98, Layout.WIDTH, 30);
    //#             g.setColor(80, 255, 80);
    //#             for (line = 0; line < 2; line++) {
    //#                 g.drawString(getString(Text.LOADING_SCREEN + line),
    //#                         Layout.WIDTH / 2 - font.stringWidth(getString(Text.LOADING_SCREEN + line)) / 2,
    //#                         Layout.LOADING_Y + line * Layout.LINE, 0);
    //#             }
    //#         }
    //#         return;
    //#     }
    //#     g.setFont(font);
    //#     if (mode != MODE_START && mode != MODE_ASK_CONTINUE && mode != MODE_ASK_OVERWRITE || introduction) {
    //#         g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#         g.setColor(Color.LOWER);
    //#         g.fillRect(0, Layout.LOWER_Y, Layout.WIDTH, Layout.LOWER_HEIGHT);
    //#         g.setColor(Color.BLACK);
    //#         g.fillRect(0, Layout.LOWER_Y + Layout.LOWER_HEIGHT, Layout.WIDTH, 11);
    //#         g.fillRect(0, Layout.BAR_HEIGHT, Layout.WIDTH, 51);
    //#         g.setColor(80, 255, 80);
    //#         g.drawString("Menu", Layout.MENU_X, Layout.CAPTION_Y, Graphics.TOP | Graphics.LEFT);
    //#         if (backgroundId != 77) {
    //#             if (introduction) {
    //#                 g.setColor(Color.BLACK);
    //#                 g.fillRect(Layout.SCENE_X, Layout.SCENE_Y, Layout.SCENE_WIDTH, Layout.SCENE_HEIGHT);
    //#                 g.setColor(80, 255, 80);
    //#                 g.drawString("X-Files: The deserter", 10, Layout.TITLE_Y, 0);
    //#             } else if (backgroundImage != null) {
    //#                 g.drawImage(backgroundImage, Layout.SCENE_X, Layout.SCENE_Y, 0);
    //#             }
    //#         } else {
    //#             g.setColor(Color.BLACK);
    //#             g.fillRect(Layout.SCENE_X, Layout.SCENE_Y, Layout.SCENE_WIDTH, Layout.SCENE_HEIGHT);
    //#         }
    //#         for (line = 0; line < pictureCount; line++) {
    //#             for (int picture = 0; picture < pictureCount; picture++) {
    //#                 if (pictureVisible[picture] && pictureLayer[picture] == line + 1 && pictures[picture] != null) {
    //#                     g.drawImage(pictures[picture], pictureX[picture] + Layout.SCENE_X,
    //#                             pictureY[picture] + Layout.SCENE_Y, 0);
    //#                 }
    //#             }
    //#         }
    //#         if (!textHidden) {
    //#             g.setColor(80, 255, 80);
    //#             for (line = 0; line < TEXT_LINES; line++) {
    //#                 g.drawString(textLines[line].toString(), Layout.TEXT_X, Layout.TEXT_Y + line * Layout.LINE,
    //#                         Graphics.TOP | Graphics.LEFT);
    //#             }
    //#             g.drawString(caption, Layout.TEXT_X, Layout.CAPTION_Y, Graphics.TOP | Graphics.LEFT);
    //#             if (longTextLines.size() > TEXT_LINES) {
    //#                 if (textLine <= 1) {
    //#                     g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y + 3,
    //#                             arrowsImage.getWidth(), arrowsImage.getHeight() - 3);
    //#                 } else if (textLine > longTextLines.size() - TEXT_LINES) {
    //#                     g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y,
    //#                             arrowsImage.getWidth(), arrowsImage.getHeight() - 3);
    //#                 }
    //#                 g.drawImage(arrowsImage, Layout.ARROWS_X, Layout.ARROWS_Y, g.TOP | g.LEFT);
    //#             }
    //#         }
    //#         if (mode == MODE_MENU || mode == MODE_ITEMS || itemsOpen) {
    //#             g.setClip(0, 0, frameImage.getWidth(), frameImage.getHeight());
    //#             g.drawImage(frameImage, 0, 0, 0);
    //#             g.setClip(menuX[menu], Layout.MENUS_Y, Layout.MENU_ICON, Layout.MENU_ICON);
    //#             g.drawImage(menuImage, menuX[menu] - menu * Layout.MENU_ICON, Layout.MENUS_Y, 0);
    //#         } else {
    //#             g.setClip(0, 0, frameImage.getWidth(), Layout.MENUS_Y);
    //#             g.drawImage(frameImage, 0, 0, 0);
    //#         }
    //#     }
    //#     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#     switch (mode) {
    //#         case MODE_TEXT:
    //#         case MODE_TEXT_UNUSED:
    //#         case MODE_ACTIONS:
    //#         case MODE_TARGETS:
    //#         case MODE_THE_END:
    //#         case MODE_TEXT_READ:
    //#         case MODE_UNUSED:
    //#             // The message bar
    //#             g.setColor(Color.MESSAGE_BAR);
    //#             g.fillRect(Layout.BAR_X, Layout.BAR_Y, Layout.BAR_WIDTH, Layout.BAR_HEIGHT);
    //#             g.setColor(80, 255, 80);
    //#             if (message[1].equals("") || message[1].equals(" ")) {
    //#                 g.drawString(message[0], Layout.MESSAGE_X - font.stringWidth(message[0]) / 2, Layout.MESSAGE_Y,
    //#                         Graphics.TOP | Graphics.LEFT);
    //#             } else {
    //#                 for (line = 0; line < 2; line++) {
    //#                     g.drawString(message[line], Layout.MESSAGE_X - font.stringWidth(message[line]) / 2,
    //#                             Layout.MESSAGE_Y2 + line * Layout.LINE + 1, Graphics.TOP | Graphics.LEFT);
    //#                 }
    //#             }
    //#             if (mode != MODE_ACTIONS && mode != MODE_TARGETS || mode == MODE_ANIMATION) {
    //#                 break;
    //#             }
    //#             // The menu of an object
    //#             itemMenuWidth = 0;
    //#             for (line = 0; line < itemCount; line++) {
    //#                 itemWidth = font.stringWidth(items[line].toString());
    //#                 if (itemWidth > itemMenuWidth) {
    //#                     itemMenuWidth = itemWidth;
    //#                 }
    //#             }
    //#             itemMenuWidth += 2;
    //#             if (mode == MODE_ACTIONS) {
    //#                 actionMenuWidth = itemMenuWidth;
    //#             }
    //#             g.setColor(Color.MENU);
    //#             if (mode == MODE_ACTIONS) {
    //#                 actionMenuX = Layout.WIDTH / 2 - itemMenuWidth / 2;
    //#                 highlighted = selection;
    //#                 actionDone = 0;
    //#             } else {
    //#                 actionMenuX = Layout.ACTIONS_X;
    //#                 highlighted = chosenAction;
    //#                 actionDone = 1;
    //#             }
    //#             g.fillRect(actionMenuX, Layout.MENU_Y, actionMenuWidth, Layout.MENU_ROW * actionNames.length + 1);
    //#             g.setColor(255, 255, 255);
    //#             g.drawLine(actionMenuX, Layout.MENU_Y,
    //#                     actionMenuX, Layout.MENU_Y + Layout.MENU_ROW * actionNames.length);
    //#             g.drawLine(actionMenuX, Layout.MENU_Y, actionMenuX + actionMenuWidth, Layout.MENU_Y);
    //#             g.setColor(Color.BLACK);
    //#             g.drawLine(actionMenuX + actionMenuWidth, Layout.MENU_Y,
    //#                     actionMenuX + actionMenuWidth, Layout.MENU_Y + Layout.MENU_ROW * actionNames.length);
    //#             g.drawLine(actionMenuX + 1, Layout.MENU_Y + 1 + Layout.MENU_ROW * actionNames.length,
    //#                     actionMenuX + actionMenuWidth, Layout.MENU_Y + 1 + Layout.MENU_ROW * actionNames.length);
    //#             for (line = 0; line < actionNames.length; line++) {
    //#                 if (highlighted == line) {
    //#                     if (actionDone == 0) {
    //#                         g.setColor(Color.SELECTED);
    //#                     } else {
    //#                         g.setColor(Color.CHOSEN);
    //#                     }
    //#                     g.fillRect(actionMenuX + 1, Layout.MENU_Y + line * Layout.MENU_ROW + 1,
    //#                             actionMenuWidth - 2, Layout.MENU_ROW);
    //#                 }
    //#                 g.setColor(80, 255, 80);
    //#                 g.drawString(actionNames[line], actionMenuX + 2 + Layout.FONT_X,
    //#                         Layout.MENU_Y + 1 + Layout.FONT_Y + line * Layout.MENU_ROW, Graphics.TOP | Graphics.LEFT);
    //#             }
    //#             if (mode == MODE_ACTIONS) {
    //#                 break;
    //#             }
    //#         case MODE_ASK_CONTINUE:
    //#         case MODE_ASK_OVERWRITE:
    //#             if (mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
    //#                 itemsOpen = true;
    //#                 g.setColor(Color.QUESTION);
    //#                 g.fillRect(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#                 g.setColor(80, 255, 80);
    //#                 if (mode == MODE_ASK_OVERWRITE) {
    //#                     for (line = 0; line < longTextLines.size(); line++) {
    //#                         g.drawString(longTextLines.elementAt(line).toString(), 2, 10 + line * Layout.LINE,
    //#                                 Graphics.TOP | Graphics.LEFT);
    //#                     }
    //#                 }
    //#             }
    //#         case MODE_MENU:
    //#             if (mode == MODE_MENU && !itemsOpen) {
    //#                 break;
    //#             }
    //#         case MODE_ITEMS:
    //#             drawItems(g, itemCount > Layout.MENU_ROWS);
    //#             itemsPainted = true;
    //#     }
    //#     if (itemsOpen && !itemsPainted && mode != MODE_ACTIONS) {
    //#         drawItems(g, itemCount > Layout.MENU_ROWS);
    //#     }
    //#     itemsPainted = false;
    //# }
    //#
    //# public int getScore() {
    //#     return 0;
    //# }
    //#
    //# /** Draw the open menu, with an arrow in the last row if there is more. */
    //# void drawItems(Graphics g, boolean scrolling) {
    //#     if (scrolling) {
    //#         visibleItems = Layout.MENU_ROWS;
    //#     } else {
    //#         visibleItems = itemCount;
    //#         firstItem = 0;
    //#     }
    //#     itemMenuWidth = 0;
    //#     for (line = firstItem; line < firstItem + visibleItems; line++) {
    //#         itemWidth = font.stringWidth(items[line].toString());
    //#         if (itemWidth > itemMenuWidth) {
    //#             itemMenuWidth = itemWidth;
    //#         }
    //#     }
    //#     itemMenuWidth += 2;
    //#     itemMenuY = Layout.ITEMS_Y;
    //#     if (menu > Menu.TAKE) {
    //#         itemMenuX = (short) (menuX[menu] + Layout.MENU_ICON - itemMenuWidth);
    //#         if (itemMenuX < 0) {
    //#             itemMenuX = 0;
    //#         }
    //#     } else {
    //#         itemMenuX = menuX[menu];
    //#         if (itemMenuX + itemMenuWidth > Layout.WIDTH) {
    //#             itemMenuX -= itemMenuX + itemMenuWidth - Layout.WIDTH;
    //#         }
    //#     }
    //#     if (mode == MODE_TARGETS) {
    //#         itemMenuX = (short) actionMenuWidth;
    //#         if (itemMenuX + itemMenuWidth > Layout.WIDTH) {
    //#             itemMenuX -= itemMenuX + itemMenuWidth - Layout.WIDTH;
    //#         }
    //#         itemMenuY = Layout.MENU_Y;
    //#     }
    //#     if (mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
    //#         itemMenuX = (short) (Layout.WIDTH / 2 - itemMenuWidth / 2);
    //#         if (mode == MODE_ASK_CONTINUE) {
    //#             itemMenuY = 10;
    //#         } else {
    //#             itemMenuY = (short) (15 + longTextLines.size() * Layout.LINE);
    //#         }
    //#     }
    //#     g.setColor(Color.MENU);
    //#     g.fillRect(itemMenuX, itemMenuY, itemMenuWidth, Layout.MENU_ROW * visibleItems + 1);
    //#     g.setColor(255, 255, 255);
    //#     g.drawLine(itemMenuX, itemMenuY, itemMenuX, itemMenuY + 1 + Layout.MENU_ROW * visibleItems);
    //#     g.drawLine(itemMenuX, itemMenuY, itemMenuX - 1 + itemMenuWidth, itemMenuY);
    //#     g.setColor(Color.BLACK);
    //#     g.drawLine(itemMenuX + itemMenuWidth, itemMenuY + 1, itemMenuX + itemMenuWidth,
    //#             itemMenuY + Layout.MENU_ROW * visibleItems);
    //#     g.drawLine(itemMenuX + 1, itemMenuY + 1 + Layout.MENU_ROW * visibleItems,
    //#             itemMenuX + itemMenuWidth, itemMenuY + 1 + Layout.MENU_ROW * visibleItems);
    //#     for (line = firstItem; line < firstItem + visibleItems; line++) {
    //#         if (selection == line) {
    //#             g.setColor(Color.SELECTED);
    //#             g.fillRect(itemMenuX + 1, itemMenuY + (line - firstItem) * Layout.MENU_ROW + 1,
    //#                     itemMenuWidth - 2, Layout.MENU_ROW);
    //#         }
    //#         g.setColor(80, 255, 80);
    //#         g.drawString(items[line].toString(), itemMenuX + 2 + Layout.FONT_X,
    //#                 itemMenuY + 1 + Layout.FONT_Y + (line - firstItem) * Layout.MENU_ROW, Graphics.TOP | Graphics.LEFT);
    //#         if (scrolling && line == firstItem + visibleItems - 1) {
    //#             g.setColor(Color.MENU);
    //#             g.fillRect(itemMenuX + 1, itemMenuY + (line - firstItem) * Layout.MENU_ROW,
    //#                     itemMenuWidth - 2, Layout.MENU_ROW + 1);
    //#             g.drawImage(arrowsImage, itemMenuX + itemMenuWidth / 2 - 3,
    //#                     itemMenuY + (line - firstItem) * Layout.MENU_ROW + 1, Graphics.TOP | Graphics.LEFT);
    //#         }
    //#     }
    //# }
    //#
    //# // ---- Keys in the game ----
    //#
    //# public void releaseAction(long actions) {
    //#     actionReleased(actions);
    //#     key = 0;
    //# }
    //#
    //# /** Handle a key press: move through the menus and texts at once, and leave the rest to update. */
    //# public void handleAction(long actions) {
    //#     actionPressed(actions);
    //#     if ((actions & Button.DOWN) > 0) {
    //#         key = Input.DOWN;
    //#     }
    //#     if ((actions & Button.UP) > 0) {
    //#         key = Input.UP;
    //#     }
    //#     if ((actions & Button.SELECT) > 0 || (actions & Button.LEFT_SOFT) > 0) {
    //#         key = Input.SELECT;
    //#     }
    //#     if ((actions & Button.RIGHT) > 0) {
    //#         key = Input.RIGHT;
    //#     }
    //#     if ((actions & Button.LEFT) > 0) {
    //#         key = Input.LEFT;
    //#     }
    //#     if ((actions & Button.NUM3) > 0) {
    //#         key = Input.CLOSE;
    //#     }
    //#     lastKey = key;
    //#     switch (mode) {
    //#         case MODE_ITEMS:
    //#         case MODE_ACTIONS:
    //#         case MODE_TARGETS:
    //#         case MODE_ASK_CONTINUE:
    //#         case MODE_ASK_OVERWRITE:
    //#             if (key == Input.DOWN) {
    //#                 if (++selection >= itemCount) {
    //#                     selection = firstItem = 0;
    //#                 } else if (selection > firstItem + Layout.MENU_ROWS - 2) {
    //#                     firstItem++;
    //#                 }
    //#             }
    //#             if (key == Input.UP) {
    //#                 if (selection - 1 < 0) {
    //#                     selection = (byte) (itemCount - 1);
    //#                     firstItem = (byte) (selection - (Layout.MENU_ROWS - 2));
    //#                 } else if (--selection < firstItem) {
    //#                     if (--firstItem < 0) {
    //#                         firstItem = 0;
    //#                     }
    //#                 }
    //#             }
    //#             if (key == Input.SELECT) {
    //#                 returnMode = mode;
    //#             }
    //#             if (key == Input.RIGHT || key == Input.LEFT || key == Input.CLOSE) {
    //#                 if (mode == MODE_TARGETS) {
    //#                     returnMode = MODE_TARGETS;
    //#                     mode = MODE_OBJECT_CHOSEN;
    //#                 } else if (mode == MODE_ACTIONS) {
    //#                     selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
    //#                     mode = MODE_READY;
    //#                 } else if (mode == MODE_ITEMS) {
    //#                     mode = MODE_MENU;
    //#                     itemCount = 0;
    //#                 }
    //#                 selection = firstItem = 0;
    //#             }
    //#             if (key == Input.CLOSE && mode != MODE_OBJECT_CHOSEN) {
    //#                 itemsOpen = false;
    //#                 mode = MODE_MENU;
    //#             }
    //#             if (mode != MODE_MENU) {
    //#                 break;
    //#             }
    //#         case MODE_MENU:
    //#             if (key == Input.RIGHT) {
    //#                 if (menu < Menu.INVENTORY) {
    //#                     menu++;
    //#                 } else {
    //#                     menu = Menu.LOOK;
    //#                 }
    //#             }
    //#             if (key == Input.LEFT) {
    //#                 if (menu > Menu.LOOK) {
    //#                     menu--;
    //#                 } else {
    //#                     menu = Menu.INVENTORY;
    //#                 }
    //#             }
    //#             while (itemCounts[menu] == 0) {
    //#                 if (lastKey == Input.LEFT) {
    //#                     if (--menu < 0) {
    //#                         menu = Menu.INVENTORY;
    //#                     }
    //#                 } else if (++menu > Menu.INVENTORY) {
    //#                     menu = Menu.LOOK;
    //#                 }
    //#             }
    //#             setCaption(menuNames[1 + menu]);
    //#             if (key == Input.DOWN) {
    //#                 scrollDown();
    //#             }
    //#             if (key == Input.UP) {
    //#                 scrollUp();
    //#             }
    //#             if (key == Input.SELECT) {
    //#                 returnMode = mode;
    //#                 mode = MODE_OPEN_ITEMS;
    //#                 itemsOpen = true;
    //#             }
    //#             break;
    //#         case MODE_TEXT:
    //#         case MODE_TEXT_READ:
    //#             if (key == Input.CLOSE) {
    //#                 textDone = true;
    //#             }
    //#             if (key == Input.DOWN) {
    //#                 scrollDown();
    //#             }
    //#             if (key == Input.UP) {
    //#                 scrollUp();
    //#             }
    //#             if (key == Input.SELECT && mode == MODE_TEXT_READ) {
    //#                 mode = returnMode = MODE_READY;
    //#                 if (introduction) {
    //#                     introduction = false;
    //#                     enterRoom();
    //#                 }
    //#             }
    //#     }
    //# }
    //#
    //# // ---- Text and rooms ----
    //#
    //# /** Show a long text from its start. */
    //# public void showText(String text) {
    //#     key = 0;
    //#     itemsOpen = false;
    //#     setCaption(menuNames[0]);
    //#     if (message[0].equals("")) {
    //#         setTitle(messageText.toString());
    //#     }
    //#     wrapText(longTextLines, text, Layout.TEXT_WIDTH);
    //#     textDone = false;
    //#     textLine = 0;
    //#     if (mode != MODE_WON) {
    //#         mode = MODE_TEXT;
    //#     }
    //#     showLines(longTextLines);
    //#     if (!textDone) {
    //#         setCaption("");
    //#     }
    //# }
    //#
    //# /** Show the lines from textLine on. Afterwards textLine is one more than before. */
    //# void showLines(Vector lines) {
    //#     int first = textLine;
    //#     for (counter = 0; counter < TEXT_LINES; counter++) {
    //#         textLines[counter].setLength(0);
    //#     }
    //#     for (counter = 0; counter < TEXT_LINES; counter++) {
    //#         if (textLine < lines.size()) {
    //#             textLines[counter].setLength(0);
    //#             textLines[counter].append(lines.elementAt(textLine++));
    //#         }
    //#     }
    //#     textDone = textLine >= lines.size() || lines.size() <= TEXT_LINES;
    //#     textLine = (short) (first + 1);
    //#     textHidden = false;
    //# }
    //#
    //# void scrollDown() {
    //#     if (textLine < longTextLines.size() - (TEXT_LINES - 1) && longTextLines.size() > TEXT_LINES) {
    //#         showLines(longTextLines);
    //#     }
    //# }
    //#
    //# void scrollUp() {
    //#     if (longTextLines.size() > TEXT_LINES) {
    //#         if (textLine > 1) {
    //#             textLine -= 2;
    //#         } else {
    //#             textLine = 0;
    //#         }
    //#         showLines(longTextLines);
    //#     }
    //# }
    //#
    //# /** Show up to two lines in the bar at the top. The odd name is the original one, as in Displayable. */
    //# public void setTitle(String text) {
    //#     messageLines.removeAllElements();
    //#     for (counter = 0; counter < 2; counter++) {
    //#         message[counter] = "";
    //#     }
    //#     wrapText(messageLines, text, Layout.BAR_WIDTH);
    //#     for (counter = 0; counter < messageLines.size(); counter++) {
    //#         if (counter < 2) {
    //#             message[counter] = messageLines.elementAt(counter).toString();
    //#         }
    //#     }
    //# }
    //#
    //# /** Run the script for an event and show a default answer if it did nothing. */
    //# void trigger(String name) {
    //#     interpret(name);
    //#     if (!scriptRunning) {
    //#         switch (reaction) {
    //#             case Reaction.BAD_IDEA:
    //#                 longText.setLength(0);
    //#                 longText.append(owner.getString(Text.BAD_IDEA));
    //#                 textPending = 1;
    //#                 break;
    //#             case Reaction.NONE:
    //#                 reaction = Reaction.BAD_IDEA;
    //#                 break;
    //#             case Reaction.NOTHING_FOUND:
    //#                 longText.setLength(0);
    //#                 longText.append(owner.getString(Text.NOTHING_FOUND));
    //#                 textPending = 1;
    //#                 reaction = Reaction.BAD_IDEA;
    //#                 break;
    //#             case Reaction.SWAP_OBJECTS:
    //#                 String argument = arguments[Argument.OBJECT];
    //#                 arguments[Argument.OBJECT] = arguments[Argument.SECOND_OBJECT];
    //#                 arguments[Argument.SECOND_OBJECT] = argument;
    //#                 selectScript(arguments[Argument.OBJECT], ScriptKind.OBJECT);
    //#                 reaction = Reaction.BAD_IDEA;
    //#                 trigger(event);
    //#         }
    //#     }
    //#     mode = MODE_SCRIPT;
    //# }
    //#
    //# /** Go to nextRoom, if there is one. */
    //# void enterRoom() {
    //#     if (nextRoom.length() > 0) {
    //#         resetRoom();
    //#         selectScript(nextRoom.toString(), ScriptKind.ROOM);
    //#         nextRoom.setLength(0);
    //#         trigger("on_enter");
    //#         setTitle(messageText.toString());
    //#     }
    //# }
    //#
    //# /** Make the script of a room or an object the current one; see ScriptKind. */
    //# void selectScript(String name, int kind) {
    //#     if (kind == ScriptKind.ROOM) {
    //#         for (counter = 0; counter < roomCount; counter++) {
    //#             if (roomNames[counter].equals(name)) {
    //#                 scriptOffset = roomOffsets[counter];
    //#                 room = (byte) counter;
    //#                 break;
    //#             }
    //#         }
    //#     } else if (kind == ScriptKind.OBJECT) {
    //#         for (counter = 0; counter < objectCount; counter++) {
    //#             if (objectNames[counter].equals(name)) {
    //#                 scriptOffset = objectOffsets[counter];
    //#                 break;
    //#             }
    //#         }
    //#     }
    //#     scriptNames[kind] = name;
    //#     loadScript();
    //#     numbers[kind] = scriptPosition;
    //#     scriptKind = kind;
    //# }
    //#
    //# void resetRoom() {
    //#     itemsOpen = textHidden = false;
    //#     caption = event = "";
    //#     selection = key = 0;
    //#     for (counter = 0; counter < Menu.INVENTORY; counter++) {
    //#         itemCounts[counter] = 0;
    //#     }
    //#     timerCount = 0;
    //#     pictureCount = 0;
    //# }
    //#
    //# void setCaption(String newCaption) {
    //#     if (!newCaption.equals(caption)) {
    //#         caption = newCaption;
    //#     }
    //# }
    //#
    //# /** Load the file with the current script if necessary, and read the list of its events. */
    //# void loadScript() {
    //#     int oldFile = loadedScript;
    //#
    //#     // The upper two of 16 bits are the file, or a higher bit is set for files 4 and 5
    //#     byte file;
    //#     scriptPosition = (short) (scriptOffset & 0xFFFF & 0x3FFF);
    //#     if ((scriptOffset & 0x10000) == 0x10000 || (scriptOffset & 0x100000) == 0x100000) {
    //#         file = 4;
    //#         if ((scriptOffset & 0x100000) == 0x100000) {
    //#             file = 5;
    //#         }
    //#     } else {
    //#         file = (byte) ((scriptOffset & 0xFFFF) >> 14);
    //#     }
    //#     if (oldFile != file) {
    //#         script = null;
    //#         System.gc();
    //#         loadedScript = file;
    //#
    //#         script = owner.readSizedFile(this, "/_" + (30 + loadedScript) + ".raw");
    //#     }
    //#     eventCount = script[scriptPosition++];
    //#     eventIndex = 0;
    //#     for (chosenAction = 0; chosenAction < eventCount; chosenAction++) {
    //#         scriptEvents[eventIndex] = eventNames[script[scriptPosition++]];
    //#         eventOffsets[eventIndex] = (short) (script[scriptPosition++] & 0xFF);
    //#         eventOffsets[eventIndex] = (short) (eventOffsets[eventIndex]
    //#                 | (short) (script[scriptPosition++] & 0xFF) << 8);
    //#         eventIndex++;
    //#     }
    //# }
    //#
    //# public void setItems(StringBuffer[] entries, byte count) {
    //#     itemCount = 0;
    //#     for (counter = 0; counter < count; counter++) {
    //#         items[itemCount].setLength(0);
    //#         items[itemCount++].append(entries[counter]);
    //#     }
    //# }
    //#
    //# /** Break a text into lines of at most the given width. */
    //# void wrapText(Vector lines, String text, int width) {
    //#     textLength = text.length();
    //#     textPosition = 0;
    //#     lineLength = width / 5;
    //#     lines.removeAllElements();
    //#     while (textPosition < textLength) {
    //#         lineBuffer.setLength(0);
    //#         lineComplete = false;
    //#         breaks = -1;
    //#         c = text.charAt(textPosition);
    //#         if (c == ' ' || c == '\n') {
    //#             textPosition++;
    //#         }
    //#         lineStart = textPosition;
    //#         for (int i = 0; i < lineLength; i++) {
    //#             if (textPosition < textLength) {
    //#                 c = text.charAt(textPosition++);
    //#                 if (c == '\n' || textPosition > textLength) {
    //#                     break;
    //#                 }
    //#                 if (c == ' ' || c == '-') {
    //#                     lineBreaks[++breaks] = (short) (i + 1);
    //#                 }
    //#                 lineBuffer.append(c);
    //#             } else if (i > 0) {
    //#                 lineComplete = true;
    //#             }
    //#         }
    //#         if (c == ' ' || c == '\n' || c == '-') {
    //#             lineComplete = true;
    //#         } else if (textPosition < textLength && (text.charAt(textPosition) == ' '
    //#                 || text.charAt(textPosition) == '\n' || text.charAt(textPosition) == '-')) {
    //#             lineComplete = true;
    //#         }
    //#         lineWidth = font.stringWidth(lineBuffer.toString());
    //#         if (lineWidth <= width && lineComplete) {
    //#             lines.addElement(lineBuffer.toString());
    //#         } else {
    //#             while (true) {
    //#                 if (breaks != -1) {
    //#                     lineBuffer.setLength(lineBreaks[breaks--]);
    //#                     if (font.stringWidth(lineBuffer.toString()) <= width) {
    //#                         lines.addElement(lineBuffer.toString());
    //#                         textPosition = lineStart + lineBreaks[breaks + 1];
    //#                         break;
    //#                     }
    //#                 } else {
    //#                     lineBuffer.setLength(20);
    //#                     textPosition = lineStart + 21 - 1;
    //#                     lineBuffer.append('-');
    //#                     lines.addElement(lineBuffer.toString());
    //#                     break;
    //#                 }
    //#             }
    //#         }
    //#     }
    //# }
    //#
    //# // ---- Saved game ----
    //#
    //# /** Save the variables, room and character, and both inventories as text. */
    //# void saveGame() {
    //#     inventoryText.setLength(0);
    //#     for (position = 0; position < inventoryCounts[Person.MULDER]; position++) {
    //#         if (position != 0) {
    //#             inventoryText.append("|");
    //#         }
    //#         inventoryText.append(inventory[Person.MULDER][position].toString());
    //#     }
    //#     // Entries are separated by |, and the two inventories by ||
    //#     if (inventoryCounts[Person.SCULLY] > 0) {
    //#         inventoryText.append("|");
    //#         for (position = 0; position < inventoryCounts[Person.SCULLY]; position++) {
    //#             inventoryText.append("|");
    //#             inventoryText.append(inventory[Person.SCULLY][position].toString());
    //#         }
    //#     }
    //#     for (position = 0; position < k; position++) {
    //#         stateBytes[position] = (byte) (variables[position].byteValue & 0xFF);
    //#     }
    //#     stateBytes[position] = room;
    //#     stateBytes[position + 1] = character;
    //#     savedState = new String(stateBytes);
    //#     owner.putSetting("1", savedState, false);
    //#     owner.putSetting("2", inventoryText.toString(), true);
    //# }
    //#
    //# /** Settings 1 and 2 are the two parts of the saved game. */
    //# public void readSavedGame() {
    //#     savedState = owner.getSetting("1");
    //#     savedInventory = owner.getSetting("2");
    //# }
    //#
    //# /** The reverse of saveGame. */
    //# public void restoreGame() {
    //#     stateBytes = savedState.getBytes();
    //#     savedItem.setLength(0);
    //#
    //#     for (position = 0; position < k; position++) {
    //#         variables[position].type = Type.BYTE;
    //#         variables[position].byteValue = stateBytes[position];
    //#         convert(variables[position]);
    //#     }
    //#     nextRoom.setLength(0);
    //#     nextRoom.append(roomNames[stateBytes[position]]);
    //#     character = stateBytes[position + 1];
    //#
    //#     inventoryText.setLength(0);
    //#     inventoryText.append(savedInventory);
    //#
    //#     int person = Person.MULDER;
    //#     while (inventoryText.length() > 0) {
    //#         if (inventoryText.charAt(0) != '|') {
    //#             savedItem.append(inventoryText.charAt(0));
    //#             inventoryText.deleteCharAt(0);
    //#         } else {
    //#             inventory[person][inventoryCounts[person]].setLength(0);
    //#             inventory[person][inventoryCounts[person]++].append(savedItem.toString());
    //#             savedItem.setLength(0);
    //#             inventoryText.deleteCharAt(0);
    //#             if (inventoryText.charAt(0) == '|') {
    //#                 person = Person.SCULLY;
    //#                 inventoryText.deleteCharAt(0);
    //#             }
    //#         }
    //#     }
    //#     if (!savedInventory.equals("") && !savedInventory.equals(" ")) {
    //#         inventory[person][inventoryCounts[person]].setLength(0);
    //#         inventory[person][inventoryCounts[person]++].append(savedItem.toString());
    //#     }
    //#     itemCounts[Menu.INVENTORY] = inventoryCounts[character];
    //# }
    //#
    //# // ---- Script values and stack ----
    //#
    //# byte readByte() {
    //#     return script[codePosition++];
    //# }
    //#
    //# void pushByte(byte value) {
    //#     stack[++stackPosition] = value;
    //# }
    //#
    //# byte popByte() {
    //#     return stack[stackPosition--];
    //# }
    //#
    //# ScriptValue readVariable() {
    //#     ScriptValue value = new ScriptValue();
    //#     value.type = Type.VARIABLE;
    //#     value.byteValue = readByte();
    //#     return convert(value);
    //# }
    //#
    //# /** Values are on the stack with their type last. Strings are backwards or have a length. */
    //# ScriptValue pop() {
    //#     int data;
    //#     int count;
    //#     int left;
    //#     ScriptValue value = new ScriptValue();
    //#     value.type = popByte();
    //#     if (value.type == Type.STRING) {
    //#         left = 255;
    //#         count = 0;
    //#         data = stack[stackPosition--] & 0xFF;
    //#         while (data != 0) {
    //#             if (left <= 0) {
    //#                 left = 255;
    //#             }
    //#             value.stringValue.append((char) data);
    //#             count++;
    //#             left--;
    //#             data = stack[stackPosition--] & 0xFF;
    //#         }
    //#     } else if (value.type >= Type.LONG_STRING && value.type <= Type.LONG_STRING_LAST) {
    //#         data = value.type - Type.LONG_STRING << 8;
    //#         count = data + (popByte() & 0xFF);
    //#         value.stringValue.append(new String(stack, stackPosition - count + 1, count));
    //#         stackPosition -= count;
    //#     } else {
    //#         switch (value.type) {
    //#             case Type.BYTE:
    //#             case Type.VARIABLE:
    //#             case Type.NUMBER:
    //#                 value.byteValue = popByte();
    //#                 break;
    //#             case Type.BOOLEAN:
    //#                 count = 0;
    //#                 data = 0;
    //#                 for (; count < 4; count++) {
    //#                     data += (popByte() & 0xFF) << 8 * count;
    //#                 }
    //#                 value.booleanValue = data != 0;
    //#         }
    //#     }
    //#     return convert(value);
    //# }
    //#
    //# /** Push a value; strings go backwards after a zero byte. */
    //# void push(ScriptValue pushed) {
    //#     int position;
    //#     int number;
    //#     int data = 0;
    //#     pushed = convert(pushed);
    //#     if (pushed.type == Type.STRING) {
    //#         pushByte((byte) 0);
    //#         for (position = pushed.stringValue.length(); position > 0; position--) {
    //#             stack[++stackPosition] = (byte) (pushed.stringValue.charAt(position - 1) & 0xFF);
    //#         }
    //#     } else {
    //#         switch (pushed.type) {
    //#             case Type.BYTE:
    //#             case Type.VARIABLE:
    //#             case Type.NUMBER:
    //#                 pushByte(pushed.byteValue);
    //#                 break;
    //#             case Type.BOOLEAN:
    //#                 number = pushed.booleanValue ? 1 : 0;
    //#                 data = number;
    //#                 for (position = 0; position < 4; position++, data <<= 8) {
    //#                     pushByte((byte) ((data & 0xFF000000) >> 24));
    //#                 }
    //#         }
    //#     }
    //#     pushByte(pushed.type);
    //# }
    //#
    //# /** Fill in the other forms of a value from the one that its type says is valid. */
    //# ScriptValue convert(ScriptValue converted) {
    //#     switch (converted.type) {
    //#         case Type.BYTE:
    //#             converted.booleanValue = converted.byteValue != 0;
    //#             converted.stringValue.setLength(0);
    //#             converted.stringValue.append(converted.byteValue);
    //#             break;
    //#         case Type.STRING:
    //#             converted.booleanValue = converted.stringValue.equals("true");
    //#             converted.byteValue = 0;
    //#             break;
    //#         case Type.BOOLEAN:
    //#             converted.byteValue = converted.booleanValue ? (byte) 1 : (byte) 0;
    //#             if (converted.booleanValue) {
    //#                 converted.stringValue.setLength(0);
    //#                 converted.stringValue.append("true");
    //#             } else {
    //#                 converted.stringValue.setLength(0);
    //#                 converted.stringValue.append("false");
    //#             }
    //#             break;
    //#         case Type.NUMBER:
    //#             converted.stringValue.setLength(0);
    //#             converted.stringValue.append(converted.byteValue);
    //#     }
    //#     return converted;
    //# }
    //#
    //# // ---- Script interpreter ----
    //#
    //# /**
    //#  * Run the script of an event, or go on with a script that was interrupted
    //#  * to show a text.
    //#  */
    //# void interpret(String name) {
    //#     int i;
    //#     int opcode;
    //#     int number;
    //#     int low;
    //#     ScriptValue register = new ScriptValue();
    //#     ScriptValue second = new ScriptValue();
    //#     ScriptValue first = new ScriptValue();
    //#     ScriptValue result = new ScriptValue();
    //#     if (!scriptRunning) {
    //#         timerSet = eventFound = false;
    //#         if (name.equals("")) {
    //#             codePosition = numbers[scriptKind];
    //#             eventFound = true;
    //#         } else {
    //#             for (i = 0; i < eventIndex; i++) {
    //#                 if (scriptEvents[i].equals(name)) {
    //#                     codePosition = numbers[scriptKind] + eventOffsets[i];
    //#                     eventFound = true;
    //#                     break;
    //#                 }
    //#             }
    //#         }
    //#     }
    //#     if (name.equals("on_enter")) {
    //#         saveGame();
    //#     }
    //#     while (eventFound || scriptRunning) {
    //#         scriptRunning = true;
    //#         opcode = readByte() & 0xFF;
    //#         if (opcode >= Op.PUSH_STRING && opcode <= Op.PUSH_STRING_LAST) {
    //#             number = opcode - Op.PUSH_STRING << 8;
    //#             low = readByte() & 0xFF;
    //#             System.arraycopy(script, codePosition, stack, ++stackPosition, number + low);
    //#             codePosition += number + low;
    //#             // The string is copied as it is, followed by its length and type
    //#             stackPosition += number + low - 1;
    //#             pushByte((byte) (low & 0xFF));
    //#             pushByte((byte) (opcode - (Op.PUSH_STRING - Type.LONG_STRING) & 0xFF));
    //#         } else if (opcode >= Op.CALL && opcode <= Op.CALL_LAST) {
    //#             ScriptValue value = new ScriptValue();
    //#             switch (opcode - Op.CALL) {
    //#                 case Call.PUSH_ROOM_NAME:
    //#                     value.type = Type.STRING;
    //#                     value.stringValue.append(scriptNames[ScriptKind.ROOM]);
    //#                     push(value);
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.SET_TIMER:
    //#                     byte slot = 0;
    //#                     if (timerCount > 0) {
    //#                         for (byte free = 0; free < timerCount; free++) {
    //#                             if (timerDelays[free] == 0) {
    //#                                 slot = free;
    //#                                 break;
    //#                             }
    //#                         }
    //#                         if (slot == timerCount) {
    //#                             timerCount++;
    //#                         }
    //#                     } else {
    //#                         timerCount++;
    //#                     }
    //#                     timerEvents[slot] = pop().stringValue.toString();
    //#                     timerDelays[slot] = pop().byteValue;
    //#                     timerSet = true;
    //#                     timerStarts[slot] = System.currentTimeMillis();
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.CHANGE_ROOM:
    //#                     nextRoom.setLength(0);
    //#                     nextRoom.append(roomNames[pop().byteValue]);
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.WIN:
    //#                     gameWon = true;
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.SET_MESSAGE:
    //#                     messageText.setLength(0);
    //#                     messageText = pop().stringValue;
    //#                     setTitle(messageText.toString());
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.SET_LONG_TEXT:
    //#                     longText.setLength(0);
    //#                     longText.append(pop().stringValue);
    //#                     textPending = 1;
    //#                     reaction = Reaction.NONE;
    //#                     if (script[codePosition] != Op.END) {
    //#                         return;
    //#                     }
    //#                     break;
    //#                 case Call.SET_BACKGROUND:
    //#                     System.gc();
    //#                     backgroundId = parseHex(pop().stringValue.toString());
    //#                     try {
    //#                         backgroundImage = loadImage(backgroundId);
    //#                     } catch (Exception e) {
    //#                     }
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 // There are no sprites and overlays in this version: only take the operands off the stack
    //#                 case Call.SHOW_PICTURE:
    //#                     String shownPicture = pop().stringValue.toString();
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.HIDE_PICTURE:
    //#                     String hiddenPicture = pop().stringValue.toString();
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.PUSH_OBJECT:
    //#                     value.type = Type.STRING;
    //#                     value.stringValue.append(arguments[Argument.OBJECT]);
    //#                     push(value);
    //#                     break;
    //#                 case Call.PUSH_SECOND_OBJECT:
    //#                     value.type = Type.STRING;
    //#                     value.stringValue.append(arguments[Argument.SECOND_OBJECT]);
    //#                     push(value);
    //#                     break;
    //#                 case Call.ADD_WALK:
    //#                     itemCounts[Menu.WALK] = addItem(walkItems, itemCounts[Menu.WALK], Menu.WALK);
    //#                     break;
    //#                 case Call.REMOVE_WALK:
    //#                     itemCounts[Menu.WALK] = removeItem(walkItems, itemCounts[Menu.WALK], Menu.WALK);
    //#                     break;
    //#                 case Call.ADD_LOOK:
    //#                     itemCounts[Menu.LOOK] = addItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    //#                     break;
    //#                 case Call.REMOVE_LOOK:
    //#                     itemCounts[Menu.LOOK] = removeItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    //#                     break;
    //#                 case Call.ADD_USE:
    //#                     itemCounts[Menu.USE] = addItem(useItems, itemCounts[Menu.USE], Menu.USE);
    //#                     break;
    //#                 case Call.REMOVE_USE:
    //#                     itemCounts[Menu.USE] = removeItem(useItems, itemCounts[Menu.USE], Menu.USE);
    //#                     break;
    //#                 case Call.ADD_TAKE:
    //#                     itemCounts[Menu.TAKE] = addItem(takeItems, itemCounts[Menu.TAKE], Menu.TAKE);
    //#                     break;
    //#                 case Call.REMOVE_TAKE:
    //#                     itemCounts[Menu.TAKE] = removeItem(takeItems, itemCounts[Menu.TAKE], Menu.TAKE);
    //#                     break;
    //#                 case Call.ADD_LOOK2:
    //#                     itemCounts[Menu.LOOK] = addItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    //#                     break;
    //#                 case Call.REMOVE_LOOK2:
    //#                     itemCounts[Menu.LOOK] = removeItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    //#                     break;
    //#                 case Call.ADD_TALK:
    //#                     itemCounts[Menu.TALK] = addItem(talkItems, itemCounts[Menu.TALK], Menu.TALK);
    //#                     break;
    //#                 case Call.REMOVE_TALK:
    //#                     itemCounts[Menu.TALK] = removeItem(talkItems, itemCounts[Menu.TALK], Menu.TALK);
    //#                     break;
    //#                 case Call.ADD_INVENTORY:
    //#                     inventoryCounts[character] = addItem(inventory[character], inventoryCounts[character],
    //#                             Menu.INVENTORY);
    //#                     itemCounts[Menu.INVENTORY] = inventoryCounts[character];
    //#                     break;
    //#                 case Call.REMOVE_INVENTORY:
    //#                     inventoryCounts[character] = removeItem(inventory[character], inventoryCounts[character],
    //#                             Menu.INVENTORY);
    //#                     itemCounts[Menu.INVENTORY] = inventoryCounts[character];
    //#                     break;
    //#                 case Call.SHOW_FIRST_STEP:
    //#                 case Call.SHOW_LAST_STEP:
    //#                     byte stepSprite = pop().byteValue;
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.PLAY_SPRITE:
    //#                     boolean loop = pop().booleanValue;
    //#                 case Call.HIDE_SPRITE:
    //#                     byte sprite = pop().byteValue;
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.SET_CHARACTER:
    //#                     character = pop().byteValue;
    //#                     itemCounts[Menu.INVENTORY] = inventoryCounts[character];
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.ADD_SPRITE:
    //#                     byte newSprite = pop().byteValue;
    //#                     newSprite = pop().byteValue;
    //#                     String spriteName = pop().stringValue.toString();
    //#                     reaction = Reaction.NONE;
    //#                     break;
    //#                 case Call.AWAIT_SPRITE:
    //#                     byte awaited = pop().byteValue;
    //#                     reaction = Reaction.NONE;
    //#             }
    //#         } else {
    //#             switch (opcode) {
    //#                 case Op.LOAD:
    //#                     second = readVariable();
    //#                     result.booleanValue = variables[second.byteValue].booleanValue;
    //#                     result.byteValue = variables[second.byteValue].byteValue;
    //#                     result.stringValue = variables[second.byteValue].stringValue;
    //#                     result.type = variables[second.byteValue].type;
    //#                     push(result);
    //#                     break;
    //#                 case Op.STORE:
    //#                     second = pop();
    //#                     first = pop();
    //#                     if (first.type == Type.VARIABLE) {
    //#                         variables[first.byteValue].booleanValue = second.booleanValue;
    //#                         variables[first.byteValue].byteValue = second.byteValue;
    //#                         variables[first.byteValue].stringValue = second.stringValue;
    //#                         variables[first.byteValue].type = second.type;
    //#                     }
    //#                     break;
    //#                 case Op.POP_REGISTER:
    //#                     register = pop();
    //#                     break;
    //#                 case Op.PUSH_REGISTER:
    //#                     push(register);
    //#                     break;
    //#                 case Op.TO_BOOLEAN:
    //#                     second = pop();
    //#                     result = second;
    //#                     result.type = Type.BOOLEAN;
    //#                     if (second.type == Type.BYTE) {
    //#                         result.booleanValue = second.byteValue != 0;
    //#                     }
    //#                     push(result);
    //#                     break;
    //#                 case Op.OR:
    //#                     second = pop();
    //#                     first = pop();
    //#                     result = first;
    //#                     if (first.type == Type.BOOLEAN) {
    //#                         result.booleanValue = second.booleanValue || first.booleanValue;
    //#                     }
    //#                     push(result);
    //#                     break;
    //#                 case Op.AND:
    //#                     second = pop();
    //#                     first = pop();
    //#                     result = first;
    //#                     if (first.type == Type.BOOLEAN) {
    //#                         result.booleanValue = second.booleanValue && first.booleanValue;
    //#                     }
    //#                     push(result);
    //#                     break;
    //#                 case Op.NOT:
    //#                     second = pop();
    //#                     result = second;
    //#                     if (second.type == Type.BOOLEAN) {
    //#                         result.booleanValue = !second.booleanValue;
    //#                     }
    //#                     push(result);
    //#                     break;
    //#                 // Make a boolean variable true, add one to a number, or add a space to a text
    //#                 case Op.INCREMENT:
    //#                     second = readVariable();
    //#                     switch (variables[second.byteValue].type) {
    //#                         case Type.BOOLEAN:
    //#                             variables[second.byteValue].booleanValue = true;
    //#                             break;
    //#                         case Type.BYTE:
    //#                             variables[second.byteValue].byteValue++;
    //#                             break;
    //#                         case Type.STRING:
    //#                             variables[second.byteValue].stringValue.append(" ");
    //#                     }
    //#                     break;
    //#                 case Op.JUMP:
    //#                     number = readByte() & 0xFF;
    //#                     number |= (readByte() & 0xFF) << 8;
    //#                     codePosition = numbers[scriptKind] + number;
    //#                     break;
    //#                 case Op.JUMP_IF_FALSE:
    //#                     number = (short) (readByte() & 0xFF);
    //#                     number += (short) (readByte() & 0xFF) << 8;
    //#                     second = pop();
    //#                     if (!second.booleanValue) {
    //#                         codePosition = numbers[scriptKind] + number;
    //#                     }
    //#                     break;
    //#                 case Op.EQUAL:
    //#                     second = pop();
    //#                     first = pop();
    //#                     result.type = Type.BOOLEAN;
    //#                     switch (first.type) {
    //#                         case Type.BOOLEAN:
    //#                             result.booleanValue = second.booleanValue == first.booleanValue;
    //#                             break;
    //#                         case Type.BYTE:
    //#                             result.booleanValue = second.byteValue == first.byteValue;
    //#                             break;
    //#                         case Type.STRING:
    //#                             result.booleanValue = first.stringValue.toString()
    //#                                     .equals(second.stringValue.toString());
    //#                     }
    //#                     push(result);
    //#                     break;
    //#                 case Op.PUSH_BYTE:
    //#                     pushByte(readByte());
    //#                     pushByte((byte) Type.BYTE);
    //#                     break;
    //#                 case Op.PUSH_NUMBER:
    //#                     pushByte(readByte());
    //#                     pushByte((byte) Type.NUMBER);
    //#                     break;
    //#                 case Op.PUSH_VARIABLE:
    //#                     pushByte(readByte());
    //#                     pushByte((byte) Type.VARIABLE);
    //#                     break;
    //#                 case Op.END:
    //#                     scriptRunning = false;
    //#                     if (!timerSet) {
    //#                         saveGame();
    //#                     }
    //#                     System.gc();
    //#                     return;
    //#                 default:
    //#                     return;
    //#             }
    //#         }
    //#     }
    //# }
    //#
    //# // ---- Menu entries ----
    //#
    //# /** Insert the name on the stack in alphabetical order; returns the new count. */
    //# byte addItem(StringBuffer[] list, byte count, int id) {
    //#     String added = pop().stringValue.toString();
    //#     reaction = Reaction.NONE;
    //#     byte place = 0;
    //#     position = 0;
    //#     found = false;
    //#     for (; position < count; position++) {
    //#         found = list[position].toString().equals(added);
    //#         if (list[position].toString().compareTo(added) < 0) {
    //#             place++;
    //#         }
    //#         if (found) {
    //#             break;
    //#         }
    //#     }
    //#     if (!found) {
    //#         for (position = ++count; position > place; position--) {
    //#             list[position].setLength(0);
    //#             list[position].append(list[position - 1].toString());
    //#         }
    //#         list[place].setLength(0);
    //#         list[place].append(added);
    //#     }
    //#     updateItems(id, list, count);
    //#     return count;
    //# }
    //#
    //# byte removeItem(StringBuffer[] list, byte count, int id) {
    //#     String removed = pop().stringValue.toString();
    //#     reaction = Reaction.NONE;
    //#     for (position = 0; position < count; position++) {
    //#         if (list[position].toString().equals(removed)) {
    //#             list[position].setLength(0);
    //#             if (position < --count) {
    //#                 for (position2 = position; position2 < count; position2++) {
    //#                     list[position2].setLength(0);
    //#                     list[position2].append(list[position2 + 1]);
    //#                 }
    //#             }
    //#
    //#             break;
    //#         }
    //#     }
    //#     updateItems(id, list, count);
    //#     return count;
    //# }
    //#
    //# void updateItems(int id, StringBuffer[] list, byte newCount) {
    //#     if (id == menu && itemCount != newCount) {
    //#         setItems(list, newCount);
    //#         selection = 0;
    //#     }
    //# }
    //#
    //# /** Read a number of two hex digits. */
    //# int parseHex(String hexText) {
    //#     position2 = 0;
    //#     hexText = hexText.toUpperCase();
    //#     digit = "0123456789ABCDEF".indexOf(hexText.charAt(1));
    //#     position2 += digit;
    //#     digit = "0123456789ABCDEF".indexOf(hexText.charAt(0));
    //#     position2 += 16 * digit;
    //#     return position2;
    //# }
    //#
    //# /** The game itself asks about a saved game; see MODE_START. */
    //# public boolean hasSavedGame() {
    //#     return false;
    //# }
    //#
    //# public void newGame() {
    //#     mode = MODE_START;
    //# }
    //#else
    // ---- Events and scripts ----

    public void initGame(DeserterMidlet midlet) throws IOException {
        initMenu(midlet);
        //#if 1.1.5 1.1.8-128x128 1.1.8 1.1.5-176x182 1.3.1 1.7.3
        numbers = new int[2];
        scriptNames = new String[2];
        inventoryCounts = new byte[2];
        messageText = new StringBuffer();
        longText = new StringBuffer();
        inventoryText = new StringBuffer();
        nextRoom = new StringBuffer();
        timerDelays = new byte[Limit.TIMERS];
        timerStarts = new long[Limit.TIMERS];
        timerEvents = new String[Limit.TIMERS];
        pictureNames = new String[Limit.PICTURES];
        pictureIds = new short[Limit.PICTURES];
        pictureX = new short[Limit.PICTURES];
        pictureY = new short[Limit.PICTURES];
        pictureLayer = new byte[Limit.PICTURES];
        pictureInFront = new byte[Limit.PICTURES];
        pictureVisible = new boolean[Limit.PICTURES];
        spritePaused = new boolean[Limit.SPRITES];
        items = new StringBuffer[Limit.INVENTORY];
        itemCounts = new byte[Menu.COUNT];
        lookItems = new StringBuffer[Limit.MENU_ITEMS];
        useItems = new StringBuffer[Limit.MENU_ITEMS];
        walkItems = new StringBuffer[Limit.MENU_ITEMS];
        takeItems = new StringBuffer[Limit.MENU_ITEMS];
        talkItems = new StringBuffer[Limit.MENU_ITEMS];
        inventory = new StringBuffer[2][Limit.INVENTORY];
        messageLines = new Vector();
        itemWidths = new int[Menu.COUNT];
        //#endif
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
    //# /** The game itself asks about a saved game; see MODE_START. */
    //# public boolean hasSavedGame() {
    //#     return false;
    //# }
    //#
    //#if 1.1.3-132x176
    //# // Removed from the shipped class as unused. Something removed seems to have called
    //# // clearBuffer; that it was this method is a guess.
    //# public void prepareGame() {
    //#     clearBuffer();
    //# }
    //#elif 1.1.5 1.1.8-128x128
    //# // Removed from the shipped class as unused. Something removed seems to have called
    //# // clearBuffer and clearKeys; that it was this method is a guess.
    //# public void prepareGame() {
    //#     clearBuffer();
    //#     clearKeys();
    //# }
    //#elif 1.1.8 1.3.1
    //# public void prepareGame() {
    //# }
    //#endif
    //#
    //#endif
    /** Run the script for an event and show a default answer if it did nothing. */
    public void runEvent(String name) {
        //#if 1.7.3
        resetTimer();
        //#endif
        interpret(name);
        //#if 1.3.1 1.7.3
        resetTimer();
        //#endif
        if (!scriptRunning) {
            switch (reaction) {
                case Reaction.BAD_IDEA:
                    longText.setLength(0);
                    longText.append(getString(Text.BAD_IDEA));
                    textPending = 1;
                    break;
                case Reaction.NONE:
                    reaction = Reaction.BAD_IDEA;
                    break;
                case Reaction.NOTHING_FOUND:
                    longText.setLength(0);
                    longText.append(getString(Text.NOTHING_FOUND));
                    textPending = 1;
                    reaction = Reaction.BAD_IDEA;
                    break;
                case Reaction.SWAP_OBJECTS:
                    String argument = arguments[Argument.OBJECT];
                    arguments[Argument.OBJECT] = arguments[Argument.SECOND_OBJECT];
                    arguments[Argument.SECOND_OBJECT] = argument;
                    selectScript(arguments[Argument.OBJECT], ScriptKind.OBJECT);
                    reaction = Reaction.BAD_IDEA;
                    runEvent(event);
                    break;
            }
        }
    }

    /** Make the script of a room or an object the current one; see ScriptKind. */
    public void selectScript(String name, int kind) {
        if (kind == ScriptKind.ROOM) {
            for (int i = 0; i < roomCount; i++) {
                if (roomNames[i].equals(name)) {
                    scriptOffset = roomOffsets[i];
                    room = i;
                    break;
                }
            }
        } else if (kind == ScriptKind.OBJECT) {
            for (int i = 0; i < objectCount; i++) {
                if (objectNames[i].equals(name)) {
                    scriptOffset = objectOffsets[i];
                    break;
                }
            }
        }
        scriptNames[kind] = name;
        loadScript();
        numbers[kind] = scriptPosition;
        scriptKind = kind;
    }

    /** Load the file with the current script if necessary, and read the list of its events. */
    public void loadScript() {
        int oldFile = loadedScript;
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# // The upper two of 16 bits are the file, or a higher bit is set for files 4 and 5
        //# byte file;
        //# scriptPosition = (short) (scriptOffset & 0xFFFF & 0x3FFF);
        //# if ((scriptOffset & 0x10000) == 0x10000 || (scriptOffset & 0x100000) == 0x100000) {
        //#     file = 4;
        //#     if ((scriptOffset & 0x100000) == 0x100000) {
        //#         file = 5;
        //#     }
        //# } else {
        //#     file = (byte) ((scriptOffset & 0xFFFF) >> 14);
        //# }
        //# if (oldFile != file) {
        //#     loadedScript = file;
        //#if 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
        //#     script = owner.readSizedFile(this, "/_" + (30 + loadedScript) + ".raw");
        //#else
        //#     script = midlet.loadResource(Resource.SCRIPTS + loadedScript);
        //#endif
        //#else
        // The upper two of 16 bits are the file, or a higher bit is set for files 4 to 7
        int file = (scriptOffset & 0xFFFF) >> 14;
        scriptPosition = (short) (scriptOffset & 0xFFFF & 0x3FFF);
        if ((scriptOffset & 0x10000) == 0x10000) {
            file = 4;
        } else if ((scriptOffset & 0x100000) == 0x100000) {
            file = 5;
        } else if ((scriptOffset & 0x1000000) == 0x1000000) {
            file = 6;
        } else if ((scriptOffset & 0x10000000) == 0x10000000) {
            file = 7;
        }
        if (oldFile != file) {
            script = null;
            loadedScript = file;
            System.gc();
            try {
                script = DeserterMidlet.loadResource(Resource.SCRIPTS + loadedScript);
            } catch (Exception e) {
            }
        //#endif
        }
        eventCount = script[scriptPosition++];
        eventIndex = 0;
        for (int i = 0; i < eventCount; i++) {
            scriptEvents[eventIndex] = eventNames[script[scriptPosition++]];
            eventOffsets[eventIndex] = (short) (script[scriptPosition++] & 0xFF);
            eventOffsets[eventIndex] = (short) (eventOffsets[eventIndex]
                    | (short) (script[scriptPosition++] & 0xFF) << 8);
            eventIndex++;
        }
    }

    public void setCaption(String newCaption) {
        if (!newCaption.equals(caption)) {
            caption = newCaption;
        }
        //#if 1.7.3
        captionChanged = true;
        //#endif
    }

    public void loadSprite(byte id, byte slot, byte sequence) {
        try {
            sprites[spritesLoaded] = AnimatedSprite.load(this, id);
            sprites[spritesLoaded].setVisible(false);
            spriteIndex[slot] = spritesLoaded++;
            spriteSequence[slot] = sequence;
            spriteCount++;
        } catch (Exception e) {
        }
    }

    public int getScore() {
        return 0;
    }

    // ---- Script values and stack ----

    byte readByte() {
        return script[codePosition++];
    }

    void pushByte(byte value) {
        stack[++stackPosition] = value;
    }

    byte popByte() {
        return stack[stackPosition--];
    }

    ScriptValue readVariable() {
        ScriptValue value = new ScriptValue();
        value.type = Type.VARIABLE;
        value.byteValue = readByte();
        return convert(value);
    }

    /** Values are on the stack with their type last. Strings are backwards or have a length. */
    ScriptValue pop() {
        int data;
        int count;
        int left;
        ScriptValue value = new ScriptValue();
        value.type = popByte();
        if (value.type == Type.STRING) {
            left = 255;
            count = 0;
            data = stack[stackPosition--] & 0xFF;
            while (data != 0) {
                if (left <= 0) {
                    left = 255;
                }
                value.stringValue.append((char) data);
                count++;
                left--;
                data = stack[stackPosition--] & 0xFF;
            }
        } else if (value.type >= Type.LONG_STRING && value.type <= Type.LONG_STRING_LAST) {
            data = value.type - Type.LONG_STRING << 8;
            count = data + (popByte() & 0xFF);
            value.stringValue.append(new String(stack, stackPosition - count + 1, count));
            stackPosition -= count;
        } else {
            switch (value.type) {
                case Type.BYTE:
                case Type.VARIABLE:
                case Type.NUMBER:
                    value.byteValue = popByte();
                    break;
                case Type.BOOLEAN:
                    count = 0;
                    data = 0;
                    for (; count < 4; count++) {
                        data += (popByte() & 0xFF) << 8 * count;
                    }
                    value.booleanValue = data != 0;
            }
        }
        return convert(value);
    }

    /** Push a value; strings go backwards after a zero byte. */
    void push(ScriptValue pushed) {
        int position;
        int number;
        int data = 0;
        pushed = convert(pushed);
        if (pushed.type == Type.STRING) {
            pushByte((byte) 0);
            for (position = pushed.stringValue.length(); position > 0; position--) {
                stack[++stackPosition] = (byte) (pushed.stringValue.charAt(position - 1) & 0xFF);
            }
        } else {
            switch (pushed.type) {
                case Type.BYTE:
                case Type.VARIABLE:
                case Type.NUMBER:
                    pushByte(pushed.byteValue);
                    break;
                case Type.BOOLEAN:
                    number = pushed.booleanValue ? 1 : 0;
                    data = number;
                    for (position = 0; position < 4; position++, data <<= 8) {
                        pushByte((byte) ((data & 0xFF000000) >> 24));
                    }
            }
        }
        pushByte(pushed.type);
    }

    /** Make both forms of a variable agree. */
    public void convertVariable(int variable) {
        switch (variableTypes[variable]) {
            case Type.BYTE:
                booleanVariables[variable] = byteVariables[variable] != 0;
                break;
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
            //# case Type.STRING:
            //#     break;
            //#endif
            case Type.BOOLEAN:
                byteVariables[variable] = (byte) (booleanVariables[variable] ? 1 : 0);
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
            //#     break;
            //# case Type.NUMBER:
            //#endif
        }
    }

    /** Fill in the other forms of a value from the one that its type says is valid. */
    ScriptValue convert(ScriptValue converted) {
        switch (converted.type) {
            case Type.BYTE:
                converted.booleanValue = converted.byteValue != 0;
                converted.stringValue.setLength(0);
                converted.stringValue.append(converted.byteValue);
                break;
            case Type.STRING:
                converted.booleanValue = converted.stringValue.equals("true");
                converted.byteValue = 0;
                break;
            case Type.BOOLEAN:
                converted.byteValue = (byte) (converted.booleanValue ? 1 : 0);
                if (converted.booleanValue) {
                    converted.stringValue.setLength(0);
                    converted.stringValue.append("true");
                } else {
                    converted.stringValue.setLength(0);
                    converted.stringValue.append("false");
                }
                break;
            case Type.NUMBER:
                converted.stringValue.setLength(0);
                converted.stringValue.append(converted.byteValue);
        }
        return converted;
    }

    // ---- Script interpreter ----

    /**
     * Run the script of an event, or go on with a script that was interrupted
     * to show a text or an animation.
     */
    public void interpret(String name) {
        int i;
        int opcode;
        int number;
        int low;
        register = new ScriptValue();
        second = new ScriptValue();
        first = new ScriptValue();
        result = new ScriptValue();
        if (!scriptRunning) {
            timerSet = eventFound = false;
            if (name.equals("")) {
                codePosition = numbers[scriptKind];
                eventFound = true;
            } else {
                for (i = 0; i < eventIndex; i++) {
                    if (scriptEvents[i].trim().equals(name.trim())) {
                        codePosition = numbers[scriptKind] + eventOffsets[i];
                        eventFound = true;
                        break;
                    }
                }
            }
        }
        if (name.equals("on_enter")) {
            saveGame();
        }
        while (eventFound || scriptRunning) {
            scriptRunning = true;
            opcode = readByte() & 0xFF;
            if (opcode >= Op.PUSH_STRING && opcode <= Op.PUSH_STRING_LAST) {
                number = opcode - Op.PUSH_STRING << 8;
                low = readByte() & 0xFF;
                System.arraycopy(script, codePosition, stack, ++stackPosition, number + low);
                codePosition += number + low;
                // The string is copied as it is, followed by its length and type
                stackPosition += number + low - 1;
                pushByte((byte) (low & 0xFF));
                pushByte((byte) (opcode - (Op.PUSH_STRING - Type.LONG_STRING) & 0xFF));
            } else if (opcode >= Op.CALL && opcode <= Op.CALL_LAST) {
                switch (opcode - Op.CALL) {
                    case Call.PUSH_ROOM_NAME:
                        pushRoomName();
                        reaction = Reaction.NONE;
                        break;
                    case Call.SET_TIMER:
                        setTimer();
                        reaction = Reaction.NONE;
                        break;
                    case Call.CHANGE_ROOM:
                        changeRoom();
                        reaction = Reaction.NONE;
                        break;
                    case Call.WIN:
                        gameWon = true;
                        reaction = Reaction.NONE;
                        break;
                    case Call.SET_MESSAGE:
                        setMessage();
                        reaction = Reaction.NONE;
                        break;
                    case Call.SET_LONG_TEXT:
                        setLongText();
                        reaction = Reaction.NONE;
                        if (script[codePosition] != Op.END) {
                            return;
                        }
                        break;
                    case Call.SET_BACKGROUND:
                        setBackground();
                        //#if 1.3.1
                        //# backgroundChanged = true;
                        //#elif 1.7.3
                        backgroundChanged = sceneChanged = true;
                        //#endif
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_PICTURE:
                        addPicture();
                        reaction = Reaction.NONE;
                        break;
                    case Call.SHOW_PICTURE:
                        showPicture();
                        reaction = Reaction.NONE;
                        break;
                    case Call.HIDE_PICTURE:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: HideVPOverlay");
                        //#endif
                        hidePicture();
                        reaction = Reaction.NONE;
                        break;
                    case Call.PUSH_OBJECT:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: GetObj");
                        //#endif
                        pushObject();
                        break;
                    case Call.PUSH_SECOND_OBJECT:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: GetInvObj");
                        //#endif
                        pushSecondObject();
                        break;
                    case Call.ADD_WALK:
                        addWalk();
                        reaction = Reaction.NONE;
                        break;
                    case Call.REMOVE_WALK:
                        removeWalk();
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_LOOK:
                        addLook();
                        reaction = Reaction.NONE;
                        break;
                    case Call.REMOVE_LOOK:
                        removeLook();
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_USE:
                        addUse();
                        reaction = Reaction.NONE;
                        break;
                    case Call.REMOVE_USE:
                        removeUse();
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_TAKE:
                        addTake();
                        reaction = Reaction.NONE;
                        break;
                    case Call.REMOVE_TAKE:
                        removeTake();
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_LOOK2:
                        addLook2();
                        reaction = Reaction.NONE;
                        break;
                    case Call.REMOVE_LOOK2:
                        removeLook2();
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_TALK:
                        addTalk();
                        reaction = Reaction.NONE;
                        break;
                    case Call.REMOVE_TALK:
                        removeTalk();
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_INVENTORY:
                        addInventory();
                        reaction = Reaction.NONE;
                        break;
                    case Call.REMOVE_INVENTORY:
                        removeInventory();
                        reaction = Reaction.NONE;
                        break;
                    case Call.SHOW_FIRST_STEP:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: SetFirstAnimFrame");
                        //#endif
                        showFirstStep();
                        reaction = Reaction.NONE;
                        break;
                    case Call.SHOW_LAST_STEP:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: SetLastAnimFrame");
                        //#endif
                        showLastStep();
                        reaction = Reaction.NONE;
                        break;
                    case Call.PLAY_SPRITE:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: StartAnim");
                        //#endif
                        playSprite();
                        reaction = Reaction.NONE;
                        if (script[codePosition] != Op.END) {
                            return;
                        }
                        break;
                    case Call.HIDE_SPRITE:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->:StopAnim");
                        //#endif
                        hideSprite();
                        reaction = Reaction.NONE;
                        break;
                    case Call.SET_CHARACTER:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: SetChar");
                        //#endif
                        setCharacter();
                        reaction = Reaction.NONE;
                        break;
                    case Call.ADD_SPRITE:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: SetSprite2");
                        //#endif
                        addSprite();
                        reaction = Reaction.NONE;
                        break;
                    case Call.AWAIT_SPRITE:
                        byte index = pop().byteValue;
                        reaction = Reaction.NONE;
                        awaitedSprite = index;
                        if (script[codePosition] != Op.END) {
                            return;
                        }
                        break;
                    case Call.MOVE_PICTURE_TO_FRONT:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: SetVPOFront");
                        //#endif
                        movePictureToFront();
                        reaction = Reaction.NONE;
                        break;
                    case Call.PLAY_SOUND:
                        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                        //# System.out.println("->Run->: PlaySound");
                        //#endif
                        playScriptSound();
                        reaction = Reaction.NONE;
                }
            } else {
                switch (opcode) {
                    case Op.LOAD:
                        second = readVariable();
                        result.booleanValue = booleanVariables[second.byteValue];
                        result.byteValue = byteVariables[second.byteValue];
                        result.type = variableTypes[second.byteValue];
                        push(result);
                        break;
                    case Op.STORE:
                        second = pop();
                        first = pop();
                        if (first.type == Type.VARIABLE) {
                            booleanVariables[first.byteValue] = second.booleanValue;
                            byteVariables[first.byteValue] = second.byteValue;
                            variableTypes[first.byteValue] = second.type;
                        }
                        break;
                    case Op.POP_REGISTER:
                        register = pop();
                        break;
                    case Op.PUSH_REGISTER:
                        push(register);
                        break;
                    case Op.TO_BOOLEAN:
                        second = pop();
                        result = second;
                        result.type = Type.BOOLEAN;
                        if (second.type == Type.BYTE) {
                            result.booleanValue = second.byteValue != 0;
                        }
                        push(result);
                        break;
                    case Op.OR:
                        second = pop();
                        first = pop();
                        result = first;
                        if (first.type == Type.BOOLEAN) {
                            result.booleanValue = second.booleanValue || first.booleanValue;
                        }
                        push(result);
                        break;
                    case Op.AND:
                        second = pop();
                        first = pop();
                        result = first;
                        if (first.type == Type.BOOLEAN) {
                            result.booleanValue = second.booleanValue && first.booleanValue;
                        }
                        push(result);
                        break;
                    case Op.NOT:
                        second = pop();
                        result = second;
                        if (second.type == Type.BOOLEAN) {
                            result.booleanValue = !second.booleanValue;
                        }
                        push(result);
                        break;
                    // Make a boolean variable true, or add one to a number
                    case Op.INCREMENT:
                        second = readVariable();
                        switch (variableTypes[second.byteValue]) {
                            case Type.BOOLEAN:
                                booleanVariables[second.byteValue] = true;
                                break;
                            case Type.BYTE:
                                byteVariables[second.byteValue]++;
                        }
                        break;
                    case Op.JUMP:
                        number = readByte() & 0xFF;
                        number |= (readByte() & 0xFF) << 8;
                        codePosition = numbers[scriptKind] + number;
                        break;
                    case Op.JUMP_IF_FALSE:
                        number = (short) (readByte() & 0xFF);
                        number += (short) (readByte() & 0xFF) << 8;
                        second = pop();
                        if (!second.booleanValue) {
                            codePosition = numbers[scriptKind] + number;
                        }
                        break;
                    case Op.EQUAL:
                        second = pop();
                        first = pop();
                        result.type = Type.BOOLEAN;
                        switch (first.type) {
                            case Type.BOOLEAN:
                                result.booleanValue = second.booleanValue == first.booleanValue;
                                break;
                            case Type.BYTE:
                                result.booleanValue = second.byteValue == first.byteValue;
                                break;
                            case Type.STRING:
                                result.booleanValue = first.stringValue.toString()
                                        .equals(second.stringValue.toString());
                        }
                        push(result);
                        break;
                    case Op.PUSH_BYTE:
                        pushByte(readByte());
                        pushByte((byte) Type.BYTE);
                        break;
                    case Op.PUSH_NUMBER:
                        pushByte(readByte());
                        pushByte((byte) Type.NUMBER);
                        break;
                    case Op.PUSH_VARIABLE:
                        pushByte(readByte());
                        pushByte((byte) Type.VARIABLE);
                        break;
                    case Op.END:
                        scriptRunning = false;
                        if (!timerSet) {
                            saveGame();
                        }
                        return;
                    default:
                        return;
                }
            }
        }
    }

    // ---- Functions for scripts ----

    void pushObject() {
        ScriptValue value = new ScriptValue();
        value.type = Type.STRING;
        value.stringValue.append(arguments[Argument.OBJECT]);
        push(value);
    }

    void pushSecondObject() {
        ScriptValue value = new ScriptValue();
        value.type = Type.STRING;
        value.stringValue.append(arguments[Argument.SECOND_OBJECT]);
        push(value);
    }

    void pushRoomName() {
        ScriptValue value = new ScriptValue();
        value.type = Type.STRING;
        value.stringValue.append(scriptNames[ScriptKind.ROOM]);
        push(value);
    }

    void addLook() {
        itemCounts[Menu.LOOK] = addItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    }

    void removeLook() {
        itemCounts[Menu.LOOK] = removeItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    }

    void addUse() {
        itemCounts[Menu.USE] = addItem(useItems, itemCounts[Menu.USE], Menu.USE);
    }

    void removeUse() {
        itemCounts[Menu.USE] = removeItem(useItems, itemCounts[Menu.USE], Menu.USE);
    }

    void addTake() {
        itemCounts[Menu.TAKE] = addItem(takeItems, itemCounts[Menu.TAKE], Menu.TAKE);
    }

    void removeTake() {
        itemCounts[Menu.TAKE] = removeItem(takeItems, itemCounts[Menu.TAKE], Menu.TAKE);
    }

    void addWalk() {
        itemCounts[Menu.WALK] = addItem(walkItems, itemCounts[Menu.WALK], Menu.WALK);
    }

    void removeWalk() {
        itemCounts[Menu.WALK] = removeItem(walkItems, itemCounts[Menu.WALK], Menu.WALK);
    }

    /** Scripts have two instructions for this and for removeLook; they do the same. */
    void addLook2() {
        itemCounts[Menu.LOOK] = addItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    }

    void removeLook2() {
        itemCounts[Menu.LOOK] = removeItem(lookItems, itemCounts[Menu.LOOK], Menu.LOOK);
    }

    void addTalk() {
        itemCounts[Menu.TALK] = addItem(talkItems, itemCounts[Menu.TALK], Menu.TALK);
    }

    void removeTalk() {
        itemCounts[Menu.TALK] = removeItem(talkItems, itemCounts[Menu.TALK], Menu.TALK);
    }

    void addInventory() {
        inventoryCounts[character] = addItem(inventory[character], inventoryCounts[character], Menu.INVENTORY);
        itemCounts[Menu.INVENTORY] = inventoryCounts[character];
    }

    void removeInventory() {
        inventoryCounts[character] = removeItem(inventory[character], inventoryCounts[character], Menu.INVENTORY);
        itemCounts[Menu.INVENTORY] = inventoryCounts[character];
    }

    /** A short text for the bar between the picture and the long text. */
    void setMessage() {
        messageText.setLength(0);
        messageText = pop().stringValue;
        messagePending = true;
    }

    void setLongText() {
        longText.setLength(0);
        longText.append(pop().stringValue);
        textPending = 1;
    }

    void addSprite() {
        byte sequence = pop().byteValue;
        byte index = pop().byteValue;
        byte id = (byte) parseHex(pop().stringValue.toString());
        loadSprite(id, index, sequence);
    }

    void playSprite() {
        boolean wait = pop().booleanValue;
        byte index = pop().byteValue;
        try {
            spritePaused[index] = false;
            sprites[spriteIndex[index]].setSequence(spriteSequence[index]);
            sprites[spriteIndex[index]].setStep(0);
            sprites[spriteIndex[index]].setVisible(true);
            if (wait) {
                awaitedSprite = index;
            }
        } catch (Exception e) {
        }
        sceneChanged = true;
    }

    void hideSprite() {
        byte index = pop().byteValue;
        try {
            sprites[spriteIndex[index]].setVisible(false);
        } catch (Exception e) {
        }
        sceneChanged = true;
    }

    /** Show a sprite without moving it. */
    void showFirstStep() {
        byte index = pop().byteValue;
        if (spriteIndex[index] != -1) {
            spritePaused[index] = true;
            sprites[spriteIndex[index]].setSequence(spriteSequence[index]);
            sprites[spriteIndex[index]].setStep(0);
            sprites[spriteIndex[index]].setVisible(true);
        }
        //#if 1.1.5 1.1.8-128x128 1.1.8 1.1.5-176x182 1.3.1 1.7.3
        sceneChanged = true;
        //#endif
    }

    void showLastStep() {
        byte index = pop().byteValue;
        if (spriteIndex[index] != -1) {
            spritePaused[index] = true;
            sprites[spriteIndex[index]].setSequence(spriteSequence[index]);
            sprites[spriteIndex[index]].setStep(sprites[spriteIndex[index]].getStepCount() - 1);
            sprites[spriteIndex[index]].setVisible(true);
        }
        //#if 1.1.5 1.1.8-128x128 1.1.8 1.1.5-176x182 1.3.1 1.7.3
        sceneChanged = true;
        //#endif
    }

    void setBackground() {
        backgroundId = parseHex(pop().stringValue.toString());
        try {
            backgroundImage = loadImage(backgroundId);
        } catch (Exception e) {
        }
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
        //# sceneChanged = true;
        //#endif
    }

    void movePictureToFront() {
        byte layer = pop().byteValue;
        try {
            for (int i = 0; i < pictureCount; i++) {
                if (layer == pictureLayer[i]) {
                    pictureInFront[i] = 1;
                    break;
                }
            }
        } catch (Exception e) {
        }
    }

    /** Position 255, 255 means that the picture is left out. */
    void addPicture() {
        //#if 1.3.1
        //# System.out.println("SetViewportOverlay->: ovCount: " + pictureCount);
        //#endif
        pictureVisible[pictureCount] = false;
        pictureInFront[pictureCount] = 0;
        pictureY[pictureCount] = (short) (pop().byteValue & 0xFF);
        pictureX[pictureCount] = (short) (pop().byteValue & 0xFF);
        pictureIds[pictureCount] = (short) parseHex(pop().stringValue.toString());
        pictureNames[pictureCount] = pop().stringValue.toString();
        pictureLayer[pictureCount] = (byte) Integer.valueOf(pictureNames[pictureCount]).intValue();
        if (pictureY[pictureCount] == 255 && pictureX[pictureCount] == 255) {
        } else {
            try {
                pictures[pictureCount] = loadImage(pictureIds[pictureCount]);
                //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
                //# pictureCount++;
                //#else
                if (pictures[pictureCount] != null) {
                    pictureCount++;
                }
                //#endif
            } catch (Exception e) {
            }
        }
    }

    void showPicture() {
        String shown = pop().stringValue.toString();
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# for (position = 0; position < pictureCount; position++) {
        //#     if (pictureNames[position].equals(shown)) {
        //#         pictureVisible[position] = true;
        //#else
        for (int i = 0; i < pictureCount; i++) {
            if (pictureNames[i].equals(shown)) {
                pictureVisible[i] = true;
        //#endif
            }
        }
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
        //# sceneChanged = true;
        //#endif
    }

    void hidePicture() {
        String hidden = pop().stringValue.toString();
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# for (position = 0; position < pictureCount; position++) {
        //#     if (pictureNames[position].equals(hidden)) {
        //#         pictureVisible[position] = false;
        //#else
        for (int i = 0; i < pictureCount; i++) {
            if (pictureNames[i].equals(hidden)) {
                pictureVisible[i] = false;
        //#endif
            }
        }
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
        //# sceneChanged = true;
        //#endif
    }

    /** Play a sound effect. */
    void playScriptSound() {
        // The first value is read but has no effect
        byte repeats = pop().byteValue;
        int sound = parseHex(pop().stringValue.toString());
        if (sound != Resource.MISSING_SOUND) {
            try {
                playSound(1, sound, 1, false);
            } catch (Exception e) {
            }
        }
    }

    /** Switch between Mulder and Scully. */
    void setCharacter() {
        character = pop().byteValue;
        itemCounts[Menu.INVENTORY] = inventoryCounts[character];
    }

    void changeRoom() {
        nextRoom.setLength(0);
        nextRoom.append(roomNames[pop().byteValue]);
    }

    /** Run an event after a number of seconds. */
    void setTimer() {
        int slot = 0;
        if (timerCount > 0) {
            for (int timer = 0; timer < timerCount; timer++) {
                if (timerDelays[timer] == 0) {
                    slot = timer;
                    break;
                }
            }
            if (slot == timerCount) {
                timerCount++;
            }
        } else {
            timerCount++;
        }
        timerEvents[slot] = pop().stringValue.toString();
        timerDelays[slot] = pop().byteValue;
        timerSet = true;
        timerStarts[slot] = System.currentTimeMillis();
    }

    // ---- Menu entries ----

    /** Insert the name on the stack in alphabetical order; returns the new count. */
    byte addItem(StringBuffer[] list, byte count, int id) {
        String added = pop().stringValue.toString();
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# byte place = 0;
        //# position = 0;
        //# found = false;
        //# for (; position < count; position++) {
        //#     found = list[position].toString().equals(added);
        //#     if (list[position].toString().compareTo(added) < 0) {
        //#         place++;
        //#else
        itemAdded = true;
        byte position = 0;
        boolean found = false;
        int i;
        for (i = 0; i < count; i++) {
            found = list[i].toString().equals(added);
            if (list[i].toString().compareTo(added) < 0) {
                position++;
        //#endif
            }
            if (found) {
                break;
            }
        }
        if (!found) {
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
            //# for (position = ++count; position > place; position--) {
            //#     list[position].setLength(0);
            //#     list[position].append(list[position - 1].toString());
            //# }
            //# list[place].setLength(0);
            //# list[place].append(added);
            //#else
            count++;
            for (i = count; i > position; i--) {
                list[i].setLength(0);
                list[i].append(list[i - 1].toString());
            }
            list[position].setLength(0);
            list[position].append(added);
            //#endif
            itemsChanged = true;
        }
        updateItems(id, list, count);
        return count;
    }

    byte removeItem(StringBuffer[] list, byte count, int id) {
        String removed = pop().stringValue.toString();
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# for (position = 0; position < count; position++) {
        //#     if (list[position].toString().equals(removed)) {
        //#         list[position].setLength(0);
        //#         if (position < --count) {
        //#             for (position2 = position; position2 < count; position2++) {
        //#                 list[position2].setLength(0);
        //#                 list[position2].append(list[position2 + 1]);
        //#             }
        //#         }
        //#else
        for (int i = 0; i < count; i++) {
            if (list[i].toString().equals(removed)) {
                list[i].setLength(0);
                if (i < --count) {
                    for (int j = i; j < count; j++) {
                        list[j].setLength(0);
                        list[j].append(list[j + 1]);
                    }
                }
        //#endif
                break;
            }
        }
        itemsChanged = true;
        updateItems(id, list, count);
        return count;
    }

    void updateItems(int id, StringBuffer[] list, byte newCount) {
        if (id == menu && itemCount != newCount) {
            setItems(list, newCount);
            selection = 0;
        }
    }

    public void setItems(StringBuffer[] entries, byte count) {
        itemCount = 0;
        for (int i = 0; i < count; i++) {
            items[itemCount].setLength(0);
            items[itemCount++].append(entries[i]);
        }
    }

    // ---- Saved game ----

    /** Read a number of two hex digits. */
    public int parseHex(String hexText) {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# position2 = 0;
        //# hexText = hexText.toUpperCase();
        //# digit = "0123456789ABCDEF".indexOf(hexText.charAt(1));
        //# position2 += digit;
        //# digit = "0123456789ABCDEF".indexOf(hexText.charAt(0));
        //# position2 += 16 * digit;
        //# return position2;
        //#else
        int parsed = 0;
        hexText = hexText.toUpperCase();
        int digit = "0123456789ABCDEF".indexOf(hexText.charAt(1));
        parsed += digit;
        digit = "0123456789ABCDEF".indexOf(hexText.charAt(0));
        parsed += 16 * digit;
        return parsed;
        //#endif
    }

    /** Settings 1 and 2 are the two parts of the saved game. */
    public void readSavedGame() {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# try {
        //#     savedState = owner.getSetting("1");
        //#else
        try {
            savedState = owner.getSetting("1");
        } catch (Exception e) {
        }
        try {
        //#endif
            savedInventory = owner.getSetting("2");
        } catch (Exception e) {
        }
    }

    /** Save the variables, room and character, and both inventories as text. */
    public void saveGame() {
        inventoryText.setLength(0);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# for (position = 0; position < inventoryCounts[Person.MULDER]; position++) {
        //#     if (position != 0) {
        //#         inventoryText.append("|");
        //#     }
        //#     inventoryText.append(inventory[Person.MULDER][position].toString());
        //#else
        int i;
        for (i = 0; i < inventoryCounts[Person.MULDER]; i++) {
            if (i != 0) {
                inventoryText.append("|");
            }
            inventoryText.append(inventory[Person.MULDER][i].toString());
        //#endif
        }
        // Entries are separated by |, and the two inventories by ||
        if (inventoryCounts[Person.SCULLY] > 0) {
            inventoryText.append("|");
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //#     for (position = 0; position < inventoryCounts[Person.SCULLY]; position++) {
        //#         inventoryText.append("|");
        //#         inventoryText.append(inventory[Person.SCULLY][position].toString());
        //#     }
        //# }
        //# for (position = 0; position < variableCount; position++) {
        //#     stateBytes[position] = (byte) (byteVariables[position] & 0xFF);
        //# }
        //# stateBytes[position] = (byte) room;
        //# stateBytes[position + 1] = character;
        //#else
            for (i = 0; i < inventoryCounts[Person.SCULLY]; i++) {
                inventoryText.append("|");
                inventoryText.append(inventory[Person.SCULLY][i].toString());
            }
        }
        for (i = 0; i < variableCount; i++) {
            stateBytes[i] = byteVariables[i];
        }
        stateBytes[i] = (byte) room;
        stateBytes[i + 1] = character;
        //#endif
        savedState = new String(stateBytes);
        //#if 1.1.8
        //# // The store of the settings, if the title in sr.ini is this one
        //# try {
        //#     RecordStore.deleteRecordStore("X-Files DeserterRSAD8");
        //# } catch (Exception e) {
        //# }
        //#endif
        try {
            owner.putSetting("1", savedState, false);
            owner.putSetting("2", inventoryText.toString(), true);
        } catch (Exception e) {
        }
    }

    /** The reverse of saveGame. */
    public void restoreGame() {
        stateBytes = savedState.getBytes();
        savedItem.setLength(0);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1
        //# for (position = 0; position < variableCount; position++) {
        //#     variableTypes[position] = Type.BYTE;
        //#     byteVariables[position] = stateBytes[position];
        //#     convertVariable(position);
        //# }
        //# nextRoom.setLength(0);
        //# nextRoom.append(roomNames[stateBytes[position]]);
        //# character = stateBytes[position + 1];
        //#else
        int i;
        for (i = 0; i < variableCount; i++) {
            variableTypes[i] = Type.BYTE;
            byteVariables[i] = stateBytes[i];
            convertVariable(i);
        }
        nextRoom.setLength(0);
        nextRoom.append(roomNames[stateBytes[i]]);
        character = stateBytes[i + 1];
        //#endif
        inventoryText.setLength(0);
        inventoryText.append(savedInventory);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
        //# int person = Person.MULDER;
        //# while (inventoryText.length() > 0) {
        //#     if (inventoryText.charAt(0) != '|') {
        //#         savedItem.append(inventoryText.charAt(0));
        //#         inventoryText.deleteCharAt(0);
        //#     } else {
        //#         inventory[person][inventoryCounts[person]].setLength(0);
        //#         inventory[person][inventoryCounts[person]++].append(savedItem.toString());
        //#         savedItem.setLength(0);
        //#         inventoryText.deleteCharAt(0);
        //#         if (inventoryText.charAt(0) == '|') {
        //#             person = Person.SCULLY;
        //#             inventoryText.deleteCharAt(0);
        //#         }
        //#     }
        //# }
        //# if (!savedInventory.equals("") && !savedInventory.equals(" ")) {
        //#     inventory[person][inventoryCounts[person]].setLength(0);
        //#     inventory[person][inventoryCounts[person]++].append(savedItem.toString());
        //# }
        //# itemCounts[Menu.INVENTORY] = inventoryCounts[character];
        //#else
        int index = Person.MULDER;
        while (inventoryText.length() > 0) {
            if (inventoryText.charAt(0) != '|') {
                savedItem.append(inventoryText.charAt(0));
                inventoryText.deleteCharAt(0);
            } else {
                inventory[index][inventoryCounts[index]].setLength(0);
                inventory[index][inventoryCounts[index]++].append(savedItem.toString());
                savedItem.setLength(0);
                inventoryText.deleteCharAt(0);
                if (inventoryText.charAt(0) == '|') {
                    index = Person.SCULLY;
                    inventoryText.deleteCharAt(0);
                }
            }
        }
        if (!savedInventory.equals("") && !savedInventory.equals(" ")) {
            inventory[index][inventoryCounts[index]].setLength(0);
            inventory[index][inventoryCounts[index]++].append(savedItem.toString());
        }
        itemCounts[Menu.INVENTORY] = inventoryCounts[character];
        //#endif
    }

    public GameScreen(DeserterMidlet midlet) throws IOException {
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.8 1.3.1 1.7.3
        super(false);
        //#endif
        initGame(midlet);
        owner = midlet;
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
        //# try {
        //#     fontImage = loadImage(Resource.FONT);
        //# } catch (Exception e) {
        //# }
        //#endif
    }

    // ---- Loading and starting the game ----

    /** Load everything while the loading screen is up. */
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# public void loadGame() throws IOException {
    //#if 1.1.5
    //#     try {
    //#elif 1.1.5-176x182
    //#         try {
    //#             int sound1 = loadSound(Resource.SOUND_193);
    //#             int sound2 = loadSound(Resource.SOUND_194);
    //#             int sound3 = loadSound(Resource.SOUND_196);
    //#         } catch (Exception e) {
    //#         }
    //#endif
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182
    //#         menuNames = new String[7];
    //#         lastSteps = new int[Limit.SPRITES];
    //#         lineBreaks = new int[20];
    //#         lineBuffer = new StringBuffer();
    //#endif
    //#         pictures = new Image[Limit.PICTURES];
    //#         sprites = new AnimatedSprite[Limit.SPRITES];
    //#         spriteIndex = new byte[Limit.SPRITES];
    //#         spriteSequence = new byte[Limit.SPRITES];
    //#         int menuWidth = Layout.MENUS_STEP;
    //#         int menuLeft = Layout.MENUS_X;
    //#         itemWidths = new int[Menu.COUNT];
    //#         menuX = new short[Menu.COUNT];
    //#         setProgress(10);
    //#         try {
    //#             arrowsImage = loadImage(Resource.ARROWS);
    //#             menuImage = loadImage(Resource.MENU);
    //#             frameImage = loadImage(Resource.FRAME);
    //#             if (fontImage == null) {
    //#                 fontImage = loadImage(Resource.FONT);
    //#             }
    //#         } catch (Exception e) {
    //#         }
    //#         scriptEvents = new String[Limit.EVENTS];
    //#         eventOffsets = new short[Limit.EVENTS];
    //#         actionNames = new String[4];
    //#         for (counter = 0; counter < Menu.COUNT; counter++) {
    //#             menuX[counter] = (short) (menuLeft + counter * menuWidth);
    //#             if (counter < 4) {
    //#                 actionNames[counter] = midlet.getString(Text.OBJECT_MENU + counter);
    //#             }
    //#         }
    //#if 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //#         script = owner.readSizedFile(this, "/_30.raw");
    //#else
    //#         script = midlet.loadResource(Resource.SCRIPTS);
    //#endif
    //#         setProgress(20);
    //#         mulderImage = loadImage(Resource.MULDER);
    //#         scullyImage = loadImage(Resource.SCULLY);
    //#         targets = new Vector();
    //#         int nameLength;
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182
    //#         scriptPosition = 0;
    //#endif
    //#         // The first file starts with four counts, the object names, and where each script is
    //#         firstRoom = script[scriptPosition++];
    //#         roomCount = script[scriptPosition++];
    //#         objectCount = script[scriptPosition++];
    //#         variableCount = script[scriptPosition++];
    //#         objectNames = new String[objectCount];
    //#         roomOffsets = new int[roomCount];
    //#         objectOffsets = new int[objectCount];
    //#         eventNames = new String[Limit.EVENTS];
    //#         roomNames = new String[roomCount];
    //#         for (counter = 0; counter < objectCount; counter++) {
    //#             nameLength = script[scriptPosition++];
    //#             objectNames[counter] = new String(script, scriptPosition, nameLength);
    //#             scriptPosition += nameLength;
    //#         }
    //#         byte scriptFile = 0;
    //#         for (counter = 0; counter < roomCount; counter++) {
    //#             roomOffsets[counter] = script[scriptPosition++] & 0xFF;
    //#             if ((script[scriptPosition] >> 6 & 3) != scriptFile && scriptFile < 4) {
    //#                 scriptFile++;
    //#             }
    //#             if (scriptFile == 4 && (script[scriptPosition] >> 6 & 3) == 1) {
    //#                 scriptFile = 5;
    //#             }
    //#             roomOffsets[counter] = roomOffsets[counter] | (script[scriptPosition++] & 0xFF) << 8;
    //#             if (scriptFile == 4) {
    //#                 roomOffsets[counter] = roomOffsets[counter] | 0x10000;
    //#             }
    //#             if (scriptFile == 5) {
    //#                 roomOffsets[counter] = roomOffsets[counter] | 0x100000;
    //#             }
    //#         }
    //#         for (counter = 0; counter < objectCount; counter++) {
    //#             objectOffsets[counter] = script[scriptPosition++] & 0xFF;
    //#             if ((script[scriptPosition] >> 6 & 3) != scriptFile && scriptFile < 4) {
    //#                 scriptFile++;
    //#             }
    //#             if (scriptFile == 4 && (script[scriptPosition] >> 6 & 3) == 1) {
    //#                 scriptFile = 5;
    //#             }
    //#             objectOffsets[counter] = objectOffsets[counter] | (script[scriptPosition++] & 0xFF) << 8;
    //#             if (scriptFile == 4) {
    //#                 objectOffsets[counter] = objectOffsets[counter] | 0x10000;
    //#             }
    //#             if (scriptFile == 5) {
    //#                 objectOffsets[counter] = objectOffsets[counter] | 0x100000;
    //#             }
    //#         }
    //#         setProgress(30);
    //#         textLines = new StringBuffer[TEXT_LINES];
    //#         for (counter = 0; counter < TEXT_LINES; counter++) {
    //#             textLines[counter] = new StringBuffer();
    //#             textLines[counter].setLength(0);
    //#         }
    //#         setProgress(40);
    //#         message = new String[Layout.MESSAGE_LINES];
    //#         for (counter = 0; counter < Layout.MESSAGE_LINES; counter++) {
    //#             message[counter] = "";
    //#         }
    //#         longTextLines = new Vector();
    //#         messageLines = new Vector();
    //#         setProgress(60);
    //#         for (counter = 0; counter < roomCount; counter++) {
    //#             roomNames[counter] = midlet.getString(Text.ROOM_NAMES + counter);
    //#         }
    //#         setProgress(80);
    //#         for (counter = 0; counter < Limit.EVENTS; counter++) {
    //#             eventNames[counter] = midlet.getString(Text.EVENT_NAMES + counter);
    //#         }
    //#         for (counter = 0; counter < 7; counter++) {
    //#             menuNames[counter] = midlet.getString(Text.MENU_NAMES + counter);
    //#         }
    //#         lastTimerCheck = System.currentTimeMillis();
    //#         stack = new byte[4096];
    //#         for (position = 0; position < Limit.INVENTORY; position++) {
    //#             if (position < Limit.MENU_ITEMS) {
    //#                 if (position < Limit.PICTURES) {
    //#                     pictureVisible[position] = false;
    //#                 }
    //#                 if (position < Menu.COUNT) {
    //#                     itemCounts[position] = 0;
    //#                 }
    //#                 lookItems[position] = new StringBuffer();
    //#                 useItems[position] = new StringBuffer();
    //#                 walkItems[position] = new StringBuffer();
    //#                 takeItems[position] = new StringBuffer();
    //#                 talkItems[position] = new StringBuffer();
    //#             }
    //#             inventory[Person.MULDER][position] = new StringBuffer();
    //#             inventory[Person.SCULLY][position] = new StringBuffer();
    //#             items[position] = new StringBuffer();
    //#         }
    //#         inventoryCounts[Person.MULDER] = 0;
    //#         inventoryCounts[Person.SCULLY] = 0;
    //#         booleanVariables = new boolean[VARIABLES];
    //#         byteVariables = new byte[VARIABLES];
    //#         variableTypes = new byte[VARIABLES];
    //#         // The wrong counter, but this still does what it should
    //#         for (position = 0; counter < VARIABLES; counter++) {
    //#             byteVariables[counter] = 0;
    //#             booleanVariables[counter] = false;
    //#             variableTypes[counter] = Type.BYTE;
    //#         }
    //#         arguments = new String[4];
    //#         stateBytes = new byte[variableCount + 2];
    //#         setProgress(100);
    //#         setProgress(0);
    //#         captionChanged = sceneChanged = true;
    //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128
    //#         playSound(1, Resource.THEME_MUSIC, 1, false);
    //#elif 1.1.5-176x182
    //#         playSound(1, Resource.THEME_MUSIC, 1, true);
    //#else
    //#         playSound(1, Resource.THEME_MUSIC, 1, true);
    //#     } catch (Exception e) {
    //#     }
    //#endif
    //# }
    //#
    //# public void newGame() {
    //#     mode = MODE_START;
    //# }
    //#else
    public void loadGame() throws IOException {
        //#if 1.1.8 1.3.1
        //# mulderImage = loadImage(Resource.MULDER);
        //# scullyImage = loadImage(Resource.SCULLY);
        //# menuImage = loadImage(Resource.MENU);
        //# frameImage = loadImage(Resource.FRAME);
        //#else
        try {
            mulderImage = loadImage(Resource.MULDER);
            scullyImage = loadImage(Resource.SCULLY);
        } catch (Exception e) {
        }
        try {
            menuImage = loadImage(Resource.MENU);
            frameImage = loadImage(Resource.FRAME);
        } catch (Exception e) {
        }
        //#endif
        sprites = new AnimatedSprite[Limit.SPRITES];
        spriteIndex = new byte[Limit.SPRITES];
        spriteSequence = new byte[Limit.SPRITES];
        pictures = new Image[Limit.PICTURES];
        byte file = 0;
        caption = "";
        menuX = new short[Menu.COUNT];
        setProgress(40);
        scriptEvents = new String[Limit.EVENTS];
        eventOffsets = new short[Limit.EVENTS];
        int x = Layout.MENUS_X;
        int width = Layout.MENUS_STEP;
        actionNames = new String[4];
        for (counter = 0; counter < Menu.COUNT; counter++) {
            menuX[counter] = (short) (x + counter * width);
            if (counter < 4) {
                actionNames[counter] = midlet.getString(Text.OBJECT_MENU + counter);
            }
        }
        setProgress(50);
        targets = new Vector();
        //#if 1.1.8 1.3.1
        //# script = midlet.loadResource(Resource.SCRIPTS);
        //#else
        script = DeserterMidlet.loadResource(Resource.SCRIPTS);
        //#endif
        int count;
        scriptPosition = 0;
        // The first file starts with four counts, the object names, and where each script is
        firstRoom = script[scriptPosition++];
        roomCount = script[scriptPosition++];
        objectCount = script[scriptPosition++];
        variableCount = script[scriptPosition++];
        objectNames = new String[objectCount];
        roomOffsets = new int[roomCount];
        objectOffsets = new int[objectCount];
        eventNames = new String[Limit.EVENTS];
        roomNames = new String[roomCount];
        for (counter = 0; counter < objectCount; counter++) {
            count = script[scriptPosition++];
            objectNames[counter] = new String(script, scriptPosition, count);
            scriptPosition += count;
        }
        for (counter = 0; counter < roomCount; counter++) {
            roomOffsets[counter] = script[scriptPosition++] & 0xFF;
            if ((script[scriptPosition] >> 6 & 3) != file && file < 4) {
                file++;
            }
            if (file == 4 && (script[scriptPosition] >> 6 & 3) == 1) {
                file = 5;
            }
            roomOffsets[counter] = roomOffsets[counter] | (script[scriptPosition++] & 0xFF) << 8;
            if (file == 4) {
                roomOffsets[counter] = roomOffsets[counter] | 0x10000;
            }
            if (file == 5) {
                roomOffsets[counter] = roomOffsets[counter] | 0x100000;
            }
        }
        for (counter = 0; counter < objectCount; counter++) {
            objectOffsets[counter] = script[scriptPosition++] & 0xFF;
            if ((script[scriptPosition] >> 6 & 3) != file && file < 4) {
                file++;
            }
            if (file == 4 && (script[scriptPosition] >> 6 & 3) == 1) {
                file = 5;
            }
            objectOffsets[counter] = objectOffsets[counter] | (script[scriptPosition++] & 0xFF) << 8;
            if (file == 4) {
                objectOffsets[counter] = objectOffsets[counter] | 0x10000;
            }
            if (file == 5) {
                objectOffsets[counter] = objectOffsets[counter] | 0x100000;
            }
        }
        setProgress(55);
        textLines = new StringBuffer[TEXT_LINES];
        for (counter = 0; counter < TEXT_LINES; counter++) {
            textLines[counter] = new StringBuffer();
        }
        setProgress(60);
        try {
            // Load these now, so that they play without a delay
            int sound = loadSound(Resource.SOUND_193);
            int sound2 = loadSound(Resource.SOUND_194);
            int sound3 = loadSound(Resource.SOUND_196);
            int sound4 = loadSound(Resource.THEME_MUSIC);
        } catch (Exception e) {
        }
        message = new String[2];
        for (counter = 0; counter < 2; counter++) {
            message[counter] = "";
        }
        longTextLines = new Vector();
        System.gc();
        setProgress(65);
        for (counter = 0; counter < roomCount; counter++) {
            roomNames[counter] = midlet.getString(Text.ROOM_NAMES + counter);
        }
        setProgress(70);
        for (counter = 0; counter < Limit.EVENTS; counter++) {
            eventNames[counter] = midlet.getString(Text.EVENT_NAMES + counter);
        }
        setProgress(75);
        for (counter = 0; counter < 7; counter++) {
            menuNames[counter] = midlet.getString(Text.MENU_NAMES + counter);
        }
        stack = new byte[4096];
        //#if 1.1.8 1.3.1
        //# for (position = 0; position < Limit.INVENTORY; position++) {
        //#     if (position < Limit.MENU_ITEMS) {
        //#         if (position < Limit.PICTURES) {
        //#             pictureVisible[position] = false;
        //#         }
        //#         if (position < Menu.COUNT) {
        //#             itemCounts[position] = 0;
        //#         }
        //#         lookItems[position] = new StringBuffer();
        //#         useItems[position] = new StringBuffer();
        //#         walkItems[position] = new StringBuffer();
        //#         takeItems[position] = new StringBuffer();
        //#         talkItems[position] = new StringBuffer();
        //#     }
        //#     inventory[Person.MULDER][position] = new StringBuffer();
        //#     inventory[Person.SCULLY][position] = new StringBuffer();
        //#     items[position] = new StringBuffer();
        //#else
        for (int i = 0; i < Limit.INVENTORY; i++) {
            if (i < Limit.MENU_ITEMS) {
                if (i < Limit.PICTURES) {
                    pictureVisible[i] = false;
                }
                if (i < Menu.COUNT) {
                    itemCounts[i] = 0;
                }
                lookItems[i] = new StringBuffer();
                useItems[i] = new StringBuffer();
                walkItems[i] = new StringBuffer();
                takeItems[i] = new StringBuffer();
                talkItems[i] = new StringBuffer();
            }
            inventory[Person.MULDER][i] = new StringBuffer();
            inventory[Person.SCULLY][i] = new StringBuffer();
            items[i] = new StringBuffer();
        //#endif
        }
        setProgress(80);
        inventoryCounts[Person.MULDER] = 0;
        inventoryCounts[Person.SCULLY] = 0;
        booleanVariables = new boolean[VARIABLES];
        byteVariables = new byte[VARIABLES];
        variableTypes = new byte[VARIABLES];
        setProgress(85);
        // The wrong counter: this does nothing until newGame clears the variables.
        //#if 1.1.8 1.3.1
        //# for (position = 0; counter < VARIABLES; counter++) {
        //#else
        for (int i = 0; counter < VARIABLES; counter++) {
        //#endif
            byteVariables[counter] = 0;
            booleanVariables[counter] = false;
            variableTypes[counter] = Type.BYTE;
        }
        setProgress(90);
        arguments = new String[4];
        stateBytes = new byte[variableCount + 2];
    //#if 1.1.8 1.3.1
    //#     setProgress(95);
    //#     System.gc();
    //#     setProgress(100);
    //#     playSound(1, Resource.THEME_MUSIC, 1, true);
    //# }
    //#
    //# public void newGame() {
    //#     prepareGame();
    //#     mode = MODE_START;
    //#     paintAll = true;
    //#else
        readSavedGame();
        savedGame = savedState != null;
        setProgress(100);
        playSound(-1, Resource.THEME_MUSIC, 1, true);
    }

    public void newGame() {
        character = Person.MULDER;
        gameWon = scriptRunning = false;
        backgroundImage = null;
        for (int i = 0; i < textLines.length; i++) {
            textLines[i].setLength(0);
        }
        longTextLines.removeAllElements();
        longText.setLength(0);
        mode = MODE_READY;
        resetRoom();
        introduction = true;
        for (int i = 0; i < VARIABLES; i++) {
            booleanVariables[i] = false;
            byteVariables[i] = 0;
            variableTypes[i] = Type.BYTE;
            if (i < Limit.INVENTORY) {
                inventory[Person.MULDER][i] = new StringBuffer();
                inventory[Person.SCULLY][i] = new StringBuffer();
            }
        }
        itemCounts[Menu.INVENTORY] = 0;
        inventoryCounts[Person.MULDER] = 0;
        inventoryCounts[Person.SCULLY] = 0;
        nextRoom.setLength(0);
        nextRoom.append(roomNames[firstRoom]);
        repaint();
        serviceRepaints();
        showMessage(getString(Text.WELCOME));
        showText(getString(Text.INTRODUCTION));
    }

    /** Whether there is a saved game that was not continued yet. */
    public boolean hasSavedGame() {
        return savedGame;
    }

    public void continueGame() {
        savedGame = introduction = false;
        mode = MODE_READY;
        selection = 0;
        for (int i = 0; i < textLines.length; i++) {
            textLines[i].setLength(0);
        }
        longTextLines.removeAllElements();
        longText.setLength(0);
        readSavedGame();
        restoreGame();
        enterRoom();
        measureItems(false);
        captionChanged = sceneChanged = true;
    //#endif
    }
    //#endif

    public void showNotify() {
        resume();
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
        //# captionChanged = sceneChanged = true;
        //# key = keyBits = keyUp = 0;
        //#else
        paintAll = true;
        //#endif
    }

    // ---- One step of the game ----

    /** One step of the game. */
    //#if 1.1.5 1.1.5-176x182 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128
    //# public void update(long elapsed) {
    //#     if (timerCount != 0) {
    //#     }
    //#     for (int sprite = 0; sprite < Limit.SPRITES; sprite++) {
    //#         try {
    //#             if (spriteIndex[sprite] != -1 && sprites[spriteIndex[sprite]].isVisible() && !spritePaused[sprite]
    //#                     && !sprites[spriteIndex[sprite]].isFinished()) {
    //#                 sprites[spriteIndex[sprite]].advance(elapsed);
    //#                 int step = sprites[spriteIndex[sprite]].getStep();
    //#                 if (step != lastSteps[sprite]) {
    //#                     lastSteps[sprite] = step;
    //#                     sceneChanged = true;
    //#                 }
    //#             }
    //#         } catch (Exception e) {
    //#         }
    //#     }
    //#     now = System.currentTimeMillis();
    //#     if (now > lastTimerCheck + 900 && timerCount > 0 && textPending == 0 && awaitedSprite == -1
    //#             && !scriptRunning && mode != MODE_ACTIONS && mode != MODE_OBJECT_CHOSEN && mode != MODE_TARGETS) {
    //#         for (timerIndex = 0; timerIndex < timerCount; timerIndex++) {
    //#             if (timerDelays[timerIndex] != 0
    //#                     && timerDelays[timerIndex] * 1000 < now - timerStarts[timerIndex]) {
    //#                 fireTimer();
    //#                 break;
    //#             }
    //#         }
    //#         lastTimerCheck = now;
    //#     }
    //#     // Act on the keys that were pressed since the last step
    //#     key = action = 0;
    //#     if (keyBits == 0) {
    //#         keyBits = getHeldKeys();
    //#     }
    //#     if (keyBits != 0 && keyUp == 1) {
    //#         if ((keyBits & Button.DOWN) > 0) {
    //#             key = Input.DOWN;
    //#         }
    //#         if ((keyBits & Button.UP) > 0) {
    //#             key = Input.UP;
    //#         }
    //#         if ((keyBits & Button.SELECT) > 0 || (keyBits & Button.LEFT_SOFT) > 0) {
    //#             key = Input.SELECT;
    //#         }
    //#         if ((keyBits & Button.RIGHT) > 0) {
    //#             key = Input.RIGHT;
    //#         }
    //#         if ((keyBits & Button.LEFT) > 0) {
    //#             key = Input.LEFT;
    //#         }
    //#if 1.1.8-128x128 1.1.3-128x128
    //#         if ((keyBits & Button.NUM1) > 0) {
    //#             key = Input.SELECT;
    //#         }
    //#endif
    //#         if ((keyBits & Button.NUM3) > 0) {
    //#             key = Input.CLOSE;
    //#         }
    //#         action = key;
    //#         switch (mode) {
    //#             case MODE_ITEMS:
    //#             case MODE_ACTIONS:
    //#             case MODE_TARGETS:
    //#             case MODE_ASK_CONTINUE:
    //#             case MODE_ASK_OVERWRITE:
    //#                 if (key == Input.DOWN) {
    //#                     if (++selection >= itemCount) {
    //#                         selection = firstItem = 0;
    //#                     } else if (selection > firstItem + Layout.MENU_ROWS - 2) {
    //#                         firstItem++;
    //#                     }
    //#                     captionChanged = true;
    //#                 }
    //#                 if (key == Input.UP) {
    //#                     if (selection - 1 < 0) {
    //#                         selection = itemCount - 1;
    //#                         firstItem = selection - (Layout.MENU_ROWS - 2);
    //#                     } else if (--selection < firstItem) {
    //#                         if (--firstItem < 0) {
    //#                             firstItem = 0;
    //#                         }
    //#                     }
    //#                     captionChanged = true;
    //#                 }
    //#                 if (key == Input.SELECT) {
    //#                     returnMode = mode;
    //#                 }
    //#                 if (key == Input.RIGHT || key == Input.LEFT || key == Input.CLOSE) {
    //#                     if (mode == MODE_ITEMS) {
    //#                         mode = MODE_MENU;
    //#                         itemCount = 0;
    //#                     } else if (mode == MODE_TARGETS) {
    //#                         returnMode = MODE_TARGETS;
    //#                         mode = MODE_OBJECT_CHOSEN;
    //#                     } else if (mode == MODE_ACTIONS) {
    //#                         selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
    //#                         mode = MODE_READY;
    //#                     }
    //#                     selection = firstItem = 0;
    //#                     captionChanged = true;
    //#                 }
    //#                 if (key == Input.CLOSE && mode != MODE_OBJECT_CHOSEN) {
    //#                     itemsOpen = false;
    //#                     mode = MODE_MENU;
    //#                     captionChanged = true;
    //#                 }
    //#                 if (mode != MODE_MENU) {
    //#                     break;
    //#                 }
    //#             case MODE_MENU:
    //#                 if (key == Input.RIGHT) {
    //#                     if (menu < Menu.INVENTORY) {
    //#                         menu++;
    //#                     } else {
    //#                         menu = Menu.LOOK;
    //#                     }
    //#                 }
    //#                 if (key == Input.LEFT) {
    //#                     if (menu > Menu.LOOK) {
    //#                         menu--;
    //#                     } else {
    //#                         menu = Menu.INVENTORY;
    //#                     }
    //#                 }
    //#                 while (itemCounts[menu] == 0) {
    //#                     if (action == Input.LEFT) {
    //#                         if (--menu < 0) {
    //#                             menu = Menu.INVENTORY;
    //#                         }
    //#                     } else if (++menu > Menu.INVENTORY) {
    //#                         menu = Menu.LOOK;
    //#                     }
    //#                 }
    //#                 setCaption(menuNames[1 + menu]);
    //#                 if (key == Input.DOWN) {
    //#                     scrollDown();
    //#                 }
    //#                 if (key == Input.UP) {
    //#                     scrollUp();
    //#                 }
    //#                 if (key == Input.SELECT) {
    //#                     returnMode = mode;
    //#                     mode = MODE_OPEN_ITEMS;
    //#                     itemsOpen = true;
    //#                 }
    //#                 if (!itemsOpen) {
    //#                     captionChanged = true;
    //#                 }
    //#                 break;
    //#             case MODE_TEXT:
    //#             case MODE_TEXT_READ:
    //#                 if (key == Input.CLOSE) {
    //#                     textDone = captionChanged = true;
    //#                 }
    //#                 if (key == Input.DOWN) {
    //#                     scrollDown();
    //#                 }
    //#                 if (key == Input.UP) {
    //#                     scrollUp();
    //#                 }
    //#                 if (key == Input.SELECT && mode == MODE_TEXT_READ) {
    //#                     mode = returnMode = MODE_READY;
    //#                     if (introduction) {
    //#                         introduction = false;
    //#                         enterRoom();
    //#                     }
    //#                 }
    //#         }
    //#         keyBits = keyUp = 0;
    //#     }
    //#     switch (mode) {
    //#         case MODE_READY:
    //#             if (scriptRunning) {
    //#                 trigger("a");
    //#                 break;
    //#             }
    //#             if (gameWon) {
    //#                 mode = MODE_WON;
    //#                 break;
    //#             }
    //#             if (!itemsOpen) {
    //#                 textHidden = false;
    //#if 1.1.3-132x176
    //#                 setTitle("");
    //#else
    //#                 showMessage("");
    //#endif
    //#                 itemCount = selection = firstItem = 0;
    //#             }
    //#             returnMode = MODE_READY;
    //#             if (itemAdded) {
    //#                 while (itemCounts[menu] == 0) {
    //#                     if (action == Input.LEFT) {
    //#                         if (--menu < 0) {
    //#                             menu = Menu.INVENTORY;
    //#                         }
    //#                     } else if (++menu > Menu.INVENTORY) {
    //#                         menu = Menu.LOOK;
    //#                     }
    //#                 }
    //#                 setCaption(menuNames[1 + menu]);
    //#             }
    //#             mode = MODE_MENU;
    //#             captionChanged = true;
    //#             break;
    //#         case MODE_ITEMS:
    //#             if (action == Input.SELECT) {
    //#                 action = 0;
    //#                 // To MODE_ITEM_CHOSEN
    //#                 mode++;
    //#             }
    //#             break;
    //#         case MODE_MENU:
    //#             if (nextRoom.length() > 0) {
    //#                 setCaption(menuNames[0]);
    //#                 enterRoom();
    //#                 captionChanged = true;
    //#             } else if (itemsOpen) {
    //#                 mode = MODE_OPEN_ITEMS;
    //#             }
    //#             break;
    //#         case MODE_OPEN_ITEMS:
    //#             action = 0;
    //#             mode = MODE_ITEMS;
    //#             reaction = 0;
    //#             for (int i = 0; i < TEXT_LINES; i++) {
    //#                 textLines[i].setLength(0);
    //#             }
    //#             longTextLines.removeAllElements();
    //#             switch (menu) {
    //#                 case Menu.LOOK:
    //#                     setItems(lookItems, itemCounts[Menu.LOOK]);
    //#                     event = "on_look";
    //#                     reaction = Reaction.NOTHING_FOUND;
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.USE:
    //#                     setItems(useItems, itemCounts[Menu.USE]);
    //#                     event = "on_use";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.TAKE:
    //#                     setItems(takeItems, itemCounts[Menu.TAKE]);
    //#                     event = "on_take";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.WALK:
    //#                     setItems(walkItems, itemCounts[Menu.WALK]);
    //#                     event = "on_walk";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.TALK:
    //#                     setItems(talkItems, itemCounts[Menu.TALK]);
    //#                     event = "on_talk";
    //#                     argumentIndex = Argument.OBJECT;
    //#                     break;
    //#                 case Menu.INVENTORY:
    //#                     setItems(inventory[character], inventoryCounts[character]);
    //#                     event = "inv";
    //#                     argumentIndex = Argument.SECOND_OBJECT;
    //#             }
    //#             captionChanged = true;
    //#             break;
    //#         case MODE_ITEM_CHOSEN:
    //#             returnMode = mode;
    //#             itemsOpen = false;
    //#if 1.1.3-132x176
    //#             setTitle(items[selection].toString());
    //#else
    //#             showMessage(items[selection].toString());
    //#endif
    //#             if (event.equals("inv")) {
    //#                 mode = MODE_OBJECT_CHOSEN;
    //#             } else if (event != "") {
    //#                 if (argumentIndex != -1) {
    //#                     arguments[argumentIndex] = items[selection].toString();
    //#                     argumentIndex = -1;
    //#                 }
    //#                 trigger(event);
    //#             } else {
    //#                 mode = MODE_READY;
    //#             }
    //#             captionChanged = true;
    //#             break;
    //#         case MODE_TEXT:
    //#             if (action == Input.CLOSE) {
    //#                 textDone = true;
    //#                 mode = MODE_DONE;
    //#             }
    //#             if (textDone) {
    //#                 longText.setLength(0);
    //#                 action = 0;
    //#                 textPending = 0;
    //#                 if (mode == MODE_DONE) {
    //#                     mode = MODE_READY;
    //#                     if (introduction) {
    //#                         introduction = false;
    //#                         enterRoom();
    //#                     }
    //#                 } else {
    //#                     setCaption(menuNames[0]);
    //#                     captionChanged = true;
    //#                     mode = returnMode = MODE_TEXT_READ;
    //#                 }
    //#             }
    //#             break;
    //#         case MODE_NEW_TEXT:
    //#             showText(longText.toString());
    //#             break;
    //#         case MODE_OBJECT_CHOSEN:
    //#             itemsOpen = false;
    //#             if (returnMode != MODE_TARGETS) {
    //#                 selectScript(inventory[character][selection].toString(), ScriptKind.OBJECT);
    //#             }
    //#             for (itemCount = 0; itemCount < actionNames.length; itemCount++) {
    //#                 items[itemCount].setLength(0);
    //#                 items[itemCount].append(actionNames[itemCount]);
    //#             }
    //#             measureItems(false);
    //#             mode = MODE_ACTIONS;
    //#             selection = firstItem = 0;
    //#             textHidden = captionChanged = true;
    //#             break;
    //#         case MODE_ACTIONS:
    //#             if (action == Input.SELECT) {
    //#                 captionChanged = true;
    //#                 returnMode = MODE_ACTIONS;
    //#                 chosenAction = selection;
    //#                 arguments[Argument.SECOND_OBJECT] = scriptNames[ScriptKind.OBJECT];
    //#                 arguments[Argument.OBJECT] = scriptNames[ScriptKind.OBJECT];
    //#                 targets.removeAllElements();
    //#                 switch (selection) {
    //#                     case ObjectMenu.LOOK:
    //#                         event = "inv_look";
    //#                         trigger(event);
    //#                         break;
    //#                     case ObjectMenu.TALK:
    //#                         event = "on_talkinv";
    //#                         if (itemCounts[Menu.TALK] >= 0) {
    //#                             for (counter = 0; counter < itemCounts[Menu.TALK]; counter++) {
    //#                                 targets.addElement(talkItems[counter]);
    //#                             }
    //#                         }
    //#                     case ObjectMenu.USE:
    //#                         if (selection == ObjectMenu.USE) {
    //#                             event = "on_useinv";
    //#                             if (itemCounts[Menu.USE] >= 0) {
    //#                                 for (counter = 0; counter < itemCounts[Menu.USE]; counter++) {
    //#                                     targets.addElement(useItems[counter]);
    //#                                 }
    //#                             }
    //#                         }
    //#                     case ObjectMenu.COMBINE:
    //#                         if (selection == ObjectMenu.COMBINE) {
    //#                             event = "inv_useinv";
    //#                             for (counter = 0; counter < itemCounts[Menu.INVENTORY]; counter++) {
    //#                                 if (!inventory[character][counter].toString()
    //#                                         .equals(scriptNames[ScriptKind.OBJECT])) {
    //#                                     targets.addElement(inventory[character][counter]);
    //#                                 }
    //#                             }
    //#                         }
    //#                         if (targets.size() > 0) {
    //#                             for (itemCount = 0; itemCount < targets.size(); itemCount++) {
    //#                                 items[itemCount].setLength(0);
    //#                                 items[itemCount].append(targets.elementAt(itemCount));
    //#                             }
    //#                             measureItems(false);
    //#                             mode = MODE_TARGETS;
    //#                         }
    //#                 }
    //#                 action = selection = firstItem = 0;
    //#                 captionChanged = true;
    //#             }
    //#             break;
    //#         case MODE_TARGETS:
    //#             if (action == Input.SELECT) {
    //#                 for (counter = 0; counter < TEXT_LINES; counter++) {
    //#                     textLines[counter].setLength(0);
    //#                 }
    //#                 longTextLines.removeAllElements();
    //#                 returnMode = MODE_TARGETS;
    //#                 arguments[Argument.OBJECT] = targets.elementAt(selection).toString();
    //#                 if (event.equals("inv_useinv")) {
    //#                     reaction = Reaction.SWAP_OBJECTS;
    //#                     selectScript(targets.elementAt(selection).toString(), ScriptKind.OBJECT);
    //#                 } else {
    //#                     selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
    //#                 }
    //#                 if (!arguments[Argument.SECOND_OBJECT].equals("")) {
    //#                     trigger(event);
    //#                 }
    //#                 captionChanged = true;
    //#             }
    //#             break;
    //#         case MODE_START:
    //#             captionChanged = sceneChanged = true;
    //#             readSavedGame();
    //#             if (savedState != null) {
    //#                 itemCount = 2;
    //#                 items[0].setLength(0);
    //#                 items[1].setLength(0);
    //#                 items[0].append(midlet.getString(Text.CONTINUE_GAME));
    //#                 items[1].append(midlet.getString(Text.START_NEW_GAME));
    //#                 measureItems(false);
    //#                 selection = 0;
    //#                 mode = MODE_ASK_CONTINUE;
    //#             } else {
    //#                 nextRoom.append(roomNames[firstRoom]);
    //#                 introduction = true;
    //#if 1.1.3-132x176
    //#                 setTitle(getString(Text.WELCOME));
    //#else
    //#                 showMessage(getString(Text.WELCOME));
    //#endif
    //#                 showText(getString(Text.INTRODUCTION));
    //#             }
    //#             captionChanged = sceneChanged = true;
    //#             break;
    //#         case MODE_ASK_CONTINUE:
    //#             if (action == Input.SELECT) {
    //#                 switch (selection) {
    //#                     case 0:
    //#                         restoreGame();
    //#                         enterRoom();
    //#                         break;
    //#                     case 1:
    //#                         wrapText(longTextLines, midlet.getString(Text.OVERWRITE_QUESTION), Layout.TEXT_WIDTH);
    //#                         items[0].setLength(0);
    //#                         items[1].setLength(0);
    //#                         items[0].append(midlet.getString(Text.KEEP_GAME));
    //#                         items[1].append(midlet.getString(Text.OVERWRITE_GAME));
    //#                         measureItems(false);
    //#                         selection = 0;
    //#                         mode = MODE_ASK_OVERWRITE;
    //#                 }
    //#                 action = 0;
    //#                 sceneChanged = captionChanged = true;
    //#             }
    //#             break;
    //#         case MODE_ASK_OVERWRITE:
    //#             if (action == Input.SELECT) {
    //#                 switch (selection) {
    //#                     case 0:
    //#                         action = 0;
    //#                         mode = MODE_START;
    //#                         break;
    //#                     case 1:
    //#                         gameWon = false;
    //#                         for (position = 0; position < VARIABLES; position++) {
    //#                             booleanVariables[position] = false;
    //#                             byteVariables[position] = 0;
    //#                             variableTypes[position] = Type.BYTE;
    //#                             if (position < Limit.INVENTORY) {
    //#                                 inventory[Person.MULDER][position] = new StringBuffer();
    //#                                 inventory[Person.SCULLY][position] = new StringBuffer();
    //#                             }
    //#                         }
    //#                         itemCounts[Menu.INVENTORY] = 0;
    //#                         inventoryCounts[Person.MULDER] = 0;
    //#                         inventoryCounts[Person.SCULLY] = 0;
    //#                         nextRoom.append(roomNames[firstRoom]);
    //#                         introduction = true;
    //#if 1.1.3-132x176
    //#                         setTitle(getString(Text.WELCOME));
    //#else
    //#                         showMessage(getString(Text.WELCOME));
    //#endif
    //#                         showText(getString(Text.INTRODUCTION));
    //#                 }
    //#                 sceneChanged = captionChanged = true;
    //#             }
    //#             break;
    //#         case MODE_WON:
    //#             playSound(1, Resource.THEME_MUSIC, 1, false);
    //#if 1.1.3-132x176
    //#             setTitle(midlet.getString(Text.CONGRATULATIONS));
    //#else
    //#             showMessage(midlet.getString(Text.CONGRATULATIONS));
    //#endif
    //#             showText(midlet.getString(Text.THE_END));
    //#             action = 0;
    //#             setCaption("");
    //#             mode = MODE_THE_END;
    //#             sceneChanged = captionChanged = true;
    //#             break;
    //#         case MODE_SCRIPT:
    //#             if (!scriptRunning && (event.equals("inv_useinv") || event.equals("inv_look"))) {
    //#                 selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
    //#             }
    //#             if (textPending == 1) {
    //#                 mode = MODE_NEW_TEXT;
    //#             } else if (awaitedSprite > -1) {
    //#if 1.1.3-132x176
    //#                 setTitle(messageText.toString());
    //#else
    //#                 showMessage(messageText.toString());
    //#endif
    //#                 mode = MODE_ANIMATION;
    //#             } else if (returnMode != MODE_TEXT_READ) {
    //#                 mode = MODE_READY;
    //#             } else {
    //#                 mode = MODE_TEXT_READ;
    //#             }
    //#             break;
    //#         case MODE_ANIMATION:
    //#             if (sprites[spriteIndex[awaitedSprite]] != null) {
    //#                 if (sprites[spriteIndex[awaitedSprite]].isFinished()) {
    //#                     if (returnMode != MODE_TEXT_READ) {
    //#                         mode = MODE_READY;
    //#                     } else {
    //#                         mode = MODE_TEXT_READ;
    //#                     }
    //#                     awaitedSprite = -1;
    //#                 }
    //#             } else {
    //#                 if (returnMode != MODE_TEXT_READ) {
    //#                     mode = MODE_READY;
    //#                 } else {
    //#                     mode = MODE_TEXT_READ;
    //#                 }
    //#                 awaitedSprite = -1;
    //#             }
    //#     }
    //# }
    //#else
    //#if 1.1.8 1.3.1
    //# public void update(long elapsed) {
    //#endif
    //#if 1.1.8
    //#     progressCode = 0;
    //#endif
    //#if 1.7.3
    public void update(long time) {
        resetTimer();
    //#endif
        if (timerCount > 0 && textPending == 0 && mode != MODE_ACTIONS && mode != MODE_OBJECT_CHOSEN
                && mode != MODE_TARGETS && !scriptRunning) {
            for (timerIndex = 0; timerIndex < timerCount; timerIndex++) {
                if (timerDelays[timerIndex] != 0
                        && timerDelays[timerIndex] * 1000 < System.currentTimeMillis() - timerStarts[timerIndex]) {
                    //#if 1.1.8
                    //# progressCode += 10000;
                    //#endif
                    fireTimer();
                    //#if 1.1.8
                    //# progressCode += 10000;
                    //#endif
                    break;
                }
            }
        }
        //#if 1.1.8 1.3.1
        //# // Act on the keys that were pressed since the last step
        //# key = action = 0;
        //# if (keyBits == 0) {
        //#     keyBits = getHeldKeys();
        //# }
        //# if (keyBits != 0 && keyUp == 1) {
        //#endif
        //#if 1.1.8
        //#     progressCode += 10;
        //#endif
        //#if 1.1.8 1.3.1
        //#     if ((keyBits & Button.DOWN) > 0) {
        //#         key = Input.DOWN;
        //#     }
        //#     if ((keyBits & Button.UP) > 0) {
        //#         key = Input.UP;
        //#     }
        //#     if ((keyBits & Button.SELECT) > 0 || (keyBits & Button.LEFT_SOFT) > 0) {
        //#         key = Input.SELECT;
        //#     }
        //#     if ((keyBits & Button.RIGHT) > 0) {
        //#         key = Input.RIGHT;
        //#     }
        //#     if ((keyBits & Button.LEFT) > 0) {
        //#         key = Input.LEFT;
        //#     }
        //#     if ((keyBits & Button.NUM3) > 0) {
        //#         key = Input.CLOSE;
        //#endif
        //#if 1.3.1
        //#         keyBits = 0;
        //#     }
        //#     if ((keyBits & Button.NUM7) > 0 || (keyBits & Button.NUM9) > 0) {
        //#         keyBits = 0;
        //#         key = Input.NONE;
        //#     }
        //#     if ((keyBits & Button.NUM1) > 0) {
        //#         keyBits = 0;
        //#         key = Input.NONE;
        //#endif
        //#if 1.1.8 1.3.1
        //#     }
        //#     action = key;
        //#     switch (mode) {
        //#         case MODE_ITEMS:
        //#         case MODE_ACTIONS:
        //#         case MODE_TARGETS:
        //#         case MODE_ASK_CONTINUE:
        //#         case MODE_ASK_OVERWRITE:
        //#             if (key == Input.DOWN) {
        //#                 if (selection + 1 >= itemCount) {
        //#                     selection = 0;
        //#                     firstItem = 0;
        //#                 } else if (++selection > firstItem + Layout.MENU_ROWS - 2) {
        //#                     firstItem++;
        //#                 }
        //#             }
        //#             if (key == Input.UP) {
        //#                 if (selection - 1 < 0) {
        //#                     selection = itemCount - 1;
        //#                     firstItem = selection - (Layout.MENU_ROWS - 2);
        //#                 } else if (--selection < firstItem) {
        //#                     if (--firstItem < 0) {
        //#                         firstItem = 0;
        //#                     }
        //#                 }
        //#             }
        //#             if (key == Input.SELECT) {
        //#                 returnMode = mode;
        //#             }
        //#             if (key == Input.RIGHT || key == Input.LEFT || key == Input.CLOSE) {
        //#                 if (mode == MODE_TARGETS) {
        //#                     returnMode = MODE_TARGETS;
        //#                     mode = MODE_OBJECT_CHOSEN;
        //#                 } else if (mode == MODE_ACTIONS) {
        //#                     selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
        //#                     mode = MODE_READY;
        //#                 } else if (mode == MODE_ITEMS) {
        //#                     mode = MODE_MENU;
        //#                     itemCount = 0;
        //#                 }
        //#                 selection = firstItem = 0;
        //#             }
        //#             if (key == Input.CLOSE && mode != MODE_OBJECT_CHOSEN) {
        //#                 itemsOpen = false;
        //#                 mode = MODE_MENU;
        //#             }
        //#             if (mode != MODE_MENU) {
        //#                 break;
        //#             }
        //#         case MODE_MENU:
        //#             if (key == Input.RIGHT) {
        //#                 if (menu < Menu.INVENTORY) {
        //#                     menu++;
        //#                 } else {
        //#                     menu = Menu.LOOK;
        //#                 }
        //#             }
        //#             if (key == Input.LEFT) {
        //#                 if (menu > Menu.LOOK) {
        //#                     menu--;
        //#                 } else {
        //#                     menu = Menu.INVENTORY;
        //#                 }
        //#             }
        //#             while (itemCounts[menu] == 0) {
        //#                 if (action == Input.LEFT) {
        //#                     if (--menu < 0) {
        //#                         menu = Menu.INVENTORY;
        //#                     }
        //#                 } else if (++menu > Menu.INVENTORY) {
        //#                     menu = Menu.LOOK;
        //#                 }
        //#             }
        //#             setCaption(menuNames[1 + menu]);
        //#             if (key == Input.DOWN) {
        //#                 scrollDown();
        //#             }
        //#             if (key == Input.UP) {
        //#                 scrollUp();
        //#             }
        //#             if (key == Input.SELECT) {
        //#                 returnMode = mode;
        //#                 action = key;
        //#                 mode = MODE_OPEN_ITEMS;
        //#                 itemsOpen = true;
        //#             }
        //#             captionChanged = true;
        //#             break;
        //#         case MODE_TEXT:
        //#         case MODE_TEXT_READ:
        //#             if (key == Input.CLOSE) {
        //#                 textDone = true;
        //#             }
        //#             if (key == Input.DOWN) {
        //#                 scrollDown();
        //#             }
        //#             if (key == Input.UP) {
        //#                 scrollUp();
        //#             }
        //#             if (key == Input.SELECT && mode == MODE_TEXT_READ) {
        //#                 mode = returnMode = MODE_READY;
        //#                 if (introduction) {
        //#                     introduction = false;
        //#                     enterRoom();
        //#                 }
        //#             }
        //#     }
        //#     keyBits = keyUp = 0;
        //# }
        //#else
        unusedTime = 0;
        //#endif
        switch (mode) {
            case MODE_READY:
                if (scriptRunning) {
                    //#if 1.1.8
                    //# progressCode += 100;
                    //#endif
                    trigger("a");
                    //#if 1.1.8
                    //# progressCode += 100;
                    //#endif
                    break;
                }
                if (gameWon) {
                    mode = MODE_WON;
                    break;
                }
                if (!itemsOpen) {
                    textHidden = false;
                    showMessage("");
                    itemCount = selection = firstItem = 0;
                }
                returnMode = MODE_READY;
                //#if 1.1.8 1.3.1
                //# while (itemCounts[menu] == 0) {
                //#     if (action == Input.LEFT) {
                //#         if (--menu < 0) {
                //#             menu = Menu.INVENTORY;
                //#         }
                //#     } else if (++menu > Menu.INVENTORY) {
                //#         menu = Menu.LOOK;
                //#else
                if (itemAdded) {
                    while (itemCounts[menu] == 0) {
                        if (action == Input.LEFT) {
                            if (--menu < 0) {
                                menu = Menu.INVENTORY;
                            }
                        } else if (++menu > Menu.INVENTORY) {
                            menu = Menu.LOOK;
                        }
                //#endif
                    }
                }
                setCaption(menuNames[1 + menu]);
                captionChanged = true;
                mode = MODE_MENU;
                break;
            case MODE_ITEMS:
                if (action == Input.SELECT) {
                    action = 0;
                    // To MODE_ITEM_CHOSEN
                    mode++;
                }
                break;
            case MODE_MENU:
                if (nextRoom.length() > 0) {
                    setCaption(menuNames[0]);
                    enterRoom();
                } else if (itemsOpen) {
                    mode = MODE_OPEN_ITEMS;
                }
                break;
            case MODE_OPEN_ITEMS:
                action = reaction = 0;
                mode = MODE_ITEMS;
                switch (menu) {
                    case Menu.LOOK:
                        setItems(lookItems, itemCounts[Menu.LOOK]);
                        event = "on_look";
                        reaction = Reaction.NOTHING_FOUND;
                        argumentIndex = Argument.OBJECT;
                        break;
                    case Menu.USE:
                        setItems(useItems, itemCounts[Menu.USE]);
                        event = "on_use";
                        argumentIndex = Argument.OBJECT;
                        break;
                    case Menu.TAKE:
                        setItems(takeItems, itemCounts[Menu.TAKE]);
                        event = "on_take";
                        argumentIndex = Argument.OBJECT;
                        break;
                    case Menu.WALK:
                        setItems(walkItems, itemCounts[Menu.WALK]);
                        event = "on_walk";
                        argumentIndex = Argument.OBJECT;
                        break;
                    case Menu.TALK:
                        setItems(talkItems, itemCounts[Menu.TALK]);
                        event = "on_talk";
                        argumentIndex = Argument.OBJECT;
                        break;
                    case Menu.INVENTORY:
                        setItems(inventory[character], inventoryCounts[character]);
                        event = "inv";
                        argumentIndex = Argument.SECOND_OBJECT;
                }
                break;
            case MODE_ITEM_CHOSEN:
                itemsOpen = false;
                showMessage(items[selection].toString());
                if (event.equals("inv")) {
                    mode = MODE_OBJECT_CHOSEN;
                    break;
                }
                if (event != "") {
                    if (argumentIndex != -1) {
                        arguments[argumentIndex] = items[selection].toString();
                        argumentIndex = -1;
                    }
                    //#if 1.1.8
                    //# progressCode += 300;
                    //#endif
                    trigger(event);
                    //#if 1.1.8
                    //# progressCode += 300;
                    //#endif
                } else {
                    mode = MODE_READY;
                }
                break;
            case MODE_TEXT:
                if (action == Input.CLOSE) {
                    textDone = true;
                    mode = MODE_DONE;
                }
                if (textDone) {
                    longText.setLength(0);
                    action = 0;
                    textPending = 0;
                    if (mode == MODE_DONE) {
                        mode = MODE_READY;
                        if (introduction) {
                            introduction = false;
                            enterRoom();
                        }
                    } else {
                        setCaption(menuNames[0]);
                        mode = returnMode = MODE_TEXT_READ;
                    }
                }
                break;
            case MODE_NEW_TEXT:
                showText(longText.toString());
                break;
            case MODE_OBJECT_CHOSEN:
                if (returnMode != MODE_TARGETS) {
                    selectScript(inventory[character][selection].toString(), ScriptKind.OBJECT);
                }
                for (itemCount = 0; itemCount < actionNames.length; itemCount++) {
                    items[itemCount].setLength(0);
                    items[itemCount].append(actionNames[itemCount]);
                }
                measureItems(false);
                mode = MODE_ACTIONS;
                //#if 1.1.8 1.3.1
                //# selection = firstItem = 0;
                //#else
                action = key = unusedTime = selection = firstItem = 0;
                //#endif
                break;
            case MODE_ACTIONS:
                if (key == Input.SELECT) {
                    returnMode = MODE_ACTIONS;
                    chosenAction = selection;
                    arguments[Argument.SECOND_OBJECT] = scriptNames[ScriptKind.OBJECT];
                    arguments[Argument.OBJECT] = scriptNames[ScriptKind.OBJECT];
                    targets.removeAllElements();
                    switch (selection) {
                        case ObjectMenu.LOOK:
                            event = "inv_look";
                            //#if 1.1.8
                            //# progressCode += 1000;
                            //#else
                            reaction = Reaction.NOTHING_FOUND;
                            //#endif
                            trigger(event);
                            //#if 1.1.8
                            //# progressCode += 1000;
                            //#endif
                            break;
                        case ObjectMenu.TALK:
                            event = "on_talkinv";
                            if (itemCounts[Menu.TALK] >= 0) {
                                for (counter = 0; counter < itemCounts[Menu.TALK]; counter++) {
                                    targets.addElement(talkItems[counter]);
                                }
                            }
                        case ObjectMenu.USE:
                            if (selection == ObjectMenu.USE) {
                                event = "on_useinv";
                                if (itemCounts[Menu.USE] >= 0) {
                                    for (counter = 0; counter < itemCounts[Menu.USE]; counter++) {
                                        targets.addElement(useItems[counter]);
                                    }
                                }
                            }
                        case ObjectMenu.COMBINE:
                            if (selection == ObjectMenu.COMBINE) {
                                event = "inv_useinv";
                                if (itemCounts[Menu.INVENTORY] >= 0) {
                                    for (counter = 0; counter < itemCounts[Menu.INVENTORY]; counter++) {
                                        if (!inventory[character][counter].toString()
                                                .equals(scriptNames[ScriptKind.OBJECT])) {
                                            targets.addElement(inventory[character][counter]);
                                        }
                                    }
                                }
                            }
                            if (targets.size() > 0) {
                                for (itemCount = 0; itemCount < targets.size(); itemCount++) {
                                    items[itemCount].setLength(0);
                                    items[itemCount].append(targets.elementAt(itemCount));
                                }
                                measureItems(false);
                                mode = MODE_TARGETS;
                            }
                    }
                    action = selection = firstItem = 0;
                }
                break;
            case MODE_TARGETS:
            //#if 1.1.8 1.3.1
            //#     if (action == Input.SELECT) {
            //#         for (counter = 0; counter < TEXT_LINES; counter++) {
            //#             textLines[counter].setLength(0);
            //#         }
            //#         longTextLines.removeAllElements();
            //#         returnMode = MODE_TARGETS;
            //#         arguments[Argument.OBJECT] = targets.elementAt(selection).toString();
            //#         if (event.equals("inv_useinv")) {
            //#             selectScript(arguments[Argument.OBJECT], ScriptKind.OBJECT);
            //#             reaction = Reaction.SWAP_OBJECTS;
            //#         } else {
            //#             selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
            //#         }
            //#         if (!arguments[Argument.SECOND_OBJECT].equals("")) {
            //#endif
            //#if 1.1.8
            //#             progressCode += 3000;
            //#             trigger(event);
            //#             progressCode += 3000;
            //#elif 1.3.1
            //#             trigger(event);
            //#endif
            //#if 1.1.8 1.3.1
            //#         }
            //#     }
            //#     break;
            //# case MODE_START:
            //#     readSavedGame();
            //#     if (savedState != null) {
            //#         itemCount = 2;
            //#         items[0].setLength(0);
            //#         items[1].setLength(0);
            //#         items[0].append(midlet.getString(Text.CONTINUE_GAME));
            //#         items[1].append(midlet.getString(Text.START_NEW_GAME));
            //#         selection = 0;
            //#         measureItems(false);
            //#         mode = MODE_ASK_CONTINUE;
            //#     } else {
            //#         nextRoom.append(roomNames[firstRoom]);
            //#         introduction = true;
            //#         showMessage(getString(Text.WELCOME));
            //#         showText(getString(Text.INTRODUCTION));
            //#     }
            //#     break;
            //# case MODE_ASK_CONTINUE:
            //#     if (action == Input.SELECT) {
            //#         switch (selection) {
            //#             case 0:
            //#                 restoreGame();
            //#                 enterRoom();
            //#                 break;
            //#             case 1:
            //#                 wrapText(longTextLines, midlet.getString(Text.OVERWRITE_QUESTION), Layout.WIDTH - 20);
            //#                 items[0].setLength(0);
            //#                 items[1].setLength(0);
            //#                 items[0].append(midlet.getString(Text.KEEP_GAME));
            //#                 items[1].append(midlet.getString(Text.OVERWRITE_GAME));
            //#                 selection = 0;
            //#                 measureItems(false);
            //#                 mode = MODE_ASK_OVERWRITE;
            //#         }
            //#         action = 0;
            //#     }
            //#     break;
            //# case MODE_ASK_OVERWRITE:
            //#     if (action == Input.SELECT) {
            //#         switch (selection) {
            //#             case 0:
            //#                 action = 0;
            //#                 mode = MODE_START;
            //#                 break;
            //#             case 1:
            //#endif
            //#if 1.1.8
            //#                 try {
            //#                     RecordStore.deleteRecordStore("X-Files AdventureRSAD8");
            //#                 } catch (Exception e) {
            //#                 }
            //#endif
            //#if 1.1.8 1.3.1
            //#                 gameWon = false;
            //#                 for (position = 0; position < VARIABLES; position++) {
            //#                     booleanVariables[position] = false;
            //#                     byteVariables[position] = 0;
            //#                     variableTypes[position] = Type.BYTE;
            //#                     if (position < Limit.INVENTORY) {
            //#                         inventory[Person.MULDER][position] = new StringBuffer();
            //#                         inventory[Person.SCULLY][position] = new StringBuffer();
            //#                     }
            //#                 }
            //#                 itemCounts[Menu.INVENTORY] = 0;
            //#                 inventoryCounts[Person.MULDER] = 0;
            //#                 inventoryCounts[Person.SCULLY] = 0;
            //#                 nextRoom.append(roomNames[firstRoom]);
            //#                 introduction = true;
            //#                 showMessage("Welcome");
            //#                 showText(getString(Text.INTRODUCTION));
            //#         }
            //#else
                if (action == Input.SELECT) {
                    for (counter = 0; counter < TEXT_LINES; counter++) {
                        textLines[counter].setLength(0);
                    }
                    longTextLines.removeAllElements();
                    returnMode = MODE_TARGETS;
                    arguments[Argument.OBJECT] = targets.elementAt(selection).toString();
                    if (event.equals("inv_useinv")) {
                        selectScript(arguments[Argument.OBJECT], ScriptKind.OBJECT);
                        reaction = Reaction.SWAP_OBJECTS;
                    } else {
                        selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
                    }
                    if (!arguments[Argument.SECOND_OBJECT].equals("")) {
                        trigger(event);
                    }
                    action = 0;
            //#endif
                }
                break;
            case MODE_WON:
                showMessage(midlet.getString(Text.CONGRATULATIONS));
                showText(midlet.getString(Text.THE_END));
                action = 0;
                setCaption("");
                //#if 1.1.8 1.3.1
                //# playSound(1, Resource.THEME_MUSIC, 1, false);
                //# counter = 0;
                //# wonTime = System.currentTimeMillis();
                //#else
                playSound(-1, Resource.THEME_MUSIC, 1, false);
                counter = 0;
                //#endif
                mode = MODE_WON_TEXT;
                break;
            case MODE_WON_TEXT:
                mode = MODE_THE_END;
            //#if 1.1.8 1.3.1
            //#     break;
            //# case MODE_THE_END:
            //#endif
                break;
            case MODE_SCRIPT:
                if (!scriptRunning && (event.equals("inv_useinv") || event.equals("inv_look"))) {
                    selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
                }
                if (textPending == 1) {
                    mode = MODE_NEW_TEXT;
                } else if (awaitedSprite > -1) {
                    showMessage(messageText.toString());
                    mode = MODE_ANIMATION;
                } else if (returnMode != MODE_TEXT_READ) {
                    mode = MODE_READY;
                } else {
                    mode = MODE_TEXT_READ;
                }
                break;
            case MODE_ANIMATION:
                //#if 1.1.8 1.3.1
                //# if (sprites[spriteIndex[awaitedSprite]].isFinished()) {
                //#else
                // The test for null comes too late, but this is how the original does it
                if (sprites[spriteIndex[awaitedSprite]].isFinished() || sprites[spriteIndex[awaitedSprite]] == null) {
                //#endif
                    if (returnMode != MODE_TEXT_READ) {
                        mode = MODE_READY;
                    } else {
                        mode = MODE_TEXT_READ;
                    }
                    awaitedSprite = -1;
                }
        }
        //#if 1.1.8
        //# progressCode += 7;
        //#endif
        //#if 1.7.3
        action = 0;
        resetTimer();
        //#endif
    }
    //#endif

    // ---- Drawing the game ----

    /** Draw whatever is on: loading screen, or picture, menus and text. */
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# public void draw(Graphics g) {
    //#if 1.1.5
    //#     try {
    //#endif
    //#         g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#         if (currentState() != STATE_GAME) {
    //#             paintState(g);
    //#             if (currentState() == STATE_QUIT) {
    //#                 for (line = 0; line < Layout.QUIT_LINES; line++) {
    //#                     drawText(g, getString(Text.QUIT_SCREEN + line),
    //#                             Layout.WIDTH / 2 - textWidth(getString(Text.QUIT_SCREEN + line)) / 2,
    //#                             Layout.QUIT_Y + line * Layout.LINE);
    //#                 }
    //#             }
    //#             if (currentState() == STATE_LOADING && barBackground == null) {
    //#                 for (line = 0; line < 4; line++) {
    //#                     drawText(g, getString(Text.LOADING_SCREEN + line),
    //#                             Layout.WIDTH / 2 - textWidth(getString(Text.LOADING_SCREEN + line)) / 2,
    //#                             Layout.LOADING_Y + line * Layout.LINE);
    //#                 }
    //#             }
    //#             return;
    //#         }
    //#         g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#if 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //#         if (loadingRoom) {
    //#             sceneChanged = captionChanged = loadingRoom = false;
    //#             g.setColor(Color.BLACK);
    //#             g.fillRect(Layout.LOADING_ROOM_X, 3, 48, 14);
    //#             // There is no text for this in the resources, so look which language they are in
    //#             if (menuNames[0].equals("CONTINUER")) {
    //#if 1.1.3-132x176 1.1.3-128x128
    //#                 drawText(g, "Charger", 46, 7);
    //#             } else {
    //#                 drawText(g, "Loading", 46, 7);
    //#else
    //#                 drawText(g, "Charger", Layout.WIDTH / 2 - textWidth("Charger") / 2, Layout.LOADING_ROOM_Y);
    //#             } else {
    //#                 drawText(g, "Loading", Layout.WIDTH / 2 - textWidth("Loading") / 2, Layout.LOADING_ROOM_Y);
    //#endif
    //#             }
    //#         }
    //#endif
    //#         // Only what has changed is drawn again: first the room
    //#         if (sceneChanged) {
    //#             g.setColor(Color.BLACK);
    //#             if (introduction) {
    //#                 g.fillRect(Layout.SCENE_X, Layout.SCENE_Y, Layout.SCENE_WIDTH, Layout.SCENE_HEIGHT);
    //#                 drawText(g, getString(Text.INTRO_TITLE),
    //#                         Layout.WIDTH / 2 - textWidth(getString(Text.INTRO_TITLE)) / 2, Layout.TITLE_Y);
    //#                 drawText(g, getString(Text.INTRO_SUBTITLE),
    //#                         Layout.WIDTH / 2 - textWidth(getString(Text.INTRO_SUBTITLE)) / 2, Layout.SUBTITLE_Y);
    //#             } else if (backgroundId == 0) {
    //#                 g.setColor(10, 30, 10);
    //#                 g.fillRect(Layout.SCENE_X, Layout.SCENE_Y, Layout.SCENE_WIDTH, Layout.SCENE_HEIGHT);
    //#             } else {
    //#                 g.setClip(Layout.SCENE_X, Layout.SCENE_Y, Layout.SCENE_WIDTH, Layout.SCENE_HEIGHT);
    //#                 if (backgroundImage != null) {
    //#                     g.drawImage(backgroundImage, Layout.SCENE_X, Layout.SCENE_Y, g.TOP | g.LEFT);
    //#                 }
    //#                 for (line = 0; line < pictureCount; line++) {
    //#                     for (int picture = 0; picture < pictureCount; picture++) {
    //#                         if (pictureVisible[picture] && pictureLayer[picture] == line + 1
    //#                                 && pictureInFront[picture] == 0 && pictures[picture] != null) {
    //#                             g.drawImage(pictures[picture], pictureX[picture] + Layout.SCENE_X,
    //#                                     pictureY[picture] + Layout.SCENE_Y, 0);
    //#                         }
    //#                     }
    //#                 }
    //#                 for (line = 0; line < Limit.SPRITES; line++) {
    //#                     try {
    //#                         if (sprites[spriteIndex[line]].isVisible()) {
    //#                             sprites[spriteIndex[line]].draw(this, g, Layout.SCENE_X, Layout.SCENE_Y);
    //#                         }
    //#                     } catch (Exception e) {
    //#                     }
    //#                 }
    //#                 for (line = 0; line < pictureCount; line++) {
    //#                     for (int picture = 0; picture < pictureCount; picture++) {
    //#                         if (pictureVisible[picture] && pictureLayer[picture] == line + 1
    //#                                 && pictureInFront[picture] == 1 && pictures[picture] != null) {
    //#                             g.drawImage(pictures[picture], pictureX[picture] + Layout.SCENE_X,
    //#                                     pictureY[picture] + Layout.SCENE_Y, 0);
    //#                         }
    //#                     }
    //#                 }
    //#             }
    //#         }
    //#         // Then everything around and below it
    //#if 1.1.3-132x176 1.1.3-128x128
    //#         if (captionChanged || introduction) {
    //#             if (mode != MODE_START && mode != MODE_ASK_CONTINUE && mode != MODE_ASK_OVERWRITE || introduction) {
    //#                 if (captionChanged) {
    //#                     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#                     g.setColor(Color.LOWER);
    //#                     g.fillRect(0, Layout.LOWER_Y, Layout.WIDTH, Layout.LOWER_HEIGHT);
    //#                     g.setColor(Color.BLACK);
    //#                     g.fillRect(0, Layout.HEIGHT - Layout.LINE, Layout.WIDTH, Layout.LINE);
    //#                     drawText(g, getString(Text.MENU), Layout.MENU_X, Layout.CAPTION_Y);
    //#                     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#                     if (!introduction && mulderImage != null) {
    //#                         if (character == Person.MULDER) {
    //#                             g.drawImage(mulderImage, 47, Layout.FACE_Y, g.TOP | g.LEFT);
    //#                         } else {
    //#                             g.drawImage(scullyImage, 47, Layout.FACE_Y, g.TOP | g.LEFT);
    //#                         }
    //#                     }
    //#                     if (!textHidden) {
    //#                         drawText(g, caption, 0, Layout.CAPTION_Y);
    //#                         for (line = 0; line < TEXT_LINES; line++) {
    //#                             drawText(g, textLines[line].toString(), Layout.TEXT_X, Layout.TEXT_Y + line * Layout.LINE);
    //#                         }
    //#                         if (longTextLines.size() > TEXT_LINES) {
    //#                             if (textLine <= 1) {
    //#                                 g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y + 3,
    //#                                         arrowsImage.getWidth(), arrowsImage.getHeight() - 3);
    //#                             } else if (textLine > longTextLines.size() - TEXT_LINES) {
    //#                                 g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y,
    //#                                         arrowsImage.getWidth(), arrowsImage.getHeight() - 3);
    //#                             }
    //#                             g.drawImage(arrowsImage, Layout.ARROWS_X, Layout.ARROWS_Y, g.TOP | g.LEFT);
    //#                         }
    //#                     }
    //#                 }
    //#                 g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#                 if (mode == MODE_MENU || mode == MODE_ITEMS || itemsOpen) {
    //#                     g.setClip(0, 0, frameImage.getWidth(), frameImage.getHeight());
    //#                     g.drawImage(frameImage, 0, 0, 0);
    //#                     g.setClip(menuX[menu], Layout.MENUS_Y, Layout.MENU_ICON, Layout.MENU_ICON);
    //#                     g.drawImage(menuImage, menuX[menu] - menu * Layout.MENU_ICON, Layout.MENUS_Y, 0);
    //#                 } else {
    //#                     g.setClip(0, 0, frameImage.getWidth(), Layout.MENUS_Y);
    //#                     g.drawImage(frameImage, 0, 0, 0);
    //#                 }
    //#             }
    //#             g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#else
    //#         if (captionChanged) {
    //#             if (mode == MODE_MENU || mode == MODE_ITEMS || itemsOpen || introduction) {
    //#                 g.setClip(0, Layout.FRAME_Y, frameImage.getWidth(), frameImage.getHeight());
    //#                 g.drawImage(frameImage, 0, Layout.FRAME_Y, 0);
    //#                 if (!introduction) {
    //#                     g.setClip(menuX[menu], Layout.MENUS_Y, Layout.MENU_ICON, Layout.MENU_ICON);
    //#                     g.drawImage(menuImage, menuX[menu] - menu * Layout.MENU_ICON, Layout.MENUS_Y, 0);
    //#                 }
    //#             } else {
    //#                 g.setClip(0, Layout.FRAME_Y, frameImage.getWidth(), Layout.MENUS_Y);
    //#                 g.drawImage(frameImage, 0, Layout.FRAME_Y, 0);
    //#             }
    //#             if (mode != MODE_START && mode != MODE_ASK_CONTINUE && mode != MODE_ASK_OVERWRITE || introduction) {
    //#                 g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#                 g.setColor(Color.LOWER);
    //#                 g.fillRect(0, Layout.LOWER_Y, Layout.WIDTH, Layout.LOWER_HEIGHT);
    //#                 g.setColor(Color.BLACK);
    //#                 g.fillRect(0, Layout.HEIGHT - Layout.LINE, Layout.WIDTH, Layout.LINE);
    //#                 drawText(g, getString(Text.MENU), Layout.MENU_X, Layout.CAPTION_Y);
    //#                 g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#                 if (!introduction && mulderImage != null) {
    //#                     if (character == Person.MULDER) {
    //#                         g.drawImage(mulderImage, Layout.WIDTH / 2 - mulderImage.getWidth() / 2, Layout.FACE_Y,
    //#                                 g.TOP | g.LEFT);
    //#                     } else {
    //#                         g.drawImage(scullyImage, Layout.WIDTH / 2 - scullyImage.getWidth() / 2, Layout.FACE_Y,
    //#                                 g.TOP | g.LEFT);
    //#                     }
    //#                 }
    //#                 if (!textHidden) {
    //#                     drawText(g, caption, 0, Layout.CAPTION_Y);
    //#                     for (line = 0; line < TEXT_LINES; line++) {
    //#                         drawText(g, textLines[line].toString(), Layout.TEXT_X, Layout.TEXT_Y + line * Layout.LINE);
    //#                     }
    //#                     if (longTextLines.size() > TEXT_LINES) {
    //#                         if (textLine <= 1) {
    //#                             g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y + 3,
    //#                                     arrowsImage.getWidth(), arrowsImage.getHeight() - 3);
    //#                         } else if (textLine > longTextLines.size() - TEXT_LINES) {
    //#                             g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y,
    //#                                     arrowsImage.getWidth(), arrowsImage.getHeight() - 3);
    //#                         }
    //#                         g.drawImage(arrowsImage, Layout.ARROWS_X, Layout.ARROWS_Y, g.TOP | g.LEFT);
    //#                     }
    //#                 }
    //#                 g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#             }
    //#             g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#endif
    //#             if (captionChanged) {
    //#                 switch (mode) {
    //#                     case MODE_TEXT:
    //#                     case MODE_NEW_TEXT:
    //#                     case MODE_ACTIONS:
    //#                     case MODE_TARGETS:
    //#                     case MODE_THE_END:
    //#                     case MODE_TEXT_READ:
    //#                         // The message bar
    //#                         g.setColor(Color.MESSAGE_BAR);
    //#                         g.fillRect(Layout.BAR_X, Layout.BAR_Y, Layout.BAR_WIDTH, Layout.BAR_HEIGHT);
    //#                         g.setColor(0, 0, 0);
    //#                         if (message[1].equals("") || message[1].equals(" ")) {
    //#                             drawText(g, message[0], Layout.MESSAGE_X - textWidth(message[0]) / 2, Layout.MESSAGE_Y);
    //#                         } else {
    //#                             for (line = 0; line < Layout.MESSAGE_LINES; line++) {
    //#                                 drawText(g, message[line], Layout.MESSAGE_X - textWidth(message[line]) / 2,
    //#                                         Layout.MESSAGE_Y2 + line * Layout.LINE);
    //#                             }
    //#                         }
    //#                         if (mode != MODE_ACTIONS && mode != MODE_TARGETS || mode == MODE_ANIMATION) {
    //#                             break;
    //#                         }
    //#                         // The menu of an object
    //#                         itemMenuWidth = widestItem + 1;
    //#                         if (mode == MODE_ACTIONS) {
    //#                             actionMenuWidth = itemMenuWidth;
    //#                         }
    //#                         g.setColor(Color.BLACK);
    //#                         if (mode == MODE_ACTIONS) {
    //#                             actionMenuX = Layout.WIDTH / 2 - itemMenuWidth / 2;
    //#                             highlighted = selection;
    //#                             actionDone = 0;
    //#                         } else {
    //#                             actionMenuX = Layout.ACTIONS_X;
    //#                             highlighted = chosenAction;
    //#                             actionDone = 1;
    //#                         }
    //#if 1.1.5
    //#                         g.setColor(Color.MENU);
    //#endif
    //#                         g.fillRect(actionMenuX, Layout.MENU_Y, actionMenuWidth, Layout.MENU_ROW * actionNames.length + 1);
    //#                         g.setColor(255, 255, 255);
    //#                         g.drawLine(actionMenuX, Layout.MENU_Y,
    //#                                 actionMenuX, Layout.MENU_Y + Layout.MENU_ROW * actionNames.length);
    //#                         g.drawLine(actionMenuX, Layout.MENU_Y, actionMenuX + actionMenuWidth, Layout.MENU_Y);
    //#                         g.setColor(Color.BLACK);
    //#                         g.drawLine(actionMenuX + actionMenuWidth, Layout.MENU_Y,
    //#                                 actionMenuX + actionMenuWidth, Layout.MENU_Y + Layout.MENU_ROW * actionNames.length);
    //#                         g.drawLine(actionMenuX + 1, Layout.MENU_Y + 1 + Layout.MENU_ROW * actionNames.length,
    //#                                 actionMenuX + actionMenuWidth, Layout.MENU_Y + 1 + Layout.MENU_ROW * actionNames.length);
    //#                         for (line = 0; line < actionNames.length; line++) {
    //#                             if (highlighted == line) {
    //#                                 if (actionDone == 0) {
    //#                                     g.setColor(Color.SELECTED);
    //#                                 } else {
    //#                                     g.setColor(Color.MENU);
    //#                                 }
    //#                                 g.fillRect(actionMenuX + 1, Layout.MENU_Y + line * Layout.MENU_ROW,
    //#                                         actionMenuWidth - 2, Layout.MENU_ROW + 1);
    //#                             }
    //#                             g.setColor(Color.BLACK);
    //#                             drawText(g, actionNames[line], actionMenuX + 2 + Layout.FONT_X,
    //#                                     Layout.MENU_Y + 1 + Layout.FONT_Y + line * Layout.MENU_ROW);
    //#                         }
    //#                         if (mode == MODE_ACTIONS) {
    //#                             break;
    //#                         }
    //#                     case MODE_ASK_CONTINUE:
    //#                     case MODE_ASK_OVERWRITE:
    //#                         if (mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
    //#                             g.setColor(Color.QUESTION);
    //#                             g.fillRect(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //#                             g.setColor(Color.BLACK);
    //#                             if (mode == MODE_ASK_OVERWRITE) {
    //#                                 for (line = 1; line < longTextLines.size() + 1; line++) {
    //#                                     drawText(g, longTextLines.elementAt(line - 1).toString(), 2, 10 * line);
    //#                                 }
    //#                             }
    //#                         }
    //#                     case MODE_MENU:
    //#                         if (mode == MODE_MENU && !itemsOpen) {
    //#                             break;
    //#                         }
    //#                     case MODE_ITEMS:
    //#                         drawItems(g, itemCount > Layout.MENU_ROWS);
    //#                         itemsPainted = true;
    //#                 }
    //#             }
    //#             if (itemsOpen && !itemsPainted && captionChanged && mode != MODE_ACTIONS) {
    //#                 drawItems(g, itemCount > Layout.MENU_ROWS);
    //#             }
    //#         }
    //#         itemsPainted = sceneChanged = captionChanged = false;
    //#if 1.1.5
    //#     } catch (Exception e) {
    //#     }
    //#endif
    //# }
    //#else
    public void draw(Graphics g) {
        //#if 1.7.3
        g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
        //#endif
        if (currentState() != STATE_GAME) {
            paintState(g);
            if (firstPaint) {
                try {
                    fontImage = loadImage(Resource.FONT);
                    arrowsImage = loadImage(Resource.ARROWS);
                } catch (Exception e) {
                }
                firstPaint = false;
            }
            if (currentState() == STATE_QUIT) {
                for (line = 0; line < 5; line++) {
                    drawText(g, getString(Text.QUIT_SCREEN + line),
                            Layout.WIDTH / 2 - textWidth(getString(Text.QUIT_SCREEN + line)) / 2,
                            Layout.QUIT_Y + line * Layout.LINE);
                }
            }
            if (currentState() == STATE_LOADING && barBackground == null) {
                for (line = 0; line < 4; line++) {
                    drawText(g, getString(Text.LOADING_SCREEN + line),
                            Layout.WIDTH / 2 - textWidth(getString(Text.LOADING_SCREEN + line)) / 2,
                            Layout.LOADING_Y + line * Layout.LINE);
                }
            }
            return;
        }
        if (lastPaint == 0) {
            frameTime = 0;
        } else {
            frameTime = System.currentTimeMillis() - lastPaint;
        }
        lastPaint = System.currentTimeMillis();
        // Nothing sets this mode; the picture would not be drawn
        if (mode != 18) {
            g.setColor(Color.BLACK);
            //#if 1.1.8 1.3.1
            //# if (mode != MODE_START && mode != MODE_ASK_CONTINUE && mode != MODE_ASK_OVERWRITE || introduction) {
            //#     if (introduction) {
            //#else
            if (introduction) {
                g.fillRect(Layout.SCENE_X, Layout.SCENE_Y, Layout.SCENE_WIDTH, Layout.SCENE_HEIGHT);
                drawText(g, getString(Text.INTRO_TITLE),
                        Layout.WIDTH / 2 - textWidth(getString(Text.INTRO_TITLE)) / 2, Layout.TITLE_Y);
                drawText(g, getString(Text.INTRO_SUBTITLE),
                        Layout.WIDTH / 2 - textWidth(getString(Text.INTRO_SUBTITLE)) / 2, Layout.SUBTITLE_Y);
            } else {
                if (backgroundId == -1) {
                    g.setColor(Color.BLACK);
            //#endif
                    g.fillRect(Layout.SCENE_X, Layout.SCENE_Y, Layout.SCENE_WIDTH, Layout.SCENE_HEIGHT);
                //#if 1.1.8 1.3.1
                //#     drawText(g, getString(Text.INTRO_TITLE),
                //#             Layout.WIDTH / 2 - textWidth(getString(Text.INTRO_TITLE)) / 2, Layout.TITLE_Y);
                //#     drawText(g, getString(Text.INTRO_SUBTITLE),
                //#             Layout.WIDTH / 2 - textWidth(getString(Text.INTRO_SUBTITLE)) / 2, Layout.SUBTITLE_Y);
                //# } else {
                //#     if (backgroundImage != null) {
                //#         g.setClip(Layout.SCENE_X, Layout.SCENE_Y, backgroundImage.getWidth(), backgroundImage.getHeight());
                //#         g.drawImage(backgroundImage, Layout.SCENE_X + shakeX, Layout.SCENE_Y + shakeY, 0);
                //#     }
                //#     for (line = 0; line < pictureCount; line++) {
                //#         for (int i = 0; i < pictureCount; i++) {
                //#             if (pictureVisible[i] && pictureLayer[i] == line + 1 && pictureInFront[i] == 0
                //#                     && pictures[i] != null) {
                //#                 g.drawImage(pictures[i], pictureX[i] + Layout.SCENE_X + shakeX,
                //#                         pictureY[i] + Layout.SCENE_Y + shakeY, 0);
                //#             }
                //#         }
                //#     }
                //#     for (line = 0; line < spriteCount; line++) {
                //#         try {
                //#             if (sprites[spriteIndex[line]].isVisible()) {
                //#                 if (!spritePaused[line]) {
                //#                     sprites[spriteIndex[line]].advance(frameTime);
                //#                 }
                //#                 sprites[spriteIndex[line]].draw(this, g, Layout.SCENE_X + shakeX, Layout.SCENE_Y + shakeY);
                //#             }
                //#         } catch (Exception e) {
                //#         }
                //#     }
                //#     for (line = 0; line < pictureCount; line++) {
                //#         for (int i = 0; i < pictureCount; i++) {
                //#             if (pictureVisible[i] && pictureLayer[i] == line + 1 && pictureInFront[i] == 1
                //#                     && pictures[i] != null) {
                //#                 g.drawImage(pictures[i], pictureX[i] + Layout.SCENE_X + shakeX,
                //#                         pictureY[i] + Layout.SCENE_Y + shakeY, 0);
                //#             }
                //#else
                } else if (backgroundImage != null) {
                    g.setClip(Layout.SCENE_X, Layout.SCENE_Y, backgroundImage.getWidth(), backgroundImage.getHeight());
                    g.drawImage(backgroundImage, Layout.SCENE_X + shakeX, Layout.SCENE_Y + shakeY, 0);
                }
                for (line = 0; line < pictureCount; line++) {
                    for (int i = 0; i < pictureCount; i++) {
                        if (pictureVisible[i] && pictureLayer[i] == line + 1 && pictureInFront[i] == 0
                                && pictures[i] != null) {
                            g.drawImage(pictures[i], pictureX[i] + Layout.SCENE_X + shakeX,
                                    pictureY[i] + Layout.SCENE_Y + shakeY, 0);
                //#endif
                        }
                    }
                }
            //#if 1.1.8 1.3.1
            //#     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
            //#     if (mode != MODE_MENU && mode != MODE_ITEMS && mode != MODE_ITEM_CHOSEN && !paintAll && !introduction) {
            //#         g.setClip(0, Layout.LOWER_Y, Layout.WIDTH, Layout.LOWER_HEIGHT);
            //#     }
            //#     g.drawImage(frameImage, 0, 0, 0);
            //#     // Modes 4 and 7 are never set
            //#     if (mode >= MODE_MENU && mode <= 7 || mode == MODE_OPEN_ITEMS || itemsOpen) {
            //#         g.setClip(menuX[menu], Layout.MENUS_Y, Layout.MENU_ICON, Layout.MENU_ICON);
            //#         g.drawImage(menuImage, menuX[menu] - menu * Layout.MENU_ICON, Layout.MENUS_Y,
            //#                 g.TOP | g.LEFT);
            //#     }
            //#     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
            //#     if (!textHidden) {
            //#         for (line = 0; line < TEXT_LINES; line++) {
            //#             drawText(g, textLines[line].toString(), Layout.TEXT_X, Layout.TEXT_Y + line * Layout.LINE);
            //#         }
            //#         drawText(g, caption, 3, Layout.CAPTION_Y);
            //#         if (longTextLines.size() > TEXT_LINES) {
            //#             if (textLine <= 1) {
            //#                 g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y + 4,
            //#                         arrowsImage.getWidth(), arrowsImage.getHeight() - 4);
            //#             } else if (textLine > longTextLines.size() - TEXT_LINES) {
            //#                 g.setClip(Layout.ARROWS_X, Layout.ARROWS_Y,
            //#                         arrowsImage.getWidth(), arrowsImage.getHeight() - 4);
            //#             }
            //#             g.drawImage(arrowsImage, Layout.ARROWS_X, Layout.ARROWS_Y, g.TOP | g.LEFT);
            //#         }
            //#     }
            //#     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
            //#     if (!introduction && mode != MODE_WON && mode != MODE_THE_END) {
            //#         if (character == Person.MULDER) {
            //#             g.drawImage(mulderImage, 70, 192, 0);
            //#         } else {
            //#             g.drawImage(scullyImage, 70, 192, 0);
            //#         }
            //#     }
            //#     drawText(g, getString(Text.MENU), Layout.WIDTH - (textWidth(getString(Text.MENU)) + 2), Layout.CAPTION_Y);
            //#     g.drawLine(0, Layout.HEIGHT - 17, Layout.WIDTH, Layout.HEIGHT - 17);
            //# }
            //#else
                for (line = 0; line < spriteCount; line++) {
                    try {
                        if (sprites[spriteIndex[line]].isVisible()) {
                            if (!spritePaused[line]) {
                                sprites[spriteIndex[line]].advance(frameTime);
                            }
                            sprites[spriteIndex[line]].draw(this, g, Layout.SCENE_X + shakeX, Layout.SCENE_Y + shakeY);
                        }
                    } catch (Exception e) {
                    }
                }
                for (line = 0; line < pictureCount; line++) {
                    for (int i = 0; i < pictureCount; i++) {
                        if (pictureVisible[i] && pictureLayer[i] == line + 1 && pictureInFront[i] == 1
                                && pictures[i] != null) {
                            g.drawImage(pictures[i], pictureX[i] + Layout.SCENE_X + shakeX,
                                    pictureY[i] + Layout.SCENE_Y + shakeY, 0);
                        }
                    }
                }
            }
            g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
            if (mode != MODE_MENU && mode != MODE_ITEMS && mode != MODE_ITEM_CHOSEN && !paintAll && !introduction) {
                g.setClip(0, Layout.LOWER_Y, Layout.WIDTH, Layout.LOWER_HEIGHT);
            }
            g.drawImage(frameImage, 0, 0, Graphics.TOP | Graphics.LEFT);
            // Modes 4 and 7 are never set
            if (mode >= MODE_MENU && mode <= 7 || mode == MODE_OPEN_ITEMS || itemsOpen) {
                g.setClip(menuX[menu], Layout.MENUS_Y, Layout.MENU_ICON, Layout.MENU_ICON);
                g.drawImage(menuImage, menuX[menu] - menu * Layout.MENU_ICON, Layout.MENUS_Y,
                        Graphics.TOP | Graphics.LEFT);
            }
            g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
            if (!textHidden) {
                for (line = 0; line < TEXT_LINES; line++) {
                    drawText(g, textLines[line].toString(), Layout.TEXT_X, Layout.TEXT_Y + line * Layout.LINE);
                }
                drawText(g, caption, 3, Layout.CAPTION_Y);
                if (longTextLines.size() > TEXT_LINES) {
                    if (textLine <= 1) {
                        g.setClip(Layout.ARROWS_X, Layout.HEIGHT - arrowsImage.getHeight() - 1 + 4,
                                arrowsImage.getWidth(), arrowsImage.getHeight() - 4);
                    } else if (textLine > longTextLines.size() - TEXT_LINES) {
                        g.setClip(Layout.ARROWS_X, Layout.HEIGHT - arrowsImage.getHeight() - 1,
                                arrowsImage.getWidth(), arrowsImage.getHeight() - 4);
                    }
                    g.drawImage(arrowsImage, Layout.ARROWS_X, Layout.HEIGHT - arrowsImage.getHeight() - 1,
                            Graphics.TOP | Graphics.LEFT);
                }
            }
            g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
            if (!introduction && mode != MODE_WON && mode != MODE_THE_END) {
                if (character == Person.MULDER) {
                    if (mulderImage != null) {
                        g.drawImage(mulderImage, Layout.WIDTH / 2 - mulderImage.getWidth() / 2,
                                Layout.HEIGHT - mulderImage.getHeight(), Graphics.TOP | Graphics.LEFT);
                    }
                } else if (scullyImage != null) {
                    // This uses the size of the other image, as the original does
                    g.drawImage(scullyImage, Layout.WIDTH / 2 - mulderImage.getWidth() / 2,
                            Layout.HEIGHT - mulderImage.getHeight(), Graphics.TOP | Graphics.LEFT);
                }
            }
            drawText(g, getString(Text.MENU), Layout.WIDTH - (textWidth(getString(Text.MENU)) + 2), Layout.CAPTION_Y);
            //#endif
            g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
            switch (mode) {
                case MODE_TEXT:
                case 11: // Nothing sets this mode
                case MODE_ACTIONS:
                case MODE_TARGETS:
                case MODE_THE_END:
                case MODE_TEXT_READ:
                case MODE_ANIMATION:
                    if (message[0].equals("")) {
                        showMessage(messageText.toString());
                    }
                    if (paintAll) {
                        paintAll = false;
                    }
                    g.setColor(Color.MESSAGE_BAR);
                    g.fillRect(Layout.BAR_X, Layout.BAR_Y, Layout.BAR_WIDTH, Layout.BAR_HEIGHT);
                    g.setColor(0, 0, 0);
                    if (message[1].equals("") || message[1].equals(" ")) {
                        drawText(g, message[0], Layout.MESSAGE_X - textWidth(message[0]) / 2, Layout.MESSAGE_Y);
                    } else {
                        for (line = 0; line < 2; line++) {
                            drawText(g, message[line], Layout.MESSAGE_X - textWidth(message[line]) / 2,
                                    Layout.MESSAGE_Y2 + line * Layout.LINE);
                        }
                    }
                    if (mode == MODE_ACTIONS || mode == MODE_TARGETS) {
                        // Never true here
                        if (mode == MODE_ANIMATION) {
                            break;
                        }
                        textHidden = true;
                        itemMenuWidth = widestItem + 2;
                        if (mode == MODE_ACTIONS) {
                            actionMenuWidth = itemMenuWidth;
                        }
                        g.setColor(Color.MENU);
                        if (mode == MODE_ACTIONS) {
                            actionMenuX = Layout.WIDTH / 2 - itemMenuWidth / 2;
                            highlighted = selection;
                            actionDone = 0;
                        } else {
                            actionMenuX = Layout.ACTIONS_X;
                            highlighted = chosenAction;
                            actionDone = 1;
                        }
                        g.fillRect(actionMenuX, Layout.MENU_Y, actionMenuWidth, Layout.LINE * actionNames.length);
                        g.setColor(200, 200, 200);
                        g.drawLine(actionMenuX, Layout.MENU_Y, actionMenuX,
                                Layout.MENU_Y + Layout.LINE * actionNames.length);
                        g.drawLine(actionMenuX, Layout.MENU_Y, actionMenuX + actionMenuWidth, Layout.MENU_Y);
                        g.setColor(0, 0, 0);
                        g.drawLine(actionMenuX + actionMenuWidth, Layout.MENU_Y,
                                actionMenuX + actionMenuWidth, Layout.MENU_Y + Layout.LINE * actionNames.length);
                        g.drawLine(actionMenuX + 1, Layout.MENU_Y + Layout.LINE * actionNames.length,
                                actionMenuX + actionMenuWidth, Layout.MENU_Y + Layout.LINE * actionNames.length);
                        for (line = 0; line < actionNames.length; line++) {
                            if (highlighted == line) {
                                if (actionDone == 0) {
                                    g.setColor(Color.SELECTED);
                                } else {
                                    g.setColor(Color.BLACK);
                                }
                                g.fillRect(actionMenuX + 1, Layout.MENU_Y + line * Layout.LINE + 1,
                                        actionMenuWidth - 1, Layout.LINE);
                            }
                            //#if 1.7.3
                            if (mode == MODE_ACTIONS && (line == ObjectMenu.TALK && itemCounts[Menu.TALK] == 0
                                    || line == ObjectMenu.USE && itemCounts[Menu.USE] == 0
                                    || line == ObjectMenu.COMBINE && itemCounts[Menu.INVENTORY] <= 1)) {
                                g.setColor(Color.DISABLED);
                                g.fillRect(actionMenuX + 1, Layout.MENU_Y + line * Layout.LINE + 1,
                                        actionMenuWidth - 1, Layout.LINE);
                            }
                            //#endif
                            g.setColor(0, 0, 0);
                            drawText(g, actionNames[line], actionMenuX + 2, Layout.MENU_Y + 2 + line * Layout.LINE);
                        }
                        if (mode == MODE_ACTIONS) {
                            break;
                        }
                //#if 1.1.8 1.3.1
                //#     } else {
                //#         break;
                //#     }
                //# case MODE_ASK_CONTINUE:
                //# case MODE_ASK_OVERWRITE:
                //#     if (mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
                //#         itemsOpen = true;
                //#         g.setColor(Color.MESSAGE_BAR);
                //#         g.fillRect(0, Layout.QUESTION_Y, Layout.WIDTH, Layout.QUESTION_HEIGHT);
                //#         g.setColor(0, 0, 0);
                //#         g.drawLine(0, Layout.QUESTION_Y, Layout.WIDTH, Layout.QUESTION_Y);
                //#         g.drawLine(0, Layout.QUESTION_Y + Layout.QUESTION_HEIGHT, Layout.WIDTH,
                //#                 Layout.QUESTION_Y + Layout.QUESTION_HEIGHT);
                //#         if (mode == MODE_ASK_OVERWRITE) {
                //#             for (line = 0; line < longTextLines.size(); line++) {
                //#                 drawText(g, longTextLines.elementAt(line).toString(), 5,
                //#                         Layout.QUESTION_Y + 10 + line * Layout.LINE);
                //#             }
                //#         }
                //#else
                    } else {
                        break;
                //#endif
                    }
                case MODE_MENU:
                    if (mode == MODE_MENU && !itemsOpen) {
                        break;
                    }
                case MODE_ITEMS:
                    drawItems(g, itemCount > Layout.MENU_ROWS);
                    itemsPainted = true;
            }
        }
        if (itemsOpen && !itemsPainted && mode != MODE_ACTIONS) {
            drawItems(g, itemCount > Layout.MENU_ROWS);
        }
        itemsPainted = false;
    }
    //#endif

    /** Draw the open menu, with an arrow in the last row if there is more. */
    //#if 1.1.5 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //# void drawItems(Graphics g, boolean scrolling) {
    //#     if (scrolling) {
    //#         visibleItems = Layout.MENU_ROWS;
    //#     } else {
    //#         visibleItems = itemCount;
    //#         firstItem = 0;
    //#     }
    //#     itemMenuY = Layout.ITEMS_Y;
    //#     if (mode == MODE_TARGETS || mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
    //#         itemMenuWidth = widestItem + 2;
    //#         if (mode == MODE_TARGETS) {
    //#             itemMenuX = actionMenuWidth;
    //#             if (itemMenuX + itemMenuWidth > Layout.WIDTH) {
    //#                 itemMenuX -= itemMenuX + itemMenuWidth - Layout.WIDTH;
    //#             }
    //#             itemMenuY = Layout.MENU_Y;
    //#         }
    //#         if (mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
    //#             itemMenuX = Layout.WIDTH / 2 - itemMenuWidth / 2;
    //#             if (mode == MODE_ASK_CONTINUE) {
    //#                 itemMenuY = 15;
    //#             } else {
    //#                 itemMenuY = 20 + longTextLines.size() * Layout.LINE;
    //#             }
    //#         }
    //#     } else {
    //#         itemMenuWidth = itemWidths[menu] + 2;
    //#         if (menu > Menu.TAKE) {
    //#             itemMenuX = menuX[menu] + Layout.MENU_ICON - itemMenuWidth;
    //#             if (itemMenuX < 0) {
    //#                 itemMenuX = 0;
    //#             }
    //#         } else {
    //#             itemMenuX = menuX[menu];
    //#             if (itemMenuX + itemMenuWidth > Layout.WIDTH) {
    //#                 itemMenuX -= itemMenuX + itemMenuWidth - Layout.WIDTH;
    //#             }
    //#         }
    //#     }
    //#if 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //#     g.setColor(Color.LOWER);
    //#else
    //#     g.setColor(Color.MENU);
    //#endif
    //#     g.fillRect(itemMenuX, itemMenuY, itemMenuWidth, Layout.MENU_ROW * visibleItems + 1);
    //#     g.setColor(255, 255, 255);
    //#     g.drawLine(itemMenuX, itemMenuY, itemMenuX, itemMenuY + 1 + Layout.MENU_ROW * visibleItems);
    //#     g.drawLine(itemMenuX, itemMenuY, itemMenuX - 1 + itemMenuWidth, itemMenuY);
    //#     g.setColor(Color.BLACK);
    //#     g.drawLine(itemMenuX + itemMenuWidth, itemMenuY + 1, itemMenuX + itemMenuWidth,
    //#             itemMenuY + Layout.MENU_ROW * visibleItems);
    //#     g.drawLine(itemMenuX + 1, itemMenuY + 1 + Layout.MENU_ROW * visibleItems,
    //#             itemMenuX + itemMenuWidth, itemMenuY + 1 + Layout.MENU_ROW * visibleItems);
    //#     for (line = firstItem; line < firstItem + visibleItems; line++) {
    //#         if (selection == line) {
    //#             g.setColor(Color.SELECTED);
    //#             g.fillRect(itemMenuX + 1, itemMenuY + (line - firstItem) * Layout.MENU_ROW + 1,
    //#                     itemMenuWidth - 1, Layout.MENU_ROW);
    //#         }
    //#         g.setColor(Color.BLACK);
    //#         drawText(g, items[line].toString(), itemMenuX + 2 + Layout.FONT_X,
    //#                 itemMenuY + 1 + Layout.FONT_Y + (line - firstItem) * Layout.MENU_ROW);
    //#         if (scrolling && line == firstItem + visibleItems - 1) {
    //#             g.setColor(Color.LOWER);
    //#             g.fillRect(itemMenuX + 1, itemMenuY + 1 + (line - firstItem) * Layout.MENU_ROW,
    //#                     itemMenuWidth - 2, Layout.MENU_ROW);
    //#             g.drawImage(arrowsImage, itemMenuX + itemMenuWidth / 2 - 2,
    //#if 1.1.5-176x182
    //#                     // This is below the screen, so the arrow is never seen
    //#                     itemMenuY + (line - firstItem) * Layout.MENU_ROW + 106, Graphics.TOP | Graphics.LEFT);
    //#else
    //#                     itemMenuY + (line - firstItem) * Layout.MENU_ROW + 1, Graphics.TOP | Graphics.LEFT);
    //#endif
    //#         }
    //#     }
    //# }
    //#else
    void drawItems(Graphics g, boolean scrolling) {
        if (scrolling) {
            visibleItems = Layout.MENU_ROWS;
        } else {
            visibleItems = itemCount;
            firstItem = 0;
        }
        //#if 1.1.8 1.3.1
        //# if (mode == MODE_TARGETS || mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
        //#else
        if (mode == MODE_TARGETS || mode == 23 || mode == MODE_UNUSED_29) {
        //#endif
            itemMenuWidth = widestItem + 2;
        } else {
            itemMenuWidth = itemWidths[menu] + 2;
        }
        itemMenuY = Layout.ITEMS_Y;
        if (menu > Menu.TAKE) {
            itemMenuX = menuX[menu] + Layout.MENU_ICON - itemMenuWidth;
            if (itemMenuX < 0) {
                itemMenuX = 0;
            }
        } else {
            itemMenuX = menuX[menu];
            if (itemMenuX + itemMenuWidth > Layout.WIDTH) {
                itemMenuX -= itemMenuX + itemMenuWidth - Layout.WIDTH;
            }
        }
        //#if 1.1.8 1.3.1
        //# if (mode == MODE_TARGETS) {
        //#     itemMenuX = actionMenuWidth;
        //#     if (itemMenuX + itemMenuWidth > Layout.WIDTH) {
        //#         itemMenuX -= itemMenuX + itemMenuWidth - Layout.WIDTH;
        //#     }
        //#     itemMenuY = Layout.MENU_Y;
        //# }
        //# if (mode == MODE_ASK_CONTINUE || mode == MODE_ASK_OVERWRITE) {
        //#     itemMenuX = Layout.WIDTH / 2 - itemMenuWidth / 2;
        //#     if (mode == MODE_ASK_CONTINUE) {
        //#         itemMenuY = Layout.QUESTION_Y + 10;
        //#     } else {
        //#         itemMenuY = Layout.QUESTION_Y + 12 + longTextLines.size() * Layout.LINE;
        //#     }
        //#else
        if (mode == MODE_TARGETS) {
            itemMenuX = actionMenuWidth;
            if (itemMenuX + itemMenuWidth > Layout.WIDTH) {
                itemMenuX -= itemMenuX + itemMenuWidth - Layout.WIDTH;
            }
            itemMenuY = Layout.MENU_Y;
        //#endif
        }
        g.setColor(Color.MENU);
        g.fillRect(itemMenuX, itemMenuY, itemMenuWidth, Layout.MENU_ROW * visibleItems + 1);
        g.setColor(200, 200, 200);
        g.drawLine(itemMenuX, itemMenuY, itemMenuX, itemMenuY + 1 + Layout.MENU_ROW * visibleItems);
        g.drawLine(itemMenuX, itemMenuY, itemMenuX - 1 + itemMenuWidth, itemMenuY);
        g.setColor(0, 0, 0);
        g.drawLine(itemMenuX + itemMenuWidth, itemMenuY + 1, itemMenuX + itemMenuWidth,
                itemMenuY + Layout.MENU_ROW * visibleItems);
        g.drawLine(itemMenuX + 1, itemMenuY + 1 + Layout.MENU_ROW * visibleItems,
                itemMenuX + itemMenuWidth, itemMenuY + 1 + Layout.MENU_ROW * visibleItems);
        for (line = firstItem; line < firstItem + visibleItems; line++) {
            if (selection == line) {
                g.setColor(Color.SELECTED);
                g.fillRect(itemMenuX + 1, itemMenuY + (line - firstItem) * Layout.MENU_ROW + 1,
                        itemMenuWidth - 1, Layout.MENU_ROW);
            }
            g.setColor(0, 0, 0);
            drawText(g, items[line].toString(), itemMenuX + 2, itemMenuY + 2 + (line - firstItem) * Layout.MENU_ROW);
            if (scrolling && line == firstItem + visibleItems - 1) {
                g.setColor(Color.MENU);
                g.fillRect(itemMenuX + 1, itemMenuY + (line - firstItem) * Layout.MENU_ROW + 1,
                        itemMenuWidth - 1, Layout.MENU_ROW);
                g.drawImage(arrowsImage, itemMenuX + itemMenuWidth / 2 - 2,
                        itemMenuY + (line - firstItem) * Layout.MENU_ROW + 2, Graphics.TOP | Graphics.LEFT);
            }
        }
    }
    //#endif

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //# // The rest is in another order in version 1.1.5 and in 1.1.8 for 128x128
    //#
    //# /** Go to nextRoom, if there is one. */
    //# void enterRoom() {
    //#     if (nextRoom.length() > 0) {
    //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //#         loadingRoom = true;
    //#         repaint();
    //#         serviceRepaints();
    //#endif
    //#         resetRoom();
    //#         selectScript(nextRoom.toString(), ScriptKind.ROOM);
    //#         nextRoom.setLength(0);
    //#         trigger("on_enter");
    //#if 1.1.3-132x176
    //#         setTitle(messageText.toString());
    //#else
    //#         showMessage(messageText.toString());
    //#endif
    //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //#         loadingRoom = false;
    //#         captionChanged = sceneChanged = true;
    //#         repaint();
    //#         serviceRepaints();
    //#endif
    //#     }
    //# }
    //#
    //# /** Show up to two lines in the bar above the text. */
    //#if 1.1.3-132x176
    //# // The real name of showMessage. The phone has a method with this name, so it was kept.
    //# public void setTitle(String text) {
    //#else
    //# public void showMessage(String text) {
    //#endif
    //#     messageLines.removeAllElements();
    //#     for (counter = 0; counter < Layout.MESSAGE_LINES; counter++) {
    //#         message[counter] = "";
    //#     }
    //#     wrapText(messageLines, text, Layout.MESSAGE_WIDTH);
    //#     for (counter = 0; counter < messageLines.size(); counter++) {
    //#         if (counter < Layout.MESSAGE_LINES) {
    //#             message[counter] = messageLines.elementAt(counter).toString();
    //#         }
    //#     }
    //# }
    //#
    //# public void releaseAction(long actions) {
    //#     actionReleased(actions);
    //#     keyUp = 1;
    //# }
    //#
    //# /** Handle a key press. In the game, update does the work when the key is released. */
    //# public void handleAction(long actions) {
    //#     actionPressed(actions);
    //#     keyUp = 0;
    //# }
    //#
    //# void resetRoom() {
    //#     itemsOpen = textHidden = itemAdded = false;
    //#     caption = event = "";
    //#     key = selection = spriteCount = unusedCount = 0;
    //#     for (counter = 0; counter < Limit.SPRITES; counter++) {
    //#         spriteIndex[counter] = spriteSequence[counter] = -1;
    //#         sprites[counter] = null;
    //#     }
    //#     for (counter = 0; counter < Menu.INVENTORY; counter++) {
    //#         itemCounts[counter] = 0;
    //#     }
    //#     spritesLoaded = timerCount = pictureCount = 0;
    //# }
    //#
    //# /** Show a long text from its start. */
    //# public void showText(String text) {
    //#     key = 0;
    //#     itemsOpen = false;
    //#     if (message[0].equals("")) {
    //#if 1.1.3-132x176
    //#         setTitle(messageText.toString());
    //#else
    //#         showMessage(messageText.toString());
    //#endif
    //#     }
    //#     wrapText(longTextLines, text, Layout.TEXT_WIDTH);
    //#     textDone = false;
    //#     textLine = 0;
    //#     if (mode != MODE_WON) {
    //#         mode = MODE_TEXT;
    //#     }
    //#     showLines(longTextLines);
    //#     if (!textDone) {
    //#         setCaption("");
    //#     } else {
    //#         setCaption(menuNames[0]);
    //#     }
    //# }
    //#
    //# /** Show the lines from textLine on. Afterwards textLine is one more than before. */
    //# void showLines(Vector lines) {
    //#if 1.1.3-132x176 1.1.3-128x128
    //#     int first = textLine;
    //#else
    //#     int firstLine = textLine;
    //#endif
    //#     for (counter = 0; counter < TEXT_LINES; counter++) {
    //#         textLines[counter].setLength(0);
    //#     }
    //#     for (counter = 0; counter < TEXT_LINES; counter++) {
    //#         if (textLine < lines.size()) {
    //#             textLines[counter].setLength(0);
    //#             textLines[counter].append(lines.elementAt(textLine++));
    //#         }
    //#     }
    //#     textDone = textLine >= lines.size() || lines.size() <= TEXT_LINES;
    //#if 1.1.3-132x176 1.1.3-128x128
    //#     textLine = first + 1;
    //#else
    //#     textLine = firstLine + 1;
    //#endif
    //#     textHidden = false;
    //#if 1.1.3-132x176 1.1.3-128x128
    //#     if (introduction) {
    //#         sceneChanged = true;
    //#     }
    //#endif
    //#     captionChanged = true;
    //# }
    //#
    //# void scrollDown() {
    //#     if (textLine < longTextLines.size() - (TEXT_LINES - 1) && longTextLines.size() > TEXT_LINES) {
    //#         showLines(longTextLines);
    //#     }
    //# }
    //#
    //# void scrollUp() {
    //#     if (longTextLines.size() > TEXT_LINES) {
    //#         if (textLine > 1) {
    //#             textLine -= 2;
    //#         } else {
    //#             textLine = 0;
    //#         }
    //#         showLines(longTextLines);
    //#     }
    //# }
    //#
    //# /** Find the widest entry of every menu, or of the entries on display. */
    //# void measureItems(boolean all) {
    //#     byte i;
    //#     if (all) {
    //#         for (i = 0; i < Menu.COUNT; i++) {
    //#             itemWidths[i] = 0;
    //#         }
    //#         for (i = 0; i < itemCounts[Menu.LOOK]; i++) {
    //#             int lookWidth = textWidth(lookItems[i].toString());
    //#             if (lookWidth > itemWidths[Menu.LOOK]) {
    //#                 itemWidths[Menu.LOOK] = lookWidth;
    //#             }
    //#         }
    //#         for (i = 0; i < itemCounts[Menu.USE]; i++) {
    //#             int useWidth = textWidth(useItems[i].toString());
    //#             if (useWidth > itemWidths[Menu.USE]) {
    //#                 itemWidths[Menu.USE] = useWidth;
    //#             }
    //#         }
    //#         for (i = 0; i < itemCounts[Menu.TAKE]; i++) {
    //#             int takeWidth = textWidth(takeItems[i].toString());
    //#             if (takeWidth > itemWidths[Menu.TAKE]) {
    //#                 itemWidths[Menu.TAKE] = takeWidth;
    //#             }
    //#         }
    //#         for (i = 0; i < itemCounts[Menu.WALK]; i++) {
    //#             int walkWidth = textWidth(walkItems[i].toString());
    //#             if (walkWidth > itemWidths[Menu.WALK]) {
    //#                 itemWidths[Menu.WALK] = walkWidth;
    //#             }
    //#         }
    //#         for (i = 0; i < itemCounts[Menu.TALK]; i++) {
    //#             int talkWidth = textWidth(talkItems[i].toString());
    //#             if (talkWidth > itemWidths[Menu.TALK]) {
    //#                 itemWidths[Menu.TALK] = talkWidth;
    //#             }
    //#         }
    //#         for (i = 0; i < itemCounts[Menu.INVENTORY]; i++) {
    //#             int inventoryWidth = textWidth(inventory[character][i].toString());
    //#             if (inventoryWidth > itemWidths[Menu.INVENTORY]) {
    //#                 itemWidths[Menu.INVENTORY] = inventoryWidth;
    //#             }
    //#         }
    //#     } else {
    //#         widestItem = 0;
    //#         for (i = 0; i < itemCount; i++) {
    //#             int width = textWidth(items[i].toString());
    //#             if (width > widestItem) {
    //#                 widestItem = width;
    //#             }
    //#         }
    //#     }
    //# }
    //#
    //# /** Run the script for an event, and show what it changed. */
    //# void trigger(String name) {
    //#     runEvent(name);
    //#     mode = MODE_SCRIPT;
    //#     if (itemsChanged) {
    //#         measureItems(true);
    //#         itemsChanged = false;
    //#     }
    //#     if (messagePending) {
    //#if 1.1.3-132x176
    //#         setTitle(messageText.toString());
    //#else
    //#         showMessage(messageText.toString());
    //#endif
    //#         messagePending = false;
    //#     }
    //# }
    //#
    //# /** Run the event of a timer that has run out. */
    //# public void fireTimer() {
    //#     if (timerIndex == timerCount - 1) {
    //#         timerCount--;
    //#     }
    //#     timerDelays[timerIndex] = 0;
    //#     reaction = Reaction.NONE;
    //#     trigger(timerEvents[timerIndex]);
    //#     if (textPending == 1) {
    //#if 1.1.3-132x176
    //#         setTitle(messageText.toString());
    //#else
    //#         showMessage(messageText.toString());
    //#endif
    //#     }
    //# }
    //#
    //# /** Draw a text with the font in fontImage. */
    //# void drawText(Graphics g, String text, int textX, int textY) {
    //#     for (short i = 0; i < text.length(); i++) {
    //#         letter = text.charAt(i);
    //#         // The font does not have these quotation marks
    //#         if (letter == '\u00ab') {
    //#             letter = '<';
    //#         }
    //#         if (letter == '\u00bb') {
    //#             letter = '>';
    //#         }
    //#if 1.1.8-128x128 1.1.5-176x182 1.1.3-132x176 1.1.3-128x128
    //#         if (letter == '\u00e1' || letter == '\u00e0') {
    //#             letter = 'a';
    //#         }
    //#endif
    //#         cellWidth = characterWidth(letter);
    //#if 1.1.3-132x176 1.1.3-128x128
    //#         // The characters in fontImage, 22 in a row
    //#         column = index = " ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz\u00c4\u00d6\u00dc\u00e4\u00f6\u00fc\u00df.,;-+!?\"'><$():/1234567890*&"
    //#                 .indexOf(letter);
    //#else
    //#         column = index = fontCharacters.indexOf(letter);
    //#endif
    //#         offset = 0;
    //#         if (index > 21) {
    //#             column = index % 22;
    //#             offset = 7 * (index / 22);
    //#         }
    //#         g.setClip(textX, textY, cellWidth, 7);
    //#         g.drawImage(fontImage, textX - column * 7, textY - offset, g.TOP | g.LEFT);
    //#         textX += cellWidth;
    //#     }
    //#     g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    //# }
    //#
    //# int textWidth(String text) {
    //#     int width = 0;
    //#     for (int i = 0; i < text.length(); i++) {
    //#         width += characterWidth(text.charAt(i));
    //#     }
    //#     return width;
    //# }
    //#
    //# /** The font is proportional, but in cells of ten pixels. */
    //# int characterWidth(char symbol) {
    //#     int symbolWidth = 5;
    //#     if (symbol >= 'A' && symbol <= 'Z' || symbol == '\u00c4' || symbol == '\u00d6'
    //#             || symbol == '\u00dc' || symbol == 'm' || symbol == 'w' || symbol == 'x'
    //#             || symbol == '*') {
    //#         symbolWidth = 6;
    //#     }
    //#     if (symbol == 'I' || symbol == ' ' || symbol == '.' || symbol == '!' || symbol == ':'
    //#             || symbol == '\'' || symbol == 'i') {
    //#         symbolWidth = 3;
    //#     }
    //#     return symbolWidth;
    //# }
    //#
    //# public int getHeight() {
    //#     return Layout.HEIGHT;
    //# }
    //#
    //# /** Break a text into lines of at most the given width. */
    //# void wrapText(Vector lines, String text, int width) {
    //#     textLength = text.length();
    //#     textPosition = 0;
    //#     lines.removeAllElements();
    //#     while (textPosition < textLength) {
    //#         lineBuffer.setLength(0);
    //#         lineComplete = false;
    //#         breaks = -1;
    //#         letter = text.charAt(textPosition);
    //#         if (letter == ' ' || letter == '\n') {
    //#             textPosition++;
    //#         }
    //#         lineStart = textPosition;
    //#         for (int i = 0; i < Layout.LINE_LENGTH; i++) {
    //#             if (textPosition < textLength) {
    //#                 letter = text.charAt(textPosition++);
    //#                 if (letter == '\n' || textPosition > textLength) {
    //#                     break;
    //#                 }
    //#                 if (letter == ' ' || letter == '-') {
    //#                     lineBreaks[++breaks] = i + 1;
    //#                 }
    //#                 lineBuffer.append(letter);
    //#             } else if (i > 0) {
    //#                 lineComplete = true;
    //#             }
    //#         }
    //#         if (letter == ' ' || letter == '\n' || letter == '-' || letter == '\u00ab' || letter == '<'
    //#                 || letter == ',') {
    //#             lineComplete = true;
    //#         } else if (textPosition < textLength && (text.charAt(textPosition) == ' '
    //#                 || text.charAt(textPosition) == '\n' || text.charAt(textPosition) == '-')) {
    //#             lineComplete = true;
    //#         }
    //#         lineWidth = textWidth(lineBuffer.toString());
    //#         if (lineWidth <= width && lineComplete) {
    //#             lines.addElement(lineBuffer.toString());
    //#         } else {
    //#             while (true) {
    //#                 if (breaks != -1) {
    //#                     lineBuffer.setLength(lineBreaks[breaks--]);
    //#                     if (textWidth(lineBuffer.toString()) <= width) {
    //#                         lines.addElement(lineBuffer.toString());
    //#                         textPosition = lineStart + lineBreaks[breaks + 1];
    //#                         break;
    //#                     }
    //#                 } else {
    //#                     lineBuffer.setLength(Layout.HYPHEN_AT);
    //#                     textPosition = lineStart + (Layout.HYPHEN_AT + 1) - 1;
    //#                     lineBuffer.append('-');
    //#                     lines.addElement(lineBuffer.toString());
    //#                     break;
    //#                 }
    //#             }
    //#         }
    //#     }
    //# }
    //#else
    /** Draw a text with the font in fontImage. */
    void drawText(Graphics g, String text, int x, int y) {
        int column;
        int offset;
        int index;
        int left = x;
        int width;
        int cell = 10;
        char character;
        for (int i = 0; i < text.length(); i++) {
            character = text.charAt(i);
            width = characterWidth(character);
            column = index = fontCharacters.indexOf(character);
            offset = 0;
            if (index > 21) {
                column = index % 22;
                offset = cell * (index / 22);
            }
            g.setClip(left, y, width, cell);
            g.drawImage(fontImage, left - column * cell, y - offset, 0);
            left += width;
        }
        g.setClip(0, 0, Layout.WIDTH, Layout.HEIGHT);
    }

    // ---- Running events ----

    /** Run the script for an event, and show what it changed. */
    void trigger(String name) {
        runEvent(name);
        mode = MODE_SCRIPT;
        if (itemsChanged) {
            measureItems(true);
            itemsChanged = false;
        }
        if (messagePending) {
            showMessage(messageText.toString());
            messagePending = false;
        }
    }

    /** Run the event of a timer that has run out. */
    public void fireTimer() {
        if (timerIndex == timerCount - 1) {
            timerCount--;
        }
        timerDelays[timerIndex] = 0;
        reaction = Reaction.NONE;
        trigger(timerEvents[timerIndex]);
        if (textPending == 1) {
            showMessage(messageText.toString());
        }
    }

    public void releaseAction(long actions) {
        actionReleased(actions);
        keyUp = 1;
    }

    public int getHeight() {
        return Layout.HEIGHT;
    }

    // ---- Keys in the game ----

    //#if 1.1.8 1.3.1
    //# /** Handle a key press. In the game, update does the work when the key is released. */
    //#else
    /** Handle a key press while the game is on: turn it into an Input, then act on it. */
    //#endif
    public void handleAction(long actions) {
        Thread thread = gameThread;
        actionPressed(actions);
        if (gameThread != thread || currentState() != STATE_GAME) {
            return;
        }
        //#if 1.1.8 1.3.1
        //# keyUp = 0;
        //#else
        if ((actions & Button.DOWN) > 0) {
            key = Input.DOWN;
        }
        if ((actions & Button.UP) > 0) {
            key = Input.UP;
        }
        if ((actions & Button.SELECT) > 0 || (actions & Button.NUM5) > 0 || (actions & Button.LEFT_SOFT) > 0) {
            key = Input.SELECT;
        }
        if ((actions & Button.RIGHT) > 0) {
            key = Input.RIGHT;
        }
        if ((actions & Button.LEFT) > 0) {
            key = Input.LEFT;
        }
        if ((actions & Button.NUM3) > 0) {
            key = Input.CLOSE;
            actions = 0;
            textHidden = false;
        }
        if ((actions & Button.NUM7) > 0 || (actions & Button.NUM9) > 0 || (actions & Button.NUM1) > 0
                || (actions & Button.NUM0) > 0
                || (actions & Button.POUND) > 0 || (actions & Button.STAR) > 0) {
            actions = 0;
            key = Input.NONE;
            action = Input.NONE;
        }
        action = key;
        switch (mode) {
            case MODE_ITEMS:
            case MODE_ACTIONS:
            case MODE_TARGETS:
                if (key == Input.DOWN) {
                    if (mode == MODE_ACTIONS) {
                        switch (selection) {
                            case ObjectMenu.LOOK:
                                if (itemCounts[Menu.TALK] > 0) {
                                    selection++;
                                } else if (itemCounts[Menu.USE] > 0) {
                                    selection += 2;
                                } else if (itemCounts[Menu.INVENTORY] - 1 > 0) {
                                    selection += 3;
                                }
                                break;
                            case ObjectMenu.TALK:
                                if (itemCounts[Menu.USE] > 0) {
                                    selection++;
                                } else if (itemCounts[Menu.INVENTORY] - 1 > 0) {
                                    selection += 2;
                                } else {
                                    selection = 0;
                                }
                                break;
                            case ObjectMenu.USE:
                                if (itemCounts[Menu.INVENTORY] - 1 > 0) {
                                    selection++;
                                } else {
                                    selection = 0;
                                }
                                break;
                            case ObjectMenu.COMBINE:
                                selection = 0;
                        }
                    } else if (selection + 1 >= itemCount) {
                        selection = 0;
                        firstItem = 0;
                    } else if (++selection > firstItem + Layout.MENU_ROWS - 2) {
                        firstItem++;
                    }
                }
                if (key == Input.UP) {
                    if (mode == MODE_ACTIONS) {
                        switch (selection) {
                            case ObjectMenu.LOOK:
                                if (itemCounts[Menu.INVENTORY] - 1 > 0) {
                                    selection += 3;
                                } else if (itemCounts[Menu.USE] > 0) {
                                    selection += 2;
                                } else if (itemCounts[Menu.TALK] > 0) {
                                    selection++;
                                }
                                break;
                            case ObjectMenu.TALK:
                                selection = 0;
                                break;
                            case ObjectMenu.USE:
                                if (itemCounts[Menu.TALK] > 0) {
                                    selection--;
                                } else {
                                    selection = 0;
                                }
                                break;
                            case ObjectMenu.COMBINE:
                                if (itemCounts[Menu.USE] > 0) {
                                    selection = ObjectMenu.USE;
                                } else if (itemCounts[Menu.TALK] > 0) {
                                    selection = ObjectMenu.TALK;
                                } else {
                                    selection = 0;
                                }
                        }
                    } else if (selection - 1 < 0) {
                        selection = itemCount - 1;
                        firstItem = selection - (Layout.MENU_ROWS - 2);
                    } else if (--selection < firstItem) {
                        if (--firstItem < 0) {
                            firstItem = 0;
                        }
                    }
                }
                if (key == Input.SELECT) {
                    returnMode = mode;
                }
                if (key == Input.RIGHT || key == Input.LEFT || key == Input.CLOSE) {
                    if (mode == MODE_TARGETS) {
                        returnMode = MODE_TARGETS;
                        mode = MODE_OBJECT_CHOSEN;
                    } else if (mode == MODE_ACTIONS) {
                        selectScript(scriptNames[ScriptKind.ROOM], ScriptKind.ROOM);
                        mode = MODE_READY;
                    } else if (mode == MODE_ITEMS) {
                        mode = MODE_MENU;
                        itemCount = 0;
                    }
                    selection = firstItem = 0;
                }
                if (key == Input.CLOSE && mode != MODE_OBJECT_CHOSEN) {
                    itemsOpen = false;
                    mode = MODE_MENU;
                }
                if (mode != MODE_MENU) {
                    break;
                }
            case MODE_MENU:
                if (key == Input.RIGHT) {
                    if (menu < Menu.INVENTORY) {
                        menu++;
                    } else {
                        menu = Menu.LOOK;
                    }
                }
                if (key == Input.LEFT) {
                    if (menu > Menu.LOOK) {
                        menu--;
                    } else {
                        menu = Menu.INVENTORY;
                    }
                }
                while (itemCounts[menu] == 0) {
                    if (action == Input.LEFT) {
                        if (--menu < 0) {
                            menu = Menu.INVENTORY;
                        }
                    } else if (++menu > Menu.INVENTORY) {
                        menu = Menu.LOOK;
                    }
                }
                setCaption(menuNames[1 + menu]);
                if (key == Input.DOWN) {
                    scrollDown();
                }
                if (key == Input.UP) {
                    scrollUp();
                }
                if (key == Input.SELECT) {
                    returnMode = mode;
                    action = key;
                    mode = MODE_OPEN_ITEMS;
                    itemsOpen = true;
                }
                captionChanged = true;
                break;
            case MODE_TEXT:
            case MODE_TEXT_READ:
                if (key == Input.CLOSE) {
                    textDone = true;
                }
                if (key == Input.DOWN) {
                    scrollDown();
                }
                if (key == Input.UP) {
                    scrollUp();
                }
                if (key == Input.SELECT && mode == MODE_TEXT_READ) {
                    mode = returnMode = MODE_READY;
                    if (introduction) {
                        introduction = false;
                        enterRoom();
                    }
                }
        }
        //#endif
    }

    // ---- Text and rooms ----

    /** Show a long text from its start. */
    public void showText(String text) {
        key = 0;
        itemsOpen = false;
        wrapText(longTextLines, text, Layout.TEXT_WIDTH);
        textDone = false;
        textLine = 0;
        if (mode != MODE_WON) {
            mode = MODE_TEXT;
        }
        showLines(longTextLines);
        if (!textDone) {
            setCaption("");
        }
    }

    /** Show the lines from textLine on. Afterwards textLine is one more than before. */
    void showLines(Vector lines) {
        int first = textLine;
        for (counter = 0; counter < TEXT_LINES; counter++) {
            textLines[counter].setLength(0);
        }
        for (counter = 0; counter < TEXT_LINES; counter++) {
            if (textLine < lines.size()) {
                textLines[counter].append(lines.elementAt(textLine++));
            }
        }
        textDone = textLine >= lines.size() || lines.size() <= TEXT_LINES;
        textLine = first + 1;
        textHidden = false;
    }

    void scrollDown() {
        if (textLine < longTextLines.size() - (TEXT_LINES - 1) && longTextLines.size() > TEXT_LINES) {
            showLines(longTextLines);
        }
    }

    void scrollUp() {
        if (longTextLines.size() > TEXT_LINES) {
            if (textLine > 1) {
                textLine -= 2;
            } else {
                textLine = 0;
            }
            showLines(longTextLines);
        }
    }

    void resetRoom() {
        itemsOpen = textHidden = false;
        caption = event = "";
        key = selection = spriteCount = spritesLoaded = 0;
        for (counter = 0; counter < Limit.SPRITES; counter++) {
            spriteIndex[counter] = spriteSequence[counter] = 0;
            sprites[counter] = null;
        }
        for (counter = 0; counter < Menu.INVENTORY; counter++) {
            itemCounts[counter] = 0;
        }
        timerCount = 0;
        pictureCount = 0;
    }

    /** Go to nextRoom, if there is one. */
    void enterRoom() {
        if (nextRoom.length() > 0) {
            resetRoom();
            selectScript(nextRoom.toString(), ScriptKind.ROOM);
            nextRoom.setLength(0);
            trigger("on_enter");
            showMessage(messageText.toString());
        }
    }

    // ---- Measuring and wrapping ----

    /** Find the widest entry of every menu, or of the entries on display. */
    void measureItems(boolean all) {
        byte i;
        int width;
        if (all) {
            for (i = 0; i < Menu.COUNT; i++) {
                itemWidths[i] = 0;
            }
            for (i = 0; i < itemCounts[Menu.LOOK]; i++) {
                width = textWidth(lookItems[i].toString());
                if (width > itemWidths[Menu.LOOK]) {
                    itemWidths[Menu.LOOK] = width;
                }
            }
            for (i = 0; i < itemCounts[Menu.USE]; i++) {
                width = textWidth(useItems[i].toString());
                if (width > itemWidths[Menu.USE]) {
                    itemWidths[Menu.USE] = width;
                }
            }
            for (i = 0; i < itemCounts[Menu.TAKE]; i++) {
                width = textWidth(takeItems[i].toString());
                if (width > itemWidths[Menu.TAKE]) {
                    itemWidths[Menu.TAKE] = width;
                }
            }
            for (i = 0; i < itemCounts[Menu.WALK]; i++) {
                width = textWidth(walkItems[i].toString());
                if (width > itemWidths[Menu.WALK]) {
                    itemWidths[Menu.WALK] = width;
                }
            }
            for (i = 0; i < itemCounts[Menu.TALK]; i++) {
                width = textWidth(talkItems[i].toString());
                if (width > itemWidths[Menu.TALK]) {
                    itemWidths[Menu.TALK] = width;
                }
            }
            for (i = 0; i < itemCounts[Menu.INVENTORY]; i++) {
                width = textWidth(inventory[character][i].toString());
                if (width > itemWidths[Menu.INVENTORY]) {
                    itemWidths[Menu.INVENTORY] = width;
                }
            }
        } else {
            widestItem = 0;
            for (i = 0; i < itemCount; i++) {
                width = textWidth(items[i].toString());
                if (width > widestItem) {
                    widestItem = width;
                }
            }
        }
    }

    public int textWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += characterWidth(text.charAt(i));
        }
        return width;
    }

    /** The font is proportional, but in cells of ten pixels. */
    public byte characterWidth(char character) {
        byte width = 9;
        if (character >= 'a' && character <= 'z' && character != 'm' && character != 'w'
                || character >= '\u00df' || character == 'L' || character == '1') {
            width = 7;
        //#if 1.1.8
        //# }
        //# if (character == '\u00ab' || character == '\u00bb') {
        //#     width = 10;
        //# }
        //# if (character == ' ' || character == ',' || character == ';' || character == 'I'
        //#         || character == 'i' || character == '.' || character == '!' || character == ':'
        //#         || character == '\'') {
        //#     width = 3;
        //# }
        //# if (character == 'l' || character == 't' || character == '-' || character == '(' || character == ')') {
        //#     width = 5;
        //# }
        //#else
        } else if (character == '\u00ab' || character == '\u00bb') {
            width = 10;
        }
        if (character == 'l' || character == 't' || character == '-' || character == '(' || character == ')'
                || character == '\u00ed' || character == '\u00ec') {
            width = 5;
        } else if (character == ' ' || character == ',' || character == ';' || character == 'I'
                || character == 'i' || character == '.' || character == '!' || character == ':'
                || character == '\'' || character == '\u00ba' || character == '\u00a1') {
            width = 3;
        }
        //#endif
        return width;
    }

    //#if 1.7.3
    // Removed from the shipped class as unused. RetroGuard gave the method above the second name for
    // methods with these arguments, so there was another one. Its name and result are guesses.
    byte h(char character) {
        return 0;
    }
    //#endif

    /** Break a text into lines of at most the given width. */
    void wrapText(Vector lines, String text, int width) {
        int count = text.length();
        int position = 0;
        int used;
        int breaks;
        int lineWidth;
        int maximum = width / 5;
        int start;
        char character;
        boolean complete;
        StringBuffer buffer = new StringBuffer();
        lines.removeAllElements();
        while (position < count) {
            buffer.setLength(0);
            complete = false;
            breaks = -1;
            character = text.charAt(position);
            if (character == ' ' || character == '\n') {
                position++;
            }
            start = position;
            for (used = 0; used < maximum; used++) {
                if (position < count) {
                    character = text.charAt(position++);
                    if (character != '\n') {
                        if (position > count) {
                            break;
                        }
                        if (character == ' ' || character == '-') {
                            lineBreaks[++breaks] = (short) (used + 1);
                        }
                        buffer.append(character);
                    } else {
                        break;
                    }
                } else if (used > 0) {
                    complete = true;
                }
            }
            if (character == ' ' || character == '\n' || character == '-') {
                complete = true;
            }
            if (position < count && (text.charAt(position) == ' ' || text.charAt(position) == '\n')) {
                complete = true;
            }
            lineWidth = textWidth(buffer.toString());
            if (lineWidth <= width && complete) {
                lines.addElement(buffer.toString());
            } else {
                while (true) {
                    if (breaks != -1) {
                        buffer.setLength(lineBreaks[breaks--]);
                        if (textWidth(buffer.toString()) <= width) {
                            lines.addElement(buffer.toString());
                            position = start + lineBreaks[breaks + 1];
                            break;
                        }
                    } else {
                        buffer.setLength(33);
                        buffer.append('-');
                        lines.addElement(buffer.toString());
                        position = start + 33;
                        break;
                    }
                }
            }
        }
    }

    /** Show up to two lines in the bar above the text. */
    public void showMessage(String text) {
        messageLines.removeAllElements();
        for (counter = 0; counter < 2; counter++) {
            message[counter] = "";
        }
        wrapText(messageLines, text, Layout.BAR_WIDTH);
        for (int i = 0; i < messageLines.size(); i++) {
            if (i < 2) {
                message[i] = messageLines.elementAt(i).toString();
            }
        }
    }
    //#if 1.7.3

    public void paintLoaded(Graphics g) {
        paintArrow(g);
    }
    //#endif
    //#endif
    //#endif
}
