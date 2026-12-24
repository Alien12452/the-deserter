package port;

import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;
import javax.microedition.media.MediaException;
import javax.microedition.midlet.MIDlet;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Starts the game in a window: java -jar deserter-port.jar [jar of the game] */
public final class Main {
    private static final String TITLE = "The X-Files: The Deserter";

    /** Where the window was before it went to full screen. */
    private static Rectangle windowBounds;

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        if (!openGame(args)) {
            return;
        }
        ImageIO.setUseCache(false);
        Thread warmUp = new Thread(Main::prepareSounds, "prepare-sounds");
        warmUp.setDaemon(true);
        warmUp.start();
        MIDlet midlet = createGame();
        SwingUtilities.invokeAndWait(() -> openWindow(midlet));
        EventLoop.post(midlet::startApp);
    }

    /** The game is in the unnamed package, which other packages cannot refer to by name. */
    static MIDlet createGame() throws ReflectiveOperationException {
        return (MIDlet) Class.forName("DeserterMidlet").getConstructor().newInstance();
    }

    // ---- The player's copy of the game ----

    /** Use the jar from the command line, else the last one, else ask. False if the player cancelled. */
    private static boolean openGame(String[] args) throws IOException {
        Path remembered = DataFolder.resolve("game.txt");
        if (args.length > 0) {
            try {
                use(Path.of(args[0]), remembered);
                return true;
            } catch (IOException e) {
                System.err.println("Cannot open " + args[0] + ": " + e.getMessage());
                System.exit(1);
            }
        }
        if (Files.exists(remembered)) {
            try {
                Resources.use(Path.of(Files.readString(remembered)));
                return true;
            } catch (IOException e) {
                // It was moved or deleted, so ask again
            }
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose the jar of " + TITLE + " 1.7.3");
        chooser.setFileFilter(new FileNameExtensionFilter("Java games (*.jar)", "jar"));
        while (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            try {
                use(chooser.getSelectedFile().toPath(), remembered);
                return true;
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), TITLE, JOptionPane.ERROR_MESSAGE);
            }
        }
        return false;
    }

    private static void use(Path jar, Path remembered) throws IOException {
        Resources.use(jar);
        DataFolder.write(remembered, jar.toAbsolutePath().toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Do the slow parts while the title is on the screen. */
    private static void prepareSounds() {
        try {
            MidiPlayer.warmUp();
        } catch (MediaException e) {
            System.err.println("No music: " + e.getMessage());
        }
        for (String name : Resources.names()) {
            if (name.endsWith(".amr")) {
                try (InputStream in = Resources.open(name)) {
                    AmrDecoder.decode(in.readAllBytes());
                } catch (IOException | MediaException e) {
                    return;
                }
            }
        }
    }

    // ---- The window ----

    private static void openWindow(MIDlet midlet) {
        JFrame frame = new JFrame(TITLE);
        int height = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height;
        // As large as fits, with some room for the title bar
        View view = new View(Math.max(1, Math.min(3, (height - 60) / View.HEIGHT)));
        frame.add(view);
        frame.pack();
        frame.setLocationRelativeTo(null);
        try (InputStream icon = Resources.open("/icon.png")) {
            if (icon != null) {
                frame.setIconImage(ImageIO.read(icon));
            }
        } catch (IOException e) {
            // It works without
        }
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                close(midlet);
            }
        });
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_F11) {
                toggleFullScreen(frame, view);
                return true;
            }
            return false;
        });
        frame.setVisible(true);
        view.requestFocusInWindow();
    }

    /** Let the game save its settings; it exits by itself after that, but do not rely on it. */
    private static void close(MIDlet midlet) {
        EventLoop.post(() -> midlet.destroyApp(true));
        Thread fallback = new Thread(() -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                // Exit now
            }
            Runtime.getRuntime().halt(0);
        }, "exit");
        fallback.setDaemon(true);
        fallback.start();
    }

    private static void toggleFullScreen(JFrame frame, View view) {
        GraphicsDevice device = frame.getGraphicsConfiguration().getDevice();
        boolean on = device.getFullScreenWindow() != frame;
        if (on) {
            windowBounds = frame.getBounds();
        } else {
            device.setFullScreenWindow(null);
        }
        // The title bar can only be changed while the window is closed
        frame.dispose();
        frame.setUndecorated(on);
        if (on) {
            device.setFullScreenWindow(frame);
        } else {
            frame.setExtendedState(JFrame.NORMAL);
            frame.setBounds(windowBounds);
        }
        frame.setVisible(true);
        view.requestFocusInWindow();
    }
}
