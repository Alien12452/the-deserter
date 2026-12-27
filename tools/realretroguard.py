"""Run the real RetroGuard 1.1 with the names from the maps; see docs/pipeline.md."""
import shutil
import subprocess
import zipfile

from classfile import ClassFile


def write_stubs(libs, out):
    """RetroGuard loads the superclasses of the game to see which names it must keep. The
    API classes would call the phone when they are loaded, so leave out their static
    initializers."""
    seen = set()
    with zipfile.ZipFile(out, 'w') as stubs:
        for lib in libs:
            with zipfile.ZipFile(lib) as z:
                for name in z.namelist():
                    # Java has its own java.* classes
                    if not name.endswith('.class') or name.startswith('java/') or name in seen:
                        continue
                    seen.add(name)
                    cf = ClassFile(z.read(name))
                    cf.methods = [m for m in cf.methods if m.name.v[0] != b'<clinit>']
                    cf.attrs = []
                    for m in cf.fields + cf.methods:
                        m.attrs = [a for a in m.attrs if a.name.v[0] in (b'Code', b'Exceptions', b'ConstantValue')]
                    for a in cf.codes():
                        a.attrs = []
                    stubs.writestr(name, cf.write())


def script(classes, names, hierarchy):
    """A script file that sets the name of everything RetroGuard may rename."""
    lines = []
    for cf in classes:
        owner = cf.this.v[0].v[0]
        inherited = hierarchy.inherited(cf)
        lines.append('.class_map %s %s' % (owner.decode(), names.cls(owner).decode()))
        for m in cf.fields:
            name, desc = m.name.v[0], m.desc.v[0]
            lines.append('.field_map %s/%s %s' % tuple(x.decode() for x in (
                owner, name, names.member(owner, name, desc))))
        for m in cf.methods:
            name, desc = m.name.v[0], m.desc.v[0]
            if name[:1] != b'<' and (name, desc) not in inherited:
                lines.append('.method_map %s/%s %s %s' % tuple(x.decode() for x in (
                    owner, name, desc, names.member(owner, name, desc))))
    return '\n'.join(lines) + '\n'


def run(paths, names, jar, libs, hierarchy, work):
    """Rename the classes together. The files in work are kept, to look at."""
    shutil.rmtree(work, ignore_errors=True)
    work.mkdir(parents=True)
    source, result, api = work / 'in.jar', work / 'out.jar', work / 'api.jar'
    write_stubs(libs, api)
    with zipfile.ZipFile(source, 'w') as z:
        z.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\n\r\n')
        for path in paths:
            z.writestr(path.name, path.read_bytes())
    classes = [ClassFile(path.read_bytes()) for path in paths]
    (work / 'script.rgs').write_text(script(classes, names, hierarchy))
    command = ['java', '-cp', '%s:%s' % (jar, api), 'RetroGuard', source, result, work / 'script.rgs', work / 'log.txt']
    done = subprocess.run([str(x) for x in command], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    if done.returncode or not result.is_file():
        raise SystemExit('RetroGuard failed; see %s\n%s' % (work / 'log.txt', done.stdout))
    with zipfile.ZipFile(result) as z:
        return [ClassFile(z.read(names.cls(p.stem.encode()).decode() + '.class')) for p in paths]
