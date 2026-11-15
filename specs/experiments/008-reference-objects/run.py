"""Production M8 acceptance. Run from the Fenix root after prepareCompiler."""
import argparse
import datetime
import json
import os
from pathlib import Path
import shutil
import subprocess
import uuid

parser = argparse.ArgumentParser()
parser.add_argument('--jdk', required=True, type=Path)
parser.add_argument('--m19-contract',action='store_true')
args = parser.parse_args()
root = Path.cwd()
fixtures = root / 'specs/experiments/008-reference-objects'
evidence = root / 'build/acceptance-reference-objects' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
evidence.mkdir(parents=True)
env = os.environ.copy()
for name in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'):
    env.pop(name, None)
env['JAVA_HOME'] = str(args.jdk)
home = evidence / 'fresh home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
commands = []


def tool(name, *arguments, expected=0, cwd=evidence):
    executable = args.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))
    command = [str(executable), *map(str, arguments)]
    result = subprocess.run(command, cwd=cwd, env=env, capture_output=True, timeout=60, encoding='utf-8', errors='replace')
    commands.append(dict(command=command, cwd=str(cwd), expected=expected, actual=result.returncode))
    (evidence / 'commands.json').write_text(json.dumps(commands, indent=2), encoding='utf-8')
    (evidence / f'{len(commands):03}-{name}.log').write_text(f'exit={result.returncode}\nstdout:\n{result.stdout}\nstderr:\n{result.stderr}', encoding='utf-8')
    assert result.returncode == expected, (command, result.returncode, result.stdout, result.stderr)
    return result


assert tool('java', '-version').stderr.splitlines()[0].startswith('openjdk version "25'), 'Requires verified JDK 25'
dist = evidence / 'copied distribution'
shutil.copytree(root / 'cli/build/parser/lib', dist / 'lib')
assert len(list((dist / 'lib').glob('*.jar'))) == 5
for script in ('parse.java', 'typecheck.java', 'compile.java'):
    shutil.copy2(root / 'cli' / script, dist / script)
cp = str(dist / 'lib/*')
main = 'org.eclipse.ceylon.fenix.generated.Program'
source = evidence / 'candidate.ceylon'
shutil.copy2(fixtures / 'candidate.ceylon', source)
app = evidence / 'exact-app'
tool('java', '-cp', cp, dist/'typecheck.java', source)
tool('java', '-cp', cp, dist/'compile.java', '--out', app, '--entry', 'run', source)
work = evidence / 'application work'
work.mkdir()
assert tool('java', '-cp', app/'classes', main, cwd=work).stdout == 'ready\n'
assert tool('jdeps', '--print-module-deps', app/'classes').stdout.strip() == 'java.base'
classes = sorted(p.relative_to(app/'classes').as_posix() for p in (app/'classes').rglob('*.class'))
assert classes == [main.replace('.', '/')+s for s in ('$$t0.class', '$$t1.class', '.class')], classes
archive = evidence / 'exact-app.jar'
tool('jar', '--create', '--file', archive, '--main-class', main, '-C', app/'classes', '.')
assert tool('java', '-jar', archive, cwd=work).stdout == 'ready\n'
listing = tool('jar', '--list', '--file', archive).stdout.splitlines()
assert sorted(p for p in listing if p.endswith('.class')) == classes
mapping = (app/'source-map.tsv').read_text()
for line in (1, 2, 4, 5, 7):
    assert f'\t{source}\t{line}\t' in mapping, (line, mapping)

# Independent source identities, two implementations, method dispatch and getters.
source_root = evidence / 'source root'
(source_root/'left').mkdir(parents=True)
(source_root/'right').mkdir()
left = source_root/'left/types.ceylon'
left.write_text('''shared interface Named {
    shared formal String name;
    shared formal String render(String prefix);
}
shared class Label(shared actual String name) satisfies Named {
    shared actual String render(String prefix) => prefix + this.name;
}
shared Named make(String text) => Label(text);
''')
right = source_root/'right/types.ceylon'
right.write_text('''import left { Named }
String observed(String text) { print("get:"+text); return text; }
shared class Label(shared String text) satisfies Named {
    shared actual String name => observed(text);
    shared actual String render(String prefix) => prefix + name;
}
''')
program = source_root/'run.ceylon'
program.write_text('''import left { N=Named, A=Label, make }
import right { B=Label }
N receiver() {print("receiver"); return B("B");}
String argument() {print("argument"); return "!";}
shared void run() {
    value a=A("A"); N b=B("B");
    print(a.render("?")); print(b.name); print(b.name);
    print(receiver().render(argument())); print(make("C").name);
    print(false && A("bad").name=="bad");
}
''')
expected = '?A\nget:B\nB\nget:B\nB\nreceiver\nargument\nget:B\n!B\nC\nfalse\n'
for index, files in enumerate(((program,left,right),(right,left,program))):
    target = evidence / f'cross-{index}'
    tool('java', '-cp', cp, dist/'compile.java', '--source-root', source_root, '--out', target, '--entry', 'run', *files)
    assert tool('java', '-cp', target/'classes', main, cwd=work).stdout == expected

