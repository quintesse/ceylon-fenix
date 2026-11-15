"""Production M9 acceptance. Run from the Fenix root after prepareCompiler."""
import argparse
import datetime
import json
import os
from pathlib import Path
import shutil
import subprocess
import uuid
import threading
from concurrent.futures import ThreadPoolExecutor

parser = argparse.ArgumentParser()
parser.add_argument('--m19-contract', action='store_true', help='M19 String-only generic-interface success and optional replacement')
parser.add_argument('--case', help='Run one negative family during development; omit for complete acceptance')
parser.add_argument('--jdk', required=True, type=Path)
args = parser.parse_args()
root = Path.cwd()
fixtures = root / 'specs/experiments/009-interface-implementations'
evidence = root / 'build/acceptance-interface-implementations' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
evidence.mkdir(parents=True)
env = os.environ.copy()
for name in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'):
    env.pop(name, None)
env['JAVA_HOME'] = str(args.jdk)
home = evidence / 'fresh home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
commands = []
record_lock = threading.Lock()


def tool(name, *arguments, expected=0, cwd=evidence, timeout=60):
    executable = args.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))
    command = [str(executable), *(["-Duser.home="+str(home)] if name == "java" else []), *map(str, arguments)]
    result = subprocess.run(command, cwd=cwd, env=env, capture_output=True, timeout=timeout, encoding='utf-8', errors='replace')
    with record_lock:
        commands.append(dict(command=command, cwd=str(cwd), expected=expected, actual=result.returncode))
        number = len(commands)
        (evidence / 'commands.json').write_text(json.dumps(commands, indent=2), encoding='utf-8')
    (evidence / f'{number:03}-{name}.log').write_text(f'exit={result.returncode}\nstdout:\n{result.stdout}\nstderr:\n{result.stderr}', encoding='utf-8')
    assert result.returncode == expected, (command, result.returncode, result.stdout[-4000:], result.stderr[-4000:])
    return result


assert tool('java', '-version').stderr.splitlines()[0].startswith('openjdk version "25'), 'Requires verified JDK 25'
dist = evidence / 'copied distribution'
shutil.copytree(root / 'cli/build/parser/lib', dist / 'lib')
assert len(list((dist / 'lib').glob('*.jar'))) == 5
for script in ('parse.java', 'typecheck.java', 'compile.java'):
    shutil.copy2(root / 'cli' / script, dist / script)
cp = str(dist / 'lib/*')
main = 'org.eclipse.ceylon.fenix.generated.Program'

