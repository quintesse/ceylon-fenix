"""Production M10 acceptance using copied Fenix binaries and the exact candidate."""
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
args = parser.parse_args()
root = Path.cwd()
fixtures = root / 'specs/experiments/010-interface-properties'
evidence = root / 'build/acceptance-interface-properties' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
evidence.mkdir(parents=True)
home = evidence / 'fresh home'
home.mkdir()
env = os.environ.copy()
for name in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'):
    env.pop(name, None)
env['JAVA_HOME'] = str(args.jdk)
env['HOME'] = env['USERPROFILE'] = str(home)
commands = []


def tool(name, *values, expected=0, cwd=evidence, timeout=90):
    executable = args.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))
    command = [str(executable), *(['-Duser.home=' + str(home)] if name == 'java' else []), *map(str, values)]
    result = subprocess.run(command, cwd=cwd, env=env, capture_output=True, encoding='utf-8', errors='replace', timeout=timeout)
    commands.append(dict(command=command, cwd=str(cwd), expected=expected, actual=result.returncode,
                         stdout=result.stdout, stderr=result.stderr))
    (evidence / 'commands.json').write_text(json.dumps(commands, indent=2), encoding='utf-8')
    assert (result.returncode == expected if expected >= 0 else result.returncode != 0), commands[-1]
    return result


