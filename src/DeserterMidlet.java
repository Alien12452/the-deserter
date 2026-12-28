import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.Hashtable;

import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.List;
import javax.microedition.lcdui.TextBox;
import javax.microedition.lcdui.TextField;
import javax.microedition.midlet.MIDlet;
import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreException;

/**
 * The application: lifecycle, localized strings, high scores, saved settings
 * and access to the resource archive.
 *
 * startApp creates the GameScreen, which then runs the game and comes back here for
 * texts, resources and saving.
 *
 * As in GameScreen, some code is odd because it has to compile to the original bytes.
 * Constants.java has the names for the numbers used here.
 */
public class DeserterMidlet extends MIDlet implements CommandListener {
    //#if 1.1.5
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/08/30 14:17h)";
    //#elif 1.1.3-132x176
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/08/23 15:59h)";
    //#elif 1.1.3-nokia
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/08/23 16:03h)";
    //#elif 1.1.5-176x182
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/08/26 17:34h)";
    //#elif 1.1.3-128x128
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/08/23 16:25h)";
    //#elif 1.1.8-128x128
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/08/26 15:01h)";
    //#elif 1.1.8
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/08/26 15:17h)";
    //#elif 1.3.1
    //# /** Shown by GameScreen.initMenus. */
    //# public static final String BUILD = "\n(2004/10/12 19:00h)";
    //#endif
    /** Nothing uses this. */
    public String unusedText = null;

    // High scores, best first
    public String playerName;
    static final int MAX_SCORES = 5;
    public int scoreCount;
    public String[] scoreNames;
    public int[] scoreValues;

    // Names of the record stores
    private String scoreStore;
    private String settingsStore;

    protected Display display;
    /** The last attempt to save something failed. */
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# boolean saveFailed = false;
    //#else
    boolean saveFailed;
    //#endif
    protected Command quitCommand;
    private Hashtable settings = new Hashtable();
    //#if 1.1.3-nokia
    //# private Alert message;
    //#endif
    /** All texts by number; see Text. */
    protected String[] strings = new String[0];

    // The current settings; GameScreen.setOption changes these
    public boolean soundOn;
    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
    //# /** Removed from the shipped class as unused; the name is a guess. */
    //# boolean mayVibrate;
    //#elif 1.3.1
    //# /** Removed from the shipped class with canVibrate, which is all that used it. */
    //# boolean mayVibrate;
    //#endif
    public boolean vibrationOn;
    public boolean backlightOn;
    public boolean musicOn;

    // The resource archive; openResource and loadResource set the size and type
    static String archiveName;
    static int resourceSize;
    static int resourceType;
    /** The archive without its header, or null if it could not be loaded. */
    static byte[] archive;
    /** Set when the class is loaded, but nothing uses it. */
    static long startTime;

    // The box for the name of the player
    public Command saveCommand;
    /** Never created in this version. */
    public Command okCommand;
    public Command cancelCommand;
    TextBox nameBox;
    /** One of NameBox; askName waits for it to change. */
    private int nameBoxResult;

    GameScreen screen;
    /** Ask whether to play sound before the game starts. */
    boolean askForSound;
    /** The question, with the answers on and off. */
    private List soundList;
    private boolean soundAnswered = true;

    // Fields that were removed from the shipped class as unused. The names that RetroGuard gave
    // show that there were at least 35 in all, or 36 in the build of 1.1.3 for 128x128 pixels; the
    // rest is a guess.
    boolean unknown1;
    boolean unknown2;
    //#if 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.7.3
    boolean unknown3;
    //#endif
    //#if 1.7.3
    boolean unknown4;
    //#endif

    static {
        System.gc();
        startTime = System.currentTimeMillis();
    }

    public DeserterMidlet() {
    }

    // ---- High scores ----

    public void clearScores() {
        playerName = "";
        scoreNames = new String[MAX_SCORES];
        scoreValues = new int[MAX_SCORES];
        scoreCount = 0;
    }

    /** The place of a new score, from 0; it goes below equal ones. */
    int findRank(int score) {
        int i = 0;
        while (i < scoreCount && score <= scoreValues[i]) {
            i++;
        }
        return i;
    }

    /** Enter a score if it is good enough; returns the state to go to. */
    public int submitScore(int score) {
        if (findRank(score) < MAX_SCORES) {
            enterScore(score);
        }
        return GameScreen.STATE_SCORES;
    }

    /** Ask for the name and save the score. False if the player cancelled. */
    public boolean enterScore(int score) {
        if (!askName(null)) {
            return false;
        }
        insertScore(score, playerName);
        saveScores(packScores());
        return true;
    }

    /** Hook for commands this class does not handle. */
    public void handleCommand(Command command, Displayable displayable) {
    }

    public String limitName(String name) {
        if (name.length() > Limit.NAME_MAX) {
            name = name.substring(0, Limit.NAME_MAX);
        }
        return name;
    }

    /** Add a score and move the lower ones down. False if it is too low. */
    public boolean insertScore(int score, String newName) { // the match needs another name than "name" here
        int rank = findRank(score);
        if (rank == MAX_SCORES) {
            return false;
        }
        if (scoreCount < MAX_SCORES) {
            scoreCount++;
        }
        for (int place = scoreCount - 1; place > rank; place--) { // and another than "i" here
            scoreNames[place] = scoreNames[place - 1];
            scoreValues[place] = scoreValues[place - 1];
        }
        scoreValues[rank] = score;
        scoreNames[rank] = newName;
        return true;
    }

    /** The reverse of packScores. */
    public void readScores(DataInputStream in) {
        try {
            if (in != null) {
                scoreCount = in.readInt();
                for (int i = 0; i < scoreCount; i++) {
                    scoreNames[i] = in.readUTF();
                    scoreValues[i] = in.readInt();
                }
                playerName = in.readUTF();
            }
        } catch (Exception e) {
            clearScores();
        }
    }

    /** The scores as they are saved: a count, names and scores, then the last name entered. */
    public byte[] packScores() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(scoreCount);
            for (int i = 0; i < scoreCount; i++) {
                out.writeUTF(scoreNames[i]);
                out.writeInt(scoreValues[i]);
            }
            out.writeUTF(playerName != null ? playerName : "");
            return bytes.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    // ---- Texts ----

    //#if 1.7.3
    /** File name of a resource that is not in the archive, such as /_C0.mid. */
    public static final String resourceName(int id, String extension) {
        return "/_" + Integer.toHexString(id).toUpperCase() + "." + extension;
    }
    //#endif

    /**
     * Load the texts. The file starts with a count of languages, then the name of each
     * and where its texts are. This picks the first language that the locale starts
     * with, or else the last one. Its texts follow a count and the highest id.
     */
    public void readStrings(String file, String locale) throws IOException {
        DataInputStream in = new DataInputStream(getClass().getResourceAsStream(file));
        int languages = in.readInt();
        //#if 1.7.3
        int index = 0;
        int offset;
        int position = 4;
        String language;
        do {
            language = in.readUTF();
            offset = in.readInt();
            // How much has been read: the offset, and the string with its length
            position += 4 + language.length() + 2;
            index++;
        } while (index < languages && !locale.startsWith(language));
        in.skip(offset - position);
        //#elif 1.3.1
        //# int i = 0;
        //# int offset;
        //# int place = 4;
        //# String language;
        //# do {
        //#     language = in.readUTF();
        //#     offset = in.readInt();
        //#     // How much has been read: the offset, and the string with its length
        //#     place += 4 + language.length() + 2;
        //#     i++;
        //# } while (i < languages && !locale.startsWith(language));
        //# in.skip(offset - place);
        //#else
        //# int i = 0;
        //# int offset;
        //# int place = 4;
        //# String name;
        //# do {
        //#     name = in.readUTF();
        //#     offset = in.readInt();
        //#     // How much has been read: the offset, and the string with its length
        //#     place += 4 + name.length() + 2;
        //#     i++;
        //# } while (i < languages && !locale.startsWith(name));
        //# in.skip(offset - place);
        //#endif
        int count = in.readInt();
        int highest = in.readInt();
        int id;
        if (highest > strings.length - 1) {
            String[] old = strings;
            strings = new String[highest + 1];
            System.arraycopy(old, 0, strings, 0, old.length);
        }
        //#if 1.7.3
        for (index = 0; index < count; index++) {
        //#else
        //# for (i = 0; i < count; i++) {
        //#endif
            id = in.readInt();
            strings[id] = in.readUTF();
        }
    }

    /** Try the full locale, then only its language, then the file without a locale. */
    void loadStrings() {
        String localeName;
        if ((localeName = System.getProperty("microedition.locale")) == null) {
            localeName = "";
        }
        //#if 1.3.1 1.7.3
        localeName = localeName.toLowerCase();
        //#endif
        try {
            readStrings("/sr_" + localeName + ".ini", localeName);
            return;
        } catch (Exception e) {
        }
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
        //# int end = localeName.indexOf("_");
        //# if (end != -1) {
        //#     try {
        //#         readStrings("/sr_" + localeName.substring(0, end) + ".ini", localeName);
        //#else
        if (localeName.length() > 2) {
            try {
                readStrings("/sr_" + localeName.substring(0, 2) + ".ini", localeName);
        //#endif
                return;
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
            //# } catch (Exception e2) { // the match needs one more name here
            //#else
            } catch (Exception e) {
            //#endif
            }
        }
        try {
            readStrings("/sr.ini", localeName);
        } catch (Exception e) {
        }
    }

    //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
    //# public String getString(int number) {
    //#     if (strings.length == 0) {
    //#         loadStrings();
    //#     }
    //#     return strings[number];
    //# }
    //#else
    public String getString(int id) {
        if (strings.length == 0) {
            loadStrings();
        }
        return strings[id];
    }
    //#endif

    /** Load texts, resources and saved data. */
    public void init() {
        loadStrings();
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
        //# scoreStore = getString(Text.TITLE) + "RSHS7";
        //# settingsStore = getString(Text.TITLE) + "RSAD8";
        //#else
        scoreStore = "RSHS7";
        settingsStore = "RSAD8";
        //#endif
        openArchive("/res.raw");
        if (scoreNames == null) {
            loadSaved();
        }
    }

    // ---- Settings and saved data ----

    /** Change a setting, or remove it if the value is null. */
    public void putSetting(String key, String value, boolean save) {
        if (value == null) {
            settings.remove(key);
        } else {
            settings.put(key, value);
        }
        if (save) {
            saveSettings();
        }
    }

    // Removed from the shipped class as unused. The constant pool shows that
    // something removed called the method above.
    public void putSetting(String key, boolean on) {
        putSetting(key, on ? "1" : "0", true);
    }

    public String getSetting(String key) {
        return (String) settings.get(key);
    }

    // Removed from the shipped class as unused. Only its descriptor and its use
    // of new String(byte[]) are known, from the constant pool.
    byte[] loadTrimmed(int id) {
        return new String(loadResource(id)).trim().getBytes();
    }

    /** The first record of a store, or null. */
    public byte[] loadRecord(String name) {
        if (name.length() > Limit.RECORD_NAME) {
            name = name.substring(0, Limit.RECORD_NAME);
        }
        try {
            RecordStore store = null;
            store = RecordStore.openRecordStore(name, false);
            RecordEnumeration records = store.enumerateRecords(null, null, false);
            if (records.hasNextElement()) {
                byte[] data = records.nextRecord();
                store.closeRecordStore();
                return data;
            }
            store.closeRecordStore();
        } catch (Exception e) {
        }
        return null;
    }

    public DataInputStream openRecord(String name) {
        byte[] data = loadRecord(name);
        if (data != null) {
            return new DataInputStream(new ByteArrayInputStream(data));
        }
        return null;
    }

    protected void loadSaved() {
        createNameBox();
        readScores(openRecord(scoreStore));
        DataInputStream in;
        try {
            in = openRecord(settingsStore);
            if (in != null) {
                int count = in.readInt();
                for (int i = 0; i < count; i++) {
                    settings.put(in.readUTF(), in.readUTF());
                }
            }
        } catch (Exception e) {
        }
    }

    public void saveScores(byte[] data) {
        saveRecord(scoreStore, data);
    }

    /** Replace the record of a store. The old one is deleted last, so it is not lost if this fails. */
    public void saveRecord(String name, byte[] data) {
        if (name.length() > Limit.RECORD_NAME) {
            name = name.substring(0, Limit.RECORD_NAME);
        }
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(name, true);
            int oldId = -1;
            if (store.getNumRecords() > 0) {
                RecordEnumeration records = store.enumerateRecords(null, null, false);
                oldId = records.nextRecordId();
                records.destroy();
            }
            store.addRecord(data, 0, data.length);
            if (oldId != -1) {
                store.deleteRecord(oldId);
            }
            store.closeRecordStore();
            saveFailed = false;
        } catch (Exception e) {
            saveFailed = true;
            try {
                if (store != null) {
                    store.closeRecordStore();
                }
            } catch (RecordStoreException e2) {
            }
        }
    }

    /** A count, then all names and values. */
    public void saveSettings() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(settings.size());
            if (!settings.isEmpty()) {
                Enumeration names = settings.keys();
                Enumeration values = settings.elements();
                while (names.hasMoreElements()) {
                    out.writeUTF((String) names.nextElement());
                    out.writeUTF((String) values.nextElement());
                }
            }
            saveRecord(settingsStore, bytes.toByteArray());
        } catch (Exception e) {
        }
    }

    //#if 1.1.3-nokia
    //# /** Show an error for a minute. Only GameScreen.paint uses this. */
    //# public void showAlert(String text) {
    //#     message = new Alert(getString(Text.ERROR_TITLE), text, null, null);
    //#     message.setTimeout(60000);
    //#     show(message);
    //# }
    //#elif 1.3.1
    //# // Removed from the shipped class as unused. The constant pool shows that
    //# // something removed showed an alert with a text.
    //# public void showAlert(String text) {
    //#     show(new Alert(getString(Text.ERROR), text, null, null));
    //# }
    //#endif

    // ---- Checks at the start ----

    /**
     * True once a time-limited copy has run out. String 98 holds the limit in
     * days; without it the game never expires.
     */
    protected boolean isExpired() {
        String limit = getString(Text.TIME_LIMIT);
        if (limit == null) {
            return false;
        }
        int days;
        try {
            days = Integer.parseInt(limit);
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8 1.3.1
        //# } catch (NumberFormatException e) {
        //#else
        } catch (Exception e) {
        //#endif
            return true;
        }
        // This store has the time of the last start, and the total time since the first
        //#if 1.3.1 1.7.3
        String name = "TS";
        //#endif
        long now = System.currentTimeMillis();
        long last = now;
        long elapsed = 0;
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
        //# DataInputStream in = openRecord(getString(Text.TITLE) + "TS");
        //#else
        DataInputStream in = openRecord(name);
        //#endif
        try {
            if (in != null) {
                last = in.readLong();
                elapsed = in.readLong();
            }
        } catch (Exception e) {
            last = now;
        }
        elapsed += Math.max(0, now - last);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeLong(now);
            out.writeLong(elapsed);
        } catch (Exception e) {
        }
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
        //# saveRecord(getString(Text.TITLE) + "TS", bytes.toByteArray());
        //#else
        saveRecord(name, bytes.toByteArray());
        //#endif
        // Also expired if the clock was set back
        return last > now || elapsed > 24L * 60 * 60 * 1000 * days;
    }

    /** Show an error form and return false if the game cannot start. */
    protected boolean checkStart() {
        display = Display.getDisplay(this);
        String error = null;
        if (isExpired()) {
            error = getString(Text.EXPIRED);
        } else if (saveFailed) {
            error = getString(Text.NO_MEMORY);
        }
        quitCommand = new Command(getString(Text.QUIT), Command.CANCEL, 10);
        if (error != null) {
            if (!(display.getCurrent() instanceof Form)) {
                Form form = new Form(getString(Text.ERROR));
                form.append(error);
                form.setCommandListener(this);
                form.addCommand(quitCommand);
                display.setCurrent(form);
            }
            return false;
        }
        return true;
    }

    //#if 1.3.1
    //# // Removed from the shipped class as unused. It used a flag that was removed with it; the
    //# // names are guesses.
    //# public boolean canVibrate() {
    //#     return mayVibrate;
    //# }
    //#endif

    // ---- Resources ----

    /** Read a whole file of unknown length. */
    public static byte[] readFile(String name) {
        try {
            DataInputStream in = new DataInputStream(name.getClass().getResourceAsStream(name));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            int c;
            while ((c = in.read()) != -1) {
                bytes.write(c);
            }
            in.close();
            return bytes.toByteArray();
        } catch (Throwable e) {
            return null;
        }
    }

    /** Read a file that starts with its own length. */
    public static byte[] readSizedFile(Object owner, String name) {
        try {
            DataInputStream in = new DataInputStream(owner.getClass().getResourceAsStream(name));
            int size = in.readInt();
            System.gc();
            byte[] data = new byte[size];
            in.readFully(data);
            in.close();
            return data;
        } catch (Throwable e) {
            return null;
        }
    }

    // Removed from the shipped class as unused. Known from the constant pool: the
    // name "length" and a call on some class that is not used anywhere else.
    //#if 1.7.3
    // The pool also suggests a type that only a removed method had; this one's second argument is a guess.
    static int length(int id, boolean on) {
    //#else
    //# static int length(int id) {
    //#endif
        try {
            return "".getClass().getResourceAsStream("/_" + Integer.toHexString(id)).available();
        } catch (Exception e) {
            return 0;
        }
    }

    /** Type of the last resource. From 3 on they are sounds, but all are 0 in this version. */
    public int getResourceType() {
        return resourceType;
    }

    //#if 1.1.3-nokia
    //# /** The archive stays in the jar; see openResource. */
    //#else
    /** Load the whole archive into memory, if there is enough of it. */
    //#endif
    public static void openArchive(String name) {
        closeArchive();
        archiveName = name;
        //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
        archive = readSizedFile(name, name);
        //#endif
    }

    public static void closeArchive() {
        archive = null;
        System.gc();
    }

    /**
     * Open a resource. The archive starts with a count of entries in one byte. Each
     * entry has an id and a type of one byte, then an offset and a size of four. The
     * offsets count from the end of the last entry.
     */
    public static InputStream openResource(int id) {
        try {
            DataInputStream in;
            //#if 1.1.3-nokia
            //# in = new DataInputStream(archiveName.getClass().getResourceAsStream(archiveName));
            //# in.skip(Archive.HEADER);
            //#else
            if (archive != null) {
                in = new DataInputStream(new ByteArrayInputStream(archive));
            } else {
                in = new DataInputStream(archiveName.getClass().getResourceAsStream(archiveName));
                in.skip(Archive.HEADER);
            }
            //#endif
            int count = in.read() & 0xFF;
            int entryId;
            int offset;
            int size;
            int type;
            int i = 0;
            do {
                entryId = in.readByte() & 0xFF;
                type = in.readByte() & 0xFF;
                offset = in.readInt();
                size = in.readInt();
                i++;
            } while (i < count && id != entryId);
            if (id != entryId) {
                return null;
            }
            // Skip the other entries
            in.skip((count - i) * Archive.ENTRY + offset);
            resourceSize = size;
            resourceType = type;
            return in;
        } catch (Exception e) {
            return null;
        }
    }

    //#if 1.1.3-nokia
    //# /** Read a resource, or return null. */
    //#else
    /** Read a resource, or return null. This does the same as openResource, but straight from memory. */
    //#endif
    public static synchronized byte[] loadResource(int id) {
        try {
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
            if (archive != null) {
                int count = archive[0] & 0xFF;
                int entryId;
                int offset;
                int size;
                int type;
                int i = 0;
                int position = 1;
                do {
                    // The fields are read byte by byte, the highest first
                    entryId = archive[position] & 0xFF;
                    type = archive[position + 1] & 0xFF;
                    offset = (archive[position + 2] & 0xFF) << 24 | (archive[position + 3] & 0xFF) << 16
                            | (archive[position + 4] & 0xFF) << 8 | archive[position + 5] & 0xFF;
                    size = (archive[position + 6] & 0xFF) << 24 | (archive[position + 7] & 0xFF) << 16
                            | (archive[position + 8] & 0xFF) << 8 | archive[position + 9] & 0xFF;
                    i++;
                    position += Archive.ENTRY;
                } while (i < count && id != entryId);
                if (id != entryId) {
                    return null;
                }
                resourceType = type;
                byte[] data = new byte[size];
                position += (count - i) * Archive.ENTRY + offset;
                System.arraycopy(archive, position, data, 0, size);
                return data;
            }
            //#endif
            DataInputStream in = (DataInputStream) openResource(id);
            byte[] data = new byte[resourceSize];
            in.readFully(data);
            in.close();
            return data;
        } catch (Exception e) {
            return null;
        }
    }

    // ---- Name of the player ----

    protected void createNameBox() {
        nameBox = new TextBox(getString(Text.ENTER_NAME), playerName, Limit.NAME_MAX, TextField.ANY);
        saveCommand = new Command(getString(Text.SAVE), Command.OK, 0);
        nameBox.addCommand(saveCommand);
        cancelCommand = new Command(getString(Text.CANCEL), Command.BACK, 0);
        nameBox.addCommand(cancelCommand);
        nameBox.setCommandListener(this);
        clearScores();
    }

    /** Ask for the player's name and wait; false if it was cancelled. */
    public boolean askName(Alert alert) {
        nameBoxResult = NameBox.OPEN;
        nameBox.setString(playerName != null ? playerName : "");
        Display display = Display.getDisplay(this);
        if (alert != null) {
            display.setCurrent(alert, nameBox);
        } else {
            show(nameBox);
        }
        try {
            while (nameBoxResult == NameBox.OPEN) {
                Thread.sleep(250);
            }
        } catch (Exception e) {
            return false;
        }
        return nameBoxResult < NameBox.CANCEL;
    }

    /** Handle the commands of the name box and the error form. */
    public void processCommand(Command command, Displayable displayable) {
        if (command == okCommand || command == saveCommand) {
            playerName = limitName(nameBox.getString());
            if (playerName.length() < Limit.NAME_MIN) {
                show(new Alert(getString(Text.HIGHSCORES), getString(Text.NAME_TOO_SHORT), null, null));
            } else if (command == saveCommand) {
                nameBoxResult = NameBox.SAVE;
            } else {
                nameBoxResult = NameBox.OK;
            }
        } else if (command == cancelCommand) {
            nameBoxResult = NameBox.CANCEL;
        } else if (command == quitCommand) {
            try {
                destroyApp(true);
                notifyDestroyed();
            } catch (Exception e) {
            }
        } else {
            handleCommand(command, displayable);
        }
    }

    // ---- Start, pause and end ----

    /** Called by the phone to start the game, and again to resume it after a pause. */
    public void startApp() {
        if (screen != null) {
            screen.showNotify();
            return;
        }
        init();
        //#if 1.1.5-176x182 1.1.3-nokia
        //# askForSound = false;
        //#else
        askForSound = true;
        //#endif
        try {
            screen = createScreen();
        } catch (Exception e) {
            return;
        }
        if (!checkStart()) {
            return;
        }
        screen.loadSettings();
        if (askForSound) {
            askForSound();
        } else {
            screen.start();
        }
    }

    //#if 1.1.3-nokia
    //# /** This version never asks whether to play sound. */
    //# private void askForSound() {
    //#     screen.start();
    //# }
    //#else
    /** Ask whether to play sound, unless it is off already. commandAction gets the answer. */
    private void askForSound() {
        if (musicOn || soundOn) {
            soundList = new List(getString(Text.SOUND_EFFECTS), List.IMPLICIT,
                    new String[] {getString(Text.ON), getString(Text.OFF)}, null);
            soundList.setCommandListener(this);
            soundAnswered = false;
            display.setCurrent(soundList);
        } else {
            screen.start();
        }
    }
    //#endif

    public void commandAction(Command command, Displayable displayable) {
        processCommand(command, displayable);
        if (!soundAnswered) {
            soundAnswered = true;
            boolean on = soundList.isSelected(0);
            soundList = null;
            if (!on) {
                // The first two settings are sound and music; see GameScreen.createSettings
                boolean[] flags = screen.getSettings();
                int i = 0;
                //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.8 1.3.1 1.7.3
                flags[i++] = false;
                //#endif
                //#if 1.7.3
                flags[i] = false;
                //#endif
                screen.setSettings(flags);
            }
            screen.start();
        }
    }

    public void pauseApp() {
        if (screen != null) {
            //#if 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.5-176x182 1.1.3-nokia 1.1.8
            //# screen.stop();
            //#else
            screen.hideNotify();
            //#endif
        }
        notifyPaused();
    }

    public void destroyApp(boolean unconditional) {
        screen.stop();
        // This saves the settings
        screen.set();
        notifyDestroyed();
    }

    public void show(Displayable displayable) {
        if (screen != null) {
            screen.show(displayable);
        }
    }

    public GameScreen createScreen() throws IOException {
        return new GameScreen(this);
    }
}
