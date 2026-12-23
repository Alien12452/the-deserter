#!/usr/bin/env python3
"""Compare built classes with the original jar and package a playable jar.

Everything except the rebuilt classes is copied from the original jar. Exits
non-zero if a rebuilt class differs from the original.
"""
import argparse
import hashlib
import pathlib
import sys
import zipfile

ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
ap.add_argument('original', type=pathlib.Path)
ap.add_argument('sums', type=pathlib.Path)
ap.add_argument('built', type=pathlib.Path)
ap.add_argument('out', type=pathlib.Path)
args = ap.parse_args()

known = {l.split('  ', 1)[1]: l.split('  ', 1)[0] for l in args.sums.read_text().splitlines() if l}

failed = matched = total = 0
with zipfile.ZipFile(args.original) as src:
    names = {i.filename for i in src.infolist()}
    actual = {i.filename: hashlib.sha256(src.read(i)).hexdigest() for i in src.infolist() if not i.is_dir()}
    wrong = sorted(n for n in known.keys() | actual.keys() if known.get(n) != actual.get(n))
    if wrong:
        sys.exit('%s: contents do not match %s: %s' % (args.original, args.sums, ', '.join(wrong)))
    extra = {p.name for p in args.built.glob('*.class')} - names
    if extra:
        sys.exit('built classes not in the original: %s' % ', '.join(sorted(extra)))
    dst = zipfile.ZipFile(args.out, 'w', zipfile.ZIP_DEFLATED)
    for info in src.infolist():
        data = src.read(info)
        built = args.built / info.filename
        if info.filename.endswith('.class'):
            total += len(data)
            if not built.is_file():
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
