package port;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Where saved games and converted sounds go: ~/.local/share/deserter, unless XDG_DATA_HOME says otherwise. */
public final class DataFolder {
    private static final Path ROOT = find();

    private DataFolder() {
    }

    private static Path find() {
        String override = System.getProperty("deserter.data");
        if (override != null) {
            return Path.of(override);
        }
        String base = System.getenv("XDG_DATA_HOME");
        if (base != null && Path.of(base).isAbsolute()) {
            return Path.of(base, "deserter");
        }
        return Path.of(System.getProperty("user.home"), ".local", "share", "deserter");
    }

    public static Path resolve(String name) {
        return ROOT.resolve(name);
    }

    /** Replace a file in one go, so that a crash cannot leave half of it. */
    public static void write(Path file, byte[] data) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "new", ".tmp");
        try {
            Files.write(temporary, data);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
