#!/usr/bin/env python3
"""Turn javac output into the class files the original build produced.

The original toolchain, inferred from the constant pools of the shipped classes:

    javac -g  ->  RetroGuard  ->  ProGuard (< 3, -overloadaggressively)  ->  preverify

This models what those tools do to a class file; see docs/pipeline.md. With --retroguard,
--proguard and --preverify, the real tools do their part.
"""
import argparse
import pathlib
import re

import realpreverify
import realproguard
import realretroguard
from classfile import CLASS, NAT, REFS, STRING, UTF8, ClassFile, Entry
from stackmap import Hierarchy, add_stackmaps


REMOVED = b'-'  # final name of members that ProGuard dropped as unused, and of classes that are only ours


class Names:
    """Class and member names for one renaming pass."""
    def __init__(self):
        self.classes, self.members = {}, {}

    def cls(self, name):
        return self.classes.get(name, name)

    def member(self, owner, name, desc):
        return self.members.get((owner, name, desc), name)

    def desc(self, desc):
        return re.sub(rb'L([^;]+);', lambda m: b'L' + self.cls(m[1]) + b';', desc)

    def classref(self, name):
        return self.desc(name) if name.startswith(b'[') else self.cls(name)


def load_maps(paths):
    first, second, owners = Names(), Names(), {}
    rows = []
    for path in paths:
        owner = None
        for n, line in enumerate(path.read_text().splitlines(), 1):
            f = line.split('#')[0].split()
            if not f:
                continue
            if len(f) != 5 or f[0] not in ('class', 'field', 'method') or (f[0] != 'class' and not owner):
                raise SystemExit('%s:%d: bad mapping line' % (path, n))
            kind, src, desc, mid, final = [x.encode() for x in f]
            if kind == b'class':
                owner = (src, mid)
                first.classes[src], second.classes[mid] = mid, final
                owners[src.decode()] = final.decode()
            else:
                rows.append((owner, src, desc, mid, final))
    for (src_owner, mid_owner), src, desc, mid, final in rows:
        first.members[src_owner, src, desc] = mid
        second.members[mid_owner, mid, first.desc(desc)] = final
    return first, second, owners


def retroguard(cf, names):
    """Strip debug attributes and rename, reusing freed string slots first-fit."""
    keep = (b'Code', b'Exceptions', b'ConstantValue')
    cf.attrs = [a for a in cf.attrs if a.name.v[0] in keep]
    for m in cf.fields + cf.methods:
        m.attrs = [a for a in m.attrs if a.name.v[0] in keep]
    for a in cf.codes():
        a.attrs = []

    for e in cf.pool:
        e.refs = 0
    for m in cf.fields + cf.methods:
        for e in [m.name, m.desc] + [a.name for a in m.attrs]:
            e.refs += 1
    for e in cf.pool:
        if e.tag in (NAT, CLASS, STRING):
            for x in e.v:
                x.refs += 1
        elif e.tag in REFS:
            e.v[1].refs += 1

    def release(e):
        e.refs -= 1
        if e.refs == 0:
            e.v[0] = b''

    def remap(new, old):
        release(old)
        strings = [e for e in cf.pool if e.tag == UTF8]
        hit = next((e for e in strings if e.v[0] == new), None)
        hit = hit or next((e for e in strings if e.refs == 0), None)
        if hit is None:
            hit = Entry(UTF8, new)
            cf.pool.append(hit)
        hit.v[0] = new
        hit.refs += 1
        return hit

    for e in cf.pool:
        if e.tag == UTF8 and e.refs == 0:
            e.v[0] = b''
    owner = cf.this.v[0].v[0]
    for m in cf.fields + cf.methods:
        desc = m.desc.v[0]
        m.name = remap(names.member(owner, m.name.v[0], desc), m.name)
        m.desc = remap(names.desc(desc), m.desc)
    for e in list(cf.pool):
        if e.tag not in REFS:
            continue
        nat = e.v[1]
        name, desc = nat.v[0].v[0], nat.v[1].v[0]
        new = names.member(e.v[0].v[0].v[0], name, desc), names.desc(desc)
        if new == (name, desc):
            continue
        if nat.refs != 1:
            nat.refs -= 1
            nat = Entry(NAT, *nat.v)
            nat.refs = 1
            for x in nat.v:
                x.refs += 1
            cf.pool.append(nat)
            e.v[1] = nat
        nat.v = [remap(new[0], nat.v[0]), remap(new[1], nat.v[1])]
    for e in cf.pool:
        if e.tag == CLASS:
            e.v[0] = remap(names.classref(e.v[0].v[0]), e.v[0])


def check_names(cf, first, second, library):
    """Refuse names that the original tools could not have given a method. Constructors
    and methods inherited from the library keep their names, and no other method gets one
    of those names."""
    owner = cf.this.v[0].v[0]
    for m in cf.methods:
        name, desc = m.name.v[0], m.desc.v[0]
        mid = first.member(owner, name, desc)
        final = second.member(first.cls(owner), mid, first.desc(desc))
        fixed = name[:1] == b'<' or (name, desc) in library
        for new in (mid, final):
            if new not in (name, REMOVED) and (fixed or new[:1] == b'<' or (new, desc) in library):
                raise SystemExit('%s.%s%s cannot be renamed to %s' % tuple(
                    x.decode() for x in (owner, name, desc, new)))


