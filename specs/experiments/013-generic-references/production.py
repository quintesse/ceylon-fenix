"""Production M13 acceptance using copied Fenix binaries and actual generated output."""
import argparse, datetime, hashlib, json, os, shutil, subprocess, uuid
from pathlib import Path

p=argparse.ArgumentParser();p.add_argument('--m19-contract',action='store_true',help='Approved String successes and adjacent M19 rejections'); p.add_argument('--jdk',required=True,type=Path); a=p.parse_args()
root=Path.cwd(); fixture=root/'specs/experiments/013-generic-references'
evidence=root/'build/acceptance-generic-references'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
evidence.mkdir(parents=True); home=evidence/'empty-home'; home.mkdir(); records=[]
env=os.environ.copy()
for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS'): env.pop(key,None)
env['JAVA_HOME']=str(a.jdk); env['HOME']=env['USERPROFILE']=str(home)

def tool(name,*args,expected=0,cwd=evidence,timeout=120):
    exe=a.jdk/'bin'/(name+('.exe' if os.name=='nt' else ''))
    command=[str(exe),*(['-Duser.home='+str(home)] if name=='java' else []),*map(str,args)]
    r=subprocess.run(command,cwd=cwd,env=env,capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=timeout)
    records.append({'command':command,'cwd':str(cwd),'expected':expected,'actual':r.returncode,'stdout':r.stdout,'stderr':r.stderr})
    (evidence/'commands.json').write_text(json.dumps(records,indent=2),encoding='utf-8')
    assert (r.returncode==expected if expected>=0 else r.returncode!=0),records[-1]
    return r

assert tool('java','-version').stderr.startswith('openjdk version "25')
dist=evidence/'distribution'; shutil.copytree(root/'cli/build/parser/lib',dist/'lib'); shutil.copy2(root/'cli/compile.java',dist/'compile.java')
assert len(list((dist/'lib').glob('*.jar')))==5
cp=str(dist/'lib/*'); main='org.eclipse.ceylon.fenix.generated.Program'; work=evidence/'runtime'; work.mkdir()
candidate=evidence/'candidate'; shutil.copytree(fixture/'candidate',candidate); oracle=(fixture/'candidate.expected.txt').read_text()
for name in ('production.py','ProductionAdmission.java','BoundaryProbe.java','ErasedPrototype.java'):
    shutil.copy2(fixture/name,evidence/name)
inputs=list((dist/'lib').glob('*.jar'))+list(candidate.rglob('*.ceylon'))+[fixture/'candidate.expected.txt',evidence/'production.py',evidence/'ProductionAdmission.java']
(evidence/'input-sha256.json').write_text(json.dumps({str(x):hashlib.sha256(x.read_bytes()).hexdigest() for x in inputs},indent=2))
print('Evidence:',evidence,flush=True)

def compile_dir(folder,out,entry='run',dependencies=(),reverse=False,expected=0):
    files=sorted(folder.rglob('*.ceylon'),reverse=reverse); deps=[x for d in dependencies for x in ('--java-dependency',d)]
    r=tool('java','-cp',cp,dist/'compile.java','--source-root',folder,'--out',out,'--entry',entry,*deps,*files,expected=expected)
    if expected==0: assert r.stdout==f'Compiled to {out}; main class: {main}\n' and not r.stderr,r
    else:
        assert not r.stdout and not out.exists(),r
        if expected==1:
            assert ':1:' in r.stderr,r
            assert not list(evidence.glob('.fenix-staging-*')),r
    return r

def execute(out,expected,dependencies=()):
    r=tool('java','-cp',os.pathsep.join(map(str,[out/'classes',*dependencies])),main,cwd=work)
    assert r.stdout==expected and not r.stderr,r

def program(name,source,expected,dependencies=()):
    folder=evidence/name; folder.mkdir(); (folder/'run.ceylon').write_text(source,encoding='utf-8')
    out=evidence/(name+'-out'); compile_dir(folder,out,dependencies=dependencies); execute(out,expected,dependencies); return out

