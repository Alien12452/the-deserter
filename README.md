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

1. Put the jars of the versions you have in `orig/`. The file names do not matter.
   Several builds share a version number, so the build looks for the jar whose contents
   match [orig/SHA256SUMS-1.7.3](orig/SHA256SUMS-1.7.3),
   [orig/SHA256SUMS-1.3.1](orig/SHA256SUMS-1.3.1),
   [orig/SHA256SUMS-1.1.8](orig/SHA256SUMS-1.1.8),
   [orig/SHA256SUMS-1.1.5](orig/SHA256SUMS-1.1.5),
   [orig/SHA256SUMS-1.1.8-128x128](orig/SHA256SUMS-1.1.8-128x128),
   [orig/SHA256SUMS-1.1.3-132x176](orig/SHA256SUMS-1.1.3-132x176),
   [orig/SHA256SUMS-1.1.3-128x128](orig/SHA256SUMS-1.1.3-128x128),
   [orig/SHA256SUMS-1.1.3-nokia](orig/SHA256SUMS-1.1.3-nokia) or
   [orig/SHA256SUMS-1.1.5-176x182](orig/SHA256SUMS-1.1.5-176x182). For 1.1.8 that is the
   German jar whose classes are dated 26 August 2004, and for 1.1.5 the one for 128×160
   screens whose files are dated 30 August 2004. The 128×128 build of 1.1.8 is also dated
   26 August 2004, but its jar is much smaller (108,573 bytes). The 176×182 build of 1.1.5
   has that date too, and its jar has 178,239 bytes. All builds of 1.1.3
   are dated 23 August 2004. The jar for 132×176 has 161,034 bytes, and the one for 128×128
   has 140,664 bytes. There is also a copy of the latter without `icon.png` (140,132 bytes),
   which the build does not accept. The jar for Nokia phones has 63,870 bytes.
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
