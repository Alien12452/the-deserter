"""Minimal class file reader/writer whose constant pool is a list of objects.

Entries refer to each other by object, so passes can reorder the pool freely.
"""
import struct

UTF8, INT, FLOAT, LONG, DOUBLE, CLASS, STRING = 1, 3, 4, 5, 6, 7, 8
FIELD, METHOD, IMETHOD, NAT = 9, 10, 11, 12
REFS = (FIELD, METHOD, IMETHOD)
WIDE = (LONG, DOUBLE)


class Entry:
    def __init__(self, tag, *v):
        self.tag, self.v, self.refs = tag, list(v), 0

    def key(self):
        return (self.tag,) + tuple(x.key() if isinstance(x, Entry) else x for x in self.v)


class Member:
    def __init__(self, access, name, desc, attrs):
        self.access, self.name, self.desc, self.attrs = access, name, desc, attrs


class Attr:
    """name plus raw data, or for Code/Exceptions the decoded fields."""
    def __init__(self, name, data=b''):
        self.name, self.data = name, data


class Reader:
    def __init__(self, data):
        self.d, self.p = data, 0

    def take(self, n):
        if self.p + n > len(self.d):
            raise ValueError('truncated class file')
        self.p += n
        return self.d[self.p - n:self.p]

    def u(self, n):
        return int.from_bytes(self.take(n), 'big')


# Operand lengths by opcode; None marks the variable-length instructions.
OPLEN = [0] * 256
for _r, _n in (((16, 17), 1), ((17, 18), 2), ((18, 19), 1), ((19, 21), 2), ((21, 26), 1),
               ((54, 59), 1), ((132, 133), 2), ((153, 169), 2), ((169, 170), 1),
               ((178, 185), 2), ((185, 187), 4), ((187, 188), 2), ((188, 189), 1),
               ((189, 190), 2), ((192, 194), 2), ((197, 198), 3), ((198, 200), 2),
               ((200, 202), 4)):
    for _i in range(*_r):
        OPLEN[_i] = _n
OPLEN[170] = OPLEN[171] = OPLEN[196] = None
CP_OPS = {18, 19, 20, 187, 189, 192, 193, 197, *range(178, 186)}
BRANCH_OPS = {*range(153, 172), *range(198, 202)}


def instructions(code):
    """Yield (offset, opcode, length)."""
    p = 0
    while p < len(code):
        op, n = code[p], OPLEN[code[p]]
        if op > 201:
            raise ValueError('bad opcode %d at %d' % (op, p))
        if n is None:
            if op == 196:
                n = 5 if code[p + 1] == 132 else 3
            else:
                q = (p + 4) & ~3
                if op == 170:
                    lo, hi = struct.unpack_from('>ii', code, q + 4)
                    n = q + 12 + 4 * (hi - lo + 1) - p - 1
                else:
                    n = q + 8 + 8 * struct.unpack_from('>i', code, q + 4)[0] - p - 1
        yield p, op, n + 1
        p += n + 1


