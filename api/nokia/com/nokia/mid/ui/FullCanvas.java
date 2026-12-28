package com.nokia.mid.ui;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;

/** The part of the Nokia UI API that the Nokia build of 1.1.3 needs to compile. */
public abstract class FullCanvas extends Canvas {
    protected FullCanvas() {
    }

    // GameScreen refers to these as methods of FullCanvas, not of Displayable
    public native void addCommand(Command command);

    public native void setCommandListener(CommandListener listener);
}