# Nullable Java text remains narrowed before constructor state, in both input formats.
java_source = evidence / 'Text.java'
java_source.write_text('''package demo; public final class Text {
    public static String read(){return "snapshot";}
}''')
deps = evidence / 'dependency with spaces'
tool('javac', '--release', '25', '-proc:none', '-d', deps, java_source)
dep_jar = evidence / 'text.jar'
tool('jar', '--create', '--file', dep_jar, '-C', deps, '.')
nullable = evidence/'nullable.ceylon'
nullable.write_text('''import demo { Text }
class Label(shared String name) {}
shared void run() {
    variable String? text=Text.read();
    if(exists saved=text) { value label=Label(saved); text="changed"; print(label.name); }
}''')
for index, dependency in enumerate((deps,dep_jar)):
    target = evidence / f'nullable-{index}'
    tool('java', '-cp', cp, dist/'compile.java', '--java-dependency', dependency, '--out', target, '--entry', 'run', nullable)
    assert tool('java', '-cp', str(target/'classes')+os.pathsep+str(dependency), main, cwd=work).stdout == 'snapshot\n'

# M11 supersedes the empty-chain negative with actual transitive execution.
chain=evidence/'empty-chain.ceylon'
chain.write_text('interface Base {} interface Child satisfies Base {} class C() satisfies Child {} '
                 'shared void run(){Child c=C(); variable Base b=c; b=C(); print("chain");}')
chain_output=evidence/'empty-chain-output'
tool('java','-cp',cp,dist/'compile.java','--out',chain_output,'--entry','run',chain)
assert tool('java','-cp',chain_output/'classes',main,cwd=work).stdout=='chain\n'

# M14: eager immutable fields and initializer effects are now production positives.
eager=evidence/'eager.ceylon'
eager.write_text('class C(String n){print("init");shared String name=n;} shared void run(){print(C("eager").name);}')
eager_out=evidence/'eager-output'
tool('java','-cp',cp,dist/'compile.java','--out',eager_out,'--entry','run',eager)
assert tool('java','-cp',eager_out/'classes',main).stdout=='init\neager\n'

# M13 admits unused generic declarations and immutable required reference state;
# retain adjacent String-actual and nullable-reference rejection controls instead.
for index, text in enumerate((
        'class Box<T>() {} void bad(){Box<String> b=Box<String>();}', 'class Box(shared String name="default") {}',
        'class Box() {shared late String name;}', 'class Box(shared variable String name) {}',
        'class Box() {} void unused(){Object item=Box();}',
        'class Box() {} void unused(){print(Box());}',
        'class Box() {} void unused(){print(Box()==Box());}',
        'class Box() {} void unused(){Box? item=Box();}',
        'class Box() {} void unused(){value f=Box;}',
        'class Box() {} void unused(){print(Box().string);}',
        'class Box(shared String name) {} void unused(){Box {name="x";};}',
        'class Item() {} class Box(shared Item? item) {}',
        'class Box { shared new named() {} }',
        'class Box { shared new singleton {} }',
        'class Box() { shared variable String name { return "x"; } assign name {} }',
        'class Box(shared String name) {} void unused(){print(Box("x")?.name);}',
        'class Box() {} void unused(){value item=Box(); if(is Box item){}}',
        'class Box() {shared String name => super.string;}',
        'serializable class Box() {}', 'dynamic Box {}')):
    bad = evidence/f'negative-{index}.ceylon'
    if args.m19_contract and index==0:
        positive=evidence/'m19-negative-0-success.ceylon';positive.write_text(text)
        success=evidence/'m19-negative-0-success'
        result=tool('java','-cp',cp,dist/'compile.java','--out',success,'--entry','run',source,positive)
        assert not result.stderr
        result=tool('java','-cp',success/'classes',main)
        assert result.stdout=='ready\n' and not result.stderr
        text=text.replace('Box<String>','Box<String?>')
        (evidence/'m19-ledger.json').write_text(json.dumps({'negative-0-success':{'CLI':1,'stdout':'ready\n'},'negative-0-replacement':{'CLI':1,'boundary':'optional actual'}}))
    bad.write_text(text)
    output = evidence/f'rejected-{index}'
    rejected = tool('java', '-cp', cp, dist/'compile.java', '--out', output, '--entry', 'run', source, bad, expected=1)
    assert f'{bad}:1:' in rejected.stderr and not output.exists(), rejected.stderr
    assert 'Internal' not in rejected.stderr
    assert 'incorrect syntax:' not in rejected.stderr, rejected.stderr
assert not list(evidence.glob('.fenix-staging-*'))
assert not (home/'.ceylon').exists()
(evidence/'summary.txt').write_text(f'{len(commands)} processes passed; copied distribution; separate JVMs; nested binaries; java.base; executable JAR; cross-package identities; directory/JAR dependencies; whole-batch rejection.\n')
print(f'{len(commands)} processes passed: {evidence}')
