package javax.microedition.midlet;

import port.Resources;

public abstract class MIDlet {
    protected MIDlet() {
    }

    public abstract void startApp();

    public abstract void pauseApp();

    public abstract void destroyApp(boolean unconditional);

    /** The game calls this when it is done, after saving its settings. */
    public final void notifyDestroyed() {
        System.exit(0);
    }

    public final void notifyPaused() {
    }

    public final String getAppProperty(String name) {
        return Resources.property(name);
    }
}
