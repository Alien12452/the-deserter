package port;

import javax.microedition.media.MediaException;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;

/** Plays samples; used for the sound effects. */
public final class ClipPlayer extends BasePlayer {
    private final Clip clip;
    private volatile int current;

    public ClipPlayer(byte[] samples, AudioFormat format) throws MediaException {
        try {
            clip = AudioSystem.getClip();
            clip.open(format, samples, 0, samples.length);
        } catch (LineUnavailableException | IllegalArgumentException e) {
            throw new MediaException("No sound output", e);
        }
        clip.addLineListener(event -> {
            // This also comes after halt, but then ended does nothing
            if (event.getType() == LineEvent.Type.STOP) {
                ended(current);
            }
        });
    }

    @Override
    void begin(int playback) {
        current = playback;
        clip.start();
    }

    @Override
    void halt() {
        clip.stop();
    }

    @Override
    void rewind() {
        clip.setFramePosition(0);
    }

    @Override
    void release() {
        clip.close();
    }

    @Override
    public int setLevel(int level) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            double decibels = level == 0 ? gain.getMinimum() : 20 * Math.log10(level / 100.0);
            gain.setValue((float) Math.max(gain.getMinimum(), decibels));
        }
        return level;
    }
}
