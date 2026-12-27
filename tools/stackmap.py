"""Generate CLDC StackMap attributes the way Sun's preverify tool does.

A forward dataflow pass infers the type of every local and stack slot; a frame
is written for each branch target and exception handler.
"""
import io
import re
import struct
import zipfile

from classfile import (CLASS, DOUBLE, FLOAT, INT, LONG, STRING, UTF8, Attr, ClassFile, Entry,
                       instructions)

TOP, INTEGER, FLT, DBL, LNG, NULL, INIT_THIS = 'top', 'int', 'float', 'double', 'long', 'null', 'initthis'
CODES = {TOP: 0, INTEGER: 1, FLT: 2, DBL: 3, LNG: 4, NULL: 5, INIT_THIS: 6}
HALF = 'half'  # second slot of a long or double
OBJECT = b'java/lang/Object'


class Hierarchy:
    """Superclasses, interface flags and methods of the library and game classes."""
    def __init__(self, jars):
        self.info, self.interfaces, self.methods = {}, {}, {}
        for jar in jars:
            with zipfile.ZipFile(jar) as z:
                for n in z.namelist():
                    if n.endswith('.class'):
                        self.add(ClassFile(z.read(n)))

    def add(self, cf):
        name = cf.this.v[0].v[0]
        self.info[name] = (cf.super.v[0].v[0] if cf.super else None, bool(cf.access & 0x200))
        self.interfaces[name] = [e.v[0].v[0] for e in cf.interfaces]
        self.methods[name] = {(m.name.v[0], m.desc.v[0]) for m in cf.methods if not m.access & 2}

    def inherited(self, cf):
        """Name and descriptor of each method that a class gets from the library."""
        out, todo = set(), [cf.super.v[0].v[0]] + [e.v[0].v[0] for e in cf.interfaces]
        while todo:
            name = todo.pop()
            if name in self.info:
                out |= self.methods[name]
                todo += self.interfaces[name] + ([self.info[name][0]] if self.info[name][0] else [])
        return out

    def supers(self, name):
        out = []
        while name:
            out.append(name)
            if name not in self.info:
                raise KeyError('unknown class %s' % name.decode())
            name = self.info[name][0]
        return out

    def common(self, a, b):
        """a and b are class names in constant pool form, arrays included."""
        if a[:1] == b'[' and b[:1] == b'[':
            x, y = a[1:], b[1:]
            if x[:1] in b'L[' and y[:1] in b'L[':
                x, y = [t[1:-1] if t[:1] == b'L' else t for t in (x, y)]
                m = self.common(x, y)
                return b'[' + (m if m[:1] == b'[' else b'L' + m + b';')
            return OBJECT
        if a[:1] == b'[' or b[:1] == b'[' or self.info[a][1] or self.info[b][1]:
            return OBJECT
        chain = self.supers(a)
        return next(s for s in self.supers(b) if s in chain)


def merge(h, a, b):
    if a == b:
        return a
    if isinstance(a, bytes) and b == NULL:
        return a
    if isinstance(b, bytes) and a == NULL:
        return b
    if isinstance(a, bytes) and isinstance(b, bytes):
        return h.common(a, b)
    return TOP


def desc_types(desc):
    """(argument slot types, return slot types) of a method descriptor."""
    def one(d):
        c = d[:1]
        if c in b'BCSZI':
            return [INTEGER]
        return {b'F': [FLT], b'J': [LNG, HALF], b'D': [DBL, HALF], b'V': []}.get(c) or \
            ([] if c == b'V' else [d if c == b'[' else d[1:-1]])
    args, ret = re.fullmatch(rb'\((.*)\)(.*)', desc).groups()
    return [t for d in re.findall(rb'\[*(?:L[^;]+;|[A-Z])', args) for t in one(d)], one(ret)


def field_types(desc):
    return desc_types(b'()' + desc)[1]


PRIM_ARRAYS = {4: b'[Z', 5: b'[C', 6: b'[F', 7: b'[D', 8: b'[B', 9: b'[S', 10: b'[I', 11: b'[J'}
I, F, D, L = [INTEGER], [FLT], [DBL, HALF], [LNG, HALF]
# opcode: (slots popped, types pushed)
SIMPLE = {0: (0, []), 1: (0, [NULL]), 16: (0, I), 17: (0, I), 190: (1, I), 193: (1, I), 194: (1, []), 195: (1, []),
          46: (2, I), 47: (2, L), 48: (2, F), 49: (2, D), 51: (2, I), 52: (2, I), 53: (2, I),
          79: (3, []), 80: (4, []), 81: (3, []), 82: (4, []), 83: (3, []), 84: (3, []), 85: (3, []), 86: (3, []),
          87: (1, []), 88: (2, []), 148: (4, I), 149: (2, I), 150: (2, I), 151: (4, I), 152: (4, I),
          170: (1, []), 171: (1, []), 167: (0, []), 200: (0, []), 198: (1, []), 199: (1, []), 132: (0, [])}
