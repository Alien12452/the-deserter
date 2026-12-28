// Names for the numbers in the code. This file is ours and not part of the original
// game: the compiler copies the values into the classes that use them, so nothing here
// ends up in the jar. Constants that did leave traces are in the classes themselves.

/** Bits for the keys that are down, as in GameScreen.heldKeys. */
interface Button {
    int NUM0 = 1;
    int NUM1 = 1 << 1;
    int NUM3 = 1 << 3;
    int NUM5 = 1 << 5;
    int NUM7 = 1 << 7;
    int NUM9 = 1 << 9;
    int STAR = 1 << 10;
    int POUND = 1 << 11;
    int BACK = 1 << 13;
    int RIGHT_SOFT = 1 << 14;
    int LEFT_SOFT = 1 << 15;
    int LEFT = 1 << 16;
    int RIGHT = 1 << 17;
    int UP = 1 << 18;
    int DOWN = 1 << 19;
    int SELECT = 1 << 20;
    // A second set of bits for three keys that also have one above
    int STAR2 = 1 << 22;
    int NUM0_2 = 1 << 23;
    int POUND2 = 1 << 24;
}

/** What the player wants, as in GameScreen.key and GameScreen.action. */
interface Input {
    int NONE = 0;
    int UP = 2;
    /** Close the menu or skip the text; key 3. */
    int CLOSE = 3;
    int LEFT = 90;
    int RIGHT = 91;
    int DOWN = 93;
    int SELECT = 94;
}

/** The menus along the middle of the screen, and the index of each one's entries. */
interface Menu {
    int LOOK = 0;
    int USE = 1;
    int TAKE = 2;
    int WALK = 3;
    int TALK = 4;
    int INVENTORY = 5;
    int COUNT = 6;
}

/** The menu for an object in the inventory. */
interface ObjectMenu {
    int LOOK = 0;
    int TALK = 1;
    int USE = 2;
    int COMBINE = 3;
}

interface Person {
    int MULDER = 0;
    int SCULLY = 1;
}

/** Indices into GameScreen.arguments, which scripts read. */
interface Argument {
    int OBJECT = 2;
    int SECOND_OBJECT = 3;
}

interface ScriptKind {
    int ROOM = 0;
    int OBJECT = 1;
}

/** What to do when the script for an event did nothing; see GameScreen.runEvent. */
interface Reaction {
    int BAD_IDEA = 0;
    int NONE = 1;
    int NOTHING_FOUND = 2;
    int SWAP_OBJECTS = 3;
}

/** Types of script values. */
interface Type {
    int BYTE = 1;
    int STRING = 3;
    int BOOLEAN = 4;
    /** The number of a variable. */
    int VARIABLE = 6;
    /** A number that is only converted to text; its exact purpose is unknown. */
    int NUMBER = 10;
    /** From here to the next, a string with its length; the type holds the high byte. */
    int LONG_STRING = 16;
    int LONG_STRING_LAST = 42;
}

/** Script instructions. */
interface Op {
    int LOAD = 2;
    int STORE = 4;
    int PUSH_REGISTER = 9;
    int POP_REGISTER = 10;
    int TO_BOOLEAN = 11;
    int OR = 12;
    int AND = 13;
    int NOT = 15;
    int INCREMENT = 17;
    int JUMP = 19;
    int JUMP_IF_FALSE = 20;
    int END = 21;
    int EQUAL = 24;
    int PUSH_BYTE = 32;
    int PUSH_NUMBER = 35;
    int PUSH_VARIABLE = 36;
    /** From here to the next, push a string; the opcode holds the high byte of its length. */
    int PUSH_STRING = 37;
    int PUSH_STRING_LAST = 63;
    /** From here to the next, one of the calls below. */
    int CALL = 208;
    int CALL_LAST = 255;
}

