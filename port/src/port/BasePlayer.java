package port;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.microedition.media.Control;
import javax.microedition.media.MediaException;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;
import javax.microedition.media.control.VolumeControl;

/**
 * The states, loops and events of a player. Listeners are always called without the lock,
 * since the game stops and closes players from there. A stop is reported before stop()
 * returns; otherwise it could arrive after the game has started the same sound again.
 */
abstract class BasePlayer implements Player, VolumeControl {
    /** Ends of sounds are handled here, not on a thread of the sound system that must not wait. */
    static final ExecutorService EVENTS = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "sound-events");
        thread.setDaemon(true);
        return thread;
    });

    private final List<PlayerListener> listeners = new CopyOnWriteArrayList<>();
    private int state = REALIZED;
    private int loops = 1;
    private int loopsLeft;
    /** Counts starts, to recognize the end of a playback that was stopped already. */
    private int playback;

    /** Play from the current position, and call ended with the number when it is over. */
    abstract void begin(int playback) throws MediaException;

    abstract void halt();

    abstract void rewind();

    abstract void release();

    private void notify(String event) {
        for (PlayerListener listener : listeners) {
            listener.playerUpdate(this, event, null);
        }
    }

    final void ended(int finished) {
        EVENTS.execute(() -> {
            synchronized (this) {
                if (state != STARTED || finished != playback) {
                    return;
                }
                rewind();
                if (loops == -1 || --loopsLeft > 0) {
                    try {
                        begin(++playback);
                    } catch (MediaException e) {
                        state = PREFETCHED;
                    }
                } else {
                    state = PREFETCHED;
                }
            }
            // MIDP reports this after every loop, and the game counts them
            notify(PlayerListener.END_OF_MEDIA);
        });
    }

    @Override
    public synchronized void prefetch() throws MediaException {
        checkOpen();
        if (state < PREFETCHED) {
            state = PREFETCHED;
        }
    }

    @Override
    public void start() throws MediaException {
        synchronized (this) {
            checkOpen();
            if (state == STARTED) {
                return;
            }
            loopsLeft = loops;
            begin(++playback);
            state = STARTED;
        }
        notify(PlayerListener.STARTED);
    }

    @Override
    public void stop() {
        synchronized (this) {
            if (state != STARTED) {
                return;
            }
            state = PREFETCHED;
            halt();
        }
        notify(PlayerListener.STOPPED);
    }

    @Override
    public void deallocate() {
        stop();
        synchronized (this) {
            if (state == PREFETCHED) {
                state = REALIZED;
            }
        }
    }

    @Override
    public void close() {
        synchronized (this) {
            if (state == CLOSED) {
                return;
            }
            if (state == STARTED) {
                halt();
            }
            state = CLOSED;
            release();
        }
        notify(PlayerListener.CLOSED);
    }

    /** The game only ever goes back to the start. */
    @Override
    public synchronized long setMediaTime(long now) throws MediaException {
        checkOpen();
        if (now != 0) {
            throw new MediaException("Can only go back to the start");
        }
        rewind();
        return 0;
    }

    private void checkOpen() throws MediaException {
        if (state == CLOSED) {
            throw new MediaException("Closed");
        }
    }

    @Override
    public synchronized int getState() {
        return state;
    }

    @Override
    public synchronized void setLoopCount(int count) {
        if (count == 0) {
            throw new IllegalArgumentException("Loop count is 0");
        }
        loops = count;
    }

    @Override
    public void addPlayerListener(PlayerListener listener) {
        listeners.add(listener);
    }

    @Override
    public Control getControl(String type) {
        return type.equals("VolumeControl") ? this : null;
    }
}
