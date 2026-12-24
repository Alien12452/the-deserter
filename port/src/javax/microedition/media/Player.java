package javax.microedition.media;

public interface Player {
    int CLOSED = 0;
    int UNREALIZED = 100;
    int REALIZED = 200;
    int PREFETCHED = 300;
    int STARTED = 400;

    void prefetch() throws MediaException;

    void start() throws MediaException;

    void stop() throws MediaException;

    void deallocate();

    void close();

    long setMediaTime(long now) throws MediaException;

    int getState();

    /** How often to play; -1 is forever. */
    void setLoopCount(int count);

    void addPlayerListener(PlayerListener listener);

    Control getControl(String type);
}
