#!/usr/bin/env python3
"""Find the jar of one version among the files in a directory, by its contents.

Usage: findjar.py DIRECTORY SUMS

The file names of these jars are unreliable: many different builds share a version
number. A jar matches if it has exactly the files in the list, with the same hashes.
"""
import hashlib
import pathlib
import sys
import zipfile


def read_sums(path):
    lines = [l.split('  ', 1) for l in path.read_text().splitlines() if l]
    return {name: digest for digest, name in lines}


def find_jar(directory, sums):
    known = read_sums(sums)
    for path in sorted(directory.glob('*.jar')):
        try:
            with zipfile.ZipFile(path) as jar:
                files = [i for i in jar.infolist() if not i.is_dir()]
                if ({i.filename for i in files} == known.keys()
                        and all(hashlib.sha256(jar.read(i)).hexdigest() == known[i.filename] for i in files)):
                    return path
        except zipfile.BadZipFile:
            continue
    sys.exit('No jar in %s has the contents listed in %s' % (directory, sums))


if __name__ == '__main__':
    if len(sys.argv) != 3:
        sys.exit(__doc__.strip())
    print(find_jar(pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])))
