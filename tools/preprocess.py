#!/usr/bin/env python3
"""Write the source of one version.

The files in src/ are the source of version 1.7.3 as they are. Code that differs in
another version is in comments:

    //#if 1.3.1
    //# code of version 1.3.1
    //#else
    code of version 1.7.3
    //#endif

"//#if" takes one or more versions. "//#elif" with other versions can follow it, and
"//#else" is optional. Sections can be nested. In the parts that belong to the version
being built, "//#" is removed from the start of a line; other parts and the directives
become empty lines, so line numbers stay the same.
"""
import argparse
import pathlib
import re

DIRECTIVE = re.compile(r'\s*//#(if|elif|else|endif)\b(.*)')
HIDDEN = re.compile(r'(\s*)//#(?: |$)')


def preprocess(text, version, name='source'):
    out = []
    active = True
    # For each open section: whether it is in active code, whether an earlier part of it
    # was active, and whether "//#else" has been seen
    sections = []
    for n, line in enumerate(text.splitlines(), 1):
        m = DIRECTIVE.match(line)
        if m:
            kind, versions = m[1], m[2].split()
            if (kind != 'if' and not sections or (kind in ('if', 'elif')) != bool(versions)
                    or kind in ('elif', 'else') and sections[-1][2]):
                raise SystemExit('%s:%d: misplaced directive' % (name, n))
            if kind == 'if':
                sections.append([active, False, False])
            outer, taken, _ = sections[-1]
            if kind == 'endif':
                sections.pop()
                active = outer
            else:
                active = outer and not taken and (kind == 'else' or version in versions)
                sections[-1][1:] = [taken or active, kind == 'else']
            out.append('')
        elif line.lstrip().startswith('//#') and not (sections and HIDDEN.match(line)):
            raise SystemExit('%s:%d: hidden code outside of //#if, or no space after //#' % (name, n))
        else:
            out.append(HIDDEN.sub(r'\1', line, count=1) if active else '')
    if sections:
        raise SystemExit('%s: //#if without //#endif' % name)
    return '\n'.join(out) + '\n'


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument('version')
    ap.add_argument('src', type=pathlib.Path)
    ap.add_argument('out', type=pathlib.Path)
    args = ap.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    for path in sorted(args.src.glob('*.java')):
        text = preprocess(path.read_text(encoding='utf-8'), args.version, path)
        (args.out / path.name).write_text(text, encoding='utf-8')


if __name__ == '__main__':
    main()
