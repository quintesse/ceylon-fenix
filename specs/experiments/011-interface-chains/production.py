"""Production M11 acceptance using copied Fenix binaries and the exact candidate."""
import argparse
import hashlib
import threading
from concurrent.futures import ThreadPoolExecutor
import datetime
import json
import os
from pathlib import Path
import shutil
import subprocess
import uuid
import time

parser = argparse.ArgumentParser()
parser.add_argument('--jdk', required=True, type=Path)
parser.add_argument('--retained-only', action='store_true', help='External contracts after :cli:m11Acceptance; not standalone complete acceptance')
args = parser.parse_args()
started = time.perf_counter()
root = Path.cwd()
fixtures = root / 'specs/experiments/011-interface-chains'
evidence = root / 'build/acceptance-interface-chains' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
evidence.mkdir(parents=True)
home = evidence / 'fresh home'
home.mkdir()
env = os.environ.copy()
for name in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'):
    env.pop(name, None)
env['JAVA_HOME'] = str(args.jdk)
env['HOME'] = env['USERPROFILE'] = str(home)
commands = []
record_lock = threading.Lock()


def tool(name, *values, expected=0, cwd=evidence, timeout=90):
    executable = args.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))
    command = [str(executable), *(['-Duser.home=' + str(home)] if name == 'java' else []), *map(str, values)]
    process_started = time.perf_counter()
    result = subprocess.run(command, cwd=cwd, env=env, capture_output=True, encoding='utf-8', errors='replace', timeout=timeout)
    record=dict(command=command, cwd=str(cwd), expected=expected, actual=result.returncode,
                stdout=result.stdout, stderr=result.stderr, elapsed_seconds=time.perf_counter()-process_started)
    with record_lock:
        commands.append(record)
        (evidence / 'commands.json').write_text(json.dumps(commands, indent=2), encoding='utf-8')
    assert (result.returncode == expected if expected >= 0 else result.returncode != 0), record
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
print('Evidence:', evidence, flush=True)
assert len(oracle.splitlines()) == 25 and oracle.endswith('\n')
inputs = list((dist/'lib').glob('*.jar')) + sources
(evidence/'input-sha256.json').write_text(json.dumps({str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in inputs},indent=2))

def compile_batch(folder, output, entry='run', dependencies=(), reverse=False):
    files=sorted(folder.rglob('*.ceylon'),reverse=reverse)
    dep_args=[v for d in dependencies for v in ('--java-dependency',d)]
    return tool('java','-cp',classpath,dist/'compile.java','--source-root',folder,'--out',output,'--entry',entry,*dep_args,*files)

def execute(output, expected, dependencies=()):
    cp=os.pathsep.join(map(str,[output/'classes',*dependencies]))
    assert tool('java','-cp',cp,main,cwd=work).stdout.replace('\r\n','\n')==expected

for index in range(2):
    output=evidence/f'candidate-{index}'
    compile_batch(source_root,output,'app::run',reverse=bool(index))
    execute(output,oracle)
    assert tool('jdeps','--print-module-deps',output/'classes').stdout.strip()=='java.base'
    archive=evidence/f'candidate-{index}.jar'
    tool('jar','--create','--file',archive,'--main-class',main,'-C',output/'classes','.')
    assert tool('java','-jar',archive,cwd=work).stdout==oracle
    assert tool('jdeps','--print-module-deps',archive).stdout.strip()=='java.base'
    classes=sorted(p.relative_to(output/'classes').as_posix() for p in (output/'classes').rglob('*.class'))
    assert len(classes)==10,classes
    assert sorted(p for p in tool('jar','--list','--file',archive).stdout.splitlines() if p.endswith('.class'))==classes

