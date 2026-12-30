package port;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.jar.JarFile;

import javax.microedition.midlet.MIDlet;

/**
 * A version of the game that the port can play. Each has its own code, which the Makefile
 * puts in games/(name)/ of the port, together with the hashes of the original files.
 */
public record Version(String name, int width, int height) {
    private static final List<Version> ALL = List.of(
            new Version("1.7.3", 240, 320),
            new Version("1.3.1", 176, 208),
            new Version("1.1.8", 176, 208));

    /** The version of a copy of the game, or null if the port does not have it. */
    static Version of(JarFile jar) throws IOException {
        for (Version version : ALL) {
            if (version.matches(jar)) {
                return version;
            }
        }
        return null;
    }

    /**
     * Several versions share a number, so go by the files. Copies in different languages can have
     * the same code, and the code only depends on the data in res.raw, so either is enough.
     */
    private boolean matches(JarFile jar) throws IOException {
        boolean sameCode = true;
        for (String line : new String(read("SHA256SUMS"), StandardCharsets.UTF_8).lines().toList()) {
            String[] parts = line.split(" [ *]", 2);
            if (parts[1].equals("res.raw") && isSame(jar, parts[1], parts[0])) {
                return true;
            }
            if (parts[1].endsWith(".class")) {
                sameCode &= isSame(jar, parts[1], parts[0]);
            }
        }
        return sameCode;
    }

    private static boolean isSame(JarFile jar, String name, String hash) throws IOException {
        if (jar.getJarEntry(name) == null) {
            return false;
        }
        try (InputStream in = jar.getInputStream(jar.getJarEntry(name))) {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(in.readAllBytes());
            return HexFormat.of().formatHex(digest).equals(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    /** A file from the folder of this version in the port. */
    private byte[] read(String file) throws IOException {
        try (InputStream in = Version.class.getResourceAsStream("/games/" + name + "/" + file)) {
            if (in == null) {
                throw new IOException("The port has no " + file + " for version " + name);
            }
            return in.readAllBytes();
        }
    }

    MIDlet createGame() throws ReflectiveOperationException {
        return (MIDlet) new GameLoader().loadClass("DeserterMidlet").getConstructor().newInstance();
    }

    /** The classes have the same names in every version, so only those of this one are loaded. */
    private final class GameLoader extends ClassLoader {
        GameLoader() {
            super(Version.class.getClassLoader());
        }

        @Override
        protected Class<?> findClass(String className) throws ClassNotFoundException {
            try {
                byte[] code = read(className.replace('.', '/') + ".class");
                return defineClass(className, code, 0, code.length);
            } catch (IOException e) {
                throw new ClassNotFoundException(className, e);
            }
        }
    }
}