assert tool('java', '-version').stderr.startswith('openjdk version "25')
dist = evidence / 'distribution'
shutil.copytree(root / 'cli/build/parser/lib', dist / 'lib')
shutil.copy2(root / 'cli/compile.java', dist / 'compile.java')
assert len(list((dist / 'lib').glob('*.jar'))) == 5
classpath = str(dist / 'lib/*')
source_root = evidence / 'candidate'
shutil.copytree(fixtures / 'candidate', source_root)
sources = sorted(source_root.rglob('*.ceylon'))
assert len(sources) == 4
oracle = (fixtures / 'candidate.expected.txt').read_text().replace('\r\n', '\n')
main = 'org.eclipse.ceylon.fenix.generated.Program'
work = evidence / 'run work'
work.mkdir()
for index, batch in enumerate((sources, list(reversed(sources)))):
    output = evidence / f'candidate-{index}'
    tool('java', '-cp', classpath, dist / 'compile.java', '--source-root', source_root,
         '--out', output, '--entry', 'app::run', *batch)
    assert tool('java', '-cp', output / 'classes', main, cwd=work).stdout.replace('\r\n', '\n') == oracle
    assert tool('jdeps', '--print-module-deps', output / 'classes').stdout.strip() == 'java.base'
    archive = evidence / f'candidate-{index}.jar'
    tool('jar', '--create', '--file', archive, '--main-class', main, '-C', output / 'classes', '.')
    assert tool('java', '-jar', archive, cwd=work).stdout.replace('\r\n', '\n') == oracle
    assert tool('jdeps', '--print-module-deps', archive).stdout.strip() == 'java.base'
    classes = sorted(p.relative_to(output / 'classes').as_posix() for p in (output / 'classes').rglob('*.class'))
    assert len(classes) == 7, classes
    assert sorted(p for p in tool('jar', '--list', '--file', archive).stdout.splitlines() if p.endswith('.class')) == classes
    generated = (output / 'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
    assert generated.count('public default ') == 9, generated
    mapping = (output / 'source-map.tsv').read_text()
    for relative, line in [('api/Sized.ceylon', 5), ('api/Sized.ceylon', 6), ('api/Sized.ceylon', 7),
                           ('impl/Items.ceylon', 12), ('app/run.ceylon', 10)]:
        assert f'\t{source_root / relative}\t{line}\t' in mapping, (relative, line, mapping)

descriptor = tool('javap', '-classpath', evidence / 'candidate-0/classes', '-s', '-p', main + '$$t0').stdout
for signature in ('()J', '()Z', '()Ljava/lang/String;'):
    assert signature in descriptor, (signature, descriptor)
identity = evidence / 'Identity.java'
identity.write_text('''import java.lang.reflect.*;
public class Identity {
  public static void main(String[] args) throws Exception {
    Class<?> iface=Class.forName(args[0]+"$$t0"), type=Class.forName(args[0]+"$$t1");
    Constructor<?> ctor=type.getDeclaredConstructor(); ctor.setAccessible(true);
    Object original=ctor.newInstance();
    for(Method method:iface.getDeclaredMethods()) {
      if(method.getReturnType()==iface && method.getParameterCount()==0) {
        method.setAccessible(true);
        if(!method.isDefault() || method.invoke(original)!=original) throw new AssertionError("receiver identity");
        System.out.println("PASS"); return;
      }
    }
    throw new AssertionError("self method absent");
  }
}''')
identity_classes = evidence / 'identity classes'
tool('javac', '--release', '25', '-proc:none', '-cp', evidence / 'candidate-0/classes', '-d', identity_classes, identity)
assert tool('java', '-cp', str(identity_classes) + os.pathsep + str(evidence / 'candidate-0/classes'),
            'Identity', main, cwd=work).stdout == 'PASS\n'

effects = evidence / 'effects'
tool('javac', '--release', '25', '-proc:none', '-d', effects, fixtures / 'Effects.java')
throwing = (fixtures / 'throwing/run.ceylon').read_text()
for index, body in enumerate(('print(Broken().empty);', 'print(Broken().pair);',
                              'Sized item=Broken(); print(item.observe());',
                              'Sized item=Broken(); print(item.empty);')):
    unit = evidence / f'throwing-{index}.ceylon'
    unit.write_text(throwing.replace('print(Broken().empty); print("AFTER");', body + ' print("AFTER");'))
    output = evidence / f'throwing-{index}'
    tool('java', '-cp', classpath, dist / 'compile.java', '--java-dependency', effects,
         '--out', output, '--entry', 'run', unit)
    execution = tool('java', '-cp', str(output / 'classes') + os.pathsep + str(effects), main, expected=-1, cwd=work)
    assert execution.stdout.strip() == 'FAIL', execution.stdout
    assert 'IllegalStateException: getter-failed' in execution.stderr, execution.stderr

receiver_unit = evidence / 'throwing-receiver.ceylon'
receiver_unit.write_text(throwing.replace('print(Broken().empty); print("AFTER");',
    'print(receiver().empty); print("AFTER");') +
    '\nSized receiver(){Effects.fail(); return Broken();}\n')
receiver_output = evidence / 'throwing-receiver'
tool('java', '-cp', classpath, dist / 'compile.java', '--java-dependency', effects,
     '--out', receiver_output, '--entry', 'run', receiver_unit)
receiver_execution = tool('java', '-cp', str(receiver_output / 'classes') + os.pathsep + str(effects),
                          main, expected=-1, cwd=work)
assert receiver_execution.stdout.strip() == 'FAIL'
assert 'IllegalStateException: getter-failed' in receiver_execution.stderr

for name, declaration in {
    'default-body': 'interface I {shared default Integer number=>Effects.fail(); shared Integer observed=>number; } class C() satisfies I {}',
    'class-override': 'interface I {shared default Integer number=>1; shared Integer observed=>number; } class C() satisfies I {shared actual Integer number=>Effects.fail();}',
}.items():
    unit = evidence / f'throwing-{name}.ceylon'
    unit.write_text('import probe { Effects }\n' + declaration + '\nshared void run(){print(C().observed); print("AFTER");}\n')
    output = evidence / f'throwing-{name}'
    tool('java', '-cp', classpath, dist / 'compile.java', '--java-dependency', effects,
         '--out', output, '--entry', 'run', unit)
    execution = tool('java', '-cp', str(output / 'classes') + os.pathsep + str(effects), main, expected=-1, cwd=work)
    assert execution.stdout.strip() == 'FAIL', execution.stdout
    assert 'IllegalStateException: getter-failed' in execution.stderr, execution.stderr

reads_source = evidence / 'Reads.java'
reads_source.write_text('package probe; public final class Reads { private static long n; '
                        'public static long next(){System.out.println("read:"+(++n)); return n;} }')
tool('javac', '--release', '25', '-proc:none', '-d', effects, reads_source)
dynamic = evidence / 'changing.ceylon'
dynamic.write_text('''import probe { Reads }
interface I { shared formal Integer size; shared default Integer doubled=>size+size; shared Boolean positive=>size>0; }
class C() satisfies I { shared actual Integer size=>Reads.next(); }
I receiver(I item){print("receiver"); return item;}
shared void run(){I item=C(); print(item.doubled); value saved=item.size; print(saved+saved);
    print(false && item.positive); print(receiver(item).positive);}
''')
dynamic_output = evidence / 'changing-output'
tool('java', '-cp', classpath, dist / 'compile.java', '--java-dependency', effects,
     '--out', dynamic_output, '--entry', 'run', dynamic)
assert tool('java', '-cp', str(dynamic_output / 'classes') + os.pathsep + str(effects), main, cwd=work).stdout == (
    'read:1\nread:2\n3\nread:3\n6\nfalse\nreceiver\nread:4\ntrue\n')

# Reorder independent interface members while retaining imports and exact bodies.
permuted = evidence / 'permuted candidate'
shutil.copytree(source_root, permuted)
interface_file = permuted / 'api/Sized.ceylon'
lines = interface_file.read_text().splitlines(keepends=True)
assert len(lines) == 13, lines
lines[3:12] = reversed(lines[3:12])
interface_file.write_text(''.join(lines))
implementation_file = permuted / 'impl/Items.ceylon'
implementation_lines = implementation_file.read_text().splitlines(keepends=True)
assert len(implementation_lines) == 18, implementation_lines
implementation_lines[8:] = implementation_lines[12:18] + implementation_lines[11:12] + implementation_lines[8:11]
implementation_file.write_text(''.join(implementation_lines))
permuted_output = evidence / 'permuted-output'
tool('java', '-cp', classpath, dist / 'compile.java', '--source-root', permuted,
     '--out', permuted_output, '--entry', 'app::run', *sorted(permuted.rglob('*.ceylon')))
assert tool('java', '-cp', permuted_output / 'classes', main, cwd=work).stdout.replace('\r\n', '\n') == oracle

for name, source in {
    'block': 'interface I {shared default String text {return "x";}} shared void run(){}',
    'nullable': 'interface I {shared String? text=>null;} shared void run(){}',
}.items():
    unit = evidence / f'excluded-{name}.ceylon'
    unit.write_text(source)
    output = evidence / f'excluded-{name}'
    failure = tool('java', '-cp', classpath, dist / 'compile.java', '--out', output, '--entry', 'run', unit, expected=1)
    assert failure.stdout == '' and f'{unit}:1:' in failure.stderr, failure.stderr
    assert not output.exists() and not list(evidence.glob(f'excluded-{name}.staging*'))

# Property-specific whole-batch exclusions. M8/M9 runners retain the broader
# object/method neighbors; these cases exercise the newly adjacent getter gate.
negative_cases = {
    'block-interface': ('interface I {shared default Boolean empty {return true;}} class C() satisfies I {}',
                        'void unused(){I i=C(); print(i.empty); print(C().empty);}',),
    'block-class': ('interface I {shared formal Boolean empty;} class C() satisfies I {shared actual Boolean empty {return true;}}',
                    'void unused(){I i=C(); print(i.empty);}',),
    'nullable-string': ('interface I {shared default String? caption=>null;} class C() satisfies I {}',
                         'void unused(){I i=C(); value x=i.caption; value y=C().caption;}',),
    'nullable-integer': ('interface I {shared default Integer? number=>null;} class C() satisfies I {}',
                          'void unused(){I i=C(); value x=i.number; value y=C().number;}',),
    'nullable-boolean': ('interface I {shared default Boolean? yes=>null;} class C() satisfies I {}',
                          'void unused(){I i=C(); value x=i.yes; value y=C().yes;}',),
    # M13 admits direct reference getters; retain the excluded reference-conditional neighbor.
    'reference': ('class P() {} interface I {shared default P item=>if(true) then P() else P();} class C() satisfies I {}',
                  'void unused(){I i=C(); value x=i.item; value y=C().item;}',),
    'mutable': ('interface I {shared formal variable Integer size;} class C(shared actual variable Integer size) satisfies I {}',
                'void unused(){I i=C(1); print(i.size);}',),
    'diamond': ('interface I {shared default Boolean empty=>true;} interface L satisfies I {} interface R satisfies I {} class C() satisfies L & R {}',
                 'void unused(){I i=C(); print(i.empty); print(C().empty);}',),
    'private-getter': ('interface I {Integer hidden=>0; shared Boolean empty=>hidden==0;} class C() satisfies I {}',
                       'void unused(){I i=C(); print(i.empty);}',),
    'covariant-reference': ('interface P {} class Q() satisfies P {} interface I {shared default P item=>Q();} class C() satisfies I {shared actual Q item=>Q();}',
                            'void unused(){I i=C(); P p=i.item; Q q=C().item;}',),
    'overridden-unsupported': ('interface I {shared default Boolean empty=>[1].empty;} class C() satisfies I {shared actual Boolean empty=>true;}',
                               'void unused(){I i=C(); print(i.empty);}',),
    'defaulted-in-getter': ('interface I {shared String f(String s="x")=>s; shared String text=>f("y");} class C() satisfies I {}',
                            'void unused(){I i=C(); print(i.text);}',),
}
# M11: the former simple hierarchy negative is now a real execution control.
chain = evidence / 'simple-chain.ceylon'
chain.write_text('interface I {shared String f()=>"x"; shared Boolean empty=>true;} '
                 'interface J satisfies I {} class C() satisfies J {} '
                 'shared void run(){J j=C(); I i=j; print(i.f()); print(C().empty);}')
chain_output = evidence / 'simple-chain-output'
tool('java', '-cp', classpath, dist / 'compile.java', '--out', chain_output, '--entry', 'run', chain)
assert tool('java', '-cp', chain_output / 'classes', main).stdout == 'x\ntrue\n'

negative_root = evidence / 'negative batches'
negative_root.mkdir()
for name, (declaration, use) in negative_cases.items():
    for variant, units in enumerate(((declaration,), (declaration, use),
                                     (use + '\n' + declaration,), (declaration + '\n' + use,))):
        folder = negative_root / f'{name}-{variant}'
        folder.mkdir()
        files = []
        for index, text in enumerate((*units, 'shared void run(){}')):
            file = folder / f'part{index}.ceylon'
            file.write_text(text)
            files.append(file)
        for order, batch in enumerate((files, list(reversed(files)))):
            output = folder / f'cli-{order}'
            failure = tool('java', '-cp', classpath, dist / 'compile.java', '--out', output,
                           '--entry', 'run', *batch, expected=1)
            assert failure.stdout == '' and ': error:' in failure.stderr, failure.stderr
            assert not output.exists() and '.fenix-staging-' not in failure.stderr

semantic_cases = {
    'nondefault-override': 'interface I {shared Boolean empty=>true;} class C() satisfies I {shared actual Boolean empty=>false;}',
    'missing-actual': 'interface I {shared default Boolean empty=>true;} class C() satisfies I {shared Boolean empty=>false;}',
    'missing-formal': 'interface I {shared formal Integer size; shared Boolean empty=>size==0;} class C() satisfies I {}',
    'wrong-type': 'interface I {shared default Boolean empty=>true;} class C() satisfies I {shared actual Integer empty=>1;}',
    'formal-body': 'interface I {shared formal Boolean empty=>true;}',
    'formal-default': 'interface I {shared formal default Boolean empty;}',
    'bodyless': 'interface I {shared default Boolean empty;}',
    'stored-interface': 'interface I {shared Integer size=0;}',
    'unrelated-defaults': 'interface I {shared default Boolean empty=>true;} interface J {shared default Boolean empty=>false;} class C() satisfies I & J {}',
    'unrelated-explicit': 'interface I {shared default Boolean empty=>true;} interface J {shared default Boolean empty=>false;} class C() satisfies I & J {shared actual Boolean empty=>true;}',
    'immutable-assignment': 'interface I {shared default Boolean empty=>true;} class C() satisfies I {} void unused(){C().empty=false;}',
    'aliased-nondefault': 'import ceylon.language {s=shared,a=actual}\ninterface I {s Boolean empty=>true;} class C() satisfies I {s a Boolean empty=>false;}',
}
for name, declaration in semantic_cases.items():
    folder = negative_root / f'semantic-{name}'
    folder.mkdir()
    files = []
    for index, body in enumerate((declaration, 'shared void run(){}')):
        file = folder / f'part{index}.ceylon'
        file.write_text(body)
        files.append(file)
    for order, batch in enumerate((files, list(reversed(files)))):
        output = folder / f'cli-{order}'
        failure = tool('java', '-cp', classpath, dist / 'compile.java', '--out', output,
                       '--entry', 'run', *batch, expected=1)
        assert failure.stdout == '' and ': error:' in failure.stderr, failure.stderr
        assert not output.exists()

probe = evidence / 'probe classes'
tool('javac', '--release', '25', '-proc:none', '-cp', classpath, '-d', probe, fixtures / 'ProductionAdmission.java')
tool('java', '-cp', str(probe) + os.pathsep + classpath, 'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',
     negative_root, len(negative_cases) * 8 + len(semantic_cases) * 2, timeout=600)
assert not list(evidence.rglob('.fenix-staging-*'))

print(f'M10 production acceptance passed: {len(commands)} commands; evidence {evidence}')
