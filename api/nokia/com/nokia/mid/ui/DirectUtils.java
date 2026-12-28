package com.nokia.mid.ui;

import javax.microedition.lcdui.Graphics;

/** The part of the Nokia UI API that the Nokia build of 1.1.3 needs to compile. */
public class DirectUtils {
    public static native DirectGraphics getDirectGraphics(Graphics g);
}
