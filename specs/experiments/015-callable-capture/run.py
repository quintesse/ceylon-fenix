"""Post-M14 investigation only; no production changes or sibling compiler inputs."""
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
out = ROOT / 'build/investigation-015' / (datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print(out, flush=True)
env = dict(os.environ)
for key in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS'):
    env.pop(key, None)
home = out / 'empty-home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
records = []

def tool(name):
    return a.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))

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

run('head', ['git', 'rev-parse', 'HEAD'])
run('jdk', [tool('java'), '-version'])
lib = out / 'compiler-lib'
shutil.copytree(ROOT / 'cli/build/parser/lib', lib)
assert len(list(lib.glob('*.jar'))) == 5
# Reuse the existing read-only probe harness; every row must reject before emission.
for source in (ROOT / 'cli/compile.java', HERE.parent / '014-instance-state/BaselineProbe.java',
               Path(__file__), HERE / 'RepresentationProbe.java', HERE / 'candidate.expected.txt'):
    shutil.copy2(source, out / source.name)
cp = str(lib / '*')
cases = out / 'cases'
shutil.copytree(HERE / 'candidate', cases / 'candidate')
fixtures = {
    'lambda': (True, 'Integer(Integer) offset(Integer n)=>(Integer x)=>n+x; shared void run(){print(offset(2)(3));}'),
    'block-lambda': (True, 'Integer(Integer) make(Integer n)=>(Integer x){return n+x;}; shared void run(){print(make(2)(3));}'),
    'top-reference': (True, 'Integer inc(Integer x)=>x+1; shared void run(){value f=inc;print(f(2));}'),
    'bound-reference': (True, 'class C(){shared Integer inc(Integer x)=>x+1;} shared void run(){value f=C().inc;print(f(2));}'),
    'nested-callable': (True, 'Integer(Integer)(Integer) curry(Integer a)=>(Integer b)=>(Integer c)=>a+b+c; shared void run(){print(curry(1)(2)(3));}'),
    'reference-callable': (True, 'class Label(shared String text){} Label(Label) identityFunction()=>(Label x)=>x; shared void run(){print(identityFunction()(Label("ok")).text);}'),
    'mutable-capture': (True, 'Integer() counter(){variable Integer n=0;return (){n=n+1;return n;};} shared void run(){print(counter()());}'),
    'generic-capture': (True, 'T() keep<T>(T x)=>()=>x; class C(){} shared void run(){value f=keep(C());}'),
    'curried-not-shape': (True, 'Boolean invert<in T>(Boolean(T) p)(T x)=>!p(x); shared void run(){}'),
    'covariant-class': (True, 'class Box<out T>(shared T item){} class C(){} shared void run(){value b=Box(C());}'),
    'generic-method': (True, 'class C(){shared T carry<T>(T x)=>x;} shared void run(){value c=C();}'),
    'scalar-generic': (True, 'T carry<T>(T x)=>x; shared void run(){print(carry<Integer>(1));}'),
    'reference-union': (True, 'class A(){} class B(){} A|B choose(Boolean b){if(b){return A();}else{return B();}} shared void run(){value x=choose(true);if(is A x){print(1);}}'),
    'finished-protocol': (True, 'class Once<T>(T x) satisfies Iterator<T>{variable Boolean done=false;shared actual T|Finished next(){if(done){return finished;}done=true;return x;}} shared void run(){}'),
    'singleton': (True, 'object end{} shared void run(){}'),
    'default-callable': (True, 'Integer add(Integer x=1)=>x; shared void run(){value f=add;print(f());}'),
    'callable-variance': (True, 'interface Named{} class Label() satisfies Named{} Boolean any(Named n)=>true; shared void run(){Boolean(Label) f=any;print(f(Label()));}'),
    'wrong-arity': (False, 'shared void run(){value f=(Integer x)=>x;print(f());}'),
    'capture-forward': (False, 'shared void run(){value f=()=>n;Integer n=1;print(f());}'),
    'p2-unused': (True, 'void show<T>(T x){print(x);} shared void run(){print(1);}'),
}
rows = ['candidate\ttrue']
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
r = run('cli-candidate', [tool('java'), '-Duser.home=' + str(home), '-cp', cp, out / 'compile.java',
                        '--source-root', cases / 'candidate', '--out', out / 'candidate-output',
                        '--entry', 'app::run', *sorted((cases / 'candidate').rglob('*.ceylon'))], 1)
assert not r.stdout and not (out / 'candidate-output').exists()
assert not list(out.rglob('.fenix-staging-*'))
# Actual Fenix execution is the CLOSED M14 fixture, never the proposed M15 fixture.
control = out / 'm14-control'
shutil.copytree(HERE.parent / '014-instance-state/candidate', control)
run('fenix-control-compile', [tool('java'), '-Duser.home=' + str(home), '-cp', cp, out / 'compile.java',
                            '--source-root', control, '--out', out / 'control-output', '--entry', 'app::run',
                            *sorted(control.rglob('*.ceylon'))])
main = 'org.eclipse.ceylon.fenix.generated.Program'
control_expected = (HERE.parent / '014-instance-state/candidate.expected.txt').read_text()
r = run('fenix-control-run', [tool('java'), '-Duser.home=' + str(home), '-cp', out / 'control-output/classes', main])
assert r.stdout == control_expected and not r.stderr
run('jar-control', [tool('jar'), '--create', '--file', out / 'control.jar', '--main-class', main, '-C', out / 'control-output/classes', '.'])
r = run('fenix-control-jar', [tool('java'), '-Duser.home=' + str(home), '-jar', out / 'control.jar'])
assert r.stdout == control_expected and not r.stderr
assert run('control-deps', [tool('jdeps'), '--print-module-deps', out / 'control-output/classes']).stdout == 'java.base\n'
# Separate handwritten representation evidence; isolated javac with no compiler classpath.
proto = out / 'prototype-classes'
run('javac-prototype', [tool('javac'), '--release', '25', '-proc:none', '-cp', empty,
                       '-sourcepath', empty, '--module-path', empty, '-d', proto, out / 'RepresentationProbe.java'])
r = run('prototype-run', [tool('java'), '-Duser.home=' + str(home), '-cp', proto, 'RepresentationProbe'])
assert r.stdout == (HERE / 'candidate.expected.txt').read_text() and not r.stderr
run('prototype-layout', [tool('javap'), '-p', '-s', '-cp', proto, 'RepresentationProbe$Offset', 'RepresentationProbe$Bound'])
assert run('prototype-deps', [tool('jdeps'), '--print-module-deps', proto]).stdout == 'java.base\n'
for jar in lib.glob('*.jar'):
    assert jar.read_bytes() == (ROOT / 'cli/build/parser/lib' / jar.name).read_bytes()
inputs = [f for folder in (lib, cases, control) for f in folder.rglob('*') if f.is_file()]
inputs += [out / x for x in ('BaselineProbe.java', 'run.py', 'compile.java', 'RepresentationProbe.java', 'candidate.expected.txt')]
(out / 'input-sha256.json').write_text(json.dumps({str(f.relative_to(out)): hashlib.sha256(f.read_bytes()).hexdigest() for f in inputs}, indent=2))
(out / 'summary.json').write_text(json.dumps(dict(cases=len(rows), api_rejections=2*len(rows),
    candidate_parse=True, candidate_semantic=True, candidate_fenix_execution=False,
    handwritten_prototype=True, m14_control_class_and_jar=True, complete_library_closures=0,
    sibling_compiler_inputs=False, os_denial=False), indent=2))
print('PASS: planning evidence only', flush=True)
