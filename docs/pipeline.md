# Matching pipeline

For each version, `make` writes its source to `build/<version>/src/`, compiles it,
post-processes the classes, compares them with the original jar and writes
`build/<version>/deserted.jar`. It fails if a rebuilt class differs. `make 1.7.3` builds
only that version.

## Two pipelines

`PIPELINE` chooses what happens after compiling:

| | `make` | `make PIPELINE=original` |
|---|---|---|
| RetroGuard | Imitated | RetroGuard 1.1.16 |
| ProGuard | Imitated | ProGuard 2.1 |
| `preverify` | Imitated | `preverify1.0` of the Wireless Toolkit |
| Written to | `build/<version>/` | `build/original/<version>/` |

Both must give the original classes. The imitation needs fewer files and makes it easier to
see why something differs. The original pipeline shows that the real tools turn this source into the shipped classes.
ProGuard finds unused members itself, but both obfuscators get their names from the maps.
[tools/realretroguard.py](../tools/realretroguard.py),
[tools/realproguard.py](../tools/realproguard.py) and
[tools/realpreverify.py](../tools/realpreverify.py) run the tools, and leave their input, output
and logs in `retroguard/`, `proguard/` and `preverify/` in `build/original/<version>/`.

## What is matched

- The targets are versions 1.7.3, 1.3.1, 1.1.8 and 1.1.5, the build of 1.1.8 for 128×128
  screens, called `1.1.8-128x128` here, and the builds of 1.1.3 for 132×176 and 128×128
  screens and for Nokia phones, called `1.1.3-132x176`, `1.1.3-128x128` and `1.1.3-nokia`, and
  the build of 1.1.5 for 176×182 pixels, called `1.1.5-176x182`. Put the jars in `orig/`; the file
  names do not matter, because `tools/findjar.py` finds each jar by its contents.
- `UNFINISHED_<version>` in the `Makefile` lists classes that are not decompiled yet for
  that version. They are compiled, since other classes need them, but the original class
  goes into the jar. At the moment all versions are complete.
- Only the class files are matched. They are assumed to be original.
- `sr.ini` was edited by whoever released the copy of 1.7.3, so it cannot be matched.
  It and all other assets are copied from the original jar.
- There is also an English jar of 1.1.8 with the same classes, but a different `sr.ini` and
  `res.raw`. The build uses the German one.
- The jar itself is not matched, since it is only a zip container. `orig/SHA256SUMS-<version>`
  lists the files inside it. To check an extracted copy, run
  `sha256sum -c /path/to/orig/SHA256SUMS-1.7.3` in its directory.

## Setup

Put these files in `toolchain/`. They are not in the repository; `make` checks
them against `toolchain/SHA256SUMS`.

| File | From |
|---|---|
| `tools.jar` | JDK 1.4.2, `lib/tools.jar`: <https://archive.org/details/jdk1.4.2> |
| `cldcapi11.jar`, `midpapi20.jar`, `mmapi.jar` | Sun Java Wireless Toolkit 2.5.2_01, `lib/`: <https://archive.org/details/sun_java_wireless_toolkit-2.5.2_01-linuxi486.bin> |

`PIPELINE=original` also needs these files, which are checked against
`toolchain/SHA256SUMS-original`:

