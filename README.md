# The X-Files: The Deserter

A matching decompilation of *The X-Files: The Deserter*, a Java ME (J2ME) phone game
from 2004. The Java source in this repository compiles to class files that are
byte-for-byte identical to those in versions 1.7.3, 1.3.1, 1.1.8, 1.1.5 and 1.1.3 of the
game. There are two builds of 1.1.8, for screens of 176×208 and 128×128 pixels, two of 1.1.5,
for 128×160 and 176×182 pixels, and three of 1.1.3: for 132×176 pixels, for 128×128 pixels, and
a smaller one for Nokia phones with 128×128 pixels.

| Source | Contents | 1.7.3 | 1.3.1 | 1.1.8 | 1.1.5 | 1.1.8, 128×128 | 1.1.3, 132×176 | 1.1.3, 128×128 | 1.1.3, Nokia | 1.1.5, 176×182 |
|---|---|---|---|---|---|---|---|---|---|---|
| [DeserterMidlet.java](src/DeserterMidlet.java) | Application, texts, high scores, saving, resources | Matching (`z.class`) | Matching (`z.class`) | Matching (`z.class`) | Matching (`z.class`) | Matching (`z.class`) | Matching (`z.class`) | Matching (`z.class`) | Matching (`z.class`) | Matching (`z.class`) |
| [GameScreen.java](src/GameScreen.java) | The game: menus, sound, script interpreter, drawing | Matching (`c.class`) | Matching (`c.class`) | Matching (`c.class`) | Matching (`c.class`) | Matching (`c.class`) | Matching (`c.class`) | Matching (`c.class`) | Matching (`b.class`) | Matching (`c.class`) |
| [AnimatedSprite.java](src/AnimatedSprite.java) | Animated sprites | Matching (`a.class`) | Matching (`b.class`) | Matching (`b.class`) | Matching (`a.class`) | Matching (`a.class`) | Matching (`a.class`) | Matching (`b.class`) | Not in this build | Matching (`b.class`) |
| [ScriptValue.java](src/ScriptValue.java) | Values in the script interpreter | Matching (`b.class`) | Matching (`a.class`) | Matching (`a.class`) | Matching (`b.class`) | Matching (`b.class`) | Matching (`b.class`) | Matching (`a.class`) | Matching (`a.class`) | Matching (`a.class`) |

The game itself is not included. You need your own copy to build, and the images,
sounds, texts and scripts are taken from it. The text file `sr.ini` was edited by whoever
released the copy of 1.7.3 used here; everything else is assumed to be original.

## Building

You need `make`, Python 3 and Java 9 or later (tested with Java 25).

1. Put the jars you have in `orig/`, under any file name. See [Supported jars](#supported-jars).
2. Put the original compiler and the API jars in `toolchain/`. See
   [Setup](docs/pipeline.md#setup) for the four files and where to find them.
3. Run `make` for all versions, or name one, such as `make 1.3.1`.

The result for 1.7.3 should be:

```
  MATCH     a.class    7173 bytes
  MATCH     b.class     286 bytes
  MATCH     c.class   57072 bytes
  MATCH     z.class   11835 bytes
76366 of 76366 class bytes matched
```

This also writes `build/1.7.3/deserted.jar`, with the rebuilt classes and everything else
from the original. The jar file as a whole differs from the original, but the files
in it are the same.

If a class does not match, `make` prints `DIFFERS` and fails.

What the original build did after compiling is imitated by default. `make PIPELINE=original`
runs the real RetroGuard, ProGuard and `preverify` instead, and writes to `build/original/`. It needs
Linux on an x86 computer and a few more files; see [Two pipelines](docs/pipeline.md#two-pipelines).

### Supported jars

Several builds share a version number, so compare the size of your jar with this table.

| Name for `make` | Screen | Built | Jar size in bytes |
|---|---|---|---|
| [`1.7.3`](orig/SHA256SUMS-1.7.3) | 240×320 | 7 February 2005 | 196,436 |
| [`1.3.1`](orig/SHA256SUMS-1.3.1) | 176×208, Spanish | 12 October 2004 | 193,936 |
| [`1.1.8`](orig/SHA256SUMS-1.1.8) | 176×208, German | 26 August 2004 | 195,355 |
| [`1.1.8-128x128`](orig/SHA256SUMS-1.1.8-128x128) | 128×128 | 26 August 2004 | 108,573 |
| [`1.1.5`](orig/SHA256SUMS-1.1.5) | 128×160 | 30 August 2004 | 110,881 |
| [`1.1.5-176x182`](orig/SHA256SUMS-1.1.5-176x182) | 176×182 | 26 August 2004 | 178,239 |
| [`1.1.3-132x176`](orig/SHA256SUMS-1.1.3-132x176) | 132×176 | 23 August 2004 | 161,034 |
| [`1.1.3-128x128`](orig/SHA256SUMS-1.1.3-128x128) | 128×128 | 23 August 2004 | 140,664 |
| [`1.1.3-nokia`](orig/SHA256SUMS-1.1.3-nokia) | 128×128, Nokia | 23 August 2004 | 63,870 |

The build recognises a jar by the hashes of the files inside it. Each name links to its list.
Other copies are not accepted, even if their classes are the same.

## Playing it on a computer

[port/](port/README.md) has a desktop port: the same source, running in a window with
current Java. It plays the English, Spanish and German versions, and needs neither the original compiler nor a phone emulator.

## How it works

The original classes were obfuscated, so compiling the source is not enough.
[tools/postprocess.py](tools/postprocess.py) imitates what the original build did after
compiling, using the names in `mappings/`. [docs/pipeline.md](docs/pipeline.md) explains
this in detail.

| Path | Contents |
|---|---|
| `src/` | The source, shared by all versions |
| `mappings/` | Which name in the source belongs to which obfuscated name in the game |
| `tools/` | Post-processing, comparison and packaging |
| `docs/` | How the build was reconstructed |
| `orig/` | Your copy of the game, and the hashes of its files |
| `toolchain/` | The compiler, the API jars and the other original tools, and their hashes |
| `port/` | The desktop port; not part of the matching build |

## About the source

- Almost all names are ours, since the obfuscation removed the originals. Comments are
  ours too.
- Some unused methods were removed by the original build but left traces. They are
  included because the match depends on them, but their bodies are guesses. Comments
  mark them.
- [Constants.java](src/Constants.java) is not part of the original. It gives names to
  numbers and leaves nothing in the output.

## Several versions

The files in `src/` are the source of 1.7.3 as they are. Code for another version is in
comments that [tools/preprocess.py](tools/preprocess.py) turns into code when it builds
that version:

```java
//#if 1.3.1
//# } catch (NumberFormatException e) {
//#else
} catch (Exception e) {
//#endif
```

The source of each version ends up in `build/<version>/src/`.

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
