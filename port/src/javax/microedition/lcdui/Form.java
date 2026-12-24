package javax.microedition.lcdui;

import java.util.ArrayList;

import port.View;

public class Form extends TextPage {
    private final ArrayList<Item> items = new ArrayList<>();

    public Form(String title) {
        super(title);
    }

    public int append(String text) {
        return append(new StringItem(text));
    }

    public synchronized int append(Item item) {
        items.add(item);
        View.refresh();
        return items.size() - 1;
    }

    public synchronized Item get(int index) {
        return items.get(index);
    }

    public synchronized void delete(int index) {
        items.remove(index);
        View.refresh();
    }

    @Override
    synchronized String text() {
        StringBuilder text = new StringBuilder();
        for (Item item : items) {
            text.append(((StringItem) item).text);
        }
        return text.toString();
    }
}
