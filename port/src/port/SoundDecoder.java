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

/**
 * Turns the sound effects into plain samples with ffmpeg, once, and keeps the result.
 * Java cannot play AMR, nor the compressed kind of WAV that the game has.
 */
public final class SoundDecoder {
    public static final AudioFormat FORMAT = new AudioFormat(44100, 16, 1, true, false);

    private static boolean warned;

    private SoundDecoder() {
    }

    /** The format is "amr" or "wav". */
    public static synchronized byte[] decode(byte[] sound, String format) throws MediaException {
        try {
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(sound), 0, 8);
            Path file = DataFolder.resolve("sounds").resolve(hash + ".pcm");
            if (Files.exists(file)) {
                return Files.readAllBytes(file);
            }
            byte[] samples = convert(sound, format);
            DataFolder.write(file, samples);
            return samples;
        } catch (IOException e) {
            if (!warned) {
                warned = true;
                System.err.println("No sound effects; is ffmpeg installed? " + e.getMessage());
            }
            throw new MediaException("Cannot decode a sound effect", e);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private static byte[] convert(byte[] sound, String format) throws IOException {
        Process process = new ProcessBuilder("ffmpeg", "-v", "error", "-f", format, "-i", "pipe:0",
                "-f", "s16le", "-ac", "1", "-ar", "44100", "pipe:1")
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        // The files are only a few kilobytes, so this cannot block before the output is read
        try (OutputStream out = process.getOutputStream()) {
            out.write(sound);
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
