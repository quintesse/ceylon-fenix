"""Historical M9 baseline probes; never change rejections into M10 acceptance."""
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
parser = argparse.ArgumentParser()
parser.add_argument('--jdk', type=Path, default=Path(os.environ.get('JAVA_HOME', '.')))
args = parser.parse_args()
out = ROOT/'build'/'investigation-010'/(datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print('Evidence:', out, flush=True)
records = []

def tool(name):
    path = args.jdk/'bin'/(name+('.exe' if os.name == 'nt' else ''))
    return str(path.resolve()) if path.exists() else shutil.which(name)

def run(name, command, expected=0, stdout=None, cwd=ROOT):
    command = [str(x) for x in command]
    result = subprocess.run(command, cwd=cwd, capture_output=True, text=True, encoding='utf-8')
    (out/(name+'.stdout.txt')).write_text(result.stdout, encoding='utf-8')
    (out/(name+'.stderr.txt')).write_text(result.stderr, encoding='utf-8')
    records.append(dict(name=name, command=command, cwd=str(cwd), expected_exit=expected, observed_exit=result.returncode))
    (out/'commands.json').write_text(json.dumps(records, indent=2), encoding='utf-8')
    assert result.returncode == expected, (name, result.returncode, result.stdout[-3000:], result.stderr[-3000:])
    if stdout is not None:
        assert result.stdout == stdout, (name, result.stdout, stdout)
    print(name, result.returncode, flush=True)
    return result

run('revision', ['git', 'rev-parse', 'HEAD'])
run('status', ['git', 'status', '--short'])
run('java-version', [tool('java'), '-version'])
legacy = ROOT.parent/'ceylon-eclipse'
pin = '060c4faecbcf0f334565832354683b4bb1d31e2c'
assert run('legacy-revision', ['git', '-C', legacy, 'rev-parse', 'HEAD']).stdout.strip() == pin
run('legacy-status', ['git', '-C', legacy, 'status', '--short'])
traces = ['language/src/ceylon/language/'+name+'.ceylon' for name in ['Collection', 'Iterable', 'Enumerable', 'Ordinal', 'Resource']]
traces += ['typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/'+name+'.java'
           for name in ['DeclarationVisitor', 'RefinementVisitor']]
hashes = {}
for path in traces:
    original = subprocess.run(['git', '-C', str(legacy), 'show', pin+':'+path], capture_output=True, check=True).stdout
    checkout = (legacy/path).read_bytes()
    assert original.replace(b'\r\n', b'\n') == checkout.replace(b'\r\n', b'\n'), path
    hashes[path] = dict(pinned_blob_sha256=hashlib.sha256(original).hexdigest(),
                        checkout_sha256=hashlib.sha256(checkout).hexdigest(), normalized_equal=True)
(out/'legacy-source-hashes.json').write_text(json.dumps(hashes, indent=2), encoding='utf-8')
lib = out/'compiler-lib'
shutil.copytree(ROOT/'cli/build/parser/lib', lib)
assert len(list(lib.glob('*.jar'))) == 5, 'Run prepareCompiler first'
(out/'jar-sha256.json').write_text(json.dumps({p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in lib.glob('*.jar')}, indent=2))
shutil.copy2(ROOT/'cli/compile.java', out/'compile.java')
cp = str(lib/'*')
classes = out/'probe-classes'
dependency = out/'explicit-utility'
run('javac-probe', [tool('javac'), '--release', '25', '-proc:none', '-cp', cp, '-d', classes, HERE/'PropertyProbe.java'])
run('javac-utility', [tool('javac'), '--release', '25', '-proc:none', '-d', dependency, HERE/'Effects.java'])
probe_cp = str(classes)+os.pathsep+cp

def probe(name, root, ok=True, origin='UNSUPPORTED', reverse=False, dep=None):
    cmd = [tool('java'), '-cp', probe_cp, 'org.eclipse.ceylon.fenix.jvm.PropertyProbe', root, str(ok).lower(), origin,
           'reverse' if reverse else 'forward']
    if dep:
        cmd.append(dep)
    run('probe-'+name, cmd)

def cli(name, root, reverse=False, dep=None, entry='run'):
    sources = sorted(root.rglob('*.ceylon'), reverse=reverse)
    target = out/('app-'+name)
    cmd = [tool('java'), '-cp', cp, out/'compile.java', '--source-root', root, '--out', target, '--entry', entry]
    if dep:
        cmd += ['--java-dependency', dep]
    result = run('cli-'+name, [*cmd, *sources], expected=1, stdout='')
    assert ': error:' in result.stderr and not target.exists(), name
    assert 'Internal' not in result.stderr and 'Exception in thread' not in result.stderr, name
    assert not list(out.glob('.fenix-staging-*')), name

candidate = out/'candidate'
shutil.copytree(HERE/'candidate', candidate)
for reverse in [False, True]:
    suffix = 'reverse' if reverse else 'forward'
    probe('candidate-'+suffix, candidate, reverse=reverse)
    cli('candidate-'+suffix, candidate, reverse=reverse, entry='app::run')

# Each tuple is frontend legality and a complete synthetic declaration set.
cases = {
    'formal-default-concrete': (True, 'interface I {shared formal Integer size; shared default Boolean empty=>size==0; shared String caption=>"ok";} class C(shared actual Integer size) satisfies I {}'),
    'constant': (True, 'interface I {shared Boolean empty=>true;}'),
    'constructor-override': (True, 'interface I {shared default Boolean empty=>false;} class C(shared actual Boolean empty) satisfies I {}'),
    'computed-override': (True, 'interface I {shared default Boolean empty=>false;} class C() satisfies I {shared actual Boolean empty=>true;}'),
    'disjoint': (True, 'interface I {shared Boolean empty=>true;} interface J {shared String caption=>"ok";} class C() satisfies I & J {}'),
    'block': (True, 'interface I {shared default Boolean empty {return true;}} class C() satisfies I {}'),
    'nullable': (True, 'interface I {shared default String? caption=>null;} class C() satisfies I {}'),
    'reference': (True, 'class P() {} interface I {shared default P item=>P();} class C() satisfies I {}'),
    'covariant': (True, 'interface P {} class Q() satisfies P {} interface I {shared default P item=>Q();} class C() satisfies I {shared actual Q item=>Q();}'),
    'hierarchy': (True, 'interface I {shared default Boolean empty=>true;} interface J satisfies I {} class C() satisfies J {}'),
    'diamond': (True, 'interface I {shared default Boolean empty=>true;} interface L satisfies I {} interface R satisfies I {} class C() satisfies L & R {}'),
    'private': (True, 'interface I {Integer hidden=>0; shared Boolean empty=>hidden==0;} class C() satisfies I {}'),
    'mutable': (True, 'interface I {shared formal variable Integer size;} class C(shared actual variable Integer size) satisfies I {}'),
    'unused-overridden-body': (True, 'interface I {shared default Boolean empty=>[1].empty;} class C() satisfies I {shared actual Boolean empty=>true;}'),
    'nondefault-override': (False, 'interface I {shared Boolean empty=>true;} class C() satisfies I {shared actual Boolean empty=>false;}'),
    'missing-actual': (False, 'interface I {shared default Boolean empty=>true;} class C() satisfies I {shared Boolean empty=>false;}'),
    'missing-formal': (False, 'interface I {shared formal Integer size; shared Boolean empty=>size==0;} class C() satisfies I {}'),
    'wrong-type': (False, 'interface I {shared default Boolean empty=>true;} class C() satisfies I {shared actual Integer empty=>1;}'),
    'formal-body': (False, 'interface I {shared formal Boolean empty=>true;}'),
    'formal-default': (False, 'interface I {shared formal default Boolean empty;}'),
    'default-without-body': (False, 'interface I {shared default Boolean empty;}'),
    'stored-interface': (False, 'interface I {shared Integer size=0;}'),
    'unrelated-defaults': (False, 'interface I {shared default Boolean empty=>true;} interface J {shared default Boolean empty=>false;} class C() satisfies I & J {}'),
    'unrelated-explicit': (False, 'interface I {shared default Boolean empty=>true;} interface J {shared default Boolean empty=>false;} class C() satisfies I & J {shared actual Boolean empty=>true;}'),
    'immutable-assignment': (False, 'interface I {shared default Boolean empty=>true;} class C() satisfies I {} void unused(){C().empty=false;}'),
    'aliased-nondefault-override': (False, 'import ceylon.language {s=shared,a=actual}\ninterface I {s Boolean empty=>true;} class C() satisfies I {s a Boolean empty=>false;}'),
}
for name, (ok, source) in cases.items():
    root = out/'cases'/name
    root.mkdir(parents=True)
    (root/'case.ceylon').write_text(source+'\nshared void run(){}\n', encoding='utf-8')
    probe(name, root, ok=ok, origin='UNSUPPORTED' if ok else 'SEMANTIC')

# Before/after uses in one file, then separate valid entry + unused use/declaration files
# in both command-line orders. Declaration-only cases above remain independent.
uses = {'constant': ('interface I {shared Boolean empty=>true;} class C() satisfies I {}', 'print(C().empty); I i=C(); print(i.empty);'),
        'block': (cases['block'][1], 'print(C().empty); I i=C(); print(i.empty);'),
        'nullable': (cases['nullable'][1], 'value x=C().caption; I i=C(); value y=i.caption;'),
        'reference': (cases['reference'][1], 'value x=C().item; I i=C(); value y=i.item;'),
        'hierarchy': (cases['hierarchy'][1], 'print(C().empty); J i=C(); print(i.empty);')}
for name, (declaration, use) in uses.items():
    caller = 'void unused(){'+use+'}\n'
    for before in [False, True]:
        root = out/'matrix'/(name+('-before' if before else '-after'))
        root.mkdir(parents=True)
        (root/'case.ceylon').write_text((caller+declaration if before else declaration+'\n'+caller)+'\nshared void run(){}\n', encoding='utf-8')
        probe(root.name, root)
        cli(root.name, root)
    root = out/'matrix'/(name+'-mixed')
    root.mkdir(parents=True)
    (root/'declaration.ceylon').write_text(declaration+'\n', encoding='utf-8')
    (root/'use.ceylon').write_text(caller, encoding='utf-8')
    (root/'run.ceylon').write_text('shared void run(){print("valid");}\n', encoding='utf-8')
    for reverse in [False, True]:
        suffix = 'reverse' if reverse else 'forward'
        probe(root.name+'-'+suffix, root, reverse=reverse)
        cli(root.name+'-'+suffix, root, reverse=reverse)

throwing = out/'throwing'
shutil.copytree(HERE/'throwing', throwing)
probe('throwing', throwing, dep=dependency)
cli('throwing', throwing, dep=dependency)
for mode, expression in [('pair', 'Broken().pair'), ('method', 'Broken().observe()'), ('receiver', 'receiver().empty')]:
    root = out/('throwing-'+mode)
    root.mkdir()
    source = (throwing/'run.ceylon').read_text(encoding='utf-8').replace('print(Broken().empty)', 'print('+expression+')')
    if mode == 'receiver':
        source += '\nSized receiver(){Effects.fail(); return Broken();}\n'
    (root/'run.ceylon').write_text(source, encoding='utf-8')
    probe('throwing-'+mode, root, dep=dependency)
    cli('throwing-'+mode, root, dep=dependency)

prototype = out/'prototype-classes'
run('javac-prototype', [tool('javac'), '--release', '25', '-proc:none', '-cp', dependency, '-d', prototype, HERE/'DefaultGetterPrototype.java'])
# Only synthetic prototype classes and its explicit utility enter this handwritten JAR.
shutil.copytree(dependency/'probe', prototype/'probe')
expected = (HERE/'candidate.expected.txt').read_text(encoding='utf-8')
runtime = out/'fresh-runtime'
runtime.mkdir()
run('prototype', [tool('java'), '-Duser.home='+str(runtime), '-cp', prototype, 'DefaultGetterPrototype'], stdout=expected, cwd=runtime)
jar = out/'prototype.jar'
run('jar-prototype', [tool('jar'), '--create', '--file', jar, '--main-class', 'DefaultGetterPrototype', '-C', prototype, '.'])
run('prototype-jar', [tool('java'), '-Duser.home='+str(runtime), '-jar', jar], stdout=expected, cwd=runtime)
for mode in ['read', 'pair', 'method', 'receiver']:
    result = run('prototype-throw-'+mode, [tool('java'), '-cp', prototype, 'DefaultGetterPrototype', mode], expected=1, stdout='FAIL\n', cwd=runtime)
    assert 'IllegalStateException: getter-failed' in result.stderr
run('javap', [tool('javap'), '-classpath', prototype, '-p', '-c', 'DefaultGetterPrototype$Sized'])
deps = run('jdeps', [tool('jdeps'), '--print-module-deps', jar])
assert deps.stdout.strip() == 'java.base'
summary = dict(logged_commands=len(records), pinned_blob_comparisons=len(traces), frontend_cases=len(cases),
               api_rejections=sum(r['name'].startswith('probe-') for r in records),
               cli_rejections=sum(r['name'].startswith('cli-') for r in records),
               production_m10_execution=False, original_library_execution=False)
(out/'summary.json').write_text(json.dumps(summary, indent=2), encoding='utf-8')
print('PASS', summary, 'Evidence:', out, flush=True)
