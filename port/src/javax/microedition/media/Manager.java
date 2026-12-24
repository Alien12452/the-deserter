package javax.microedition.media;

import java.io.IOException;
import java.io.InputStream;

import port.AmrDecoder;
import port.ClipPlayer;
import port.MidiPlayer;

public final class Manager {
    private Manager() {
    }

    /** The game has one MIDI file, and the rest is AMR. */
    public static Player createPlayer(InputStream stream, String type) throws IOException, MediaException {
        byte[] data = stream.readAllBytes();
        return switch (type) {
            case "audio/midi" -> new MidiPlayer(data);
            case "audio/amr" -> new ClipPlayer(AmrDecoder.decode(data), AmrDecoder.FORMAT);
            default -> throw new MediaException("Unsupported type " + type);
        };
    }
}
