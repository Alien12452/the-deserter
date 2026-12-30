package javax.microedition.media;

import java.io.IOException;
import java.io.InputStream;

import port.ClipPlayer;
import port.MidiPlayer;
import port.SoundDecoder;

public final class Manager {
    private Manager() {
    }

    /** The game has one MIDI file, and the rest is AMR or WAV, depending on the version. */
    public static Player createPlayer(InputStream stream, String type) throws IOException, MediaException {
        byte[] data = stream.readAllBytes();
        return switch (type) {
            case "audio/midi" -> new MidiPlayer(data);
            case "audio/amr" -> new ClipPlayer(SoundDecoder.decode(data, "amr"), SoundDecoder.FORMAT);
            case "audio/x-wav" -> new ClipPlayer(SoundDecoder.decode(data, "wav"), SoundDecoder.FORMAT);
            default -> throw new MediaException("Unsupported type " + type);
        };
    }
}
