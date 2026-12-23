# Matching pipeline

`make` compiles `src/`, post-processes the classes, compares them with the
original jar and writes `build/deserted.jar`. It fails if a rebuilt class differs.

## What is matched

- The target is version 1.7.3. Put the jar in `orig/`; the file name does not matter.
- Only the class files are matched. They are assumed to be original.
- `sr.ini` was edited by whoever released this copy, so it cannot be matched.
  It and all other assets are copied from the original jar.
- The jar itself is not matched, since it is only a zip container. `orig/SHA256SUMS`
  lists the files inside it. To check an extracted copy, run
  `sha256sum -c /path/to/orig/SHA256SUMS` in its directory.
- Classes that are not decompiled yet are also copied, so the jar stays complete.

## The original toolchain

Inferred from the constant pools of the shipped classes:

| Step | Evidence |
|---|---|
| `javac -g`, 1.3 or 1.4 with `-target 1.1` | Version 45.3. Inherited methods are referenced through the class that declares them. `b.class` only fits if the debug strings of `-g` were present. |
| RetroGuard | Class names sit in string slots freed by the old field names, which is its "reuse the first blank entry" rule. |
| ProGuard before 3.x, `-overloadaggressively` | Fields share a name and differ only by type. New entries are appended unsorted; the 3.1 source sorts the pool. |
| `preverify` | `StackMap` is the last string in the pool. |

The exact versions are unknown. `tools/postprocess.py` reimplements the effect of
these steps from the published RetroGuard 1.1 and ProGuard 2.1 sources; the
original tools are not run.

## Mappings

`mappings/*.map` gives each class and member its source name, its name after
RetroGuard and its final name. The middle name usually disappears, but it
affects the order of the constant pool. Several choices can fit, so these names
are not evidence of what the original build used.

## Not done yet

- `StackMap` generation. The tool stops with an error on any method with branches.
- A period compiler. A modern `javac` is enough for `b.class`, but it compiles
  string concatenation with `StringBuilder` where this game uses `StringBuffer`,
  among other differences. See the `JAVAC` variable in the `Makefile`.
