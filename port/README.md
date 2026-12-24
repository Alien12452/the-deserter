# Desktop port

*The X-Files: The Deserter* in a window, with current Java. The game itself is the source
in [../src](../src), unchanged; this folder adds the parts that a phone would provide.

## Playing

You need JDK 25, `make` and your own copy of version 1.7.3. The sound effects also need
`ffmpeg`; without it you only get the music.

With the jar of the game in `orig/`, run this in the `port` folder:

```
make run
```

Or run `make` once, and then start it with any copy of the game:

```
java -jar build/deserter-port.jar /path/to/game.jar
```

It remembers the copy, so after that `java -jar build/deserter-port.jar` is enough. If
it does not know one yet, it asks.

| Key | Action |
|---|---|
| Arrow keys | Move and scroll |
| Enter or space | Choose, continue |
| Escape | Menu, back |
| 0 to 9 | The number keys of the phone; 3 closes a menu or skips text |
| F11 | Full screen |

The mouse works in the menus outside the game: click an entry or one of the words at the
bottom, and scroll long texts with the wheel. The window can have any size.

Saved games are in `~/.local/share/deserter/saves`.

## How it works

- `src/javax/microedition/` has our own versions of the phone classes, limited to what the
  game uses. The menus outside the game are drawn here, because a phone draws those in its
  own style.
- `src/port/` has the window, keys, sound and files.
- The images, texts, music and scripts are read from your copy of the game. Nothing of it is
  included in the port.
- Phones could play AMR, the format of the sound effects, but Java cannot. The port converts
  them with `ffmpeg` on the first start and keeps the result in `~/.local/share/deserter/sounds`.
- The game loads files in a way that no longer works in current Java. Since the source has to
  stay as it is, [RedirectResources.java](tools/RedirectResources.java) changes those calls in
  the compiled classes of the port.

If you use a new phone feature in `../src`, the port may need it as well.
