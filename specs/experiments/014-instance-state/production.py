"""Production M14 acceptance using copied Fenix binaries and actual generated output."""
import argparse, datetime, hashlib, json, os, shutil, subprocess, uuid, threading
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

p=argparse.ArgumentParser(); p.add_argument('--jdk',required=True,type=Path); a=p.parse_args()
root=Path.cwd(); fixture=root/'specs/experiments/014-instance-state'
evidence=root/'build/acceptance-instance-state'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
evidence.mkdir(parents=True); home=evidence/'empty-home'; home.mkdir(); records=[]; record_lock=threading.Lock()
env=os.environ.copy()
for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS'): env.pop(key,None)
env['JAVA_HOME']=str(a.jdk); env['HOME']=env['USERPROFILE']=str(home)

def tool(name,*args,expected=0,cwd=evidence,timeout=120):
    exe=a.jdk/'bin'/(name+('.exe' if os.name=='nt' else ''))
    command=[str(exe),*(['-Duser.home='+str(home)] if name=='java' else []),*map(str,args)]
    assert not any('ceylon-eclipse' in str(x) for x in command),command
    r=subprocess.run(command,cwd=cwd,env=env,capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=timeout)
    record={'command':command,'cwd':str(cwd),'expected':expected,'actual':r.returncode,'stdout':r.stdout,'stderr':r.stderr}
    with record_lock:
        records.append(record)
        (evidence/'commands.json').write_text(json.dumps(records,indent=2),encoding='utf-8')
    assert (r.returncode==expected if expected>=0 else r.returncode!=0),record
    return r

assert tool('java','-version').stderr.startswith('openjdk version "25')
dist=evidence/'distribution'; shutil.copytree(root/'cli/build/parser/lib',dist/'lib'); shutil.copy2(root/'cli/compile.java',dist/'compile.java')
assert len(list((dist/'lib').glob('*.jar')))==5
cp=str(dist/'lib/*'); main='org.eclipse.ceylon.fenix.generated.Program'; work=evidence/'runtime'; work.mkdir()
candidate=evidence/'candidate'; shutil.copytree(fixture/'candidate',candidate); oracle=(fixture/'candidate.expected.txt').read_text()
for name in ('production.py','ProductionAdmission.java'):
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

# Canonical unchanged sources/oracle: actual Fenix classes and JAR, no compiler at runtime.
for order in range(2):
    out=evidence/f'canonical-{order}'; compile_dir(candidate,out,'app::run',reverse=bool(order)); execute(out,oracle)
    assert tool('jdeps','--print-module-deps',out/'classes').stdout=='java.base\n'
    jar=evidence/f'canonical-{order}.jar'; tool('jar','--create','--file',jar,'--main-class',main,'-C',out/'classes','.')
    r=tool('java','-jar',jar,cwd=work); assert r.stdout==oracle and not r.stderr
    assert tool('jdeps','--print-module-deps',jar).stdout=='java.base\n'
    binaries=sorted(x.name for x in (out/'classes').rglob('*.class'))
    assert binaries==['Program$$t0.class','Program$$t1.class','Program$$t2.class','Program.class'],binaries
    physical='\n'.join(tool('javap','-p','-s','-v','-classpath',out/'classes',main+'$$t'+str(i)).stdout for i in range(3))
    assert 'java/lang/Long' not in physical and 'ACC_FINAL' in physical and 'Ljava/lang/Object;' in physical
    (evidence/f'physical-{order}.txt').write_text(physical)
for checkpoint,expected in [('immutable','init\n3\n3\n'),('mutable','1\n2\n1\n')]:
    folder=evidence/checkpoint; shutil.copytree(fixture/'checkpoints'/checkpoint,folder)
    out=evidence/(checkpoint+'-out'); compile_dir(folder,out); execute(out,expected)