/** Game functions for scripts; the opcode is Op.CALL plus one of these. */
interface Call {
    int PUSH_ROOM_NAME = 0;
    int SET_TIMER = 2;
    int CHANGE_ROOM = 3;
    int WIN = 4;
    int SET_MESSAGE = 5;
    int SET_LONG_TEXT = 6;
    int SET_BACKGROUND = 7;
    int ADD_PICTURE = 8;
    int SHOW_PICTURE = 9;
    int HIDE_PICTURE = 10;
    int PUSH_OBJECT = 11;
    int PUSH_SECOND_OBJECT = 12;
    int ADD_WALK = 13;
    int REMOVE_WALK = 14;
    int ADD_LOOK = 15;
    int REMOVE_LOOK = 16;
    int ADD_USE = 17;
    int REMOVE_USE = 18;
    int ADD_TAKE = 19;
    int REMOVE_TAKE = 20;
    int ADD_LOOK2 = 21;
    int REMOVE_LOOK2 = 22;
    int ADD_TALK = 23;
    int REMOVE_TALK = 24;
    int ADD_INVENTORY = 25;
    int REMOVE_INVENTORY = 26;
    int SHOW_FIRST_STEP = 27;
    int SHOW_LAST_STEP = 28;
    int PLAY_SPRITE = 31;
    int HIDE_SPRITE = 32;
    int SET_CHARACTER = 35;
    int ADD_SPRITE = 36;
    int AWAIT_SPRITE = 37;
    int MOVE_PICTURE_TO_FRONT = 38;
    int PLAY_SOUND = 39;
}

/** Texts in sr.ini. */
interface Text {
    int RESUME = 0;
    int HIGHSCORES = 1;
    int HELP = 2;
    int SOUND_EFFECTS = 3;
    int MUSIC = 4;
    int VIBRATION = 5;
    int BACKLIGHT = 6;
    int ON = 7;
    int OFF = 8;
    int QUIT = 9;
    int ABOUT = 10;
    int BACK = 12;
    int CONTINUE = 13;
    int ERROR = 14;
    int ENTER_NAME = 18;
    int OPTIONS = 19;
    int SAVE = 21;
    int CANCEL = 22;
    int NAME_TOO_SHORT = 23;
    /** Title of the error screen of the Nokia build of 1.1.3. */
    int ERROR_TITLE = 25;
    int NO_MEMORY = 26;
    int START = 31;
    int OK = 35;
    int NEW_GAME = 40;
    int ARE_YOU_SURE = 41;
    int CREDITS = 42;
    /** Days until the game expires; missing from sr.ini, so it never does. */
    int TIME_LIMIT = 98;
    /** Also missing. */
    int EXPIRED = 99;
    int HELP_TEXT = 200;
    // More of the help text; missing from sr.ini
    int HELP_TEXT2 = 199;
    int HELP_TEXT3 = 198;
    int TITLE = 201;
    int ROOM_NAMES = 300;
    int EVENT_NAMES = 400;
    int MENU_NAMES = 501;
    // Questions about the saved game and their answers, in the game itself; not in 1.7.3
    int CONTINUE_GAME = 508;
    int START_NEW_GAME = 509;
    int KEEP_GAME = 510;
    int OVERWRITE_GAME = 511;
    int OVERWRITE_QUESTION = 512;
    int OBJECT_MENU = 514;
    int MENU = 518;
    int QUIT_SCREEN = 530;
    int LOADING_SCREEN = 536;
    int WELCOME = 543;
    int INTRO_TITLE = 544;
    int INTRO_SUBTITLE = 545;
    int INTRODUCTION = 546;
    int NOTHING_FOUND = 547;
    int BAD_IDEA = 548;
    int CONGRATULATIONS = 549;
    int THE_END = 550;
}

/** Resources in res.raw or in files of their own. */
interface Resource {
    int LOGO = 0;
    int SPLASH = 2;
    int LOADING_DATA = 5;
    int MENU_ICONS = 6;
    /** The first of several script files; it starts with the names and offsets. */
    int SCRIPTS = 48;
    int FONT = 56;
    int FRAME = 57;
    int ARROWS = 62;
    int MENU = 63;
    int THEME_MUSIC = 192;
    int SOUND_193 = 193;
    int SOUND_194 = 194;
    /** Not in this version of the game. */
    int MISSING_SOUND = 195;
    int SOUND_196 = 196;
    int MULDER = 224;
    int SCULLY = 225;
}

/** Indices into GameScreen.menuIcons. */
interface Icon {
    int START = 0;
    int INFO = 1;
    int OPTIONS = 2;
    int QUIT = 4;
    int OFF = 5;
    int ON = 6;
    int COUNT = 7;
}

