package javax.microedition.lcdui;

/** A piece of text in a form, the only kind of item the game has. */
class StringItem extends Item {
    final String text;

    StringItem(String text) {
        this.text = text;
    }
}
