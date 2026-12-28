package com.nokia.mid.ui;

/** The part of the Nokia UI API that the Nokia build of 1.1.3 needs to compile. */
public interface DirectGraphics {
    int TYPE_USHORT_4444_ARGB = 4444;

    void drawPixels(short[] pixels, boolean transparency, int offset, int scanlength, int x, int y,
            int width, int height, int manipulation, int format);
}
