"""M11 baseline investigation only; never patches production compiler or library sources."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import uuid

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
assert Path.cwd().resolve() == ROOT, 'Run from ceylon-fenix'
p = argparse.ArgumentParser()
p.add_argument('--jdk', type=Path, required=True)
p.add_argument('--snapshot', type=Path, help='Reuse a previous pinned/ directory; avoids sibling acquisition')
args = p.parse_args()
out = ROOT / 'build/investigation-012' / (datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print('Evidence:', out, flush=True)
env = dict(os.environ)
for key in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS'):
    env.pop(key, None)
records = []

def tool(name):
    return args.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))

def run(name, command, expected=0, stdout=None, cwd=ROOT):
    command = [str(x) for x in command]
    r = subprocess.run(command, cwd=cwd, env=env, capture_output=True, text=True, encoding='utf-8', timeout=300)
    (out / (name + '.stdout.txt')).write_text(r.stdout, encoding='utf-8')
    (out / (name + '.stderr.txt')).write_text(r.stderr, encoding='utf-8')
    records.append(dict(name=name, argv=command, cwd=str(cwd), expected=expected, actual=r.returncode))
    (out / 'commands.json').write_text(json.dumps(records, indent=2), encoding='utf-8')
    assert r.returncode == expected, (name, r.stdout[-5000:], r.stderr[-5000:])
    if stdout is not None:
        assert r.stdout == stdout, (name, r.stdout, stdout)
    print(name, r.returncode, flush=True)
    return r

run('revision', ['git', 'rev-parse', 'HEAD'])
run('status', ['git', 'status', '--short'])
run('jdk', [tool('java'), '-version'])
pin = '060c4faecbcf0f334565832354683b4bb1d31e2c'
paths = ['language/src/ceylon/language/' + x + '.ceylon' for x in
         ('Singleton', 'Collection', 'emptyOrSingleton', 'Entry', 'ChainedIterator', 'Comparison', 'impl/bases')]
paths += ['language/LICENSE', 'dist/NOTICE']
hashes = {}
for path in paths:
    if args.snapshot:
        blob = (args.snapshot / path).read_bytes()
        previous = json.loads((args.snapshot.parent / 'pinned-sha256.json').read_text())
        assert hashlib.sha256(blob).hexdigest() == previous[path]
    else:
        # The only sibling access: explicit read-only acquisition of pinned Git blobs.
        blob = subprocess.run(['git', '-C', str(ROOT.parent / 'ceylon-eclipse'), 'show', pin + ':' + path],
                              capture_output=True, check=True).stdout
    target = out / 'pinned' / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(blob)
    hashes[path] = hashlib.sha256(blob).hexdigest()
(out / 'pinned-sha256.json').write_text(json.dumps(hashes, indent=2), encoding='utf-8')
(out / 'pin.txt').write_text(pin + '\n', encoding='utf-8')
lib = out / 'compiler-lib'
shutil.copytree(ROOT / 'cli/build/parser/lib', lib)
assert len(list(lib.glob('*.jar'))) == 5
(out / 'compiler-sha256.json').write_text(json.dumps({f.name: hashlib.sha256(f.read_bytes()).hexdigest()
                                                   for f in lib.glob('*.jar')}, indent=2), encoding='utf-8')
shutil.copy2(ROOT / 'cli/compile.java', out / 'compile.java')
cp = str(lib / '*')
empty = out / 'empty'; empty.mkdir()
classes = out / 'probe-classes'
run('javac-probe', [tool('javac'), '--release', '25', '-proc:none', '-sourcepath', empty,
                    '--module-path', empty, '-cp', cp, '-d', classes, HERE / 'AdmissionProbe.java'])
probe_cp = str(classes) + os.pathsep + cp
run('originals', [tool('java'), '-cp', probe_cp, 'org.eclipse.ceylon.fenix.jvm.AdmissionProbe', out / 'pinned', 'originals'])
cases = {
    'generic-reference': (True, 'class Label(shared String name) {} interface Holder<T> {shared formal T get();} class Box<T>(shared T item) satisfies Holder<T> {shared actual T get()=>item;}'),
    'initialization': (True, 'class Counter() {print("init"); variable Integer n=0; shared Integer next(){n=n+1; return n;}}'),
    'diamond': (True, 'interface A {shared default Integer n=>1;} interface B satisfies A {} interface C satisfies A {} class D() satisfies B & C {}'),
    'if-scalar': (True, 'Integer choose(Boolean b)=>if(b) then 1 else 2;'),
    'then-pair': (True, 'Integer choose(Boolean b)=>b then 1 else 2;'),
    'exists-expression': (True, 'String choose(String? s)=>if(exists s) then s else "missing";'),
    'default-text': (True, 'String choose(String? s)=>s else "missing";'),
    'default-nonnull-warning': (True, 'String choose(String s)=>s else "missing";'),
    'exists-else-view': (True, 'String? choose(String? s)=>if(exists s) then s else s;'),
    'then-text': (True, 'String? choose(Boolean b)=>b then "present";'),
    'then-optional-invalid': (False, 'String? choose(Boolean b, String? s)=>b then s;'),
    'condition-invalid': (False, 'Integer choose(Integer n)=>if(n) then 1 else 2;'),
    'then-integer-excluded': (True, 'Integer? choose(Boolean b)=>b then 1;'),
    'multi-condition-excluded': (True, 'String choose(String? s, Boolean b)=>if(exists s, b) then s else "missing";'),
    'reference-result-excluded': (True, 'class Label(shared String name) {} Label choose(Boolean b, Label a, Label c)=>if(b) then a else c;'),
}
batch = out / 'cases'; batch.mkdir()
shutil.copytree(HERE / 'candidate', batch / 'candidate')
rows = ['candidate\ttrue']
for name, (semantic, source) in cases.items():
    directory = batch / name; directory.mkdir()
    (directory / 'case.ceylon').write_text(source + '\nshared void run(){}\n', encoding='utf-8')
    rows.append(name + '\t' + str(semantic).lower())
(batch / 'cases.tsv').write_text('\n'.join(rows) + '\n', encoding='utf-8')
result = run('admission', [tool('java'), '-cp', probe_cp, 'org.eclipse.ceylon.fenix.jvm.AdmissionProbe', batch])
summary = [line for line in result.stdout.splitlines() if line.startswith(('CASE=', 'BACKEND_'))]
(out / 'summary.json').write_text(json.dumps(summary, indent=2), encoding='utf-8')
for reverse in (False, True):
    target = out / ('candidate-output-' + str(reverse))
    candidate = batch / 'candidate'
    r = run('candidate-cli-' + str(reverse), [tool('java'), '-cp', cp, out / 'compile.java',
            '--source-root', candidate, '--entry', 'app::run', '--out', target,
            *sorted(candidate.rglob('*.ceylon'), reverse=reverse)], 1, '')
    assert ': error:' in r.stderr and not target.exists() and 'Internal' not in r.stderr
expected = (HERE / 'candidate.expected.txt').read_text(encoding='utf-8')
prototype = out / 'prototype-classes'
run('javac-prototype', [tool('javac'), '--release', '25', '-proc:none', '-sourcepath', empty,
                       '--module-path', empty, '-classpath', empty, '-d', prototype, HERE / 'ConditionalPrototype.java'])
runtime = out / 'runtime'; runtime.mkdir()
run('prototype', [tool('java'), '-cp', prototype, 'ConditionalPrototype'], stdout=expected, cwd=runtime)
jar = out / 'prototype.jar'
run('jar-prototype', [tool('jar'), '--create', '--file', jar, '--main-class', 'ConditionalPrototype', '-C', prototype, '.'])
run('prototype-jar', [tool('java'), '-jar', jar], stdout=expected, cwd=runtime)
run('jdeps-prototype', [tool('jdeps'), '--print-module-deps', jar], stdout='java.base\n')
# Actual Fenix execution control: unchanged M11 acceptance application, not M12 syntax.
m11 = out / 'm11-source'; shutil.copytree(HERE.parent / '011-interface-chains/candidate', m11)
target = out / 'm11-output'
run('m11-compile', [tool('java'), '-cp', cp, out / 'compile.java', '--source-root', m11,
                    '--entry', 'app::run', '--out', target, *sorted(m11.rglob('*.ceylon'))])
run('m11-execute', [tool('java'), '-cp', target / 'classes', 'org.eclipse.ceylon.fenix.generated.Program'],
    stdout=(HERE.parent / '011-interface-chains/candidate.expected.txt').read_text(encoding='utf-8'), cwd=runtime)
assert not list(out.rglob('.fenix-staging-*'))
(out / 'inputs-sha256.json').write_text(json.dumps({str(f.relative_to(HERE)): hashlib.sha256(f.read_bytes()).hexdigest()
                                                 for f in HERE.rglob('*') if f.is_file()}, indent=2), encoding='utf-8')
print('PASS', len(records), 'commands;', len(rows), 'baseline cases; prototype is NOT Fenix execution', flush=True)