| File | From |
|---|---|
| `retroguard.jar` | RetroGuard 1.1.16, `retroguard.jar` in the [zip file from the author's site](https://web.archive.org/web/20051030125100id_/http://www.retrologic.com:80/downloads/retroguard-v1.1.16.zip) |
| `proguard.jar` | ProGuard 2.1, `lib/proguard.jar` in `proguard2.1.zip`: <https://sourceforge.net/projects/proguard/files/proguard/2.1/> |
| `preverify` | The same Wireless Toolkit, `bin/preverify1.0`. The installer is a shell script with a zip file in it, so `unzip` can take the file out without running it. Make it executable. |

`preverify` is a 32-bit Linux program. If your system has no 32-bit C library, put
`ld-linux.so.2` and `libc.so.6` of one in `toolchain/lib32/`, and it is used from there. On
Fedora they are in the package `glibc.i686` (`dnf download glibc.i686`, then `rpm2cpio`).
Any version should do (tried with glibc 2.44), so they are not checked.

The first two are third-party uploads, not downloads from Oracle. The compiler is plain
Java and runs on a current JVM.

`GameScreen.getWidth` of 1.3.1, both builds of 1.1.8 and `1.1.3-128x128`, and the calls in `1.1.3-nokia`, refer to `Canvas.getWidth`, but in
the Wireless Toolkit only `Displayable` declares that method. The original must have been
compiled with the API classes of another phone SDK. [api/1.3.1/](../api/1.3.1/) has our own declaration of
`Canvas` with the method, which `make` puts before the jars. It is used for compiling only.
1.1.5 and `1.1.3-132x176` refer to `Displayable.getWidth` and do not need it. Neither does
`1.1.5-176x182`, whose `getWidth` just returns 176.

`1.1.3-nokia` also uses the Nokia UI API, which is in none of the jars. [api/nokia/](../api/nokia/) declares
the part that it needs. The tools after the compiler look at those classes too, so `make` packs
them into `api.jar` in the build directory and passes that along. The game refers to `addCommand` as a
method of `FullCanvas`, so the original API classes declared it there.

## The original toolchain

Inferred from the shipped classes:

| Step | Evidence |
|---|---|
| `javac -g -target 1.1` | JDK 1.4.2 reproduces the bytecode exactly; other 1.3/1.4 releases have not been tried. `ScriptValue` only fits if the debug strings of `-g` were present. |
| RetroGuard | Class names sit in string slots freed by the old field names, which is its "reuse the first blank entry" rule. |
| ProGuard before 3.x, `-overloadaggressively` | Fields share a name and differ only by type. New entries are appended unsorted; the 3.1 source sorts the pool. |
| `preverify` | Adds the `StackMap` attributes, with its constants last in the pool. |

`tools/postprocess.py` reimplements the effect of the last three steps, from the
published RetroGuard 1.1 and ProGuard 2.1 sources and from the shipped classes.
The exact versions of the original tools are unknown.
`tools/stackmap.py` was checked by removing the `StackMap` data from all
four shipped classes and regenerating it: every file came back identical.

### Checked against the real RetroGuard

With the names from the maps, RetroGuard 1.1.16 gives the same bytes as our own step for all
classes of all nine versions, and ProGuard and `preverify` turn its output into the original
classes. RetroGuard 1.1 of May 2000 does the same for 1.7.3. When the builds of August 2004
were made, 1.1.14 was current. According to its change log, 1.1.15 and 1.1.16 only added an
option for `Deprecated` and support for Java 5.

RetroGuard loads the superclasses of the game to see which names it must keep. The API
classes of the Wireless Toolkit call the phone when they are loaded, so it gets copies of
them without static initializers.

The names are forced with `.class_map`, `.field_map` and `.method_map`. Left to itself,
RetroGuard follows these rules:

- All fields of a class get different names, whatever their types. So do methods with the same
  argument types.
- The names come from a fixed sequence: `a`, 14 short keywords (`if`, `do`, `for`, …), `b` to
  `z`, `A` to `Z`, `aa`, `ab` and so on. *n* fields use exactly the first *n* names, but
  which field gets which depends on the original names, which are lost.
- Classes only get lower case letters: `a`, `b`, `c`, …

The maps of all nine versions follow these rules for all classes. Nearly every field then fills
one blank entry, so the shipped constant pool limits how many different local names come before
each point. To fit, the source needed changes that leave no other trace:

- Some methods got more or fewer different local names.
- `DeserterMidlet` got removed fields without a known purpose: `GameScreen` uses its field `u`,
  the 35th name in the sequence, so it had at least 35 fields.
- In 1.1.5 and `1.1.8-128x128`, `MODE_TARGETS` and the constants after it moved to the end.
- In `1.1.3-132x176` they come before `MODE_NEW_TEXT`. It also lacks two methods that 1.1.5 and
  `1.1.8-128x128` have, the removed `createBuffer` and `stopAllSounds`, and both `drawPacked`
  methods have the same name, as in 1.7.3.
- `1.1.3-128x128` has the constants in the same order. It has four more removed fields and a
  removed method, `g`, and some parameters have other names than in the other versions. Its
  `DeserterMidlet` had at least 36 fields: `GameScreen` uses its field `v`, the 36th name.
- `1.1.3-nokia` got back a pixel buffer that it does not use, with its fields and the methods that
  draw into it. The order of the types shows that the pixels were `short`, as in the Nokia API,
  and a flag, 65536 and 65535 are used before any code that is left. It also has a removed method for
  sounds and seven removed fields without a known purpose. Three fields, `c`, `h` and `k`, have their
  original names.
- `1.1.5-176x182` has the four removed fields of `1.1.3-128x128`, but not its method `g`, and
  `MODE_TARGETS` and the constants after it are at the end, as in 1.1.5.
- In 1.7.3, 1.3.1 and 1.1.8, some of the constants between `MODE_TEXT` and `MODE_TARGETS`
  are now called `h`, `i`, `j` or `l`, and some removed methods share those names.
- Some removed methods moved, call each other or have other arguments, and 1.7.3 got two more.

This shows that the rules can explain these classes, not that every detail is right. The local
names, the removed members and many of the middle names are guesses, and other choices would
fit too.

### Checked against the real ProGuard

The ProGuard step was compared with [ProGuard 2.1](https://sourceforge.net/projects/proguard/files/proguard/2.1/),
the current release when the builds of August 2004 were made. Its input was the output of our
RetroGuard step, and the results were compared before `preverify`.

- With the names from the maps, all classes of all nine versions are byte-for-byte identical
  to ours. The options were `-overloadaggressively`, `-dontusemixedcaseclassnames`,
  `-applymapping` and a `-keep` for the public subclass of `MIDlet`.
- Without the maps, it keeps the same members in the same order (compared for 1.7.3).
- 2.0.1 gave the same results as 2.1 where it was tried, on 1.7.3. 3.0.7 puts the constant
  pool in another order. `-defaultpackage` makes fields public, so the original build did
  not use it.
- Without the maps, names follow the order of a `HashMap`, which was different in Java 1.4.
  With that order, the classes get the letters they have in the shipped jars; with the order
  of a current Java they do not (not tried for `1.1.8-128x128`,
  `1.1.5-176x182` and the builds of 1.1.3). Many members
  still get other names, as expected when many middle names are guesses.

`make PIPELINE=original` repeats the first of these checks, and those of the other tools.

ProGuard 2.1 ignores the member lines of a mapping file unless they have line numbers, so
write `    1:1:int a -> b`.

### Checked against the real preverify

`preverify1.0` from the Wireless Toolkit 2.5.2, run on the output of ProGuard 2.1, gives the
original classes of all nine versions, byte for byte. The toolkit is newer than the game, so
the original build must have had another copy. `preverify1.1` from the same toolkit has not
been tried.

`tools/postprocess.py` refuses names that the tools could not have given: a method that
overrides one of the phone's API keeps its name, no other method gets such a name, and
`<init>` is for constructors only.

## Mappings

`mappings/<version>/*.map` gives each class and member its source name, its name after
RetroGuard and its final name. A final name of `-` means ProGuard removed the
member as unused.

The middle name usually disappears, but it affects the order of the constant
pool. Several choices can fit, so these names are not evidence of what the
original build used.

## Names for numbers

`src/Constants.java` is not part of the original game. It gives names to script
instructions, key codes, text ids and the like. The compiler copies such values into
the classes that use them, so the file leaves no trace. `mappings/<version>/Constants.map` lists
its classes with the final name `-`, which keeps them out of the output.

Adding a constant to an original class instead would change its constant pool, even
if nothing refers to it at run time. Comments and line breaks are always safe.

## Differences between versions

Code that differs is in `//#if` sections; `tools/preprocess.py` describes them. The parts
for 1.7.3 are plain Java, so `src/` compiles as it is. Line numbers stay the same in the
source of every version.

Each version was obfuscated separately, so it has its own mappings, and removed methods
can differ too.

Version numbers do not follow the dates: 1.1.5 is four days newer than 1.1.8. It is the
build for phones with a screen of 128×160 pixels, and much of `GameScreen` is its own:
it draws only what has changed, and has its own font and line breaks. Its
`AnimatedSprite` is close to that of 1.7.3.

`1.1.8-128x128` belongs with 1.1.5, not with the other 1.1.8. Only `GameScreen` and the
build date in `DeserterMidlet` differ from 1.1.5: another layout and colours, no extra
command for going back, and a message while the next room is loaded.

`1.1.3-132x176` is the oldest supported build, from 23 August 2004, and belongs with these two as
well. It has parts of both: the command for going back of 1.1.5, and the message while a room is
loaded and the colours of `1.1.8-128x128`. On its own:

- Its key codes are those of Siemens phones.
- The images and scripts are separate files in the jar, and `GameScreen` reads the scripts by name.
- Most arrays and texts are created where the fields are declared, not in `initGame` and `loadGame`.
- A new sound does not interrupt the one that is playing.
- During the introduction, the frame is drawn again after the text.

`1.1.3-128x128` was built 26 minutes later, at 16:25 on the same day, and has most of the code of
`1.1.3-132x176`, including the scripts in separate files. It uses only MIDP 1.0, for phones
without the newer API:

- `GameScreen` extends `Canvas`, not `GameCanvas`. The game draws in `paint`, and there is no
  pixel buffer and no vibration.
- The layout and colours are those of `1.1.8-128x128`.
- `#` and `*` work as the two soft keys, and `1` also selects.
- A new sound interrupts the one that is playing.

`1.1.3-nokia` was built between those two, at 16:03, for Nokia phones with a screen of 128×128
pixels. Its jar has less than half the size of the others, and it has only three classes. The second
half of `GameScreen`, from the events to the script interpreter, is its own code with smaller
types:

- `GameScreen` extends Nokia's `FullCanvas`. The code for sound uses Nokia's `Sound`, but its arrays
  stay empty and nothing plays a sound. There are no options.
- There is no `AnimatedSprite`, and scripts cannot add pictures.
- `openResource` reads `res.raw` from the jar each time, instead of keeping it in memory.
- Texts are drawn with a font of the phone, not with one of the game.
- An error while drawing is shown on the screen for a minute.

`1.1.5-176x182` was built on 26 August 2004 at 17:34, for a screen area of 176×182 pixels. Like
`1.1.3-128x128`, it extends `Canvas`, has no pixel buffer, and reads the scripts from separate files.
Arrays and texts are created in `initGame` and `loadGame`, as in 1.1.5, and there is no extra command
for going back. On its own:

- Its key codes look like those of Motorola phones, but with positive numbers.
- Leaving the game or the loading screen happens when the key is released, not when it is pressed.
- The bar above the text has room for three lines, and the last screen has five.
- Three sounds are loaded together with the game, and a new sound does not interrupt the one that is
  playing.
- The arrow in the last row of a long menu is drawn below the screen, so it is never seen.

## Reading the constant pool

When the bytecode matches but the pool does not, the order says something about
the original source:

- **A constant appears before any code that uses it.** A removed method used it
  first. Such methods are reconstructed in `src/` and marked with a comment; their
  bodies are guesses that touch the right members in the right order.
- **A string sits among the methods' names and descriptors.** It is a real original
  name that is also used elsewhere. This is how `setImage` in `AnimatedSprite`,
  `getString` in `DeserterMidlet`, and `set`, `start`, `stop` and `getString` in
  `GameScreen` are known.
- **A single letter sits right before a new type.** It is the original name of the first field of
  that type. In `1.1.3-nokia`, `c` comes before `C`, so its only `char` field was called `c`. `h` and
  `k` are names of `byte` fields there: the same letters are the new names of two other fields, which
  took no entry of their own.
- **A method kept its name.** RetroGuard and ProGuard do not rename methods that override one of
  the phone's API. `setTitle` in `GameScreen` of `1.1.3-132x176` must be a real original name: it
  shows the line above the text, but `Displayable` happens to have a method with this name and type.
  The other supported versions renamed the method, so it had another name there, and we call it
  `showMessage`.
- **A descriptor stays in its own slot although nothing calls the method.** Removed
  code called it.
- **Everything is shifted by a few slots.** Each distinct field, parameter and local
  variable name takes a slot, so the number of different names matters. This is why
  the parameter of `allocateImages` shares its name with a field, and why some
  locals in `GameScreen` have odd names or reuse an earlier one.
- **A run of short names sits among the field descriptors.** Unused constants were
  there: their slots are freed at once and take the next new names. The `STATE_*`
  and `MODE_*` constants in `GameScreen` come from this. Their number and rough
  position follow from the pool; their names are ours.
- **A name-and-type is out of place.** Members of two classes had the same source name
  and type and shared one entry, which RetroGuard then split. This is why
  `AnimatedSprite` and `GameScreen` both have an array called `numbers`.

Middle names are shared between classes, so a change in one map can break another
class. All four classes of a version have to match at the same time.

All other names in `src/` are ours.