SIMPLE.update({o: (0, I) for o in range(2, 9)})
SIMPLE.update({o: (0, L) for o in (9, 10)})
SIMPLE.update({o: (0, F) for o in (11, 12, 13)})
SIMPLE.update({o: (0, D) for o in (14, 15)})
for _o in range(96, 116):
    SIMPLE[_o] = [(2, I), (4, L), (2, F), (4, D)][_o % 4]
for _o in range(116, 120):
    SIMPLE[_o] = [(1, I), (2, L), (1, F), (2, D)][_o % 4]
SIMPLE.update({o: (2, I) for o in (120, 122, 124, 126, 128, 130)})
SIMPLE.update({o: (3, L) for o in (121, 123, 125)})
SIMPLE.update({o: (4, L) for o in (127, 129, 131)})
SIMPLE.update(dict(zip(range(133, 148), [(1, L), (1, F), (1, D), (2, I), (2, F), (2, D), (1, I), (1, L), (1, D),
                                         (2, I), (2, L), (2, F), (1, I), (1, I), (1, I)])))
SIMPLE.update({o: (1, []) for o in range(153, 159)})
SIMPLE.update({o: (2, []) for o in range(159, 167)})
# stack shuffles: slots taken from the top, and the order they are put back
SHUFFLE = {89: (1, (0, 0)), 90: (2, (1, 0, 1)), 91: (3, (2, 0, 1, 2)), 92: (2, (0, 1, 0, 1)),
           93: (3, (1, 2, 0, 1, 2)), 94: (4, (2, 3, 0, 1, 2, 3)), 95: (2, (1, 0))}
LOADS = {21: I, 22: L, 23: F, 24: D}


