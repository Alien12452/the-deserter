"""Run the real ProGuard 2.1 with the names from the maps; see docs/pipeline.md."""
import re
import subprocess
import zipfile

from classfile import ClassFile

PRIMITIVES = {'V': 'void', 'Z': 'boolean', 'B': 'byte', 'C': 'char', 'S': 'short', 'I': 'int', 'J': 'long',
              'F': 'float', 'D': 'double'}


def external_type(desc):
    """A type as it is written in source, such as int[] for [I."""
    base = desc.lstrip('[')
    name = PRIMITIVES.get(base) or base[1:-1].replace('/', '.')
    return name + '[]' * (len(desc) - len(base))


def mapping(classes, names):
    """A mapping file for -applymapping. Members without a final name are left out, so
    ProGuard would choose their names if it did not remove them."""
    lines = []
    for cf in classes:
        owner = cf.this.v[0].v[0]
        lines.append('%s -> %s:' % (owner.decode(), names.cls(owner).decode()))
        for m in cf.fields + cf.methods:
            name, desc = m.name.v[0], m.desc.v[0]
            final = names.member(owner, name, desc)
            if name[:1] == b'<' or final == b'-':
                continue
            name, desc = name.decode(), desc.decode()
            if desc[0] == '(':
                params, desc = desc[1:].split(')')
                name += '(%s)' % ','.join(external_type(p) for p in re.findall(r'\[*(?:L[^;]+;|.)', params))
            # ProGuard 2.1 ignores members without line numbers, even fields
            lines.append('    1:1:%s %s -> %s' % (external_type(desc), name, final.decode()))
    return '\n'.join(lines) + '\n'


def run(classes, names, jar, libs, work):
    """Shrink and rename the classes together. The files in work are kept, to look at."""
    work.mkdir(parents=True, exist_ok=True)
    source, result = work / 'in.jar', work / 'out.jar'
    result.unlink(missing_ok=True)
    with zipfile.ZipFile(source, 'w') as z:
        for cf in classes:
            z.writestr(cf.this.v[0].v[0].decode() + '.class', cf.write())
    (work / 'names.map').write_text(mapping(classes, names))
    command = ['java', '-cp', jar, 'proguard.ProGuard',
               '-injars', source, '-outjars', result, '-libraryjars', ':'.join(libs),
               '-keep', 'public class * extends javax.microedition.midlet.MIDlet',
               '-overloadaggressively', '-dontusemixedcaseclassnames',
               '-applymapping', work / 'names.map', '-printmapping', work / 'result.map']
    done = subprocess.run([str(x) for x in command], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    (work / 'log.txt').write_text(done.stdout)
    if done.returncode or not result.is_file():
        raise SystemExit('ProGuard failed:\n' + done.stdout)
    with zipfile.ZipFile(result) as z:
        return [ClassFile(z.read(n)) for n in sorted(z.namelist()) if n.endswith('.class')]