work = evidence / 'application work'
work.mkdir()
source_root = evidence / 'candidate'
shutil.copytree(fixtures / 'candidate', source_root)
sources = sorted(source_root.rglob('*.ceylon'))
expected = (fixtures / 'candidate.expected.txt').read_text()
for index, files in enumerate((sources, list(reversed(sources)))):
    app = evidence / f'canonical-{index}'
    tool('java', '-cp', cp, dist/'compile.java', '--source-root', source_root,
         '--out', app, '--entry', 'app::run', *files)
    assert tool('java', '-cp', app/'classes', main, cwd=work).stdout == expected
    assert tool('jdeps', '--print-module-deps', app/'classes').stdout.strip() == 'java.base'
    archive = evidence / f'canonical-{index}.jar'
    tool('jar', '--create', '--file', archive, '--main-class', main, '-C', app/'classes', '.')
    assert tool('java', '-jar', archive, cwd=work).stdout == expected
    assert tool('jdeps', '--print-module-deps', archive).stdout.strip() == 'java.base'
    classes = sorted(p.relative_to(app/'classes').as_posix() for p in (app/'classes').rglob('*.class'))
    assert len(classes) == 7, classes
    assert sorted(p for p in tool('jar', '--list', '--file', archive).stdout.splitlines() if p.endswith('.class')) == classes
    mapping = (app/'source-map.tsv').read_text()
    for relative, lines in [('api/Greeter.ceylon', (4,5,6,8,9)), ('app/run.ceylon', (8,9,10,11,12,13,14))]:
        for line in lines:
            assert f'\t{source_root/relative}\t{line}\t' in mapping, (relative, line, mapping)
    generated = (app/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
    assert generated.count('public default ') == 4, generated

# M11 replaces the former simple-chain rejection with execution.
chain = evidence / 'simple-chain.ceylon'
chain.write_text('interface I {shared String f()=>"x";} interface J satisfies I {} '
                 'class C() satisfies J {} shared void run(){J j=C(); I i=j; print(i.f()); print(C().f());}')
chain_output = evidence / 'simple-chain-output'
tool('java', '-cp', cp, dist/'compile.java', '--out', chain_output, '--entry', 'run', chain)
assert tool('java', '-cp', chain_output/'classes', main).stdout == 'x\nx\n'

# M14 positive replacement for former initializer/eager exclusions.
eager=evidence/'eager.ceylon'
eager.write_text('class C(){print("init");shared String name="x";} shared void run(){print(C().name);}')
eager_out=evidence/'eager-output'
tool('java','-cp',cp,dist/'compile.java','--out',eager_out,'--entry','run',eager)
assert tool('java','-cp',eager_out/'classes',main).stdout=='init\nx\n'

# Separately named production API hook verifier; no handwritten representation code.
probe_classes = evidence/'probe-classes'
tool('javac', '--release', '25', '-proc:none', '-cp', cp, '-d', probe_classes, fixtures/'ProductionAdmission.java')
negative_root = evidence/'negatives'
negative_root.mkdir()
# Each pair is a semantically valid declaration and its unused use. Syntax-gated
# neighbors retain their original diagnostic boundary. Required-argument calls
# exercise both class and interface receiver types where meaningful.
# M15 positive replacement; printing callable values stays excluded.
callback=evidence/'m15-bound.ceylon';callback.write_text('interface I {shared String f()=>"x";} interface J satisfies I {} class C() satisfies J {} shared void run(){J j=C();value f=j.f;value g=C().f;print(f());print(g());}')
callback_out=evidence/'m15-bound-output'
tool('java','-cp',cp,dist/'compile.java','--out',callback_out,'--entry','run',callback)
assert tool('java','-cp',callback_out/'classes',main).stdout=='x\nx\n'

cases = {
 'diamond': ('interface I {shared String f()=>"x";} interface L satisfies I {} interface R satisfies I {} class C() satisfies L & R {}', 'print(C().f());'),
 'most-specific': ('interface I {shared default String f()=>"x";} interface L satisfies I {shared actual default String f()=>"l";} interface R satisfies I {} class C() satisfies L & R {}', 'I i=C(); print(i.f()); print(C().f());'),
 'resolved-diamond': ('interface I {shared default String f()=>"x";} interface L satisfies I {shared actual default String f()=>"l";} interface R satisfies I {shared actual default String f()=>"r";} class C() satisfies L & R {shared actual String f()=>"c";}', 'I i=C(); print(i.f()); print(C().f());'),
 'block-property': ('interface I {shared default Boolean empty {return true;}} class C() satisfies I {}', 'I i=C(); print(i.empty); print(C().empty);'),
 'default-omitted': ('interface I {shared default String f(String s="x")=>s;} class C() satisfies I {}', 'I i=C(); print(i.f()); print(C().f());'),
 'default-supplied': ('interface I {shared default String f(String s="x")=>s;} class C() satisfies I {}', 'I i=C(); print(i.f("s")); print(C().f("s"));'),
 'default-formal': ('interface I {shared formal String f(String s="x");} class C() satisfies I {shared actual String f(String s)=>s;}', 'I i=C(); print(i.f()); print(C().f());'),
 'sequence': ('interface I {shared default String f(String* s)=>"x";} class C() satisfies I {}', 'I i=C(); print(i.f()); print(C().f("a")); print(i.f("a","b"));'),
 'covariance': ('interface P {} class Q() satisfies P {} interface I {shared default P f()=>Q();} class C() satisfies I {shared actual Q f()=>Q();}', 'I i=C(); P p=i.f(); Q q=C().f();'),
 'formal-covariance': ('interface P {} class Q() satisfies P {} interface I {shared formal P f();} class C() satisfies I {shared actual Q f()=>Q();}', 'I i=C(); P p=i.f(); Q q=C().f();'),
 'generic-interface': ('interface I<T> {shared String f()=>"x";} class C() satisfies I<String> {}', 'I<String> i=C(); print(i.f()); print(C().f());'),
 'generic-method': ('interface I {shared String f<T>(T t)=>"x";} class C() satisfies I {}', 'I i=C(); print(i.f<String>("a")); print(C().f("b"));'),
 'abstract': ('abstract class C() {}', ''),
 'extends': ('class B() {} class C() extends B() {}', 'C();'),
 'initializer-assert': ('class C() {assert(true);}', 'C();'),
 'late': ('class C() {shared late String name;}', 'print(C().name);'),
 'singleton': ('object singleton {}', 'value x=singleton;'),
 'super': ('class C() {shared String f()=>super.string;}', 'print(C().f());'),
 'callable': ('interface I {shared String f()=>"x";} class C() satisfies I {}', 'I i=C(); value f=i.f; value g=C().f; print(f);'),
 'named': ('interface I {shared String f(String s)=>s;} class C() satisfies I {}', 'I i=C(); print(i.f {s="x";}); print(C().f {s="y";});'),
 'spread': ('interface I {shared String f(String s)=>s;} class C() satisfies I {}', 'I i=C(); print(i.f(*["x"])); print(C().f(*["y"]));'),
 'private': ('interface I {String helper()=>"x"; shared String f()=>helper();} class C() satisfies I {}', 'print(C().f());'),
 'inner': ('interface I {shared class Inner() {}} class C() satisfies I {}', ''),
 'local': ('void local(){interface I {shared String f()=>"x";}}', 'local();'),
 'mutable': ('class C(shared variable String name) {}', 'print(C("x").name);'),
 'nullable-state': ('class C(shared String? name) {}', 'value c=C(null);'),
 # M13 admits required immutable reference state; retain its nullable neighbor.
 'reference-state': ('interface I {} class C(shared I? item) {} class D() satisfies I {}', 'C(D());'),
 'setter': ('class C() {shared variable String name {return "x";} assign name {}}', 'C().name="y";'),
 'object-member': ('interface I {shared String f()=>"x";} class C() satisfies I {}', 'I i=C(); print(i.string); print(C().string);'),
 'type-test': ('interface I {} class C() satisfies I {}', 'I i=C(); if(is C i){}'),
 'metamodel': ('interface I {}', 'value t=`I`;'),
 'runtime': ('import ceylon.language { process }', 'print(process.string);'),
 'metadata-import': ('import ceylon.language.meta { type }', ''),
 'java-instance': ('import java.lang { StringBuilder }', 'value b=StringBuilder();')
}
# Concrete targets are separate families so each invocation has its own located diagnostic.
for name in ('default-omitted','default-supplied','default-formal','sequence'):
    declaration, use = cases[name]
    cases[name+'-concrete'] = (declaration, use.replace('I i=C(); ', '').replace('i.f(', 'C().f('))
cases['nullable-refinement'] = ('interface I {shared default String? f(String? s)=>s;} class C() satisfies I {shared actual String f(String? s)=>"x";}', 'I i=C(); value a=i.f("a"); print(C().f("b"));')
if args.case:
    cases = {args.case: cases[args.case]}
migrated = {}
if args.m19_contract and 'generic-interface' in cases:
    migrated['generic-interface'] = cases.pop('generic-interface')
    declaration, use = migrated['generic-interface']
    cases['generic-interface-optional'] = (declaration.replace('I<String>', 'I<String?>'), use.replace('I<String>', 'I<String?>'))
positive_root = evidence/'m19-positive-batches'
positive_root.mkdir()
positive_jobs = []
for name, (declaration, use) in migrated.items():
    variants = [('declaration', [declaration]), ('before', ['void unused(){'+use+'}\n'+declaration]),
                ('after', [declaration+'\nvoid unused(){'+use+'}']), ('mixed', [declaration, 'void unused(){'+use+'}'])]
    for variant, texts in variants:
        folder = positive_root/(name+'-'+variant)
        folder.mkdir()
        for index, text in enumerate(texts): (folder/f'part{index}.ceylon').write_text(text)
        (folder/'entry.ceylon').write_text('shared void run(){}')
        files = sorted(folder.glob('*.ceylon'))
        for order, operands in enumerate((files, list(reversed(files)))): positive_jobs.append((folder, order, operands))
jobs = []
for name, (declaration, use) in cases.items():
    # Declaration-only, unused use preceding/following, then two-file mixed batch
    # in both operand orders. Nothing is reachable from the valid empty entry.
    # Imports are lexical to a file and must precede its declarations. They do
    # not participate in declaration/use permutations and are repeated per unit.
    imports = declaration+'\n' if declaration.startswith('import ') else ''
    core = '' if imports else declaration
    use_only = name in {'callable','named','spread','object-member','type-test','metamodel','java-instance','runtime'}
    variants = [('declaration', [imports+core+('\nvoid unused(){'+use+'}' if use_only else '')]),
                ('before', [imports+'void unused(){'+use+'}\n'+core]),
                ('after', [imports+core+'\nvoid unused(){'+use+'}']),
                ('mixed', [imports+core, imports+'void unused(){'+use+'}'])]
    for variant, texts in variants:
        folder = negative_root / (name+'-'+variant)
        folder.mkdir()
        for index, text in enumerate(texts):
            (folder/f'part{index}.ceylon').write_text(text)
        (folder/'entry.ceylon').write_text('shared void run(){}')
        files = sorted(folder.glob('*.ceylon'))
        for order, operands in enumerate((files, list(reversed(files)))):
            jobs.append((name, folder, order, operands))
if migrated:
    migration_source = root/'specs/experiments/019-string-transport/M9MigrationProof.java'
    shutil.copy2(migration_source, evidence/'M9MigrationProof.java')
    tool('javac', '-proc:none', '-cp', cp, '-d', probe_classes, evidence/'M9MigrationProof.java')
    tool('java', '-cp', str(probe_classes)+os.pathsep+cp, 'org.eclipse.ceylon.fenix.jvm.M9MigrationProof', positive_root, negative_root)
    for folder, order, operands in positive_jobs:
        target=folder/f'cli-{order}'
        result=tool('java','-cp',cp,dist/'compile.java','--out',target,'--entry','run',*operands)
        assert not result.stderr
        result=tool('java','-cp',target/'classes',main)
        assert not result.stdout and not result.stderr
    (evidence/'m19-ledger.json').write_text(json.dumps({
        'generic-interface-success': {'API':8,'CLI':8,'execution':'empty entry only; original expressions remain dormant'},
        'generic-interface-optional-replacement': {'API':8,'CLI':8,'boundary':'optional generic actual; frontend-valid; no emission/publication'}},indent=2))
# One JVM verifies every batch and both operand orders using fail-fast hooks.
tool('java', '-cp', str(probe_classes)+os.pathsep+cp, 'org.eclipse.ceylon.fenix.jvm.ProductionAdmission', negative_root, len(cases)*8, timeout=1200)
def reject(job):
    name, folder, order, operands = job
    target = folder/f'cli-{order}'
    r = tool('java', '-cp', cp, dist/'compile.java', '--out', target, '--entry', 'run', *operands, expected=1)
    assert not r.stdout and not target.exists(), (name, r.stdout)
    assert ': error:' in r.stderr and 'Internal' not in r.stderr, (name, r.stderr)
    assert 'incorrect syntax:' not in r.stderr, (name, r.stderr)
    assert not list(folder.glob('.fenix-staging-*'))
with ThreadPoolExecutor(max_workers=3) as pool:
    list(pool.map(reject, jobs))
assert not (home/'.ceylon').exists()
(evidence/'summary.txt').write_text(f'{len(commands)} processes passed; canonical exact oracle, both source orders, copied distribution, class/JAR execution, java.base, source maps; {len(cases)} negative families x 4 variants x 2 orders plus API hooks.\n')
print(f'{len(commands)} processes passed: {evidence}')
