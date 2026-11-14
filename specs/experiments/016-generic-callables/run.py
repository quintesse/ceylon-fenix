"""M16 planning probes only. No source/runtime/production implementation changes."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import time
import uuid

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
assert Path.cwd().resolve() == ROOT, 'Run from ceylon-fenix'
p = argparse.ArgumentParser()
p.add_argument('--jdk', required=True, type=Path)
a = p.parse_args()
out = ROOT / 'build/investigation-016' / (datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print(out, flush=True)
env = dict(os.environ)
for key in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS'):
    env.pop(key, None)
home = out / 'home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
records = []
def tool(name):
    return a.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))
def run(name, argv, expected=0):
    argv = list(map(str, argv))
    assert not any('ceylon-eclipse' in arg for arg in argv)
    start = time.monotonic()
    r = subprocess.run(argv, cwd=ROOT, env=env, capture_output=True, text=True, encoding='utf-8', timeout=300)
    (out / (name + '.stdout.txt')).write_text(r.stdout, encoding='utf-8')
    (out / (name + '.stderr.txt')).write_text(r.stderr, encoding='utf-8')
    records.append(dict(name=name, argv=argv, expected=expected, actual=r.returncode, seconds=time.monotonic()-start))
    (out / 'commands.json').write_text(json.dumps(records, indent=2), encoding='utf-8')
    assert r.returncode == expected, (name, r.stdout[-6000:], r.stderr[-6000:])
    print(name, r.returncode, flush=True)
    return r
run('head', ['git', 'rev-parse', 'HEAD'])
run('jdk', [tool('java'), '-version'])
lib = out / 'compiler-lib'
shutil.copytree(ROOT / 'cli/build/parser/lib', lib)
assert len(list(lib.glob('*.jar'))) == 5
for source in (ROOT / 'cli/compile.java', HERE.parent / '014-instance-state/BaselineProbe.java',
               HERE / 'RepresentationProbe.java', HERE / 'candidate.expected.txt', Path(__file__)):
    shutil.copy2(source, out / source.name)
cp = str(lib / '*')
cases = out / 'cases'
shutil.copytree(HERE / 'candidate', cases / 'candidate')
fixtures = {
 'generic-call': (True, 'Boolean use<T>(Boolean(T) p,T x)=>p(x); class C(){} shared void run(){print(use<C>((C x)=>true,C()));}'),
 'generic-capture': (True, 'T() keep<T>(T x)=>()=>x; class C(){} shared void run(){value f=keep(C());}'),
 'curried-closed': (True, 'Integer add(Integer x)(Integer y)=>x+y; shared void run(){print(add(1)(2));}'),
 'curried-generic': (True, 'Boolean flip<in T>(Boolean(T) p)(T x)=>!p(x); class C(){} shared void run(){print(flip<C>((C x)=>true)(C()));}'),
 'generic-forward': (True, 'Boolean(T) flip<T>(Boolean(T) p)=>(T x)=>!p(x); Boolean(T) relay<T>(Boolean(T) p)=>flip<T>(p); shared void run(){}'),
 'callable-storage': (True, 'class Filter(Boolean(Integer) p){shared Boolean test(Integer x)=>p(x);} shared void run(){print(Filter((Integer x)=>true).test(1));}'),
 'reference-union': (True, 'class A(){} class B(){} A|B choose(Boolean b){if(b){return A();}else{return B();}} shared void run(){value x=choose(true);if(is A x){print(1);}}'),
 'finished-protocol': (True, 'class Once<T>(T x) satisfies Iterator<T>{variable Boolean done=false;shared actual T|Finished next(){if(done){return finished;}done=true;return x;}} shared void run(){}'),
 'singleton': (True, 'object end{} shared void run(){}'),
 'library-not': (True, 'class C(){} shared void run(){print(not<C>((C x)=>true)(C()));}'),
 'scalar-generic': (True, 'Boolean flip<T>(Boolean(T) p)(T x)=>!p(x); shared void run(){print(flip<Integer>((Integer x)=>true)(1));}'),
 'variance': (True, 'interface Named{} class Label() satisfies Named{} Boolean any(Named n)=>true; shared void run(){Boolean(Label) f=any;print(f(Label()));}'),
 'wrong-generic-argument': (False, 'Boolean use<T>(Boolean(T) p,T x)=>p(x); class A(){} class B(){} shared void run(){print(use<A>((B x)=>true,A()));}'),
 'p2-generic-capture': (True, 'Boolean() leak<T>(T x)=>(){print(x);return true;}; shared void run(){}'),
}
rows = ['candidate\ttrue']
for name, (semantic, source) in fixtures.items():
    folder = cases / name
    folder.mkdir()
    (folder / 'run.ceylon').write_text(source+'\n', encoding='utf-8')
    rows.append(name+'\t'+str(semantic).lower())
(cases / 'cases.tsv').write_text('\n'.join(rows)+'\n', encoding='utf-8')
empty = out / 'empty'
empty.mkdir()
classes = out / 'probe-classes'
# Reuse the unmodified prior boundary harness, copied and hashed for this run.
run('javac-probe', [tool('javac'), '--release', '25', '-proc:none', '-sourcepath', empty,
    '--module-path', empty, '-cp', cp, '-d', classes, out / 'BaselineProbe.java'])
run('boundaries', [tool('java'), '-Duser.home='+str(home), '-cp', str(classes)+os.pathsep+cp,
    'org.eclipse.ceylon.fenix.jvm.BaselineProbe', cases])
r = run('candidate-cli', [tool('java'), '-Duser.home='+str(home), '-cp', cp, out / 'compile.java',
    '--source-root', cases / 'candidate', '--out', out / 'candidate-output', '--entry', 'app::run',
    *sorted((cases / 'candidate').rglob('*.ceylon'))], 1)
assert not r.stdout and not (out / 'candidate-output').exists()
assert not list(out.rglob('.fenix-staging-*'))
# Actual Fenix execution of the closed M15 fixture, not of the M16 candidate.
control = out / 'm15-control'
shutil.copytree(HERE.parent / '015-callable-capture/candidate', control)
control_expected = (HERE.parent / '015-callable-capture/candidate.expected.txt').read_text()
run('control-compile', [tool('java'), '-Duser.home='+str(home), '-cp', cp, out / 'compile.java',
    '--source-root', control, '--out', out / 'control-output', '--entry', 'app::run',
    *sorted(control.rglob('*.ceylon'))])
main = 'org.eclipse.ceylon.fenix.generated.Program'
r = run('control-run', [tool('java'), '-Duser.home='+str(home), '-cp', out / 'control-output/classes', main])
assert r.stdout == control_expected and not r.stderr
run('control-jar', [tool('jar'), '--create', '--file', out / 'control.jar', '--main-class', main, '-C', out / 'control-output/classes', '.'])
r = run('control-jar-run', [tool('java'), '-Duser.home='+str(home), '-jar', out / 'control.jar'])
assert r.stdout == control_expected and not r.stderr
assert run('control-deps', [tool('jdeps'), '--print-module-deps', out / 'control-output/classes']).stdout == 'java.base\n'
proto = out / 'prototype-classes'
run('javac-prototype', [tool('javac'), '--release', '25', '-proc:none', '-cp', empty, '-sourcepath', empty,
    '--module-path', empty, '-d', proto, out / 'RepresentationProbe.java'])
r = run('prototype-run', [tool('java'), '-Duser.home='+str(home), '-cp', proto, 'RepresentationProbe'])
assert r.stdout == (HERE / 'candidate.expected.txt').read_text() and not r.stderr
run('prototype-layout', [tool('javap'), '-p', '-s', '-cp', proto, 'RepresentationProbe$Keep',
    'RepresentationProbe$Erase', 'RepresentationProbe$Recover', 'RepresentationProbe$ErasedPredicate'])
assert run('prototype-deps', [tool('jdeps'), '--print-module-deps', proto]).stdout == 'java.base\n'
inputs = [f for folder in (lib, cases, control) for f in folder.rglob('*') if f.is_file()]
inputs += [out / f for f in ('BaselineProbe.java', 'RepresentationProbe.java', 'compile.java', 'candidate.expected.txt', 'run.py')]
(out / 'input-sha256.json').write_text(json.dumps({str(f.relative_to(out)):hashlib.sha256(f.read_bytes()).hexdigest() for f in inputs}, indent=2), encoding='utf-8')
(out / 'summary.json').write_text(json.dumps(dict(cases=len(rows), api_rejections=2*len(rows),
    candidate_frontend=True, candidate_fenix_execution=False, handwritten_prototype=True,
    m15_control_class_and_jar=True, complete_original_library_closures=0,
    sibling_compiler_inputs=False, os_access_denial=False), indent=2)+'\n', encoding='utf-8')
print('PASS: planning evidence only', flush=True)