def frames(cf, method, code, h):
    owner = cf.this.v[0].v[0]
    text = code.code
    s2 = lambda p: struct.unpack_from('>h', text, p)[0]
    s4 = lambda p: struct.unpack_from('>i', text, p)[0]
    size = {p: n for p, _, n in instructions(text)}
    args, _ = desc_types(method.desc.v[0])
    if not method.access & 8:
        args = [INIT_THIS if method.name.v[0] == b'<init>' and owner != OBJECT else owner] + args
    states, targets, work = {0: (args, [])}, set(), [0]

    def flow(to, locs, stack):
        if to not in states:
            states[to] = (list(locs), list(stack))
        else:
            ol, os = states[to]
            if len(os) != len(stack):
                raise ValueError('stack depth mismatch at %d' % to)
            nl = [merge(h, x, y) for x, y in zip(ol, locs)]
            ns = [merge(h, x, y) for x, y in zip(os, stack)]
            if (nl, ns) == (ol, os):
                return
            states[to] = (nl, ns)
        if to not in work:
            work.append(to)

    while work:
        p = min(work)
        work.remove(p)
        locs, st = map(list, states[p])
        op, n = text[p], size[p]
        for s, e, hp, t in code.handlers:
            targets.add(hp)
            if s <= p < e:
                flow(hp, locs, [t.v[0].v[0] if t else b'java/lang/Throwable'])
        nxt, jumps = p + n, []

        def pop(k):
            out = st[len(st) - k:]
            del st[len(st) - k:]
            return out

        def store(i, types):
            while len(locs) < i + len(types):
                locs.append(TOP)
            if locs[i] == HALF:
                locs[i - 1] = TOP
            end = i + len(types)
            if end < len(locs) and locs[end] == HALF:
                locs[end] = TOP
            locs[i:end] = types

        wide = op == 196
        o = text[p + 1] if wide else op
        idx = (lambda: int.from_bytes(text[p + 2:p + 4], 'big')) if wide else (lambda: text[p + 1])
        if o in SHUFFLE:
            k, order = SHUFFLE[o]
            top = pop(k)
            st += [top[i] for i in order]
        elif o in LOADS:
            st += LOADS[o]
        elif 26 <= o <= 41:
            st += LOADS[21 + (o - 26) // 4]
        elif o == 25 or 42 <= o <= 45:
            st.append(locs[idx() if o == 25 else o - 42])
        elif o == 50:
            pop(1)
            a = pop(1)[0]
            st += [NULL] if a == NULL else field_types(a[1:])
        elif 54 <= o <= 58 or 59 <= o <= 78:
            i, kind = (idx(), o - 54) if o <= 58 else ((o - 59) % 4, (o - 59) // 4)
            store(i, pop(2 if kind in (1, 3) else 1))
        elif o == 132:
            pass
        elif o in (18, 19, 20):
            st += {INT: I, FLOAT: F, LONG: L, DOUBLE: D, STRING: [b'java/lang/String']}[code.consts[p].tag]
        elif 178 <= o <= 181:
            t = field_types(code.consts[p].v[1].v[1].v[0])
            if o in (179, 181):
                pop(len(t))
            if o in (180, 181):
                pop(1)
            if o in (178, 180):
                st += t
        elif 182 <= o <= 185:
            ref = code.consts[p]
            a, r = desc_types(ref.v[1].v[1].v[0])
            pop(len(a))
            if o != 184:
                obj = pop(1)[0]
                if ref.v[1].v[0].v[0] == b'<init>':
                    new = owner if obj == INIT_THIS else obj[2]
                    locs, st[:] = [new if x == obj else x for x in locs], [new if x == obj else x for x in st]
            st += r
        elif o == 187:
            st.append(('new', p, code.consts[p].v[0].v[0]))
        elif o == 188:
            pop(1)
            st.append(PRIM_ARRAYS[text[p + 1]])
        elif o == 189:
            pop(1)
            c = code.consts[p].v[0].v[0]
            st.append(b'[' + (c if c[:1] == b'[' else b'L' + c + b';'))
        elif o == 192:
            pop(1)
            st.append(code.consts[p].v[0].v[0])
        elif o == 197:
            pop(text[p + 3])
            st.append(code.consts[p].v[0].v[0])
        elif o == 191 or 172 <= o <= 177:
            nxt = None
        elif o in (168, 169, 201):
            raise NotImplementedError('jsr/ret at %d' % p)
        else:
            k, push = SIMPLE[o]
            pop(k)
            st += push
        if 153 <= o <= 167 or o in (198, 199):
            jumps = [p + s2(p + 1)]
        elif o == 200:
            jumps = [p + s4(p + 1)]
        elif o in (170, 171):
            q = (p + 4) & ~3
            jumps = [p + s4(q)]
            if o == 170:
                jumps += [p + s4(q + 12 + 4 * i) for i in range(s4(q + 8) - s4(q + 4) + 1)]
            else:
                jumps += [p + s4(q + 12 + 8 * i) for i in range(s4(q + 4))]
        if o in (167, 200, 170, 171):
            nxt = None
        targets.update(jumps)
        for t in jumps + ([nxt] if nxt is not None else []):
            flow(t, locs, st)
    out = []
    for t in sorted(targets & states.keys()):
        locs, stack = states[t]
        while locs and locs[-1] == TOP:
            locs = locs[:-1]
        out.append((t, locs, stack))
    return out


def add_stackmaps(cf, h):
    """Append StackMap attributes. New constants go at the end of the pool:
    classes first, then the attribute name, then the names of those classes."""
    classes = {e.v[0].v[0]: e for e in cf.pool if e.tag == CLASS}
    strings = {e.v[0]: e for e in cf.pool if e.tag == UTF8}
    late = []

    def cls(name):
        if name not in classes:
            if name not in strings:
                strings[name] = Entry(UTF8, name)
                late.append(strings[name])
            classes[name] = Entry(CLASS, strings[name])
            cf.pool.append(classes[name])
        return classes[name]

    def item(t):
        if isinstance(t, bytes):
            return 7, cls(t)
        if isinstance(t, tuple):
            return 8, t[1]
        return CODES[t], None

    attr_name = Entry(UTF8, b'StackMap')
    used = False
    for m in cf.methods:
        for a in m.attrs:
            if a.name.v[0] != b'Code':
                continue
            rows = [(pc, *([item(t) for t in types if t != HALF] for types in (locs, stack)))
                    for pc, locs, stack in frames(cf, m, a, h)]
            if rows:
                at = Attr(attr_name)
                at.frames, used = rows, True
                a.attrs.append(at)
    if used:
        cf.pool += [attr_name] + late