def drop_unused(cf):
    used = set()

    def mark(e):
        if e and id(e) not in used:
            used.add(id(e))
            for x in e.v:
                if isinstance(x, Entry):
                    mark(x)

    def attrs(items):
        for a in items:
            mark(a.name)
            for x in getattr(a, 'classes', []) + [getattr(a, 'value', None)]:
                mark(x)
            for x in list(getattr(a, 'consts', {}).values()) + [h[3] for h in getattr(a, 'handlers', [])]:
                mark(x)
            attrs(getattr(a, 'attrs', []))

    for e in [cf.this, cf.super] + cf.interfaces:
        mark(e)
    for m in cf.fields + cf.methods:
        mark(m.name)
        mark(m.desc)
        attrs(m.attrs)
    attrs(cf.attrs)
    cf.pool = [e for e in cf.pool if id(e) in used]


def proguard(cf, names):
    """Remove unused members, then rename again, appending any string or
    name-and-type that does not exist yet."""
    owner = cf.this.v[0].v[0]

    def kept(m):
        return names.member(owner, m.name.v[0], m.desc.v[0]) != REMOVED

    cf.fields = list(filter(kept, cf.fields))
    cf.methods = list(filter(kept, cf.methods))
    drop_unused(cf)

    def string(s):
        for e in cf.pool:
            if e.tag == UTF8 and e.v[0] == s:
                return e
        cf.pool.append(Entry(UTF8, s))
        return cf.pool[-1]

    def nat(name, desc):
        for e in cf.pool:
            if e.tag == NAT and e.v[0].v[0] == name and e.v[1].v[0] == desc:
                return e
        e = Entry(NAT, string(name), string(desc))
        cf.pool.append(e)
        return e

    # Look up the renamed references before anything they depend on changes.
    renamed = {}
    for e in cf.pool:
        if e.tag in REFS:
            owner, name, desc = e.v[0].v[0].v[0], e.v[1].v[0].v[0], e.v[1].v[1].v[0]
            if (owner, name, desc) in names.members:
                renamed[id(e)] = names.members[owner, name, desc]
    for m in cf.fields + cf.methods:
        desc = m.desc.v[0]
        m.name = string(names.member(owner, m.name.v[0], desc))
        m.desc = string(names.desc(desc))
    for e in list(cf.pool):
        if e.tag == NAT:
            e.v[1] = string(names.desc(e.v[1].v[0]))
    for e in list(cf.pool):
        if id(e) in renamed:
            e.v[1] = nat(renamed[id(e)], e.v[1].v[1].v[0])
        elif e.tag == CLASS:
            e.v[0] = string(names.classref(e.v[0].v[0]))
    drop_unused(cf)


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument('classes', type=pathlib.Path, help='directory of javac output')
    ap.add_argument('maps', type=pathlib.Path, help='directory of .map files')
    ap.add_argument('out', type=pathlib.Path)
    ap.add_argument('--lib', nargs='+', required=True, help='API jars, for the class hierarchy')
    ap.add_argument('--retroguard', metavar='JAR', help='run this RetroGuard 1.1 instead of imitating it')
    ap.add_argument('--proguard', metavar='JAR', help='run this ProGuard 2.1 instead of imitating it')
    ap.add_argument('--preverify', metavar='PROGRAM', help='run this preverify instead of imitating it')
    args = ap.parse_args()
    first, second, owners = load_maps(sorted(args.maps.glob('*.map')))
    args.out.mkdir(parents=True, exist_ok=True)
    hierarchy, paths, classes = Hierarchy(args.lib), [], []
    for path in sorted(args.classes.glob('*.class')):
        if path.stem not in owners:
            raise SystemExit('no mapping for class %s' % path.stem)
        if owners[path.stem].encode() == REMOVED:
            continue
        cf = ClassFile(path.read_bytes())
        check_names(cf, first, second, hierarchy.inherited(cf))
        paths.append(path)
        classes.append(cf)
    if args.retroguard:
        classes = realretroguard.run(paths, first, args.retroguard, args.lib, hierarchy, args.out.parent / 'retroguard')
    else:
        for cf in classes:
            retroguard(cf, first)
    if args.proguard:
        classes = realproguard.run(classes, second, args.proguard, args.lib, args.out.parent / 'proguard')
    else:
        for cf in classes:
            proguard(cf, second)
    if args.preverify:
        classes = realpreverify.run(classes, args.preverify, args.lib, args.out.parent / 'preverify')
    else:
        for cf in classes:
            hierarchy.add(cf)
        for cf in classes:
            add_stackmaps(cf, hierarchy)
    for cf in classes:
        (args.out / (cf.this.v[0].v[0].decode() + '.class')).write_bytes(cf.write())


if __name__ == '__main__':
    main()
