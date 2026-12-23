#!/usr/bin/env python3
"""Turn javac output into the class files the original build produced.

The original toolchain, inferred from the constant pools of the shipped classes:

    javac -g  ->  RetroGuard  ->  ProGuard (< 3, -overloadaggressively)  ->  preverify

This models what those tools do to a class file; see docs/pipeline.md.
"""
import argparse
import pathlib
import re

from classfile import CLASS, NAT, REFS, STRING, UTF8, ClassFile, Entry
from stackmap import Hierarchy, add_stackmaps


REMOVED = b'-'  # final name of members that ProGuard dropped as unused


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


def javac_layout(cf):
    """Rebuild the pool in the order javac 1.3/1.4 writes it."""
    pool, seen = [], {}

    def put(e):
        k = e.key()
        if k not in seen:
            seen[k] = e
            pool.append(e)
        return seen[k]

    for a in cf.codes():
        for p in sorted(a.consts):
            a.consts[p] = put(a.consts[p])
        a.handlers = [(s, e, h, t and put(t)) for s, e, h, t in a.handlers]
    cf.this, cf.super = put(cf.this), put(cf.super)
    cf.interfaces = [put(i) for i in cf.interfaces]

    def attrs(items):
        for a in items:
            a.name = put(a.name)
            for field in ('value', 'source'):
                if hasattr(a, field):
                    setattr(a, field, put(getattr(a, field)))
            for field in ('classes', 'names'):
                if hasattr(a, field):
                    setattr(a, field, [put(x) for x in getattr(a, field)])
            attrs(getattr(a, 'attrs', []))

    for m in cf.fields + cf.methods:
        m.name, m.desc = put(m.name), put(m.desc)
        attrs(m.attrs)
    attrs(cf.attrs)
    for e in pool:  # grows while iterating: referenced entries follow their users
        e.v = [put(x) if isinstance(x, Entry) else x for x in e.v]
    cf.pool = pool
    cf.major, cf.minor = 45, 3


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
    ap.add_argument('--stubs', type=pathlib.Path, help='placeholders for classes not decompiled yet')
    args = ap.parse_args()
    first, second, owners = load_maps(sorted(args.maps.glob('*.map')))
    args.out.mkdir(parents=True, exist_ok=True)
    hierarchy, built = Hierarchy(args.lib), []
    stubs = sorted(args.stubs.glob('*.class')) if args.stubs else []
    for path in stubs + sorted(args.classes.glob('*.class')):
        if path.stem not in owners:
            raise SystemExit('no mapping for class %s' % path.stem)
        cf = ClassFile(path.read_bytes())
        javac_layout(cf)
        retroguard(cf, first)
        proguard(cf, second)
        hierarchy.add(cf)
        if path not in stubs:
            built.append((args.out / (owners[path.stem] + '.class'), cf))
    for path, cf in built:
        add_stackmaps(cf, hierarchy)
        path.write_bytes(cf.write())


if __name__ == '__main__':
    main()
