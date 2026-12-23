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
import javax.microedition.midlet.MIDlet;
import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreException;

/**
 * The application: lifecycle, localized strings, high scores, saved settings
 * and access to the resource archive.
 */
public class DeserterMidlet extends MIDlet implements CommandListener {
    public String unusedText = null;
    public String playerName;
    static final int MAX_SCORES = 5;
    public int scoreCount;
    public String[] scoreNames;
    public int[] scoreValues;
    private String scoreStore;
    private String settingsStore;
    protected Display display;
    boolean saveFailed;
    protected Command quitCommand;
    private Hashtable settings = new Hashtable();
    protected String[] strings = new String[0];
    public boolean soundOn;
    public boolean vibrationOn;
    public boolean backlightOn;
    public boolean musicOn;
    static String archiveName;
    static int resourceSize;
    static int resourceType;
    static byte[] archive;
    static long startTime;
    public Command saveCommand;
    public Command okCommand;
    public Command cancelCommand;
    TextBox nameBox;
    /** 0 while the name box is open, then 1 = OK, 2 = save, 3 = cancel. */
    private int nameBoxResult;
    GameScreen screen;
    boolean askForSound;
    private List soundList;
    private boolean soundAnswered = true;

    static {
        System.gc();
        startTime = System.currentTimeMillis();
    }

    public DeserterMidlet() {
    }

    public void clearScores() {
        playerName = "";
        scoreNames = new String[MAX_SCORES];
        scoreValues = new int[MAX_SCORES];
        scoreCount = 0;
    }

    int findRank(int score) {
        int i = 0;
        while (i < scoreCount && score <= scoreValues[i]) {
            i++;
        }
        return i;
    }