# Canonical class-directory/JAR acceptance, inventory, dependencies, descriptors and identity.
for order in range(2):
    out=evidence/f'canonical-{order}'; compile_dir(candidate,out,'app::run',reverse=bool(order)); execute(out,oracle)
    assert tool('jdeps','--print-module-deps',out/'classes').stdout=='java.base\n'
    jar=evidence/f'canonical-{order}.jar'; tool('jar','--create','--file',jar,'--main-class',main,'-C',out/'classes','.')
    run=tool('java','-jar',jar,cwd=work); assert run.stdout==oracle and not run.stderr
    binaries=sorted(x.relative_to(out/'classes').as_posix() for x in (out/'classes').rglob('*.class'))
    assert binaries==[f'org/eclipse/ceylon/fenix/generated/Program$${"t"+str(i)}.class' for i in range(6)]+['org/eclipse/ceylon/fenix/generated/Program.class'],binaries
    physical='\n'.join(tool('javap','-p','-s','-v','-classpath',out/'classes',main+('$$t'+str(i) if i<6 else '')).stdout for i in range(7))
    assert 'java/lang/Long' not in physical and physical.count('ACC_BRIDGE')==1 and '()Ljava/lang/Object;' in physical

out=evidence/'canonical-0'; generated=(out/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text(); maps=(out/'source-map.tsv').read_text()
assert '(($t0)(' in generated and '(($t3)(' in generated and '(($t4)(' in generated
for point in ('Source.ceylon\t6\t5','Box.ceylon\t7\t20','run.ceylon\t21\t5'):
    assert point in maps,point
probe=evidence/'IdentityProbe.java'; probe.write_text('''import java.lang.reflect.*; public class IdentityProbe { public static void main(String[] x)throws Exception {Class<?> l=Class.forName("org.eclipse.ceylon.fenix.generated.Program$$t3"),b=Class.forName("org.eclipse.ceylon.fenix.generated.Program$$t4");Constructor<?> lc=l.getDeclaredConstructors()[0],bc=b.getDeclaredConstructors()[0];lc.setAccessible(true);bc.setAccessible(true);Object label=lc.newInstance("identity"),box=bc.newInstance(label);Method item=b.getDeclaredMethods()[0];item.setAccessible(true);if(item.invoke(box)!=label)throw new AssertionError();}}''')
tool('javac','-cp',out/'classes','-d',evidence,probe); tool('java','-cp',os.pathsep.join([str(evidence),str(out/'classes')]),'IdentityProbe')

# Basic transport, multiple parameters, nested applications, inferred/explicit calls, unused bodies and reference state.
program('basic','''interface Named{shared formal String name;} class Label(shared actual String name) satisfies Named{}
class Other(shared actual String name) satisfies Named{} T carry<T>(T x)=>x; X first<X,Y>(X x,Y y)=>x;
class Box<T>(shared T item){} T unused<T>(T x)=>x;
shared void run(){Label a=Label("a");Other b=Other("b");Box<Label> one=Box<Label>(a);variable Box<Label> copy=one;copy=one;
print(carry<Label>(copy.item).name);print(first(b,a).name);print(Box<Box<Label>>(one).item.item.name);print(42);print(true);print("text");}''','a\nb\na\n42\ntrue\ntext\n')

# Deep/fixed substitutions, covariant upcast and original-receiver virtual dispatch.
program('graph','''interface Named{shared formal String name;} class Label(shared actual String name) satisfies Named{}
interface Source<out T>{shared formal T item;shared T read()=>item;} interface Mid<out T> satisfies Source<T>{}
interface Leaf<out T> satisfies Mid<T>{} class Box<T>(shared actual T item) satisfies Leaf<T>{}
class Fixed(shared actual Label item) satisfies Leaf<Label>{} Source<Named> wide(Source<Label> x)=>x;
shared void run(){Source<Label> a=Box<Label>(Label("box"));Source<Label> b=Fixed(Label("fixed"));print(wide(a).read().name);print(wide(b).read().name);}''','box\nfixed\n')

# Receiver/arguments/body ordering, repeated getter reads, snapshots and M12 laziness.
program('order','''class Label(shared String name){} interface Source<out T>{shared formal T item;} Label observed(String tag){print(tag);return Label(tag);}
class Loud(shared String tag) satisfies Source<Label>{shared actual Label item=>observed(tag);}
T first<T>(T a,T b){print("body");return a;} Source<Label> receiver(Source<Label> s){print("receiver");return s;}
Label mark(String s){print(s);return Label(s);} shared void run(){value s=Loud("get");print(receiver(s).item.name);
print(first(mark("left"),mark("right")).name);value snap=s.item;print(snap.name);print(s.item.name);
print(false&&receiver(s).item.name=="bad");print(true||receiver(s).item.name=="bad");if(false){print(receiver(s).item.name);}}''',
'receiver\nget\nget\nleft\nright\nbody\nleft\nget\nget\nget\nget\nfalse\ntrue\n')

# Throwing Java helper covers receiver, early/later argument, getter and skipped paths.
dep=evidence/'throw-dep'; src=dep/'src/demo/Fail.java'; src.parent.mkdir(parents=True); src.write_text('package demo; public final class Fail {public static void boom(){throw new IllegalStateException("boom");} public static String text(){throw new IllegalStateException("boom");}}')
tool('javac','-d',dep/'classes',src)
common='''import demo {Fail} class Label(shared String name){} interface Source<out T>{shared formal T item;} class Good(shared actual Label item) satisfies Source<Label>{}
Source<Label> recv(){print("receiver");Fail.boom();return Good(Label("bad"));} Label mark(String s){print(s);if(s=="throw"){Fail.boom();}return Label(s);}
T first<T>(T a,T b){print("body");return a;} Label throwing(){Fail.boom();return Label("bad");} class Getter() satisfies Source<Label>{shared actual Label item=>throwing();}
'''
for index,body,trace in [(0,'print(recv().item.name);','receiver\n'),(1,'first(mark("throw"),mark("later"));','throw\n'),(2,'first(mark("first"),mark("throw"));','first\nthrow\n'),(3,'print(Getter().item.name);',''),(4,'if(false){print(Getter().item.name);}print("safe");','safe\n')]:
    folder=evidence/f'throw-{index}'; folder.mkdir(); (folder/'run.ceylon').write_text(common+'shared void run(){'+body+'print("AFTER");}')
    target=evidence/f'throw-{index}-out'; compile_dir(folder,target,dependencies=[dep/'classes'])
    r=tool('java','-cp',os.pathsep.join([str(target/'classes'),str(dep/'classes')]),main,expected=(-1 if index<4 else 0),cwd=work)
    if index<4: assert r.stdout==trace and 'IllegalStateException: boom' in r.stderr and 'AFTER' not in r.stdout,r
    else: assert r.stdout=='safe\nAFTER\n' and not r.stderr,r

# M14 intentionally admits eager storage; keep a positive replacement and late negative.
program('eager-state','class Label(shared String name){} class Box(){shared Label item=Label("eager");} shared void run(){print(Box().item.name);}', 'eager\n')

# Whole-batch typed/syntax/semantic barriers, including unused and mixed declarations.
# M15 admits closed reference lambdas; mutable lexical capture stays excluded.
program('m15-reference-lambda','class Label(shared String name){} shared void run(){value f=()=>Label("closed");print(f().name);}', 'closed\n')
negatives={
'generic-print-invoked':'class Label(){} void show<T>(T x){print(x);}',
'generic-print-unused':'void show<T>(T x){print(x);}',
'string-actual':'class Box<T>(shared T item){} void bad(){Box<String> x=Box<String>("x");}',
'scalar-actual':'class Box<T>(shared T item){} void bad(){Box<Integer> x=Box<Integer>(1);}',
'nullable-actual':'class Label(){} class Box<T>(shared T item){} void bad(Label? x){Box<Label?> b=Box<Label?>(x);}',
'runtime-actual':'class Box<T>(shared T item){} void bad(){Box<Object> x;}',
'variant-class':'class Box<out T>(){}','contra-interface':'interface Box<in T>{}',
'generic-member':'class Box(){shared T same<T>(T x)=>x;}','constraint':'class Box<T>() given T satisfies Object {}',
'default':'class Box<T=String>(){}','parameter-bridge':'interface Sink<T>{shared formal void put(T x);} class Label(){} class Bad() satisfies Sink<Label>{shared actual void put(Label x){}}',
'further-covariant':'interface Named{} class Label() satisfies Named{} interface Source<out T>{shared formal T item;} class Bad(shared actual Label item) satisfies Source<Named>{}',
'reference-conditional':'class Label(){} Label pick(Boolean b)=>if(b) then Label() else Label();',
'closure':'class Label(){} void bad(){variable Label x=Label();value f=()=>x;}','diamond':'interface A{} interface B satisfies A{} interface C satisfies A{} class D() satisfies B&C{}',
'late-initializer':'class Label(){} class Box(){shared late Label item;}','mutable-state':'class Label(){} class Box(shared variable Label item){}',
'semantic-invariant':'interface Named{} class Label() satisfies Named{} class Box<T>(shared T item){} void bad(){Box<Label> a=Box<Label>(Label());Box<Named> b=a;}',
'semantic-missing':'interface Source<T>{shared formal T item;} class Label(){} class Bad() satisfies Source<Label>{}',
}
if a.m19_contract:
    import sys
    sys.path.insert(0,str(root/'specs/experiments/019-string-transport'))
    from migration import migrate
    mapped=[]
    for id in ('string-actual',):
        old=negatives.pop(id)
        source=old[1] if isinstance(old,tuple) else old
        replacement=source.replace('Box<String>','Box<String?>').replace('("x")','(null)')
        mapped.append((id,source,replacement))
    migrate(root,evidence,dist,tool,'m13',mapped)
negroot=evidence/'negatives'; negroot.mkdir()
for name,source in negatives.items():
    folder=negroot/(('semantic-' if name.startswith('semantic-') else 'typed-')+name); folder.mkdir(); (folder/'bad.ceylon').write_text(source+(' shared void run(){show(Label());}' if name=='generic-print-invoked' else ' shared void run(){}'))
    if name.startswith('generic-print-'):
        (folder/'valid.ceylon').write_text('void valid(){print(42);print(true);print("text");}')
        for order in range(2):
            rejected=compile_dir(folder,evidence/(f'negative-{name}-{order}'),reverse=bool(order),expected=1)
            assert 'unsupported' in rejected.stderr.lower() and 'stringification' in rejected.stderr,rejected
    else:
        compile_dir(folder,evidence/('negative-'+name),expected=1)

# Compile and execute the fail-fast API probe against the copied distribution.
probeclasses=evidence/'probe-classes'; jars=list((dist/'lib').glob('*.jar')); tool('javac','-cp',os.pathsep.join(map(str,jars)),'-d',probeclasses,evidence/'ProductionAdmission.java')
tool('java','-cp',os.pathsep.join([str(probeclasses),*map(str,jars)]),'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',negroot,str(len(negatives)*2))

# Generated binary collision checks cover Program and all six canonical source types.
for index,suffix in enumerate(['',*['$$t'+str(i) for i in range(6)]]):
    collision=evidence/f'collision-{index}'; java=collision/'src/org/eclipse/ceylon/fenix/generated'/('Program'+suffix+'.java'); java.parent.mkdir(parents=True)
    java.write_text('package org.eclipse.ceylon.fenix.generated; public class Program'+suffix+' {}'); tool('javac','-d',collision/'classes',java)
    result=compile_dir(candidate,evidence/f'collision-out-{index}','app::run',dependencies=[collision/'classes'],expected=2)
    assert 'collides' in result.stderr

assert all(r['actual']==r['expected'] or r['expected']<0 and r['actual']!=0 for r in records)
summary={'m19_contract':a.m19_contract,'m19_ledger':'m19-migrations/ledger.json' if a.m19_contract else None,'commands':len(records),'canonical_oracle_lines':len(oracle.splitlines()),'negative_families':len(negatives),'negative_cli':len(negatives)+2,'negative_api_batches':len(negatives)*2,'result':'PASS'}
(evidence/'summary.json').write_text(json.dumps(summary,indent=2)); print(json.dumps(summary),flush=True)
