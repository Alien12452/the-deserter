# Desktop port

*The X-Files: The Deserter* in a window, with current Java. The game itself is the source
in [../src](../src), unchanged; this folder adds the parts that a phone would provide.

## Playing

You need JDK 25, Python, `make` and your own copy of the game. The sound effects also need
`ffmpeg`; without it you only get the music.

The port can play these versions:

| Version | Screen | Language |
|---|---|---|
| 1.7.3 | 240×320 | English |
| 1.3.1 | 176×208 | Spanish |
| 1.1.8 | 176×208 | German or English, depending on your copy |

It recognises them by the files in the jar, and refuses other versions, such as those for
smaller screens.

With the jar in `orig/`, run this in the `port` folder. It starts 1.7.3 unless you name
another version:

```
make run
make run VERSION=1.3.1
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

Saved games are in `~/.local/share/deserter`: those of 1.7.3 in `saves`, and those of the
others in a folder of their own, such as `saves-1.3.1-es`.

## How it works

- `src/javax/microedition/` has our own versions of the phone classes, limited to what the
  game uses. The menus outside the game are drawn here, because a phone draws those in its
  own style.
- `src/port/` has the window, keys, sound and files.
- Each version has its own code, made from `../src` like for the matching build. All of it is
  in the one jar, and [Version.java](src/port/Version.java) loads the code that belongs to your copy.
- The images, texts, music and scripts are read from your copy of the game. Nothing of it is
  included in the port.
- The sound effects are AMR or compressed WAV files, which Java cannot play. The port converts
  them with `ffmpeg` on the first start and keeps the result in `~/.local/share/deserter/sounds`.
- The game loads files and reads accented letters in ways that no longer work in current Java.
  Since the source has to stay as it is, [AdaptGame.java](tools/AdaptGame.java) changes those
  calls in the compiled classes of the port.

If you use a new phone feature in `../src`, the port may need it as well.
