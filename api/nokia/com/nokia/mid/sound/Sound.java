package com.nokia.mid.sound;

/** The part of the Nokia UI API that the Nokia build of 1.1.3 needs to compile. */
public class Sound {
    public static final int FORMAT_TONE = 1;
    public static final int FORMAT_WAV = 5;
    public static final int SOUND_PLAYING = 0;
    public static final int SOUND_STOPPED = 1;
    public static final int SOUND_UNINITIALIZED = 3;

    public Sound(byte[] data, int type) {
    }

    public native void init(byte[] data, int type);

    public native void play(int loop);

    public native void stop();

    public native void resume();

    public native void release();

    public native int getState();

    public native void setGain(int gain);

    public native void setSoundListener(SoundListener listener);
}
