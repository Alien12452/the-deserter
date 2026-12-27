#!/usr/bin/env python3
"""Compare built classes with the original jar and package a playable jar.

Everything except the rebuilt classes is copied from the original jar. Exits
non-zero if a rebuilt class differs from the original.
"""
import argparse
import pathlib
import sys
import zipfile

from findjar import find_jar

ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
ap.add_argument('originals', type=pathlib.Path, help='directory with the original jars')
ap.add_argument('sums', type=pathlib.Path)
ap.add_argument('built', type=pathlib.Path)
ap.add_argument('out', type=pathlib.Path)
ap.add_argument('--unfinished', nargs='*', default=[], help='classes to take from the original')
args = ap.parse_args()

original = find_jar(args.originals, args.sums)

failed = matched = total = 0
with zipfile.ZipFile(original) as src:
    names = {i.filename for i in src.infolist()}
    extra = {p.name for p in args.built.glob('*.class')} - names
    if extra:
        sys.exit('built classes not in the original: %s' % ', '.join(sorted(extra)))
    dst = zipfile.ZipFile(args.out, 'w', zipfile.ZIP_DEFLATED)
    for info in src.infolist():
        data = src.read(info)
        built = args.built / info.filename
        if info.filename.endswith('.class'):
            total += len(data)
            if info.filename in args.unfinished or not built.is_file():
                print('  original  %-8s %6d bytes, not decompiled yet' % (info.filename, len(data)))
            else:
                new = built.read_bytes()
                if new == data:
                    matched += len(data)
                    print('  MATCH     %-8s %6d bytes' % (info.filename, len(data)))
                else:
                    failed += 1
                    at = next((i for i, (x, y) in enumerate(zip(new, data)) if x != y),
                              min(len(new), len(data)))
                    print('  DIFFERS   %-8s first difference at 0x%x (%d vs %d bytes)'
                          % (info.filename, at, len(new), len(data)))
                data = new
        dst.writestr(info, data, zipfile.ZIP_STORED if info.is_dir() else zipfile.ZIP_DEFLATED)
    dst.close()
print('%d of %d class bytes matched' % (matched, total))
sys.exit(1 if failed else 0)