    public int submitScore(int score) {
        if (findRank(score) < MAX_SCORES) {
            enterScore(score);
        }
        return 3;
    }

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
        if (name.length() > 12) {
            name = name.substring(0, 12);
        }
        return name;
    }

    public boolean insertScore(int score, String name) {
        int rank = findRank(score);
        if (rank == MAX_SCORES) {
            return false;
        }
        if (scoreCount < MAX_SCORES) {
            scoreCount++;
        }
        for (int i = scoreCount - 1; i > rank; i--) {
            scoreNames[i] = scoreNames[i - 1];
            scoreValues[i] = scoreValues[i - 1];
        }
        scoreValues[rank] = score;
        scoreNames[rank] = name;
        return true;
    }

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

    public static final String resourceName(int id, String extension) {
        return "/_" + Integer.toHexString(id).toUpperCase() + "." + extension;
    }

    /** Load the string table, using the first language that the locale starts with. */
    public void readStrings(String file, String locale) throws IOException {
        DataInputStream in = new DataInputStream(getClass().getResourceAsStream(file));
        int languages = in.readInt();
        int i = 0;
        int offset;
        int position = 4;
        String language;
        do {
            language = in.readUTF();
            offset = in.readInt();
            position += 4 + language.length() + 2;
            i++;
        } while (i < languages && !locale.startsWith(language));
        in.skip(offset - position);
        int count = in.readInt();
        int highest = in.readInt();
        int id;
        if (highest > strings.length - 1) {
            String[] old = strings;
            strings = new String[highest + 1];
            System.arraycopy(old, 0, strings, 0, old.length);
        }
        for (i = 0; i < count; i++) {
            id = in.readInt();
            strings[id] = in.readUTF();
        }
    }

    void loadStrings() {
        String localeName;
        if ((localeName = System.getProperty("microedition.locale")) == null) {
            localeName = "";
        }
        localeName = localeName.toLowerCase();
        try {
            readStrings("/sr_" + localeName + ".ini", localeName);
            return;
        } catch (Exception e) {
        }
        if (localeName.length() > 2) {
            try {
                readStrings("/sr_" + localeName.substring(0, 2) + ".ini", localeName);
                return;
            } catch (Exception e) {
            }
        }
        try {
            readStrings("/sr.ini", localeName);
        } catch (Exception e) {
        }
    }

    public String getString(int id) {
        if (strings.length == 0) {
            loadStrings();
        }
        return strings[id];
    }

    public void init() {
        loadStrings();
        scoreStore = "RSHS7";
        settingsStore = "RSAD8";
        openArchive("/res.raw");
        if (scoreNames == null) {
            loadSaved();
        }
    }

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
    public void putSetting(String key, String value) {
        putSetting(key, value, true);
    }

    public String getSetting(String key) {
        return (String) settings.get(key);
    }

    // Removed from the shipped class as unused. Only its descriptor and its use
    // of new String(byte[]) are known, from the constant pool.
    byte[] loadTrimmed(int id) {
        return new String(loadResource(id)).trim().getBytes();
    }

    public byte[] loadRecord(String name) {
        if (name.length() > 32) {
            name = name.substring(0, 32);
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

    public void saveRecord(String name, byte[] data) {
        if (name.length() > 32) {
            name = name.substring(0, 32);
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

    /**
     * True once a time-limited copy has run out. String 98 holds the limit in
     * days; without it the game never expires.
     */
    protected boolean isExpired() {
        String limit = getString(98);
        if (limit == null) {
            return false;
        }
        int days;
        try {
            days = Integer.parseInt(limit);
        } catch (Exception e) {
            return true;
        }
        String name = "TS";
        long now = System.currentTimeMillis();
        long last = now;
        long elapsed = 0;
        DataInputStream in = openRecord(name);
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
        saveRecord(name, bytes.toByteArray());
        return last > now || elapsed > 24L * 60 * 60 * 1000 * days;
    }

    /** Show an error form and return false if the game cannot start. */
    protected boolean checkStart() {
        display = Display.getDisplay(this);
        String error = null;
        if (isExpired()) {
            error = getString(99);
        } else if (saveFailed) {
            error = getString(26);
        }
        quitCommand = new Command(getString(9), Command.CANCEL, 10);
        if (error != null) {
            if (!(display.getCurrent() instanceof Form)) {
                Form form = new Form(getString(14));
                form.append(error);
                form.setCommandListener(this);
                form.addCommand(quitCommand);
                display.setCurrent(form);
            }
            return false;
        }
        return true;
    }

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
    static int length(int id) {
        try {
            return "".getClass().getResourceAsStream("/_" + Integer.toHexString(id)).available();
        } catch (Exception e) {
            return 0;
        }
    }

    public int getResourceType() {
        return resourceType;
    }

    public static void openArchive(String name) {
        closeArchive();
        archiveName = name;
        archive = readSizedFile(name, name);
    }

    public static void closeArchive() {
        archive = null;
        System.gc();
    }

    /**
     * Open a resource. The archive starts with an entry count, then 10 bytes per
     * entry: id, type, offset and size.
     */
    public static InputStream openResource(int id) {
        try {
            DataInputStream in;
            if (archive != null) {
                in = new DataInputStream(new ByteArrayInputStream(archive));
            } else {
                in = new DataInputStream(archiveName.getClass().getResourceAsStream(archiveName));
                in.skip(4);
            }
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
            in.skip((count - i) * 10 + offset);
            resourceSize = size;
            resourceType = type;
            return in;
        } catch (Exception e) {
            return null;
        }
    }

    public static synchronized byte[] loadResource(int id) {
        try {
            if (archive != null) {
                int count = archive[0] & 0xFF;
                int entryId;
                int offset;
                int size;
                int type;
                int i = 0;
                int position = 1;
                do {
                    entryId = archive[position] & 0xFF;
                    type = archive[position + 1] & 0xFF;
                    offset = (archive[position + 2] & 0xFF) << 24 | (archive[position + 3] & 0xFF) << 16
                            | (archive[position + 4] & 0xFF) << 8 | archive[position + 5] & 0xFF;
                    size = (archive[position + 6] & 0xFF) << 24 | (archive[position + 7] & 0xFF) << 16
                            | (archive[position + 8] & 0xFF) << 8 | archive[position + 9] & 0xFF;
                    i++;
                    position += 10;
                } while (i < count && id != entryId);
                if (id != entryId) {
                    return null;
                }
                resourceType = type;
                byte[] data = new byte[size];
                position += (count - i) * 10 + offset;
                System.arraycopy(archive, position, data, 0, size);
                return data;
            }
            DataInputStream in = (DataInputStream) openResource(id);
            byte[] data = new byte[resourceSize];
            in.readFully(data);
            in.close();
            return data;
        } catch (Exception e) {
            return null;
        }
    }

    protected void createNameBox() {
        nameBox = new TextBox(getString(18), playerName, 12, 0);
        saveCommand = new Command(getString(21), Command.OK, 0);
        nameBox.addCommand(saveCommand);
        cancelCommand = new Command(getString(22), Command.BACK, 0);
        nameBox.addCommand(cancelCommand);
        nameBox.setCommandListener(this);
        clearScores();
    }

    /** Ask for the player's name and wait; false if it was cancelled. */
    public boolean askName(Alert alert) {
        nameBoxResult = 0;
        nameBox.setString(playerName != null ? playerName : "");
        Display display = Display.getDisplay(this);
        if (alert != null) {
            display.setCurrent(alert, nameBox);
        } else {
            show(nameBox);
        }
        try {
            while (nameBoxResult == 0) {
                Thread.sleep(250);
            }
        } catch (Exception e) {
            return false;
        }
        return nameBoxResult < 3;
    }

    public void processCommand(Command command, Displayable displayable) {
        if (command == okCommand || command == saveCommand) {
            playerName = limitName(nameBox.getString());
            if (playerName.length() < 3) {
                show(new Alert(getString(1), getString(23), null, null));
            } else if (command == saveCommand) {
                nameBoxResult = 2;
            } else {
                nameBoxResult = 1;
            }
        } else if (command == cancelCommand) {
            nameBoxResult = 3;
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

    public void startApp() {
        if (screen != null) {
            screen.showNotify();
            return;
        }
        init();
        askForSound = true;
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

    private void askForSound() {
        if (musicOn || soundOn) {
            soundList = new List(getString(3), List.IMPLICIT, new String[] {getString(7), getString(8)}, null);
            soundList.setCommandListener(this);
            soundAnswered = false;
            display.setCurrent(soundList);
        } else {
            screen.start();
        }
    }

    public void commandAction(Command command, Displayable displayable) {
        processCommand(command, displayable);
        if (!soundAnswered) {
            soundAnswered = true;
            boolean on = soundList.isSelected(0);
            soundList = null;
            if (!on) {
                boolean[] flags = screen.getSettings();
                int i = 0;
                flags[i++] = false;
                flags[i] = false;
                screen.setSettings(flags);
            }
            screen.start();
        }
    }

    public void pauseApp() {
        if (screen != null) {
            screen.hideNotify();
        }
        notifyPaused();
    }

    public void destroyApp(boolean unconditional) {
        screen.stop();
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
