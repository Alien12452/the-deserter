package port;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** The files in the player's copy of the game. */
public final class Resources {
    private static JarFile jar;
    private static Version version;

    private Resources() {
    }

    /** Open a copy of the game, or throw if it is something else. */
    public static void use(Path file) throws IOException {
        JarFile opened = new JarFile(file.toFile());
        for (String name : new String[] {"res.raw", "sr.ini"}) {
            if (opened.getEntry(name) == null) {
                opened.close();
                throw new IOException("This is not the game: it has no " + name);
            }
        }
        Version found = Version.of(opened);
        if (found == null) {
            opened.close();
            throw new IOException("The port does not support this version of the game; see its README");
        }
        jar = opened;
        version = found;
    }

    /** The version of the game that is open. */
    public static Version version() {
        return version;
    }

    /** What the game gets instead of Class.getResourceAsStream; see tools/AdaptGame.java. */
    public static InputStream open(Class<?> ignored, String name) {
        return open(name);
    }

    /** Null if there is no such file. */
    public static InputStream open(String name) {
        try {
            JarEntry entry = jar.getJarEntry(name.startsWith("/") ? name.substring(1) : name);
            if (entry == null) {
                return null;
            }
            try (InputStream in = jar.getInputStream(entry)) {
                return new ByteArrayInputStream(in.readAllBytes());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Saved games are kept apart, since all copies use the same names for them. */
    public static String savesFolder() {
        // This was the first version in the port, when there was only one folder
        if (version.name().equals("1.7.3")) {
            return "saves";
        }
        // The texts start with the number of languages, which is 1, and then their names
        try (DataInputStream in = new DataInputStream(open("sr.ini"))) {
            in.readInt();
            return "saves-" + version.name() + "-" + in.readUTF().replaceAll("[^A-Za-z_]", "");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** An entry of the manifest, or null. */
    public static String property(String name) {
        try {
            return jar.getManifest() == null ? null : jar.getManifest().getMainAttributes().getValue(name);
        } catch (IOException e) {
            return null;
        }
    }

    static Iterable<String> names() {
        return jar.stream().map(JarEntry::getName).toList();
    }
}