class ClassFile:
    def __init__(self, data):
        r = Reader(data)
        if r.u(4) != 0xCAFEBABE:
            raise ValueError('not a class file')
        self.minor, self.major = r.u(2), r.u(2)
        n = r.u(2)
        raw, i = [None] * n, 1
        while i < n:
            t = r.u(1)
            if t == UTF8:
                e = Entry(t, r.take(r.u(2)))
            elif t in (INT, FLOAT):
                e = Entry(t, r.take(4))
            elif t in WIDE:
                e = Entry(t, r.take(8))
            elif t in (CLASS, STRING):
                e = Entry(t, r.u(2))
            elif t in REFS or t == NAT:
                e = Entry(t, r.u(2), r.u(2))
            else:
                raise ValueError('unsupported constant tag %d' % t)
            raw[i] = e
            i += 2 if t in WIDE else 1
        self.pool = [e for e in raw if e]
        for e in self.pool:
            e.v = [raw[x] if isinstance(x, int) else x for x in e.v]
        self.cp = raw
        self.access = r.u(2)
        self.this, self.super = raw[r.u(2)], raw[r.u(2)]
        self.interfaces = [raw[r.u(2)] for _ in range(r.u(2))]
        self.fields = [self._member(r) for _ in range(r.u(2))]
        self.methods = [self._member(r) for _ in range(r.u(2))]
        self.attrs = self._attrs(r)
        if r.p != len(data):
            raise ValueError('trailing data')

    def _member(self, r):
        return Member(r.u(2), self.cp[r.u(2)], self.cp[r.u(2)], self._attrs(r))

    def _attrs(self, r):
        return [self._attr(r) for _ in range(r.u(2))]

    def _attr(self, r):
        a = Attr(self.cp[r.u(2)])
        a.data = r.take(r.u(4))
        b = Reader(a.data)
        kind = a.name.v[0]
        if kind == b'Code':
            a.stack, a.locals = b.u(2), b.u(2)
            a.code = bytearray(b.take(b.u(4)))
            a.consts = {p: self.cp[self._operand(a.code, p, op)]
                        for p, op, _ in instructions(a.code) if op in CP_OPS}
            a.handlers = [(b.u(2), b.u(2), b.u(2), self.cp[b.u(2)]) for _ in range(b.u(2))]
            a.attrs = self._attrs(b)
        elif kind == b'Exceptions':
            a.classes = [self.cp[b.u(2)] for _ in range(b.u(2))]
        elif kind == b'ConstantValue':
            a.value = self.cp[b.u(2)]
        elif kind == b'SourceFile':
            a.source = self.cp[b.u(2)]
        elif kind == b'LocalVariableTable':
            a.names = []
            for _ in range(b.u(2)):
                b.take(4)
                a.names += [self.cp[b.u(2)], self.cp[b.u(2)]]
                b.take(2)
        elif kind == b'StackMap':
            def types():
                out = []
                for _ in range(b.u(2)):
                    t = b.u(1)
                    out.append((t, self.cp[b.u(2)] if t == 7 else b.u(2) if t == 8 else None))
                return out
            a.frames = [(b.u(2), types(), types()) for _ in range(b.u(2))]
        return a

    @staticmethod
    def _operand(code, p, op):
        return code[p + 1] if op == 18 else int.from_bytes(code[p + 1:p + 3], 'big')

    def codes(self):
        return [a for m in self.methods for a in m.attrs if a.name.v[0] == b'Code']

    def write(self):
        index, n = {}, 1
        for e in self.pool:
            index[id(e)] = n
            n += 2 if e.tag in WIDE else 1

        def u2(x):
            return struct.pack('>H', x)

        def ref(e):
            return u2(index[id(e)] if e else 0)

        def attrs(items):
            return u2(len(items)) + b''.join(map(attr, items))

        def attr(a):
            kind = a.name.v[0]
            if kind == b'Code':
                code = bytearray(a.code)
                for p, e in a.consts.items():
                    i = index[id(e)]
                    if code[p] == 18:
                        if i > 255:
                            raise NotImplementedError('ldc index above 255')
                        code[p + 1] = i
                    else:
                        code[p + 1:p + 3] = u2(i)
                body = struct.pack('>HHI', a.stack, a.locals, len(code)) + bytes(code)
                body += u2(len(a.handlers))
                for s, e, h, t in a.handlers:
                    body += struct.pack('>HHH', s, e, h) + ref(t)
                body += attrs(a.attrs)
            elif kind == b'Exceptions':
                body = u2(len(a.classes)) + b''.join(map(ref, a.classes))
            elif kind == b'ConstantValue':
                body = ref(a.value)
            elif kind == b'StackMap':
                body = u2(len(a.frames))
                for pc, *rows in a.frames:
                    body += u2(pc)
                    for row in rows:
                        body += u2(len(row))
                        for t, x in row:
                            body += bytes([t]) + (ref(x) if t == 7 else u2(x) if t == 8 else b'')
            else:
                raise NotImplementedError('cannot write attribute %r' % kind)
            return ref(a.name) + struct.pack('>I', len(body)) + body

        def member(m):
            return u2(m.access) + ref(m.name) + ref(m.desc) + attrs(m.attrs)

        out = struct.pack('>IHHH', 0xCAFEBABE, self.minor, self.major, n)
        for e in self.pool:
            out += bytes([e.tag])
            if e.tag == UTF8:
                out += u2(len(e.v[0])) + e.v[0]
            else:
                out += b''.join(ref(x) if isinstance(x, Entry) else x for x in e.v)
        out += u2(self.access) + ref(self.this) + ref(self.super)
        out += u2(len(self.interfaces)) + b''.join(map(ref, self.interfaces))
        out += u2(len(self.fields)) + b''.join(map(member, self.fields))
        out += u2(len(self.methods)) + b''.join(map(member, self.methods))
        return out + attrs(self.attrs)