interface Limit {
    int SPRITES = 5;
    int PICTURES = 6;
    //#if 1.1.3-nokia
    //# int TIMERS = 6;
    //# int EVENTS = 17;
    //# /** Events in one script. */
    //# int SCRIPT_EVENTS = 16;
    //#else
    int TIMERS = 3;
    int EVENTS = 20;
    //#endif
    /** Entries in each menu except the inventory. */
    int MENU_ITEMS = 15;
    int INVENTORY = 20;
    /** Characters in a player's name. */
    int NAME_MIN = 3;
    int NAME_MAX = 12;
    /** Characters in the name of a record store, as MIDP allows. */
    int RECORD_NAME = 32;
}

/** Positions and sizes on the screen, in pixels. */
interface Layout {
    //#if 1.1.3-nokia
    //# int WIDTH = 128;
    //# int HEIGHT = 128;
    //# /** The row of menu icons at the top; the step is from one to the next. */
    //# int MENUS_X = 1;
    //# int MENUS_Y = 0;
    //# int MENUS_STEP = 21;
    //# int MENU_ICON = 21;
    //# /** The message bar, which covers the icons. */
    //# int BAR_X = 0;
    //# int BAR_Y = 0;
    //# int BAR_WIDTH = WIDTH;
    //# int BAR_HEIGHT = 22;
    //# /** Middle of the message, and the top of it if it has one line or two. */
    //# int MESSAGE_X = 64;
    //# int MESSAGE_Y = 7;
    //# int MESSAGE_Y2 = 1;
    //# /** The picture of the room. */
    //# int SCENE_X = 24;
    //# int SCENE_Y = 24;
    //# int SCENE_WIDTH = 80;
    //# int SCENE_HEIGHT = 46;
    //# /** The title that is there during the introduction. */
    //# int TITLE_Y = 42;
    //# /** Everything below that. */
    //# int LOWER_Y = 73;
    //# int LOWER_HEIGHT = 44;
    //# /** Open menus: that of an object, on the left if a second one is open, and the others. */
    //# int ACTIONS_X = 1;
    //# int MENU_Y = 23;
    //# int ITEMS_Y = 23;
    //# int MENU_ROW = 10;
    //# /** The most that are visible of an open menu. */
    //# int MENU_ROWS = 10;
    //# /** Added to the position of a text in a menu. */
    //# int FONT_X = 0;
    //# int FONT_Y = 0;
    //# /** The long text at the bottom, the line below it, and what is in that line. */
    //# int TEXT_X = 1;
    //# int TEXT_Y = 75;
    //# int TEXT_WIDTH = 128;
    //# int LINE = 10;
    //# int CAPTION_Y = 119;
    //# int MENU_X = 98;
    //# int ARROWS_X = 61;
    //# int ARROWS_Y = 118;
    //# /** Texts of the last screen and the loading screen. */
    //# int QUIT_Y = 99;
    //# int LOADING_Y = 103;
    //#elif 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //#if 1.1.5-176x182
    //# int WIDTH = 176;
    //# int HEIGHT = 182;
    //# int SCENE_X = 1;
    //# int MENUS_X = 7;
    //# int TEXT_WIDTH = 174;
    //# /** The most characters in a line. */
    //# int LINE_LENGTH = 38;
    //# /** The label of the key for the menu, on the same line as the caption. */
    //# int MENU_X = 153;
    //# /** Middle of the message. */
    //# int MESSAGE_X = 89;
    //# /** The part below the message bar. */
    //# int LOWER_HEIGHT = 51;
    //# /** The most that are visible of an open menu. */
    //# int MENU_ROWS = 7;
    //# /** The long text at the bottom, the line below it, and what is in that line. */
    //# int TEXT_Y = 133;
    //# int CAPTION_Y = 175;
    //# int ARROWS_X = 122;
    //# int ARROWS_Y = 174;
    //# int FACE_Y = 174;
    //# /** Texts of the last screen and the loading screen. */
    //# int QUIT_Y = 136;
    //# int LOADING_Y = 136;
    //#elif 1.1.8-128x128 1.1.3-128x128
    //# int WIDTH = 128;
    //# int HEIGHT = 127;
    //# int SCENE_X = 9;
    //# int MENUS_X = 0;
    //# int TEXT_WIDTH = 127;
    //# /** The most characters in a line. */
    //# int LINE_LENGTH = 28;
    //# /** The label of the key for the menu, on the same line as the caption. */
    //# int MENU_X = 105;
    //# /** Middle of the message. */
    //# int MESSAGE_X = 64;
    //# /** The part below the message bar. */
    //# int LOWER_HEIGHT = 52;
    //# /** The most that are visible of an open menu. */
    //# int MENU_ROWS = 7;
    //# /** The long text at the bottom, the line below it, and what is in that line. */
    //# int TEXT_Y = 77;
    //# int CAPTION_Y = 120;
    //# int ARROWS_X = 91;
    //# int ARROWS_Y = 120;
    //# int FACE_Y = 119;
    //# /** Texts of the last screen and the loading screen. */
    //# int QUIT_Y = 96;
    //# int LOADING_Y = 96;
    //#elif 1.1.3-132x176
    //# int WIDTH = 132;
    //# int HEIGHT = 176;
    //# int SCENE_X = 11;
    //# int MENUS_X = 2;
    //# int TEXT_WIDTH = 131;
    //# /** The most characters in a line. */
    //# int LINE_LENGTH = 29;
    //# /** The label of the key for the menu, on the same line as the caption. */
    //# int MENU_X = 109;
    //# /** Middle of the message. */
    //# int MESSAGE_X = 66;
    //# /** The part below the message bar. */
    //# int LOWER_HEIGHT = 101;
    //# /** The most that are visible of an open menu. */
    //# int MENU_ROWS = 14;
    //# /** The long text at the bottom, the line below it, and what is in that line. */
    //# int TEXT_Y = 77;
    //# int CAPTION_Y = 169;
    //# int ARROWS_X = 91;
    //# int ARROWS_Y = 168;
    //# int FACE_Y = 168;
    //# /** Texts of the last screen and the loading screen. */
    //# int QUIT_Y = 120;
    //# int LOADING_Y = 120;
    //#else
    //# int WIDTH = 128;
    //# int HEIGHT = 160;
    //# int SCENE_X = 9;
    //# int MENUS_X = 0;
    //# int TEXT_WIDTH = 127;
    //# /** The most characters in a line. */
    //# int LINE_LENGTH = 28;
    //# /** The label of the key for the menu, on the same line as the caption. */
    //# int MENU_X = 105;
    //# /** Middle of the message. */
    //# int MESSAGE_X = 63;
    //# /** The part below the message bar. */
    //# int LOWER_HEIGHT = 85;
    //# /** The most that are visible of an open menu. */
    //# int MENU_ROWS = 11;
    //# /** The long text at the bottom, the line below it, and what is in that line. */
    //# int TEXT_Y = 78;
    //# int CAPTION_Y = 153;
    //# int ARROWS_X = 88;
    //# int ARROWS_Y = 152;
    //# int FACE_Y = 152;
    //# /** Texts of the last screen and the loading screen. */
    //# int QUIT_Y = 110;
    //# int LOADING_Y = 110;
    //#endif
    //#if 1.1.5-176x182
    //# /** The picture of the room. */
    //# int SCENE_Y = 1;
    //# int SCENE_WIDTH = 174;
    //# int SCENE_HEIGHT = 100;
    //# /** The titles that are there during the introduction. */
    //# int TITLE_Y = 44;
    //# int SUBTITLE_Y = 54;
    //# /** The row of menu icons; the step is from one to the next. */
    //# int MENUS_Y = 103;
    //# int MENUS_STEP = 27;
    //# int MENU_ICON = 26;
    //# /** The message bar, which covers the icons. */
    //# int BAR_X = 7;
    //# int BAR_Y = 103;
    //# int BAR_WIDTH = 162;
    //# int BAR_HEIGHT = 27;
    //# /** The top of the message if it has one line or two. */
    //# int MESSAGE_Y = 112;
    //# int MESSAGE_Y2 = 103;
    //# /** Everything below that. */
    //# int LOWER_Y = 131;
    //# /** Open menus: that of an object, on the left if a second one is open, and the others. */
    //# int ACTIONS_X = 1;
    //# int MENU_Y = 131;
    //# int ITEMS_Y = 131;
    //# int MENU_ROW = 7;
    //# /** Added to the position of a text in a menu. */
    //# int FONT_X = -1;
    //# int FONT_Y = 0;
    //# /** The long text at the bottom. */
    //# int TEXT_X = 1;
    //# int LINE = 8;
    //# /** Lines of the message, and their width. */
    //# int MESSAGE_LINES = 3;
    //# int MESSAGE_WIDTH = 160;
    //# /** Where a word that is too long for a line is split. */
    //# int HYPHEN_AT = 34;
    //# /** Lines of the last screen. */
    //# int QUIT_LINES = 5;
    //# /** The box and the top of the text that is up while a room is loaded. */
    //# int LOADING_ROOM_X = 64;
    //# int LOADING_ROOM_Y = 6;
    //# /** The image with the menus and everything around them. */
    //# int FRAME_Y = 102;
    //#else
    //# /** The picture of the room. */
    //# int SCENE_Y = 2;
    //# int SCENE_WIDTH = 110;
    //# int SCENE_HEIGHT = 50;
    //# /** The titles that are there during the introduction. */
    //# int TITLE_Y = 20;
    //# int SUBTITLE_Y = 30;
    //# /** The row of menu icons; the step is from one to the next. */
    //# int MENUS_Y = 53;
    //# int MENUS_STEP = 21;
    //# int MENU_ICON = 21;
    //# /** The message bar, which covers the icons. */
    //# int BAR_X = 0;
    //# int BAR_Y = 53;
    //# int BAR_WIDTH = WIDTH;
    //# int BAR_HEIGHT = 22;
    //# /** The top of the message if it has one line or two. */
    //# int MESSAGE_Y = 60;
    //# int MESSAGE_Y2 = 56;
    //# /** Everything below that. */
    //# int LOWER_Y = 75;
    //# /** Open menus: that of an object, on the left if a second one is open, and the others. */
    //# int ACTIONS_X = 0;
    //# int MENU_Y = 76;
    //# int ITEMS_Y = 76;
    //# int MENU_ROW = 7;
    //# /** Added to the position of a text in a menu. */
    //# int FONT_X = -1;
    //# int FONT_Y = 0;
    //# /** The long text at the bottom. */
    //# int TEXT_X = 0;
    //# int LINE = 8;
    //# /** Lines of the message, and their width. */
    //# int MESSAGE_LINES = 2;
    //# int MESSAGE_WIDTH = BAR_WIDTH - 1;
    //# /** Where a word that is too long for a line is split. */
    //# int HYPHEN_AT = 20;
    //# /** Lines of the last screen. */
    //# int QUIT_LINES = 4;
    //# /** The box and the top of the text that is up while a room is loaded. */
    //# int LOADING_ROOM_X = 40;
    //# int LOADING_ROOM_Y = 7;
    //# /** The image with the menus and everything around them. */
    //# int FRAME_Y = 0;
    //#endif
    //#elif 1.1.8 1.3.1
    //# int WIDTH = 176;
    //# int HEIGHT = 208;
    //# /** The picture of the room. */
    //# int SCENE_X = 1;
    //# int SCENE_Y = 1;
    //# int SCENE_WIDTH = 174;
    //# int SCENE_HEIGHT = 100;
    //# /** The titles that are there during the introduction. */
    //# int TITLE_Y = 44;
    //# int SUBTITLE_Y = 58;
    //# /** The row of menu icons; the step is from one to the next. */
    //# int MENUS_X = 7;
    //# int MENUS_Y = 105;
    //# int MENUS_STEP = 27;
    //# int MENU_ICON = 26;
    //# /** The message bar, which covers the icons. */
    //# int BAR_X = 7;
    //# int BAR_Y = 103;
    //# int BAR_WIDTH = 162;
    //# int BAR_HEIGHT = 30;
    //# /** Middle of the message, and the top of it if it has one line or two. */
    //# int MESSAGE_X = 89;
    //# int MESSAGE_Y = 113;
    //# int MESSAGE_Y2 = 107;
    //# /** Everything below that. */
    //# int LOWER_Y = 133;
    //# int LOWER_HEIGHT = 76;
    //# /** The question whether to continue or overwrite the saved game. */
    //# int QUESTION_Y = 74;
    //# int QUESTION_HEIGHT = 92;
    //# /** Open menus: that of an object, on the left if a second one is open, and the others. */
    //# int ACTIONS_X = 3;
    //# int MENU_Y = 136;
    //# int ITEMS_Y = 133;
    //# int MENU_ROW = 12;
    //# int MENU_ROWS = 6;
    //# /** The long text at the bottom. */
    //# int TEXT_X = 3;
    //# int TEXT_Y = 139;
    //# int TEXT_WIDTH = 171;
    //# int LINE = 13;
    //# int CAPTION_Y = 195;
    //# int ARROWS_X = 122;
    //# int ARROWS_Y = 194;
    //# /** Texts of the last screen and the loading screen. */
    //# int QUIT_Y = 140;
    //# int LOADING_Y = 142;
    //#else
    int WIDTH = 240;
    int HEIGHT = 320;
    /** The picture of the room. */
    int SCENE_X = 33;
    int SCENE_Y = 25;
    int SCENE_WIDTH = 174;
    int SCENE_HEIGHT = 100;
    /** The titles that are there during the introduction. */
    int TITLE_Y = 65;
    int SUBTITLE_Y = 80;
    /** The row of menu icons; the step is from one to the next. */
    int MENUS_X = 9;
    int MENUS_Y = 143;
    int MENUS_STEP = 37;
    int MENU_ICON = 37;
    /** The message bar, which covers the icons. */
    int BAR_X = 10;
    int BAR_Y = 143;
    int BAR_WIDTH = 220;
    int BAR_HEIGHT = 37;
    /** Middle of the message, and the top of it if it has one line or two. */
    int MESSAGE_X = 121;
    int MESSAGE_Y = 156;
    int MESSAGE_Y2 = 148;
    /** Everything below that. */
    int LOWER_Y = 180;
    int LOWER_HEIGHT = 140;
    /** Open menus: that of an object, on the left if a second one is open, and the others. */
    int ACTIONS_X = 10;
    int MENU_Y = 178;
    int ITEMS_Y = 178;
    int MENU_ROW = 12;
    int MENU_ROWS = 11;
    /** The long text at the bottom. */
    int TEXT_X = 10;
    int TEXT_Y = 188;
    int TEXT_WIDTH = 221;
    int LINE = 13;
    int CAPTION_Y = 307;
    int ARROWS_X = 185;
    /** Texts of the last screen and the loading screen. */
    int QUIT_Y = 250;
    int LOADING_Y = 250;
    //#endif
}

