"""JDK 25 experiment; writes only fresh build/experiments/005-java-text-effects output.

Two overlays compile five mechanically adapted current implementation files. They
shadow staged classes ONLY in experiment subprocesses. No tracked production edits.
The second overlay deliberately lacks null-result fences: it is a negative control.
"""
import argparse
import datetime
import difflib
import os
from pathlib import Path
import subprocess
import uuid

parser = argparse.ArgumentParser()
parser.add_argument('--jdk', required=True, type=Path)
args = parser.parse_args()
root = Path.cwd().resolve()
here = root / 'specs/experiments/005-java-text-effects'
assert (root / 'AGENTS.md').is_file() and here.is_dir(), 'Run from ceylon-fenix'
out = root / 'build/experiments/005-java-text-effects' / (
    datetime.datetime.now().strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print(out, flush=True)
env = os.environ.copy()
for key in ('JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS', 'CLASSPATH'):
    env.pop(key, None)
env['JAVA_HOME'] = str(args.jdk.resolve())
env['PATH'] = str(args.jdk / 'bin') + os.pathsep + env['PATH']
count = 0

def run(label, command, expected=0, cwd=root):
    global count
    p = subprocess.run([str(x) for x in command], cwd=cwd, env=env,
                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                       encoding='utf-8', errors='replace', timeout=300)
    (out / (label + '.log')).write_text(p.stdout, encoding='utf-8')
    print(label, 'exit', p.returncode, flush=True)
    assert p.returncode == expected if expected is not None else p.returncode != 0, p.stdout
    count += 1
    return p.stdout

def java(tool):
    return args.jdk / 'bin' / (tool + ('.exe' if os.name == 'nt' else ''))

run('version', [java('java'), '-version'])
run('stage', [root / ('gradlew.bat' if os.name == 'nt' else 'gradlew'),
              ':cli:prepareCompiler', '--offline', '--console=plain'])
cp = str(root / 'cli/build/parser/lib/*')
fixture = out / 'dependency'
fixture.mkdir()
run('fixtures', [java('javac'), '--release', '25', '-proc:none', '-d', fixture,
                 *sorted((here / 'fixtures').rglob('*.java'))])
# Compile separately: Java source cannot declare these class/package collisions in one task.
# Runtime binaries may legally coexist, and existing isolation fixes must survive new signatures.
for index, (package, name) in enumerate([
        ('', 'demo'), ('org.eclipse.ceylon.fenix.generated', 'java'),
        ('org.eclipse.ceylon.fenix.generated', 'demo'),
        ('org.eclipse.ceylon.fenix.generated', 'String')]):
    src = out / 'helper-sources' / str(index) / (name + '.java')
    src.parent.mkdir(parents=True)
    src.write_text((f'package {package}; ' if package else '') + f'public final class {name} {{}}', encoding='utf-8')
    run('helper-' + str(index), [java('javac'), '--release', '25', '-proc:none', '-d', fixture, src])
jar = out / 'dependency.jar'
run('jar', [java('jar'), '--create', '--file', jar, '-C', fixture, '.'])
probe = out / 'probe'
probe.mkdir()
run('probe-compile', [java('javac'), '--release', '25', '-proc:none', '-cp', cp,
                      '-d', probe, here / 'Probe.java', here / 'LibraryProbe.java', here / 'RangeProbe.java'])
run('baseline', [java('java'), '-cp', str(probe) + os.pathsep + cp, 'Probe',
                 'baseline', out / 'baseline-apps', fixture, here / 'program.ceylon'])
run('library-boundary', [java('java'), '-cp', str(probe) + os.pathsep + cp,
                         'LibraryProbe', out / 'library'])
run('range-feasibility', [java('java'), '-cp', probe, 'RangeProbe'])

interop = 'typechecker/src/main/java/org/eclipse/ceylon/fenix/interop/'
lowering = 'jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java'

def replace(text, old, new):
    assert text.count(old) == 1, ('Prototype patch anchor changed', old)
    return text.replace(old, new)

def overlay(name, results=False):
    folder = out / name
    sources = folder / 'src'
    classes = folder / 'classes'
    classes.mkdir(parents=True)
    edits = {}
    p = interop + 'JavaPrimitive.java'
    edits[p] = (root / p).read_text().replace('LONG, BOOLEAN', 'LONG, BOOLEAN, STRING, VOID')
    p = interop + 'JavaStaticTarget.java'
    s = (root / p).read_text()
    s = replace(s, 'p == JavaPrimitive.LONG ? "J" : "Z"',
        'switch(p) { case LONG -> "J"; case BOOLEAN -> "Z"; case STRING -> "Ljava/lang/String;"; case VOID -> throw new IllegalArgumentException("void parameter"); }')
    s = replace(s, 'result == JavaPrimitive.LONG ? "J" : "Z"',
        'switch(result) { case LONG -> "J"; case BOOLEAN -> "Z"; case STRING -> "Ljava/lang/String;"; case VOID -> "V"; }')
    edits[p] = s
    p = interop + 'JavaSymbolReader.java'
    s = (root / p).read_text()
    s = replace(s, 't.getKind() == TypeKind.BOOLEAN ? JavaPrimitive.BOOLEAN : null',
        '''t.getKind() == TypeKind.BOOLEAN ? JavaPrimitive.BOOLEAN
            : t.getKind() == TypeKind.VOID ? JavaPrimitive.VOID
            : t.getKind() == TypeKind.DECLARED && types.isSameType(t,
                elements.getTypeElement("java.lang.String").asType())
                && elements.getModuleOf(((DeclaredType)t).asElement()).getQualifiedName().contentEquals("java.base")
                ? JavaPrimitive.STRING : null''')
    if not results:
        s = replace(s, 'primitive(m.getReturnType()) == null || params.contains(null)',
            'primitive(m.getReturnType()) == null || primitive(m.getReturnType()) == JavaPrimitive.STRING || params.contains(null)')
    edits[p] = s
    p = interop + 'JavaInterop.java'
    s = (root / p).read_text()
    s = replace(s, 'return primitive == JavaPrimitive.LONG ? unit.getIntegerType() : unit.getBooleanType();',
        '''if (primitive == JavaPrimitive.STRING) {
            var type = unit.getStringType().clone();
            type.setUnderlyingType("java.lang.String"); return type;
        }
        return switch(primitive) { case LONG -> unit.getIntegerType();
            case BOOLEAN -> unit.getBooleanType(); case VOID -> unit.getAnythingType();
            case STRING -> throw new AssertionError(); };''')
    s = replace(s, 'method.setType(primitive(unit, target.result()));',
        '''method.setType(primitive(unit, target.result()));
                method.setDeclaredVoid(target.result() == JavaPrimitive.VOID);
                method.setUncheckedNullType(target.result() == JavaPrimitive.STRING);''')
    s = replace(s, 'value.setType(primitive(unit, kind)); value.setUnboxed(true);',
        '''var type = primitive(unit, kind);
                    if (kind == JavaPrimitive.STRING) {
                        type = unit.getOptionalType(type);
                        type.setUnderlyingType("java.lang.String");
                    }
                    value.setType(type); value.setUnboxed(true);''')
    edits[p] = s
    s = (root / lowering).read_text()
    s = replace(s, 'return p == JavaPrimitive.LONG ? Kind.INTEGER : Kind.BOOLEAN;',
        'return switch(p) { case LONG -> Kind.INTEGER; case BOOLEAN -> Kind.BOOLEAN; case STRING -> Kind.STRING; case VOID -> Kind.VOID; };')
    s = replace(s, 'Kind result = scalar(c.getTypeModel(), c);',
        '''Kind result = target.result() == JavaPrimitive.VOID ? Kind.VOID : scalar(c.getTypeModel(), c);
            if (!statement && result == Kind.VOID) reject(c, "Void call is only supported as a statement");''')
    edits[lowering] = s
    patches = []
    for path, modified in edits.items():
        original = (root / path).read_text()
        patches.extend(difflib.unified_diff(original.splitlines(True), modified.splitlines(True), path, path))
        destination = sources / path
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(modified, encoding='utf-8')
    (folder / 'overlay.diff').write_text(''.join(patches), encoding='utf-8')
    run(name + '-compile', [java('javac'), '--release', '25', '-proc:none', '-cp', cp,
                            '-d', classes, *sorted(sources.rglob('*.java'))])
    return str(classes) + os.pathsep + str(probe) + os.pathsep + cp

prototype = overlay('arguments-void')
for kind, dependency in [('directory', fixture), ('jar', jar)]:
    apps = out / kind
    run(kind + '-probe', [java('java'), '-cp', prototype, 'Probe', 'candidate', apps,
                          dependency, here / 'program.ceylon'])
    runtime = str(apps / 'candidate/classes') + os.pathsep + str(dependency)
    actual = run(kind + '-run', [java('java'), '-cp', runtime,
                 'org.eclipse.ceylon.fenix.generated.Program'], cwd=out)
    assert actual.splitlines() == ['total: 42', 'true', '2', 'order:12', 'done'], actual
    assert (out / 'report.txt').read_text(encoding='utf-8') == 'total: 2'
    run(kind + '-missing', [java('java'), '-cp', apps / 'candidate/classes',
                           'org.eclipse.ceylon.fenix.generated.Program'], expected=None, cwd=out)
    failed = run(kind + '-throw', [java('java'), '-cp', str(apps / 'throwing/classes') + os.pathsep + str(dependency),
                                  'org.eclipse.ceylon.fenix.generated.Program'], expected=None, cwd=out)
    assert 'IllegalStateException: boom' in failed and 'unreachable' not in failed
    bytecode = run(kind + '-javap', [java('javap'), '-c', '-p', '-classpath',
                                    apps / 'candidate/classes', 'org.eclipse.ceylon.fenix.generated.Program'])
    assert 'demo/TextOps.write:(Ljava/lang/String;)V' in bytecode
    assert len(list((apps / 'candidate/classes').rglob('*.class'))) == 1

unsafe = overlay('unsafe-results', results=True)
run('returns-probe', [java('java'), '-cp', unsafe, 'Probe', 'returns', out / 'returns',
                      jar, here / 'program.ceylon'])
actual = run('unsafe-null-run', [java('java'), '-cp', str(out / 'returns/unsafe-null/classes') + os.pathsep + str(jar),
                                'org.eclipse.ceylon.fenix.generated.Program'], cwd=out)
assert actual.strip() == 'null', actual
(out / 'summary.txt').write_text(f'{count} processes passed expectations. Unsafe result prints null: NOT semantic support.\n', encoding='utf-8')
print('PASS', count, 'process expectations; null-result counterexample is intentionally unsafe', flush=True)