program('carriers','''interface Source<out T>{shared formal T item;} class Label(shared String name){}
class State<T>(T input,Integer n,Boolean yes,String text) satisfies Source<T>{
 T saved=input; variable T current=saved; value inferredInteger=n+1; value inferredBoolean=yes;
 value inferredReference=input; variable value inferredVariable=input; variable Integer number=n; variable Boolean flag=yes;
 variable value word=text; value copy=word; shared actual T item=current;
 shared T original=>saved; shared T inferred=>inferredReference; shared T live=>inferredVariable; shared Integer count=>number;
 shared void change(T x){this.current=x;inferredVariable=x;this.number=this.number+1;this.flag=!flag;this.word="changed";}
 shared void show(){print(number);print(flag);print(word);print(copy);print(inferredInteger);print(inferredBoolean);}}
shared void run(){value a=State<Label>(Label("old"),4,true,"text");value same=a;value b=State<Label>(Label("other"),0,false,"b");
same.change(Label("new"));a.show();print(a.item.name);print(a.original.name);print(a.inferred.name);print(a.live.name);print(b.item.name);print(b.count);}''',
'5\nfalse\nchanged\ntext\n5\ntrue\nold\nold\nold\nnew\nother\n0\n')
# item is a shared eager immutable snapshot, not a computed getter.
fixed=program('fixed-refinement','''interface Source<out T>{shared formal T item;}interface Mid<out T> satisfies Source<T>{}
class Label(shared String name){}class Fixed() satisfies Mid<Label>{shared actual Label item=Label("fixed");}
class Box<T>(T x){shared T item=x;}
shared void run(){Source<Label> source=Fixed();print(source.item.name);print(Box<Box<Label>>(Box<Label>(Label("nested"))).item.item.name);}''', 'fixed\nnested\n')
physical=tool('javap','-p','-s','-v','-classpath',fixed/'classes',main+'$$t3').stdout
assert 'Lorg/eclipse/ceylon/fenix/generated/Program$$t2;' in physical and physical.count('ACC_BRIDGE')==1 and 'java/lang/Long' not in physical
(evidence/'physical-fixed.txt').write_text(physical)
regions=program('regions','''Integer mark(String tag,Integer n){print(tag);return n;}
class C(Integer start){variable Integer n=start; Integer first=mark("first",n);
 print(first); for(i in 1..3){if(i==2){continue;} n=n+i;for(j in 1..2){if(j==2){break;}print(j);}}
 while(n<6){n=n+1;} shared Integer read()=>n;
 shared Boolean change(){n=mark("change",n+1);return true;}
 shared void shadow(Integer n){print(n);print(this.n);}}
void show(Integer a,Boolean b,Integer c){print(a);print(b);print(c);}
shared void run(){value c=C(1);c.shadow(99);show(c.read(),if(true) then c.change() else false,c.read());
print(false&&c.change());print(true||c.change());print((false then "BAD") else "safe");
if(false){C(8);} C(2);}''',
'first\n1\n1\n1\n99\n6\nchange\n6\ntrue\n7\nfalse\ntrue\nsafe\nfirst\n2\n1\n1\n')
# Only the direct parameter and two direct attributes are fields; nested locals stay local.
region_source=(regions/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
assert sum(1 for line in region_source.splitlines() if line.startswith('private ') and '$field' in line)==3
program('prior-members','''class C(Integer n){Integer prior()=>n+1; Integer x=prior();
 shared Integer result=>x;} shared void run(){print(C(2).result);}''','3\n')

program('constructor-expression-regions','''Integer mark(String tag,Integer n){print(tag);return n;}
class C(Boolean yes){Integer n=if(yes) then mark("yes",3) else mark("no",4);print(n);
if(if(yes) then true else false){print("branch");}
variable Integer i=0;while(if(i<1) then true else false){print("loop");i=i+1;}
String text=(yes then "kept") else "fallback";print(text);}
shared void run(){C(true);C(false);}''', 'yes\n3\nbranch\nloop\nkept\nno\n4\nloop\nfallback\n')

program('private-field-snapshots','''class Label(shared String name){shared String render(Boolean ignored)=>name;}
class C(){variable Integer n=1;variable Label current=Label("old");
shared Integer bump(){n=n+1;return n;}shared Boolean change(){current=Label("new");return true;}
shared Integer sum()=>n+(if(true) then bump() else 0);shared Integer read=>n;
shared String snapshot()=>current.render(if(true) then change() else false);shared String name=>current.name;}
shared void run(){value c=C();print(c.sum());print(c.read);print(c.snapshot());print(c.name);}''', '3\n2\nold\nnew\n')

program('exists-and-lazy','''String? next(Integer n)=>if(n<2) then "ok" else null;
class C(){variable Integer n=0;while(exists text=next(n)){value local=text;print(local);n=n+1;}
if(exists text=next(n)){print("BAD");}else{print("done");}}
String build(){C();return "built";}shared void run(){print((false then build()) else "safe");
print((true then "kept") else build());if(false){print(build());}C();}''', 'safe\nkept\nok\nok\ndone\n')

# Explicit local dependency; throwing utility has no source-reference interop.
dep=evidence/'throw-dep'; src=dep/'src/demo/Fail.java'; src.parent.mkdir(parents=True)
src.write_text('package demo; public final class Fail { public static long number(){System.out.println("throw");throw new IllegalStateException("boom");} public static void boom(){number();}}')
tool('javac','-d',dep/'classes',src)
for name,source,trace in [
 ('first-argument','class C(Integer a,Integer b){print("BODY");} shared void run(){C(Fail.number(),mark("later"));}', 'throw\n'),
 ('later-argument','class C(Integer a,Integer b){print("BODY");} shared void run(){C(mark("first"),Fail.number());}', 'first\nthrow\n'),
 ('field','class C(){Integer a=Fail.number();Integer b=mark("LATER");} shared void run(){C();}', 'throw\n'),
 ('statement','class C(){print("before");Fail.boom();print("LATER");} shared void run(){C();}', 'before\nthrow\n'),
 ('write','class C(){variable Integer n=1;shared void change(){n=Fail.number();print("LATER");}} shared void run(){C().change();}', 'throw\n')]:
    folder=evidence/name; folder.mkdir(); (folder/'run.ceylon').write_text('import demo {Fail} Integer mark(String s){print(s);return 1;} '+source.replace('}', '}',1))
    # AFTER belongs to the caller after construction/call, never executed on failure.
    text=(folder/'run.ceylon').read_text(); i=text.rfind('}'); (folder/'run.ceylon').write_text(text[:i]+'print("AFTER");'+text[i:])
    out=evidence/(name+'-out'); compile_dir(folder,out,dependencies=[dep/'classes'])
    r=tool('java','-cp',os.pathsep.join([str(out/'classes'),str(dep/'classes')]),main,cwd=work,expected=-1)
    assert r.stdout==trace and 'IllegalStateException: boom' in r.stderr,r

program('lazy-throw','''import demo {Fail} class C(){Integer n=Fail.number();}Boolean build(){C();return true;}
shared void run(){if(false){C();}print(false&&build());print(true||build());print(false&&Fail.number()==1);print(true||Fail.number()==1);print(if(true) then 1 else Fail.number());}''','false\ntrue\nfalse\ntrue\n1\n',[dep/'classes'])
# Handwritten reflection harness catches a failure in an actual generated method and rereads storage.
folder=evidence/'retention'; folder.mkdir(); (folder/'run.ceylon').write_text('import demo {Fail} class C(){variable Integer n=7;shared Integer read()=>n;shared void change(){n=Fail.number();}} shared void run(){}')
out=evidence/'retention-out';compile_dir(folder,out,dependencies=[dep/'classes'])
harness=evidence/'Retention.java';harness.write_text('''import java.lang.reflect.*; public class Retention {public static void main(String[] a)throws Exception{Class<?> c=Class.forName("org.eclipse.ceylon.fenix.generated.Program$$t0");Constructor<?> k=c.getDeclaredConstructors()[0];k.setAccessible(true);Object o=k.newInstance();Method read=null,write=null;for(Method m:c.getDeclaredMethods()){m.setAccessible(true);if(m.getReturnType()==long.class)read=m;else if(m.getReturnType()==void.class)write=m;}try{write.invoke(o);throw new AssertionError();}catch(InvocationTargetException e){if(!(e.getCause() instanceof IllegalStateException))throw e;}if(!read.invoke(o).equals(7L))throw new AssertionError();}}''')
tool('javac','-d',evidence,harness);r=tool('java','-cp',os.pathsep.join(map(str,[evidence,out/'classes',dep/'classes'])),'Retention');assert r.stdout=='throw\n' and not r.stderr

negatives={
 'shared-variable':'class C(){shared variable Integer n=0;}',
 'other-receiver':'class C(){variable Integer n=0;shared void put(C other){other.n=1;}}',
 'default-eager':'class C(){shared default Integer n=1;}',
 'late':'class C(){late Integer n;}', 'late-read-write':'class C(){late variable Integer n;shared void bad(){print(n);n=2;}}',
 'deferred':'class C(){Integer n;n=1;}',
 'nullable-field':'class C(){String? n=null;}',
 'optional-integer':'class C(){Integer? n=1;}',
 'optional-reference':'class D(){}class C(){D? n=D();}',
 'union-field':'class C(){Integer|String n=1;}',
 'intersection-field':'interface A{}interface B{}class D() satisfies A&B{}class C(){A&B n=D();}',
 'tuple-field':'class C(){[Integer] n=[1];}',
 'callable-field':'class C(){Integer() f=()=>1;}',
 'runtime-field':'class C(){Object n="x";}', 'nullable-parameter':'class C(String? n){}',
 'compound':'class C(){variable Integer n=0;shared void put(){n+=1;}}',
 'update':'class C(){variable Integer n=0;shared void put(){n++;}}',
 'value-assignment':'class C(){variable Integer n=0;shared Integer put()=>(n=1);}',
 'block-getter':'class C(){shared Integer n{return 1;}}',
 'setter':'class C(){shared Integer n{return 1;}assign n{}}',
 'object':'object c{}', 'top-value':'Integer n=1;',
 'named-constructor':'class C{shared new named(){}}',
 'default-parameter':'class C(Integer n=1){}','sequence-parameter':'class C(Integer* n){}',
 'split-parameter':'class C(n){shared Integer n;}',
 'superclass':'class A(){}class C() extends A(){}', 'abstract':'abstract class C(){}',
 'local':'void unused(){class C(){}}','inner':'class C(){class Inner(){}}',
 'capture':'class C(){variable Integer n=0;value f=()=>n;}',
 'generic-member':'class C(){shared T same<T>(T x)=>x;}',
 'scalar-actual':'class C<T>(T x){}void unused(){C<Integer>(1);}',
 'generic-print-init':'class C<T>(T x){print(x);}',
 'generic-print-member':'class C<T>(T x){shared void show(){print(x);}}',
 'stored-print':'class C<T>(T x){T saved=x;shared void show(){print(saved);}}',
 'initializer-stored-print':'class C<T>(T x){T saved=x;print(saved);}',
 'semantic-eager-template':'class C<T>(T x){String text="``x``";}',
 'semantic-generic-operator':'class C<T>(T x){shared Boolean same()=>x==x;}',
 'semantic-forward':'class C(){print(n);Integer n=1;}',
 'semantic-indefinite':'class C(Boolean flag){Integer n;if(flag){n=1;}print(n);}',
 'semantic-self':'void take(C c){}class C(){take(this);}',
 'semantic-default-call':'class C() satisfies A{print(read());}interface A{shared default Integer read()=>1;}',
 'semantic-immutable':'class C(){Integer n=1;shared void put(){n=2;}}',
 'semantic-type':'class C(){Integer n="bad";}',
 'semantic-invariant':'interface A{}class B() satisfies A{}class Box<T>(T x){}class C(){variable Box<B> n=Box<B>(B());shared void put(Box<A> x){n=x;}}',
 'semantic-refinement':'interface A{shared formal Integer n;}class C() satisfies A{shared actual String n="bad";}',
 'initializer-return':'class C(){return;}',
 'nested-initializer-return':'class C(){if(true){return;}}',
 'semantic-private':'class C(){Integer n=1;}void unused(){print(C().n);}',
}
negroot=evidence/'negatives';negroot.mkdir()
for name,source in negatives.items():
    folder=negroot/name;folder.mkdir();(folder/'bad.ceylon').write_text(source+' shared void run(){}');(folder/'good.ceylon').write_text('Integer valid()=>1;')
    r=compile_dir(folder,evidence/('rejected-'+name),expected=1);assert 'Internal' not in r.stderr
    if name=='semantic-forward': assert 'bad.ceylon:1:17:' in r.stderr,r.stderr
    if name=='semantic-self': assert f'bad.ceylon:1:{source.index("this")+1}:' in r.stderr,r.stderr
    if name=='other-receiver': assert f'bad.ceylon:1:{source.index("other.n")+1}:' in r.stderr,r.stderr
jars=list((dist/'lib').glob('*.jar'));probeclasses=evidence/'probe-classes'
tool('javac','-cp',os.pathsep.join(map(str,jars)),'-d',probeclasses,evidence/'ProductionAdmission.java')
# Separate JVMs preserve invocation isolation; each case belongs to exactly one shard.
def admission_shard(shard):
    count=sum(i%4==shard for i in range(len(negatives)))
    return tool('java','-cp',os.pathsep.join(map(str,[probeclasses,*jars])),
                'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',negroot,str(count*6),str(shard),'4',timeout=600)
with ThreadPoolExecutor(max_workers=4) as pool:
    list(pool.map(admission_shard,range(4)))
# Reflection harness checks actual generated canonical storage, identity and mutability.
probe=evidence/'Identity.java';probe.write_text('''import java.lang.reflect.*;public class Identity{public static void main(String[] a)throws Exception{
Class<?> l=Class.forName("org.eclipse.ceylon.fenix.generated.Program$$t1"),c=Class.forName("org.eclipse.ceylon.fenix.generated.Program$$t2");
Constructor<?> lc=l.getDeclaredConstructors()[0],cc=c.getDeclaredConstructors()[0];lc.setAccessible(true);cc.setAccessible(true);
Object label=lc.newInstance("identity"),cell=cc.newInstance(label,"id");int finals=0,mutable=0,refs=0;
for(Field f:c.getDeclaredFields()){f.setAccessible(true);if(!Modifier.isPrivate(f.getModifiers()))throw new AssertionError();if(Modifier.isFinal(f.getModifiers()))finals++;else mutable++;if(f.getType()==Object.class&&f.get(cell)==label)refs++;}
if(finals!=3||mutable!=2||refs!=3)throw new AssertionError(finals+"/"+mutable+"/"+refs);
Object next=lc.newInstance("new");for(Method m:c.getDeclaredMethods()){m.setAccessible(true);if(m.getParameterCount()==1&&m.getReturnType()==void.class)m.invoke(cell,next);}
int oldReads=0,newReads=0;for(Method m:c.getDeclaredMethods()){m.setAccessible(true);if(m.getParameterCount()==0&&m.getReturnType()==Object.class){Object value=m.invoke(cell);if(value==label)oldReads++;if(value==next)newReads++;}}
if(oldReads!=1||newReads!=1)throw new AssertionError("getter identity");
}}''');tool('javac','-d',evidence,probe)
r=tool('java','-cp',os.pathsep.join(map(str,[evidence,evidence/'canonical-0/classes'])),'Identity');assert r.stdout=='id begin\nstore\nid ready\n' and not r.stderr
# Collision inventory includes every canonical binary; no new helper binaries exist.
for i,suffix in enumerate(['','$$t0','$$t1','$$t2']):
    depdir=evidence/f'collision-{i}';source=depdir/'src/org/eclipse/ceylon/fenix/generated'/('Program'+suffix+'.java');source.parent.mkdir(parents=True)
    source.write_text('package org.eclipse.ceylon.fenix.generated;public class Program'+suffix+'{}');tool('javac','-d',depdir/'classes',source)
    r=compile_dir(candidate,evidence/f'collision-out-{i}','app::run',dependencies=[depdir/'classes'],expected=2);assert 'collides' in r.stderr

# Hash audit concerns copied distribution/canonical inputs, not OS-enforced denial.
for path,digest in json.loads((evidence/'input-sha256.json').read_text()).items():assert hashlib.sha256(Path(path).read_bytes()).hexdigest()==digest
assert not (home/'.ceylon').exists() and not list(evidence.glob('.fenix-staging-*'))
summary={'result':'PASS','commands':len(records),'oracle_lines':len(oracle.splitlines()),'negative_families':len(negatives),'api_batches':len(negatives)*6}
(evidence/'summary.json').write_text(json.dumps(summary,indent=2));print(json.dumps(summary),flush=True)
