package javax.microedition.media.control;

import javax.microedition.media.Control;

public interface VolumeControl extends Control {
    /** From 0 to 100. */
    int setLevel(int level);
}
