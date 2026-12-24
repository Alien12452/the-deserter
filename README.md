# The X-Files: The Deserter

A matching decompilation of *The X-Files: The Deserter*, a Java ME (J2ME) phone game
from 2004. The Java source in this repository compiles to class files that are
byte-for-byte identical to those in version 1.7.3 of the game.

| Class | Source | Contents | Status |
|---|---|---|---|
| `z.class` | [DeserterMidlet.java](src/DeserterMidlet.java) | Application, texts, high scores, saving, resources | Matching |
| `c.class` | [GameScreen.java](src/GameScreen.java) | The game: menus, sound, script interpreter, drawing | Matching |
| `a.class` | [AnimatedSprite.java](src/AnimatedSprite.java) | Animated sprites | Matching |
| `b.class` | [ScriptValue.java](src/ScriptValue.java) | Values in the script interpreter | Matching |

The game itself is not included. You need your own copy to build, and the images,
sounds, texts and scripts are taken from it. The text file `sr.ini` was edited by whoever
released this copy; everything else is assumed to be original.

## Building

You need `make`, Python 3 and Java 9 or later (tested with Java 25).

1. Put the jar of version 1.7.3 in `orig/`. The file name does not matter; the build
   checks the contents against [orig/SHA256SUMS](orig/SHA256SUMS).
2. Put the original compiler and the API jars in `toolchain/`. See
   [Setup](docs/pipeline.md#setup) for the four files and where to find them.
3. Run `make`.

The result should be:

```
  MATCH     a.class    7173 bytes
  MATCH     b.class     286 bytes
  MATCH     c.class   57072 bytes
  MATCH     z.class   11835 bytes
76366 of 76366 class bytes matched
```

This also writes `build/deserted.jar`, with the rebuilt classes and everything else
from the original. The jar file as a whole differs from the original, but the files
in it are the same.

If a class does not match, `make` prints `DIFFERS` and fails.

## Playing it on a computer

[port/](port/README.md) has a desktop port: the same source, running in a window with
current Java. It needs neither the original compiler nor a phone emulator.

## How it works

The original classes were obfuscated, so compiling the source is not enough.
[tools/postprocess.py](tools/postprocess.py) imitates what the original build did after
compiling, using the names in `mappings/`. [docs/pipeline.md](docs/pipeline.md) explains
this in detail.

| Path | Contents |
|---|---|
| `src/` | The source |
| `mappings/` | Which name in the source belongs to which obfuscated name in the game |
| `tools/` | Post-processing, comparison and packaging |
| `docs/` | How the build was reconstructed |
| `orig/` | Your copy of the game, and the hashes of its files |
| `toolchain/` | The compiler and API jars, and their hashes |
| `port/` | The desktop port; not part of the matching build |

## About the source

- Almost all names are ours, since the obfuscation removed the originals. Comments are
  ours too.
- Some unused methods were removed by the original build but left traces. They are
  included because the match depends on them, but their bodies are guesses. Comments
  mark them.
- [Constants.java](src/Constants.java) is not part of the original. It gives names to
  numbers and leaves nothing in the output.

## Changing the code

Comments and formatting are always safe. Renaming a field, parameter or local variable
can break the match, even though those names do not appear in the output. Run `make`
after every change, and see
[Reading the constant pool](docs/pipeline.md#reading-the-constant-pool) if a class
stops matching.

## License

The [MIT license](LICENSE) covers our own work: the tools, mappings, documentation and
comments. The rights to the game, including the code that `src/` reconstructs, remain
with their owners. This is an unofficial project and not connected to them.

Do not commit the original game files or the toolchain jars; `.gitignore` excludes them.
