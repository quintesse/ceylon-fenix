"""Post-M13 investigation: no implementation and no legacy inputs to compiler commands."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import uuid

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
assert Path.cwd().resolve() == ROOT, 'Run from ceylon-fenix'
p = argparse.ArgumentParser()
p.add_argument('--jdk', required=True, type=Path)
a = p.parse_args()
out = ROOT / 'build/investigation-014' / (datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print(out, flush=True)
env = dict(os.environ)
for key in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS'):
    env.pop(key, None)
home = out / 'empty-home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
records = []

def run(name, argv, expected=0):
    argv = list(map(str, argv))
    assert not any('ceylon-eclipse' in arg for arg in argv)
    r = subprocess.run(argv, cwd=ROOT, env=env, capture_output=True, text=True, encoding='utf-8', timeout=300)
    (out / (name + '.stdout.txt')).write_text(r.stdout, encoding='utf-8')
    (out / (name + '.stderr.txt')).write_text(r.stderr, encoding='utf-8')
    records.append(dict(name=name, argv=argv, expected=expected, actual=r.returncode))
    (out / 'commands.json').write_text(json.dumps(records, indent=2), encoding='utf-8')
    assert r.returncode == expected, (name, r.stdout[-5000:], r.stderr[-5000:])
    print(name, r.returncode, flush=True)
    return r

def tool(name):
    return a.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))

run('head', ['git', 'rev-parse', 'HEAD'])
run('jdk', [tool('java'), '-version'])
lib = out / 'compiler-lib'
shutil.copytree(ROOT / 'cli/build/parser/lib', lib)
assert len(list(lib.glob('*.jar'))) == 5
for source in (ROOT / 'cli/compile.java', HERE / 'BaselineProbe.java', Path(__file__), HERE / 'candidate.expected.txt'):
    shutil.copy2(source, out / source.name)
cp = str(lib / '*')
cases = out / 'cases'
shutil.copytree(HERE / 'candidate', cases / 'candidate')
fixtures = {
    'eager': (True, 'Integer mark(){print("init");return 2;} class C(){shared Integer n=mark();} shared void run(){print(C().n);}'),
    'private-parameter': (True, 'class C(Integer n){shared Integer get()=>n;} shared void run(){print(C(2).get());}'),
    'state': (True, 'class C(){variable Integer n=0; shared Integer next(){n=n+1;return n;}} shared void run(){print(C().next());}'),
    'initializer': (True, 'class C(){print("init");} shared void run(){value c=C();}'),
    'closure': (True, 'Integer(Integer) offset(Integer n)=>(Integer x)=>n+x; shared void run(){print(offset(2)(3));}'),
    'generic-method': (True, 'class C(){shared T carry<T>(T x)=>x;} shared void run(){value c=C();}'),
    'scalar-generic': (True, 'T carry<T>(T x)=>x; shared void run(){print(carry<Integer>(1));}'),
    'shared-variable': (True, 'class C(){shared variable Integer n=0;} shared void run(){value c=C();c.n=2;print(c.n);}'),
    'late': (True, 'class C(){late Integer n;shared void set(Integer x){n=x;}} shared void run(){value c=C();}'),
    'top-value': (True, 'Integer number=2; shared void run(){print(number);}'),
    'forward-invalid': (False, 'class C(){print(n);Integer n=2;shared Integer get()=>n;} shared void run(){value c=C();}'),
    'escape-invalid': (False, 'void leak(C c){} class C(){leak(this);} shared void run(){value c=C();}'),
    'p2-unused': (True, 'void show<T>(T x){print(x);} shared void run(){print(1);}'),
}
rows = ['candidate\ttrue']
for name in ('immutable', 'mutable'):
    shutil.copytree(HERE / 'checkpoints' / name, cases / ('checkpoint-' + name))
    rows.append('checkpoint-' + name + '\ttrue')
for name, (semantic, source) in fixtures.items():
    folder = cases / name
    folder.mkdir()
    (folder / 'run.ceylon').write_text(source + '\n', encoding='utf-8')
    rows.append(name + '\t' + str(semantic).lower())
(cases / 'cases.tsv').write_text('\n'.join(rows) + '\n', encoding='utf-8')
empty = out / 'empty-path'
empty.mkdir()
classes = out / 'probe-classes'
run('javac-probe', [tool('javac'), '--release', '25', '-proc:none', '-sourcepath', empty,
                   '--module-path', empty, '-cp', cp, '-d', classes, out / 'BaselineProbe.java'])
run('boundaries', [tool('java'), '-Duser.home=' + str(home), '-cp', str(classes) + os.pathsep + cp,
                   'org.eclipse.ceylon.fenix.jvm.BaselineProbe', cases])
sources = sorted((cases / 'candidate').rglob('*.ceylon'))
r = run('cli-candidate', [tool('java'), '-Duser.home=' + str(home), '-cp', cp, out / 'compile.java',
                        '--source-root', cases / 'candidate', '--out', out / 'candidate-output',
                        '--entry', 'app::run', *sources], 1)
assert not r.stdout and not (out / 'candidate-output').exists()
assert not list(out.rglob('.fenix-staging-*'))
# Actual Fenix execution control is the unchanged, closed M13 candidate, never the M14 oracle.
control = out / 'm13-control'
shutil.copytree(ROOT / 'specs/experiments/013-generic-references/candidate', control)
run('fenix-control-compile', [tool('java'), '-Duser.home=' + str(home), '-cp', cp, out / 'compile.java',
                            '--source-root', control, '--out', out / 'control-output', '--entry', 'app::run',
                            *sorted(control.rglob('*.ceylon'))])
main = 'org.eclipse.ceylon.fenix.generated.Program'
r = run('fenix-control-run', [tool('java'), '-Duser.home=' + str(home), '-cp', out / 'control-output/classes', main])
assert r.stdout == (ROOT / 'specs/experiments/013-generic-references/candidate.expected.txt').read_text() and not r.stderr
run('jar-control', [tool('jar'), '--create', '--file', out / 'control.jar', '--main-class', main, '-C', out / 'control-output/classes', '.'])
r = run('fenix-control-jar', [tool('java'), '-Duser.home=' + str(home), '-jar', out / 'control.jar'])
assert r.stdout == (ROOT / 'specs/experiments/013-generic-references/candidate.expected.txt').read_text() and not r.stderr
assert run('control-deps', [tool('jdeps'), '--print-module-deps', out / 'control-output/classes']).stdout == 'java.base\n'
for jar in lib.glob('*.jar'):
    assert jar.read_bytes() == (ROOT / 'cli/build/parser/lib' / jar.name).read_bytes()
inputs = [f for folder in (lib, cases, control) for f in folder.rglob('*') if f.is_file()]
inputs += [out / x for x in ('BaselineProbe.java', 'run.py', 'compile.java', 'candidate.expected.txt')]
(out / 'input-sha256.json').write_text(json.dumps({str(f.relative_to(out)): hashlib.sha256(f.read_bytes()).hexdigest() for f in inputs}, indent=2))
(out / 'summary.json').write_text(json.dumps(dict(cases=len(rows), api_rejections=2*len(rows),
    candidate_parse=True, candidate_semantic=True, candidate_fenix_execution=False,
    handwritten_prototype=False, m13_control_class_and_jar=True, complete_library_closures=0,
    sibling_compiler_inputs=False, os_denial=False), indent=2))
print('PASS: planning evidence only', flush=True)
