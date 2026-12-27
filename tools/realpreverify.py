"""Run the real preverify of the Wireless Toolkit; see docs/pipeline.md."""
import pathlib
import shutil
import subprocess
import zipfile

from classfile import ClassFile


def run(classes, program, libs, work):
    """Add the StackMap attributes. The files in work are kept, to look at."""
    shutil.rmtree(work, ignore_errors=True)
    api, source, result = work / 'api', work / 'in', work / 'out'
    for d in (api, source, result):
        d.mkdir(parents=True)
    # It cannot read jars. If two have the same class, keep the one of the first jar, as in
    # a class path.
    for lib in reversed(libs):
        with zipfile.ZipFile(lib) as z:
            z.extractall(api)
    names = [cf.this.v[0].v[0].decode() for cf in classes]
    for name, cf in zip(names, classes):
        (source / (name + '.class')).write_bytes(cf.write())
    program = pathlib.Path(program).resolve()
    command = [program]
    # It is a 32-bit program. Use the C library next to it, if there is one.
    lib32 = program.parent / 'lib32'
    if (lib32 / 'ld-linux.so.2').is_file():
        command = [lib32 / 'ld-linux.so.2', '--library-path', lib32, program]
    command += ['-classpath', '%s:%s' % (api, source), '-d', result, source]
    try:
        done = subprocess.run([str(x) for x in command], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    except OSError as e:
        raise SystemExit('cannot run %s: %s\nIt needs 32-bit libraries; see docs/pipeline.md.' % (program, e))
    (work / 'log.txt').write_text(done.stdout)
    if done.returncode or any(not (result / (n + '.class')).is_file() for n in names):
        raise SystemExit('preverify failed:\n' + done.stdout)
    return [ClassFile((result / (n + '.class')).read_bytes()) for n in names]
