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
"//#else" is optional. In the parts that belong to the version being built, "//#" is
removed from the start of a line; other parts and the directives become empty lines, so
line numbers stay the same.
"""
import argparse
import pathlib
import re

DIRECTIVE = re.compile(r'\s*//#(if|elif|else|endif)\b(.*)')
HIDDEN = re.compile(r'(\s*)//#(?: |$)')


def preprocess(text, version, name='source'):
    out, inside, active, taken, seen_else = [], False, True, False, False
    for n, line in enumerate(text.splitlines(), 1):
        m = DIRECTIVE.match(line)
        if m:
            kind, versions = m[1], m[2].split()
            if ((kind == 'if') == inside or (kind in ('if', 'elif')) != bool(versions)
                    or (kind in ('elif', 'else') and seen_else)):
                raise SystemExit('%s:%d: misplaced directive' % (name, n))
            if kind == 'if':
                inside, active, seen_else = True, version in versions, False
                taken = active
            elif kind == 'elif':
                active = version in versions and not taken
                taken = taken or active
            elif kind == 'else':
                active, seen_else = not taken, True
            else:
                inside, active = False, True
            out.append('')
        elif line.lstrip().startswith('//#') and not (inside and HIDDEN.match(line)):
            raise SystemExit('%s:%d: hidden code outside of //#if, or no space after //#' % (name, n))
        else:
            out.append(HIDDEN.sub(r'\1', line, count=1) if active else '')
    if inside:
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
