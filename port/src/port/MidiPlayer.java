package port;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import javax.microedition.media.MediaException;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Sequence;
import javax.sound.midi.Sequencer;
import javax.sound.midi.Synthesizer;
import javax.sound.midi.SysexMessage;

/** Plays the music with Java's own synthesizer. All players share it, since only one plays at a time. */
public final class MidiPlayer extends BasePlayer {
    private static final int END_OF_TRACK = 0x2F;

    private static Sequencer sequencer;
    private static Synthesizer synthesizer;
    /** The player whose music is in the sequencer. */
    private static MidiPlayer owner;

    private final Sequence sequence;
    private int current;
    private int level = 100;

    public MidiPlayer(byte[] data) throws MediaException {
        try {
            sequence = MidiSystem.getSequence(new ByteArrayInputStream(data));
        } catch (InvalidMidiDataException | IOException e) {
            throw new MediaException("Not a MIDI file", e);
        }
    }

    /** Open the synthesizer. This takes a moment, so Main does it early. */
    static void warmUp() throws MediaException {
        synchronized (MidiPlayer.class) {
            if (sequencer != null) {
                return;
            }
            try {
                Synthesizer newSynthesizer = MidiSystem.getSynthesizer();
                newSynthesizer.open();
                Sequencer newSequencer = MidiSystem.getSequencer(false);
                newSequencer.open();
                newSequencer.getTransmitter().setReceiver(newSynthesizer.getReceiver());
                newSequencer.addMetaEventListener(message -> {
                    if (message.getType() == END_OF_TRACK) {
                        // On another thread, since a player may be holding the lock just now
                        EVENTS.execute(MidiPlayer::endOfTrack);
                    }
                });
                synthesizer = newSynthesizer;
                sequencer = newSequencer;
            } catch (MidiUnavailableException e) {
                throw new MediaException("No MIDI output", e);
            }
        }
    }

    private static void endOfTrack() {
        MidiPlayer player;
        int playback;
        synchronized (MidiPlayer.class) {
            // It is running again if something else was started meanwhile
            if (owner == null || sequencer.isRunning() && sequencer.getTickPosition() < sequencer.getTickLength()) {
                return;
            }
            player = owner;
            playback = player.current;
        }
        player.ended(playback);
    }

    @Override
    void begin(int playback) throws MediaException {
        warmUp();
        synchronized (MidiPlayer.class) {
            try {
                if (owner != this) {
                    sequencer.stop();
                    sequencer.setSequence(sequence);
                    owner = this;
                }
                current = playback;
                sendLevel();
                sequencer.start();
            } catch (InvalidMidiDataException e) {
                throw new MediaException("Cannot play this", e);
            }
        }
    }

    @Override
    void halt() {
        synchronized (MidiPlayer.class) {
            if (owner == this) {
                sequencer.stop();
            }
        }
    }

    @Override
    void rewind() {
        synchronized (MidiPlayer.class) {
            if (owner == this) {
                sequencer.stop();
                sequencer.setTickPosition(0);
            }
        }
    }

    @Override
    void release() {
        synchronized (MidiPlayer.class) {
            if (owner == this) {
                owner = null;
            }
        }
    }

    @Override
    public int setLevel(int level) {
        synchronized (MidiPlayer.class) {
            this.level = level;
            if (owner == this) {
                try {
                    sendLevel();
                } catch (InvalidMidiDataException | MediaException e) {
                    // It stays as loud as it was
                }
            }
        }
        return level;
    }

    /** The master volume of the synthesizer, as a universal system message. */
    private void sendLevel() throws InvalidMidiDataException, MediaException {
        int value = level * 0x3FFF / 100;
        byte[] message = {(byte) 0xF0, 0x7F, 0x7F, 4, 1, (byte) (value & 0x7F), (byte) (value >> 7), (byte) 0xF7};
        try {
            synthesizer.getReceiver().send(new SysexMessage(message, message.length), -1);
        } catch (MidiUnavailableException e) {
            throw new MediaException("No MIDI output", e);
        }
    }
}
