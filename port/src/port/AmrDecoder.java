package port;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import javax.microedition.media.MediaException;
import javax.sound.sampled.AudioFormat;

/** Turns the sound effects into plain samples with ffmpeg, once, and keeps the result. */
public final class AmrDecoder {
    public static final AudioFormat FORMAT = new AudioFormat(44100, 16, 1, true, false);

    private static boolean warned;

    private AmrDecoder() {
    }

    public static synchronized byte[] decode(byte[] amr) throws MediaException {
        try {
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(amr), 0, 8);
            Path file = DataFolder.resolve("sounds").resolve(hash + ".pcm");
            if (Files.exists(file)) {
                return Files.readAllBytes(file);
            }
            byte[] samples = convert(amr);
            DataFolder.write(file, samples);
            return samples;
        } catch (IOException e) {
            if (!warned) {
                warned = true;
                System.err.println("No sound effects; is ffmpeg installed? " + e.getMessage());
            }
            throw new MediaException("Cannot decode AMR", e);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private static byte[] convert(byte[] amr) throws IOException {
        Process process = new ProcessBuilder("ffmpeg", "-v", "error", "-f", "amr", "-i", "pipe:0",
                "-f", "s16le", "-ac", "1", "-ar", "44100", "pipe:1")
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        // The files are only about a kilobyte, so this cannot block before the output is read
        try (OutputStream out = process.getOutputStream()) {
            out.write(amr);
        }
        byte[] samples = process.getInputStream().readAllBytes();
        try {
            if (process.waitFor() != 0 || samples.length == 0) {
                throw new IOException("ffmpeg failed");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
        return samples;
    }
}