interface Color {
    int BLACK = 0;
    int WHITE = 0xFFFFFF;
    //#if 1.1.3-nokia
    //# int MESSAGE_BAR = 0x505050;
    //# int MENU = 0x252525;
    //# int SELECTED = 0x508050;
    //# /** The chosen action, while the menu of targets is open. */
    //# int CHOSEN = 0x808080;
    //# /** Behind the long text. */
    //# int LOWER = 0x252525;
    //# /** Behind the questions about the saved game. */
    //# int QUESTION = 0x252525;
    //#elif 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //#if 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182
    //# int MESSAGE_BAR = 0x303030;
    //# int MENU = 0x303030;
    //#else
    //# int MESSAGE_BAR = 0x505050;
    //# int MENU = 0x505050;
    //#endif
    //# int SELECTED = 0x308030;
    //# /** Behind the long text. */
    //# int LOWER = 0x202020;
    //# /** Behind the questions about the saved game. */
    //# int QUESTION = 0x606060;
    //#else
    int MESSAGE_BAR = 0x504040;
    int MENU = 0x352525;
    int SELECTED = 0x206020;
    int DISABLED = 0x606060;
    //#endif
}

/** Values of DeserterMidlet.nameBoxResult. */
interface NameBox {
    int OPEN = 0;
    int OK = 1;
    int SAVE = 2;
    int CANCEL = 3;
}

/** Layout of res.raw; see DeserterMidlet.openResource. */
interface Archive {
    /** The length of the rest of the file. */
    int HEADER = 4;
    int ENTRY = 10;
}

/** The start of a sprite file; see AnimatedSprite.load. */
interface SpriteFile {
    /** Not checked by version 1.7.3. */
    int VERSION = 0x21524110;
    int TYPE = 4096;
}

/** What AnimatedSprite.load reads for each image, three numbers in a row. */
interface ImageInfo {
    int ID = 0;
    int FRAME_WIDTH = 1;
    int FRAME_HEIGHT = 2;
    int SIZE = 3;
}

/** Values of AnimatedSprite.scale, which is 8.8 fixed point. */
interface Scale {
    int FULL = 256;
}
