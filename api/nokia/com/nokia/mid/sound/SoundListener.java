package com.nokia.mid.sound;

/** The part of the Nokia UI API that the Nokia build of 1.1.3 needs to compile. */
public interface SoundListener {
    void soundStateChanged(Sound sound, int event);
}