output=evidence/'candidate-0'
generated=(output/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
assert generated.count(' extends ')==2
assert generated.count('public default ')==13,generated
# Exact coordinates of generated child extends, getter/method implementations and caller.
lines=generated.splitlines()
maps={int(v[0]):(v[1],int(v[2]),int(v[3])) for row in (output/'source-map.tsv').read_text().splitlines() if len(v:=row.split('\t'))==4}
checks={
    ('api/Root.ceylon',12,1):lambda line:'interface ' in line and ' extends ' in line,
    ('api/Root.ceylon',13,5):lambda line:'public default ' in line,
    ('api/Root.ceylon',15,5):lambda line:'public default ' in line,
    ('api/Root.ceylon',19,5):lambda line:'return ' in line,
    ('impl/Items.ceylon',18,5):lambda line:'public long ' in line,
    ('app/run.ceylon',32,5):lambda line:'println(' in line,
}
for (file,line,col),predicate in checks.items():
    assert any(value==(str(source_root/file),line,col) and predicate(lines[n-1]) for n,value in maps.items()),(file,line,col,maps)

# Inspect every class: no bridges, extra binary helpers, or copied inherited methods.
physical=[]
for index in range(9):
    text=tool('javap','-classpath',output/'classes','-p','-s','-v',main+f'$$t{index}').stdout
    assert 'ACC_BRIDGE' not in text and 'ACC_SYNTHETIC' not in text
    physical.append(text)
assert sum(' extends ' in t.split('{')[0] for t in physical)==2
assert any('()J' in t and '()Z' in t and '()Ljava/lang/String;' in t for t in physical)
# Receiver identity reflection checks all objects and every inherited self method.
identity=evidence/'Identity.java'
identity.write_text('''import java.lang.reflect.*;
public class Identity {
 public static void main(String[] args)throws Exception {
  Class<?> outer=Class.forName(args[0]); int checked=0;
  for(Class<?> c:outer.getDeclaredClasses()) if(!c.isInterface()) {
   Constructor<?> ctor=c.getDeclaredConstructors()[0]; ctor.setAccessible(true);
   Object[] values=new Object[ctor.getParameterCount()];
   for(int i=0;i<values.length;i++) values[i]=ctor.getParameterTypes()[i]==long.class?Long.valueOf(0):null;
   Object object=ctor.newInstance(values);
   for(Method m:c.getMethods()) if(m.getParameterCount()==0 && m.getReturnType().isInterface()) {
    m.setAccessible(true); if(m.invoke(object)!=object)throw new AssertionError("identity"); checked++;
   }
  }
  if(checked!=3)throw new AssertionError("self count "+checked); System.out.println("PASS");
 }
}''')
identity_classes=evidence/'identity-classes'
tool('javac','--release','25','-proc:none','-d',identity_classes,identity)
assert tool('java','-cp',str(identity_classes)+os.pathsep+str(output/'classes'),'Identity',main).stdout=='PASS\n'

# Actual sorted source, declaration and member permutations; imports stay first.
permuted=evidence/'permuted'
shutil.copytree(source_root,permuted)
p=permuted/'api/Root.ceylon'
s=p.read_text(); root_text,child,leaf=s.split('\n\n')
root_lines=root_text.splitlines(); root_text='\n'.join([root_lines[0],*reversed(root_lines[1:-1]),root_lines[-1]])
child_lines=child.splitlines(); child='\n'.join([child_lines[0],*reversed(child_lines[1:-1]),child_lines[-1]])
p.write_text(leaf+'\n\n'+child+'\n\n'+root_text+'\n')
# Different filenames change frontend sorting within each package; packages remain source-root based.
for p in sorted(permuted.rglob('*.ceylon')):
    p.rename(p.with_name('z' if p.parent.name=='api' else 'a').with_suffix('.ceylon'))
permuted_output=evidence/'permuted-output'
compile_batch(permuted,permuted_output,'app::run'); execute(permuted_output,oracle)

def program(name, source, expected, dependencies=()):
    folder=evidence/name; folder.mkdir(); (folder/'run.ceylon').write_text(source)
    output=evidence/(name+'-output'); compile_batch(folder,output,dependencies=dependencies)
    execute(output,expected,dependencies)
    return folder,output

program('formal-deep', '''import ceylon.language {s=shared,a=actual,d=default,f=formal}
interface A {s f Integer n; s f Boolean yes; s f String text;
 s f Integer calculate(Integer x); s f Boolean check(Boolean b); s f String? maybe(String? x); s f A pass(A x); s f void effect(String x);
 s A self()=>this; s String read()=>text;}
interface B satisfies A {s a d Integer n=>1; s a d Boolean yes=>false; s a d String text=>"b";
 s a d Integer calculate(Integer x)=>n+x; s a Boolean check(Boolean b)=>b && yes; s a String? maybe(String? x)=>x;
 s a A pass(A x)=>x; s a void effect(String x){print(x);}}
interface D satisfies B {} interface E satisfies D {} interface F satisfies E {}
interface Tag {s String tag=>"tag";} interface TagChild satisfies Tag {}
class C(s a Integer n,s a Boolean yes,s a String text) satisfies F & TagChild {}
A forward(E x)=>x;
s void run(){value c=C(7,true,"c"); F f=c; E e=f; variable A x=forward(e); x=c;
 print(x.calculate(2)); print(x.yes); print(x.check(true)); print(x.read()); print(x.pass(c).self().text);
 if(exists saved=x.maybe("ok")){print(saved);} x.effect("effect"); print(c.tag);}
''','9\ntrue\ntrue\nc\nc\nok\neffect\ntag\n')
program('empty', 'interface A {} interface B satisfies A {} interface D satisfies B {} class C() satisfies D {} '
        'shared void run(){C c=C(); D d=c; B b=d; A a=b;}', '')
program('depth-actuals', '''interface A {shared default Integer n=>1; shared Integer read()=>n;}
interface B satisfies A {shared actual default Integer n=>2;}
interface D satisfies B {shared actual default Integer n=>3;}
class Root() satisfies A {shared actual Integer n=>10;}
class Child() satisfies B {shared actual Integer n=>20;}
class Leaf() satisfies D {shared actual Integer n=>30;}
interface Unused satisfies D {}
shared void run(){print(Root().read()); print(Child().read()); print(Leaf().read());}
''','10\n20\n30\n')

# Reorder actual source traversal: independent filenames in the same package.
parts=[
 'interface A {shared default Integer n=>1; shared Integer read()=>n; shared A self()=>this;}',
 'interface B satisfies A {shared actual default Integer n=>2; shared A up()=>this;}',
 'interface D satisfies B {shared actual Integer n=>3;}',
 'class C() satisfies D {}',
 'shared void run(){value c=C(); A a=c.up(); print(a.self().read());}',
]
for variant,order in enumerate(([0,1,2,3,4],[4,3,2,1,0],[2,0,4,1,3])):
    folder=evidence/f'file-order-{variant}'; folder.mkdir()
    for index,part in enumerate(order):(folder/f'name{index}.ceylon').write_text(parts[part])
    output=evidence/f'file-order-{variant}-output'; compile_batch(folder,output); execute(output,'3\n')
program('long-chain', 'interface A0 {shared Integer n=>42;} '+
        ' '.join(f'interface A{i} satisfies A{i-1} {{}}' for i in range(1,25))+
        ' class C() satisfies A24 {} shared void run(){A0 a=C(); print(a.n);}', '42\n')

# Changing reads, second receiver identity, receiver -> two arguments -> selected body.
effects_java=evidence/'Effects.java'
effects_java.write_text('''package probe;
public final class Effects {private static long n;
 public static long next(){System.out.println("read:"+(++n));return n;}
 public static long fail(){System.out.println("FAIL");throw new IllegalStateException("chain-failed");}}
''')
effects=evidence/'effects'; tool('javac','--release','25','-proc:none','-d',effects,effects_java)
program('changing-effects', '''import probe {Effects}
interface A {shared formal Integer n; shared default Integer pair=>n+n;
 shared Boolean positive=>n>0; shared formal A other(); shared Integer both=>n+other().n;
 shared default Integer sum(Integer x,Integer y)=>n+x+y;}
interface B satisfies A {shared actual default Integer n=>Effects.next();
 shared actual default Integer sum(Integer x,Integer y){print("body"); return x+y;}}
interface D satisfies B {}
class C() satisfies D {shared actual A other()=>Second();}
class Second() satisfies D {shared actual Integer n=>99; shared actual A other()=>this;}
A receiver(){print("receiver");return C();}
Integer first(){print("first");return 1;} Integer second(){print("second");return 2;}
String word(String text){print(text);return text;}
shared void run(){A a=C(); print(a.pair); value saved=a.n; print(saved+saved);
 print(false && a.positive); print(true || a.positive); if(false){print(a.n);}
 print(receiver().sum(first(),second())); print(a.both); print(first()+second()); print(word("left")+word("right"));}
''','read:1\nread:2\n3\nread:3\n6\nfalse\ntrue\nreceiver\nfirst\nsecond\nbody\n3\nread:4\n103\nfirst\nsecond\n3\nleft\nright\nleftright\n',[effects])
# Each failure must prevent later arguments, bodies and statements; skipped getter must not throw.
common='''import probe {Effects}
interface A {shared default Integer n=>1; shared default Integer call(Integer x,Integer y){print("body");return x+y;} shared Integer read()=>n;}
interface B satisfies A {shared actual default Integer n=>Effects.fail();
 shared actual default Integer call(Integer x,Integer y)=>Effects.fail();}
interface D satisfies B {}
class C() satisfies D {}
class Override() satisfies D {shared actual Integer n=>Effects.fail(); shared actual Integer call(Integer x,Integer y)=>Effects.fail();}
A receiver(){print("receiver");Effects.fail();return C();}
Integer first(){print("first");return Effects.fail();} Integer later(){print("LATER");return 2;}
'''
for name,body,expected in [
 ('receiver','print(receiver().call(first(),later()));','receiver\nFAIL\n'),
 ('argument','print(C().call(first(),later()));','first\nFAIL\n'),
 ('child-getter','print(C().read());','FAIL\n'),
 ('child-method','print(C().call(1,2));','FAIL\n'),
 ('class-getter','print(Override().read());','FAIL\n'),
 ('class-method','print(Override().call(1,2));','FAIL\n')]:
    folder=evidence/('throw-'+name); folder.mkdir(); (folder/'run.ceylon').write_text(common+'shared void run(){'+body+'print("AFTER");}')
    output=evidence/('throw-'+name+'-output'); compile_batch(folder,output,dependencies=[effects])
    result=tool('java','-cp',str(output/'classes')+os.pathsep+str(effects),main,expected=-1)
    assert result.stdout==expected and 'IllegalStateException: chain-failed' in result.stderr,(name,result)
program('skipped',common+'shared void run(){print(false && C().n==0); print(true || Override().n==0);}', 'false\ntrue\n',[effects])

# M14 positive replacement for the former initialization exclusion.
program('eager-chain','interface A{shared formal Integer n;shared Integer read()=>n;} interface B satisfies A{} class C() satisfies B{print("init");shared actual Integer n=1;} shared void run(){print(C().read());}', 'init\n1\n')

# M15 positive replacement; printing callable values stays excluded.
callback=evidence/'m15-bound.ceylon';callback.write_text('interface I {shared String f()=>"x";} interface J satisfies I {} class C() satisfies J {} shared void run(){J j=C();value f=j.f;value g=C().f;print(f());print(g());}')
callback_out=evidence/'m15-bound-output'
tool('java','-cp',classpath,dist/'compile.java','--out',callback_out,'--entry','run',callback)
assert tool('java','-cp',callback_out/'classes',main).stdout=='x\nx\n'

negative_cases = {'reabstract': ('interface A {shared default Integer n=>1;} interface B satisfies A {shared actual formal Integer n;} class C() '
                'satisfies B {shared actual Integer n=>2;}',
                'B b=C(); A a=b; print(a.n); print(C().n);'),
 'multiple-parents': ('interface A {shared Integer n=>1;} interface B {shared String s=>"b";} interface D satisfies A & B {} '
                      'class C() satisfies D {}',
                      'D d=C(); print(d.n); print(C().s);'),
 'passive-diamond': ('interface A {shared default Integer n=>1;} interface L satisfies A {} interface R satisfies A {} class C() '
                     'satisfies L & R {}',
                     'A a=C(); print(a.n); print(C().n);'),
 'redundant-ancestor': ('interface A {shared default Integer n=>1;} interface B satisfies A {} class C() satisfies B & A {}',
                        'B b=C(); print(b.n); print(C().n);'),
 'resolved-diamond': ('interface A {shared default Integer n=>1;} interface L satisfies A {shared actual default Integer n=>2;} '
                      'interface R satisfies A {shared actual default Integer n=>3;} class C() satisfies L & R {shared actual '
                      'Integer n=>4;}',
                      'A a=C(); print(a.n); print(C().n);'),
 'covariant': ('interface P {} class Q() satisfies P {} interface A {shared default P f()=>Q();} interface B satisfies A {shared '
               'actual Q f()=>Q();} class C() satisfies B {}',
               'A a=C(); P p=a.f(); Q q=C().f();'),
 'optional-refinement': ('interface A {shared default String? f()=>null;} interface B satisfies A {shared actual String '
                         'f()=>"x";} class C() satisfies B {}',
                         'A a=C(); value x=a.f(); print(C().f());'),
 'block-getter': ('interface A {shared default Integer n {return 1;}} interface B satisfies A {} class C() satisfies B {}',
                  'A a=C(); print(a.n); print(C().n);'),
 # M13 admits direct reference getters; reference-valued conditionals remain excluded.
 'reference-getter': ('class P() {} interface A {shared default P p=>if(true) then P() else P();} interface B satisfies A {} class C() satisfies B {}',
                      'A a=C(); P p=a.p; value q=C().p;'),
 # M13 result bridges are positive; parameter-carrier adaptation is still excluded.
 'generics': ('class P() {} interface A<T> {shared formal void f(T p);} class C() satisfies A<P> {shared actual void f(P p){}}',
              'A<P> a=C(); a.f(P());'),
 'initializer-assert': ('class C() {assert(true); shared Integer n=1;}', ''),
 'unsupported-overridden': ('interface A {shared default Integer n=>[1].size;} interface B satisfies A {shared actual Integer '
                            'n=>2;} class C() satisfies B {}',
                            'A a=C(); print(a.n); print(C().n);'),
 'defaulted': ('interface A {shared default Integer f(Integer n=1)=>n;} interface B satisfies A {} class C() satisfies B {}',
               'A a=C(); print(a.f(2)); print(C().f());'),
 'empty-diamond': ('interface A {} interface L satisfies A {} interface R satisfies A {} class C() satisfies L & R {}',
                   'L l=C(); R r=C();'),
 'multi-no-implementor': ('interface A {} interface B {} interface D satisfies A & B {}', ''),
 'reabstract-formal': ('interface A {shared formal Integer n;} interface B satisfies A {shared actual formal Integer n;}', ''),
 'reabstract-no-implementor': ('interface A {shared default Integer n=>1;} interface B satisfies A {shared actual formal Integer '
                               'n;}',
                               ''),
 'unsupported-no-implementor': ('interface A {shared default Integer n=>[1].size;} interface B satisfies A {}', ''),
 'nullable-getter': ('interface A {shared default String? text=>null;} interface B satisfies A {} class C() satisfies B {}',
                     'B b=C(); value s=b.text; value t=C().text;'),
 'private': ('interface A {Integer hidden=>1; shared Integer n=>hidden;} interface B satisfies A {}', ''),
 'late': ('interface A {} interface B satisfies A {} class C() satisfies B {shared late String text;}', ''),
 'setter': ('interface A {shared formal variable Integer n;} interface B satisfies A {} class C(shared actual variable Integer '
            'n) satisfies B {}',
            'A a=C(1); a.n=2;'),
 'super': ('interface A {shared default Integer n=>1;} interface B satisfies A {shared actual Integer n=>super.n;}', ''),
 'generic-method': ('interface A {shared default T f<T>(T x)=>x;} interface B satisfies A {} class C() satisfies B {}',
                    'B b=C(); print(b.f<String>("x"));'),
 'sequenced-supplied': ('interface A {shared String f(String* x)=>"x";} interface B satisfies A {} class C() satisfies B {}',
                        'B b=C(); print(b.f("x")); print(C().f());'),
 'callable': ('interface A {shared Integer f()=>1;} interface B satisfies A {} class C() satisfies B {}',
              'B b=C(); value f=b.f; value g=C().f; print(f);'),
 'named': ('interface A {shared Integer f(Integer x)=>x;} interface B satisfies A {} class C() satisfies B {}',
           'B b=C(); print(b.f{x=1;}); print(C().f{x=2;});'),
 'spread': ('interface A {shared Integer f(Integer x)=>x;} interface B satisfies A {} class C() satisfies B {}',
            'B b=C(); print(b.f(*[1]));'),
 'singleton': ('interface A {} interface B satisfies A {} object c satisfies B {}', ''),
 'superclass': ('class A() {} class C() extends A() {}', '')}

semantic_cases = {'competing-refinements': 'interface A {shared default Integer n=>1;} interface L satisfies A {shared actual default Integer '
                          'n=>2;} interface R satisfies A {shared actual default Integer n=>3;} class C() satisfies L & R {}',
 'illegal-nondefault': 'interface A {shared Integer n=>1;} interface B satisfies A {shared actual Integer n=>2;}',
 'illegal-reopen': 'interface A {shared default Integer n=>1;} interface B satisfies A {shared actual Integer n=>2;} interface D '
                   'satisfies B {shared actual default Integer n=>3;}',
 'missing-actual': 'interface A {shared default Integer n=>1;} interface B satisfies A {shared Integer n=>2;}',
 'missing-formal': 'interface A {shared formal Integer n;} interface B satisfies A {} class C() satisfies B {}',
 'wrong-type': 'interface A {shared default Integer n=>1;} interface B satisfies A {shared actual String n=>"bad";}',
 'cycle': 'interface A satisfies B {} interface B satisfies A {}',
 'arity': 'interface A {shared formal Integer f(Integer x);} interface B satisfies A {shared actual Integer f(Integer x)=>x;} '
          'class C() satisfies B {} void unused(){C().f();}',
 'inaccessible': 'interface A {Integer hidden=>1;} interface B satisfies A {} class C() satisfies B {} void '
                 'unused(){print(C().hidden);}',
 'formal-body': 'interface A {shared formal Integer n=>1;} interface B satisfies A {}',
 'immutable': 'interface A {shared default Integer n=>1;} interface B satisfies A {} class C() satisfies B {} void '
              'unused(){C().n=2;}',
 'aliased-nondefault': 'import ceylon.language {s=shared,a=actual,d=default}\n'
                       'interface A {s Integer n=>1;} interface B satisfies A {} interface D satisfies B {s a d Integer n=>2;}'}
negative_cases['typed-overridden'] = ('interface A {shared default String text=>1.string;} interface B satisfies A {shared actual String text=>"ok";} class C() satisfies B {}', 'B b=C(); print(b.text); print(C().text);')
negative_cases['typed-no-implementor'] = ('interface A {shared default String text=>1.string;} interface B satisfies A {}', '')

negative_root=evidence/'negative-batches'; negative_root.mkdir()
jobs=[]
# Callable/named/spread exclusions belong to uses, not to otherwise admitted declarations.
use_only={'callable','named','spread'}
for name,(declaration,use) in negative_cases.items():
    variants=[(declaration+('\nvoid unused(){'+use+'}' if name in use_only else ''),),
              ('void unused(){'+use+'}\n'+declaration,),
              (declaration+'\nvoid unused(){'+use+'}',),
              (declaration,'void unused(){'+use+'}')]
    for variant,units in enumerate(variants):
        folder=negative_root/f'{name}-{variant}'; folder.mkdir()
        for index,source in enumerate((*units,'shared void run(){print("valid");}')):
            (folder/f'part{index}.ceylon').write_text(source)
        files=sorted(folder.glob('*.ceylon'))
        for order,batch in enumerate((files,list(reversed(files)))):jobs.append((folder,order,batch))
for name,declaration in semantic_cases.items():
    folder=negative_root/('semantic-'+name); folder.mkdir()
    (folder/'part.ceylon').write_text(declaration)
    (folder/'entry.ceylon').write_text('shared void run(){print("valid");}')
    files=sorted(folder.glob('*.ceylon'))
    for order,batch in enumerate((files,list(reversed(files)))):jobs.append((folder,order,batch))
if not args.retained_only:
    probe=evidence/'probe-classes'
    tool('javac','--release','25','-proc:none','-cp',classpath,'-d',probe,fixtures/'ProductionAdmission.java')
    api=tool('java','-cp',str(probe)+os.pathsep+classpath,'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',negative_root,len(jobs),timeout=1200)
    (evidence/'admission-boundaries.txt').write_text(api.stdout)
def reject(job):
    folder,order,files=job; target=folder/f'cli-{order}'
    failure=tool('java','-cp',classpath,dist/'compile.java','--out',target,'--entry','run',*files,expected=1)
    assert not failure.stdout and ': error:' in failure.stderr and 'Internal' not in failure.stderr,(folder,failure)
    assert not target.exists() and not list(folder.glob('.fenix-staging-*'))
if args.retained_only:
    # Real source launcher exits/streams for syntax, semantic and typed-admission boundaries.
    # Exhaustive physical negative permutations now live in M11AcceptanceTest.
    retained = {'block-getter-0', 'semantic-wrong-type', 'typed-no-implementor-0'}
    for job in jobs:
        if job[0].name in retained and job[1] == 0: reject(job)
else:
    with ThreadPoolExecutor(max_workers=3) as pool:list(pool.map(reject,jobs))
assert not list(evidence.rglob('.fenix-staging-*')) and not (home/'.ceylon').exists()
for source in sources:
    assert source.read_bytes()==(fixtures/'candidate'/source.relative_to(source_root)).read_bytes()
for jar in (dist/'lib').glob('*.jar'):
    assert jar.read_bytes()==(root/'cli/build/parser/lib'/jar.name).read_bytes()
summary=dict(commands=len(commands),api_rejections=0 if args.retained_only else len(jobs), mode='retained-external' if args.retained_only else 'legacy-full', elapsed_seconds=time.perf_counter()-started, negative_families=len(negative_cases),semantic_families=len(semantic_cases),
             oracle_lines=25,evidence=str(evidence),isolation='Copied inputs, argv, fresh home and application classpaths; not OS-enforced denial',library_closures=0)
(evidence/'summary.json').write_text(json.dumps(summary,indent=2))
print('M11 retained external checks passed:' if args.retained_only else 'M11 legacy production acceptance passed:',json.dumps(summary),flush=True)
