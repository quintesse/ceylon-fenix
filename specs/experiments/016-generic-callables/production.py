"""Production M16 acceptance using copied Fenix binaries and actual generated output."""
import argparse, datetime, hashlib, json, os, shutil, subprocess, uuid, threading, time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

p=argparse.ArgumentParser();p.add_argument('--m19-contract',action='store_true',help='Approved String successes and adjacent M19 rejections'); p.add_argument('--jdk',required=True,type=Path)
p.add_argument('--smoke',action='store_true',help='Incomplete incremental feedback: execution cases only, no rejection/isolation matrix')
a=p.parse_args()
root=Path.cwd(); fixture=root/'specs/experiments/016-generic-callables'
evidence=root/'build/acceptance-generic-callables'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
evidence.mkdir(parents=True); home=evidence/'empty-home'; home.mkdir(); records=[]; record_lock=threading.Lock()
env=os.environ.copy()
for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS'): env.pop(key,None)
env['JAVA_HOME']=str(a.jdk); env['HOME']=env['USERPROFILE']=str(home)

def tool(name,*args,expected=0,cwd=evidence,timeout=120):
    exe=a.jdk/'bin'/(name+('.exe' if os.name=='nt' else ''))
    command=[str(exe),*(['-Duser.home='+str(home)] if name=='java' else []),*map(str,args)]
    assert not any('ceylon-eclipse' in str(x) for x in command),command
    started=time.monotonic()
    r=subprocess.run(command,cwd=cwd,env=env,capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=timeout)
    record={'command':command,'cwd':str(cwd),'expected':expected,'actual':r.returncode,'stdout':r.stdout,'stderr':r.stderr,'seconds':time.monotonic()-started}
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
inputs=list((dist/'lib').glob('*.jar'))+list(candidate.rglob('*.ceylon'))+[dist/'compile.java',fixture/'candidate.expected.txt',evidence/'production.py',evidence/'ProductionAdmission.java']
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
            assert 'Entry function not found' not in r.stderr,r
            assert not list(evidence.glob('.fenix-staging-*')),r
    return r

def execute(out,expected,dependencies=()):
    r=tool('java','-cp',os.pathsep.join(map(str,[out/'classes',*dependencies])),main,cwd=work)
    assert r.stdout==expected and not r.stderr,r

def program(name,source,expected,dependencies=()):
    folder=evidence/name; folder.mkdir(); (folder/'run.ceylon').write_text(source,encoding='utf-8')
    out=evidence/(name+'-out'); compile_dir(folder,out,dependencies=dependencies); execute(out,expected,dependencies); return out

# Actual Fenix output. No handwritten representation is used by this runner.
for order in range(2):
    out=evidence/f'canonical-{order}'; compile_dir(candidate,out,'app::run',reverse=bool(order)); execute(out,oracle)
    assert tool('jdeps','--print-module-deps',out/'classes').stdout=='java.base\n'
    jar=evidence/f'canonical-{order}.jar';tool('jar','--create','--file',jar,'--main-class',main,'-C',out/'classes','.')
    r=tool('java','-jar',jar,cwd=work);assert r.stdout==oracle and not r.stderr
    assert tool('jdeps','--print-module-deps',jar).stdout=='java.base\n'
    binaries=sorted(x.stem for x in (out/'classes').rglob('*.class'))
    (evidence/f'binaries-{order}.json').write_text(json.dumps(binaries,indent=2))
    source=(out/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
    assert source.count('private interface $sig')>=8 and source.count('private static final class $closure')>=12,source
    physical=tool('javap','-p','-s','-v','-classpath',out/'classes',*[main+b[len('Program'):] for b in binaries]).stdout
    for forbidden in ('java/lang/Long','java/lang/Boolean','ceylon/language/Callable','TypeDescriptor'):
        assert forbidden not in physical,forbidden
    assert 'Object[]' not in source and 'java.lang.Long' not in source
    assert 'private final java.lang.Object' in physical and '$target' in physical and 'ACC_FINAL' in physical
    (evidence/f'physical-{order}.txt').write_text(physical)
    smap=(out/'source-map.tsv').read_text();assert 'combinators.ceylon\t2\t' in smap and 'run.ceylon\t12\t' in smap,smap

program('references', '''Integer inc(Integer n)=>n+1;Integer zero()=>7;
Integer many(Integer a,Integer b,Integer c,Integer d,Integer e)=>a+b+c+d+e;
String echo(String s)=>s;Boolean yes(Boolean b)=>b;class Label(shared String name){}
Label identity(Label l)=>l;Integer apply(Integer(Integer) f,Integer n)=>f(n);
shared void run(){value f=inc;print(apply(f,2));value z=zero;print(z());value m=many;print(m(1,2,3,4,5));
value text=echo;value flag=yes;value ref=identity;print(text("text"));print(flag(true));print(ref(Label("ref")).name);
variable Integer(Integer) selected=f;selected=inc;selected(99);print(selected(3));}''', '3\n7\n15\ntext\ntrue\nref\n4\n')
program('nested', '''Integer(Integer) offset(Integer n)=>(Integer x)=>n+x;
Integer()(Integer) nested(Integer first)=>(Integer inner)=>()=>first+inner;
Integer(Integer) wrap(Integer(Integer) f)=>(Integer x){return f(x);};
class Label(shared String name){} class Box<T>(shared T item){}
Box<Box<Label>>(Box<Box<Label>>) transport()=> (Box<Box<Label>> x)=>x;
shared void run(){value a=offset(2);value b=offset(9);print(a(3));print(a(4));print(b(1));
print(nested(10)(2)());print(wrap(a)(5));print(((Integer x)=>x+1)(7));
print(transport()(Box<Box<Label>>(Box<Label>(Label("nested")))).item.item.name);
for(i in 1..2){value f=()=>i;print(f());}value n=8;if(true){value other=9;value f=()=>other;print(f());}print((()=>n)());}''',
'5\n6\n10\n12\n7\n8\nnested\n1\n2\n9\n8\n')
captures=program('capture-carriers', """String() text(String s)=>()=>s;Boolean() flag(Boolean b)=>()=>b;
Integer() valueFactory(Integer n)=>()=>n;shared void run(){print(text("saved")());print(flag(true)());
variable Integer() first=()=>0;variable Integer() second=()=>0;
for(i in 1..2){value f=()=>i;if(i==1){first=f;}else{second=f;}}
print(first());print(second());print(valueFactory(4)());print(valueFactory(8)());}""",'saved\ntrue\n1\n2\n4\n8\n')
capture_binaries=sorted(x.stem for x in (captures/'classes').rglob('*.class'))
capture_physical=tool('javap','-p','-s','-classpath',captures/'classes',*[main+b[len('Program'):] for b in capture_binaries]).stdout
assert 'private final boolean' in capture_physical and 'private final java.lang.String' in capture_physical and 'private final long' in capture_physical
assert 'java.lang.Long' not in capture_physical and 'java.lang.Boolean' not in capture_physical
(evidence/'physical-capture-carriers.txt').write_text(capture_physical)
program('singleton-normalization', 'Boolean() make()=>()=>true;Boolean use(Boolean() f)=>f();shared void run(){print(use(make()));}', 'true\n')
program('projection-exact', '''class Label(){}class Box<T>(shared T x){}
Boolean exact(Box<Label> x)=>true;Boolean projected(Box<out Label> x)=>true;
Boolean use<T>(Boolean(Box<T>) f,Box<T> x)=>f(x);
Boolean same<T>(Boolean(Box<out T>) f,Box<T> x)=>f(x);
Boolean forward<U>(Boolean(Box<U>) f,Box<U> x)=>use<U>(f,x);
shared void run(){print(use<Label>(exact,Box(Label())));print(forward<Label>(exact,Box(Label())));print(same<Label>(projected,Box(Label())));}''','true\ntrue\ntrue\n')
# A closure body follows the same linear logical-region traversal as a source function.
chain=program('closure-logical-chains', 'shared void run(){value a=()=>'+ '&&'.join(['true']*128)
              +';value b=()=>'+ '||'.join(['false']*128)+';print(a());print(b());}', 'true\nfalse\n')
chain_java=(chain/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
assert chain_java.count(' && ')==127 and chain_java.count(' || ')==127
program('owner', '''class C(Integer initial){variable Integer n=initial;
shared Integer() reader()=>()=>this.n;shared Integer()() nested()=>()=>()=>n;
shared Integer() shadow(Integer n)=>()=>n+this.n;
shared Integer(Integer) writer()=>(Integer x){n=n+x;return this.n;};}
shared void run(){value c=C(1);value read=c.reader();value nested=c.nested();value put=c.writer();
print(read());print(put(3));print(read());print(nested()());print(c.shadow(10)());}''','1\n4\n4\n4\n14\n')
program('dispatch', '''class Label(shared String name){}interface Source<out T>{shared formal T get();}
interface Middle<out T> satisfies Source<T>{}class Concrete() satisfies Middle<Label>{shared actual Label get()=>Label("bridge");}
interface Step{shared default Integer next(Integer n)=>n+1;}interface Child satisfies Step{}
class Default() satisfies Child{}class Override() satisfies Child{shared actual Integer next(Integer n)=>n+10;}
shared void run(){Source<Label> source=Concrete();value get=source.get;print(get().name);
value direct=Concrete().get;print(direct().name);Step a=Default();Step b=Override();value f=a.next;value g=b.next;print(f(2));print(g(2));}''',
'bridge\nbridge\n3\n12\n')
program('method-callables', '''interface Apply{shared formal Integer(Integer) wrap(Integer(Integer) f);}
class C() satisfies Apply{shared actual Integer(Integer) wrap(Integer(Integer) f)=>(Integer x)=>f(x);}
shared void run(){Apply c=C();value wrap=c.wrap;print(wrap((Integer x)=>x+2)(3));}''','5\n')
program('sequencing', '''class C(){variable Integer n=1;shared Integer bump(Integer x){n=n+x;print("body");return n;}
shared Integer current=>n;}C acquire(C c){print("receiver");return c;}
Integer(Integer) choose(Integer(Integer) f){print("callee");return f;}
Integer mark(String s,Integer n){print(s);return n;}Integer sum(Integer a,Integer b)=>a+b;
void show(Integer a,Integer b,Integer c){print(a);print(b);print(c);}
shared void run(){value a=C();variable C selected=a;value b=C();value bound=acquire(selected).bump;
print("ready");selected=b;print(bound(mark("arg",2)));value f=(Integer x,Integer y)=>sum(x,y);
print(f(mark("first",1),if(true) then mark("second",2) else 0));
print(choose(bound)(if(true) then mark("later",1) else 0));show(a.current,if(true) then bound(2) else 0,a.current);
print(false&&bound(99)>0);print(true||bound(99)>0);if(false){value unused=acquire(a).bump;bound(99);}print(a.current);print(b.current);}''',
'receiver\nready\narg\nbody\n3\nfirst\nsecond\n3\ncallee\nlater\nbody\n4\nbody\n4\n6\n6\nfalse\ntrue\n6\n1\n')
folder=evidence/'packages';(folder/'lib').mkdir(parents=True);(folder/'app').mkdir()
(folder/'lib/f.ceylon').write_text('shared Integer inc(Integer n)=>n+1;shared Integer(Integer) make(Integer n)=>(Integer x)=>n+x;')
(folder/'app/run.ceylon').write_text('import lib {plus=inc, factory=make} shared void run(){value f=plus;print(f(2));print(factory(4)(5));}')
out=evidence/'packages-out';compile_dir(folder,out,'app::run');execute(out,'3\n9\n')

# Explicit local throwing helper, separately inventoried from ordinary java.base-only output.
dep=evidence/'throw-helper';src=dep/'src/demo/Fail.java';src.parent.mkdir(parents=True)
src.write_text('package demo;public final class Fail{public static long number(){System.out.println("throw");throw new IllegalStateException("boom");}}')
empty=evidence/'empty-path';empty.mkdir()
tool('javac','--release','25','-proc:none','-cp',empty,'-sourcepath',empty,'--module-path',empty,'-d',dep/'classes',src)
for name,source,trace in [
 ('receiver-throw','class C(){shared Integer next(Integer n)=>n;}C acquire(){Fail.number();return C();}shared void run(){value f=acquire().next;print("LATER");}', 'throw\n'),
 ('callee-throw','Integer(Integer) acquire(){Fail.number();return (Integer n)=>n;}shared void run(){print(acquire()(mark("ARG",1)));}', 'throw\n'),
 ('first-throw','shared void run(){value f=(Integer x,Integer y)=>mark("BODY",x+y);print(f(Fail.number(),mark("LATER",1)));}', 'throw\n'),
 ('later-throw','shared void run(){value f=(Integer x,Integer y)=>mark("BODY",x+y);print(f(mark("first",1),Fail.number()));}', 'first\nthrow\n'),
 ('body-throw','shared void run(){value f=(Integer x){Fail.number();return 1;};print(f(mark("arg",1)));}', 'arg\nthrow\n'),
 ('nested-throw','shared void run(){value f=()=>()=>Fail.number();value inner=f();print("ready");print(inner());}', 'ready\nthrow\n'),
 ('write-throw','class C(){variable Integer n=7;shared Integer() bad()=>(){n=Fail.number();return n;};}shared void run(){print(C().bad()());}', 'throw\n')]:
    folder=evidence/name;folder.mkdir();source='import demo {Fail} Integer mark(String s,Integer n){print(s);return n;} '+source
    i=source.rfind('}');source=source[:i]+'print("AFTER");'+source[i:];(folder/'run.ceylon').write_text(source)
    out=evidence/(name+'-out');compile_dir(folder,out,dependencies=[dep/'classes'])
    r=tool('java','-cp',os.pathsep.join(map(str,[out/'classes',dep/'classes'])),main,cwd=work,expected=-1)
    assert r.stdout==trace and 'IllegalStateException: boom' in r.stderr,r
program('lazy-throw','''import demo {Fail} Integer() make(){print("CREATED");return ()=>Fail.number();}
shared void run(){value f=()=>Fail.number();print(false&&f()==1);print(true||f()==1);if(false){make();f();}
print(if(true) then 1 else f());print(false&&make()()==1);}''','false\ntrue\n1\nfalse\n',[dep/'classes'])

# Failure must preserve state and a previously created closure; captured reference identity is observable.
folder=evidence/'retention';folder.mkdir()
(folder/'run.ceylon').write_text('''import demo {Fail} class Label(){}
class C(Label label){variable Integer n=7;shared Integer() reader()=>()=>n;
shared Integer() bad()=>(){n=Fail.number();return n;};shared Label() identity()=>()=>label;}
shared void run(){}''')
out=evidence/'retention-out';compile_dir(folder,out,dependencies=[dep/'classes'])
harness=evidence/'Retention.java';harness.write_text('''import java.lang.reflect.*;public class Retention{
static Object call(Object o,Method m)throws Exception{m.setAccessible(true);return m.invoke(o);}
public static void main(String[]a)throws Exception{
Class<?> l=Class.forName("org.eclipse.ceylon.fenix.generated.Program$$t0"),c=Class.forName("org.eclipse.ceylon.fenix.generated.Program$$t1");
Constructor<?> lc=l.getDeclaredConstructors()[0],cc=c.getDeclaredConstructors()[0];lc.setAccessible(true);cc.setAccessible(true);
Object label=lc.newInstance(),owner=cc.newInstance(label),reader=null,bad=null,identity=null;
for(Method m:c.getDeclaredMethods()){Object f=call(owner,m);Method invoke=f.getClass().getDeclaredMethod("$invoke");
if(invoke.getReturnType()==l)identity=f;else if(reader==null)reader=f;else bad=f;}
if(reader==null||bad==null||identity==null)throw new AssertionError();
Object good=null;for(Object f:new Object[]{reader,bad}){try{Object n=call(f,f.getClass().getDeclaredMethod("$invoke"));
if(!n.equals(7L))throw new AssertionError();good=f;}catch(InvocationTargetException e){if(!(e.getCause() instanceof IllegalStateException))throw e;}}
if(good==null||!call(good,good.getClass().getDeclaredMethod("$invoke")).equals(7L))throw new AssertionError();
if(call(identity,identity.getClass().getDeclaredMethod("$invoke"))!=label)throw new AssertionError();
for(Object f:new Object[]{reader,bad,identity})for(Field field:f.getClass().getDeclaredFields())
if(!Modifier.isPrivate(field.getModifiers())||!Modifier.isFinal(field.getModifiers()))throw new AssertionError();
}}''')
tool('javac','--release','25','-proc:none','-cp',empty,'-sourcepath',empty,'--module-path',empty,'-d',evidence,harness)
r=tool('java','-cp',os.pathsep.join(map(str,[evidence,out/'classes',dep/'classes'])),'Retention');assert r.stdout=='throw\n' and not r.stderr

# M16 checkpoints, including recursive input AND result adaptation. Constructors
# retain targets without invoking them; source references keep their identity.
program('curried-closed', '''Integer mark(Integer x){print(x);return x;}
Integer sum(Integer a)(Integer b)(Integer c){print("body");return a+b+c;}
Integer empty()()(Integer x)=>x;
shared void run(){value f=sum;value a=f(mark(1));print("between");value b=a(mark(2));
print("later");print(b(mark(3)));print(b(4));print(a(5)(6));print(empty()()(7));}''',
'1\nbetween\n2\nlater\n3\nbody\n6\nbody\n7\nbody\n12\n7\n')
program('nested-generic-adapters', '''class Label(shared String text){}class Box<T>(shared T item){}
T()(T(T)) forward<T>(T()(T(T)) factory)=>factory;
U() use<U>(U()(U(U)) factory,U(U) f)=>factory(f);
Label echo(Label x){print("echo");return x;}
Label() factory(Label(Label) f){print("factory");return ()=>f(Label("nested"));}
Box<T>(Box<T>) boxes<T>(Box<T>(Box<T>) f)=>f;
Box<Box<Label>> boxEcho(Box<Box<Label>> x)=>x;
shared void run(){value f=forward<Label>(factory);print("ready");value saved=use<Label>(f,echo);
print("later");print(saved().text);print(saved().text);
print(boxes<Box<Label>>(boxEcho)(Box<Box<Label>>(Box<Label>(Label("box")))).item.item.text);}''',
'ready\nfactory\nlater\necho\nnested\necho\nnested\nbox\n')
generic=program('generic-lifetime', '''class Label(shared String text){}class Code(shared Integer number){}
T apply<T>(T(T) f,T x)=>f(x);T() keep<T>(T x)=>()=>x;
T(T) forward<T>(T(T) f)=>relay<T>(f);U(U) relay<U>(U(U) g)=>(U x)=>g(x);
T()()(T) nested<T>(T first)=>(T second)=>()=>()=>first;
Label echo(Label x)=>x;Code code(Code x)=>x;
T last<T>(T first)()(T last){print("body");return last;}
shared void run(){value x=Label("yes");print(apply(forward<Label>(echo),x).text);
print(apply<Code>(code,Code(7)).number);value a=keep(x);value b=keep(Code(8));
print(a().text);print(a().text);print(b().number);print(nested(x)(Label("shadow"))()().text);
value stage=last(x);variable Label(Label) selected=stage();selected=last(Label("other"))();
print(selected(Label("final")).text);print(stage()(Label("again")).text);}''',
'yes\n7\nyes\nyes\n8\nyes\nbody\nfinal\nbody\nagain\n')
generic_source=(generic/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
assert generic_source.count('private static java.lang.Object $b0(')==1, generic_source
program('curried-snapshots', '''class C(){variable Integer n=1;shared Integer bump(){n=n+1;return n;}shared Integer current=>n;}
Integer mark(String s,Integer n){print(s);return n;}
Integer sum(Integer a,Integer b)(Integer c,Integer d){print("body");return a*1000+b*100+c*10+d;}
Integer(Integer,Integer) choose(Integer(Integer,Integer) f){print("callee");return f;}
Integer unused(Integer ignored)(Integer n)=>n;
shared void run(){value c=C();value first=sum(c.current,if(true) then c.bump() else 0);
print(choose(first)(c.current,if(true) then c.bump() else 0));
print(first(4,5));print(unused(mark("unused",99))(7));
print(false&&sum(mark("BAD",1),2)(3,4)>0);print(true||first(8,9)>0);}''',
'callee\nbody\n1223\nbody\n1245\nunused\n7\nfalse\ntrue\n')
program('generic-live-owner', '''class Label(){}class C(){variable Integer n=0;
shared Boolean test(Label x){n=n+1;print(n);return true;}}
Boolean flip<in T>(Boolean(T) f)(T x)=>!f(x);
shared void run(){value c=C();value f=flip<Label>(c.test);print("ready");print(f(Label()));print(f(Label()));}''',
'ready\n1\nfalse\n2\nfalse\n')
program('curried-context', '''class Label(shared String text){}
T choose<T>(T first)()(T second)(){variable T() selected=()=>first;
for(i in 1..3){value next=()=>second;if(i==2){selected=next;continue;}if(i==3){break;}}
return selected();}
shared void run(){print(choose(Label("first"))()(Label("last"))().text);
print(choose(Label("other"))()(Label("again"))().text);}''','last\nagain\n')

# Abrupt completion for first/later arguments of every list, acquisition of a
# saved stage, generic callback invocation, and the final deferred body.
for name,body,trace in [
 ('stage-callee','print(acquire()(mark("ARG",1),2));','throw\n'),
 ('list1-first','value f=curried(Fail.number(),mark("LATER",2));','throw\n'),
 ('list1-later','value f=curried(mark("first",1),Fail.number());','first\nthrow\n'),
 ('list2-first','value f=curried(1,2);f(Fail.number(),mark("LATER",2));','throw\n'),
 ('list2-later','value f=curried(1,2);f(mark("first",1),Fail.number());','first\nthrow\n'),
 ('list3-first','value f=curried(1,2)(3,4);f(Fail.number(),mark("LATER",2));','throw\n'),
 ('list3-later','value f=curried(1,2)(3,4);f(mark("first",1),Fail.number());','first\nthrow\n'),
 ('curried-body','value f=curried(1,2)(3,4);print("ready");f(5,6);','ready\nthrow\n'),
 ('generic-callback','value f=flip<Label>(bad);print("ready");f(Label());','ready\nthrow\n')]:
    source='''import demo {Fail} class Label(){}
Integer mark(String s,Integer n){print(s);return n;}
Integer curried(Integer a,Integer b)(Integer c,Integer d)(Integer e,Integer f)=>Fail.number();
Integer(Integer,Integer) acquire(){Fail.number();return (Integer a,Integer b)=>a+b;}
Boolean bad(Label l){Fail.number();return true;}
Boolean flip<in T>(Boolean(T) f)(T x)=>!f(x);
shared void run(){'''+body+'print("AFTER");}'
    folder=evidence/name;folder.mkdir();(folder/'run.ceylon').write_text(source)
    out=evidence/(name+'-out');compile_dir(folder,out,dependencies=[dep/'classes'])
    r=tool('java','-cp',os.pathsep.join(map(str,[out/'classes',dep/'classes'])),main,cwd=work,expected=-1)
    assert r.stdout==trace and 'IllegalStateException: boom' in r.stderr,r

# Reflection checks actual Fenix factories, checked concrete-facing adapter,
# transitive reference retention and reuse after a failed final-stage invocation.
folder=evidence/'generic-retention';folder.mkdir()
(folder/'run.ceylon').write_text('''import demo {Fail} class Label(){}
T() keep<T>(T x)=>()=>x;Label() wrap(Label x)=>keep<Label>(x);
T stage<T>(T x)(Boolean fail,T y){if(fail){Fail.number();}return x;}
shared void run(){}''')
out=evidence/'generic-retention-out';compile_dir(folder,out,dependencies=[dep/'classes'])
identity_harness=evidence/'GenericRetention.java';identity_harness.write_text('''import java.lang.reflect.*;
public class GenericRetention{
static Object call(Object o,Method m,Object... args)throws Exception{m.setAccessible(true);return m.invoke(o,args);}
public static void main(String[] args)throws Exception{
Class<?> p=Class.forName("org.eclipse.ceylon.fenix.generated.Program");
Class<?> l=Class.forName(p.getName()+"$$t0");Constructor<?> c=l.getDeclaredConstructors()[0];c.setAccessible(true);
Object label=c.newInstance(),other=c.newInstance();int checked=0;
for(Method m:p.getDeclaredMethods())if(m.getParameterCount()==1&&m.getReturnType().isInterface()){
Object f=call(null,m,label);Method invoke=f.getClass().getDeclaredMethod("$invoke",m.getParameterTypes()[0]==l?new Class<?>[0]:
    m.getReturnType().getDeclaredMethods()[0].getParameterTypes());
if(invoke.getParameterCount()==0){if(call(f,invoke)!=label||call(f,invoke)!=label)throw new AssertionError();}
else {if(call(f,invoke,false,other)!=label)throw new AssertionError();
try{call(f,invoke,true,other);throw new AssertionError();}catch(InvocationTargetException e){if(!(e.getCause() instanceof IllegalStateException))throw e;}
if(call(f,invoke,false,other)!=label)throw new AssertionError();}
for(Field field:f.getClass().getDeclaredFields())if(!Modifier.isPrivate(field.getModifiers())||!Modifier.isFinal(field.getModifiers()))throw new AssertionError();
checked++;}if(checked!=3)throw new AssertionError("factories="+checked);
}}''')
tool('javac','--release','25','-proc:none','-cp',empty,'-sourcepath',empty,'--module-path',empty,'-d',evidence,identity_harness)
r=tool('java','-cp',os.pathsep.join(map(str,[evidence,out/'classes',dep/'classes'])),'GenericRetention');assert r.stdout=='throw\n' and not r.stderr

if a.smoke:
    summary={'result':'SMOKE_ONLY','commands':len(records),'complete_acceptance':False}
    (evidence/'summary.json').write_text(json.dumps(summary,indent=2));print(json.dumps(summary),flush=True)
    raise SystemExit(0)

negatives={
 'generic-variance':'interface Named{}class Label() satisfies Named{}Boolean any(Named x)=>true;Boolean use<T>(Boolean(T) f,T x)=>f(x);void unused(){use<Label>(any,Label());}',
 'generic-erased-variance':'interface Named{}class Label() satisfies Named{}interface Box<out T>{}Boolean any(Box<Named> x)=>true;Boolean use<T>(Boolean(Box<T>) f)=>true;void unused(){use<Label>(any);}',
 'nested-variance':'interface Named{}class Label() satisfies Named{}Boolean(Named) any()=> (Named x)=>true;Boolean(T) use<T>(Boolean(T)() f)=>f();void unused(){use<Label>(any);}',
 'semantic-variable-signatures':'T(U) unused<T,U>(T(T) f)=>f;',
 'generic-curried-print':'T unused<T>(T first)(T second){if(false){print(first);}return second;}',
 'generic-curried-storage':'class C<T>(T x){}T unused<T>(T x)(T y){value f=()=>x;C<T()>(f);return y;}',
 'curried-void':'void unused(Integer x)(Integer y){}',
 'semantic-curried-default':'Integer unused(Integer x)(Integer y=1)=>x+y;',
 'semantic-curried-sequenced':'Integer unused(Integer x)(Integer* y)=>x;',
 'curried-first-default':'Integer unused(Integer x=1)(Integer y)=>y;',
 'curried-first-sequenced':'Integer unused(Integer* x)(Integer y)=>y;',
 'curried-generic-reference':'T f<T>(T x)(T y)=>y;void unused(){value g=f;}',
 'string-actual':'T() f<T>(T x)=>()=>x;void unused(){f<String>("bad");}',
 'boolean-actual':'T() f<T>(T x)=>()=>x;void unused(){f<Boolean>(true);}',
 'anything-actual':'T() f<T>(T x)=>()=>x;void unused(){f<Anything>(1);}',
 'optional-actual':'class Label(){}T() f<T>(T x)=>()=>x;void unused(){f<Label?>(null);}',
 'union-actual':'class A(){}class B(){}T() f<T>(T x)=>()=>x;void unused(){f<A|B>(A());}',
 'null-actual':'T() f<T>(T x)=>()=>x;void unused(){f<Null>(null);}',
 'generic-bounds':'T() unused<T>(T x) given T satisfies Object =>()=>x;',
 'semantic-curried-arity1':'Integer f(Integer x)(Integer y)=>x+y;void unused(){f();}',
 'semantic-curried-arity2':'Integer f(Integer x)(Integer y)=>x+y;void unused(){f(1)();}',
 'semantic-curried-argument':'Integer f(Integer x)(Integer y)=>x+y;void unused(){f(1)("bad");}',
 'semantic-generic-argument':'T apply<T>(T(T) f,T x)=>f(x);class A(){}class B(){}A a(A x)=>x;void unused(){apply<A>(a,B());}',
 'semantic-distinct-variables':'T unused<T,U>(T(T) f,U x)=>f(x);',
 'semantic-variance-position':'T unused<in T>(T x)=>x;',
 'mutable-read':'void unused(){variable Integer n=1;value f=()=>n;}',
 'mutable-write':'void unused(){variable Integer n=1;value f=(){n=2;return n;};}',
 'mutable-callable':'void unused(){variable Integer() f=()=>1;value g=()=>f();}',
 'generic-mutable-capture':'Integer() unused<T>(T x){variable T saved=x;return (){value y=saved;return 1;};}',
 'generic-owner-signature':'class C<T>(){shared T() unused(T x)=>()=>x;}',
 'nested-owner-signature':'class Box<T>(T x){}class C<T>(){shared Box<T>() unused(Box<T> x)=>()=>x;}',
 'generic-bound-receiver':'class C<T>(){shared Integer next(Integer n)=>n;}void unused<T>(C<T> c){value f=c.next;}',
 'generic-owner':'class C<T>(T x){Integer n=1;shared Integer() bad()=>()=>n;}',
 'generic-actual':'T carry<T>(T x)=>x;void unused(){value f=()=>1;carry<Integer()>(f);}',
 'scalar-actual':'class Box<T>(T x){}void unused(){Box<Integer>(1);}',
 'projection':'class Label(){}class Box<T>(shared T x){}Boolean wide(Box<out Label> x)=>true;Boolean use<T>(Boolean(Box<T>) f,Box<T> x)=>f(x);void unused(){use<Label>(wide,Box(Label()));}',
 'nested-projection':'class Label(){}class Box<T>(shared T x){}Boolean wide(Box<out Box<out Label>> x)=>true;Boolean use<T>(Boolean(Box<Box<T>>) f)=>true;void unused(){use<Label>(wide);}',
 'variance':'interface Named{}class Label() satisfies Named{}Boolean any(Named n)=>true;void unused(){Boolean(Label) f=any;}',
 'erased-variance':'interface Named{}class Label() satisfies Named{}interface Box<out T>{}Boolean any(Box<Named> n)=>true;void unused(){Boolean(Box<Label>) f=any;}',
 'default':'Integer f(Integer x=1)=>x;void unused(){value g=f;}',
 'variadic':'Integer f(Integer* x)=>1;void unused(){value g=f;}',
 'frontend-named':'Integer f(Integer x)=>x;void unused(){value g=f;g{x=1;};}',
 'spread':'Integer f(Integer x)=>x;void unused(){value g=f;g(*[1]);}',
 'multiple-member-lists':'class C(){shared Integer f(Integer x)(Integer y)=>x+y;}',
 'multiple-lambda':'void unused(){value f=(Integer x)(Integer y)=>x+y;}',
 'function-parameter':'Integer f(Integer g(Integer n))=>g(1);',
 'generic-reference':'T same<T>(T x)=>x;void unused(){value f=same<String>;}',
 'unbound':'class C(){shared Integer n(Integer x)=>x;}void unused(){value f=C.n;}',
 'constructor-reference':'class C(){}void unused(){value f=C;}',
 'void-reference':'void act(){}void unused(){value f=act;}',
 'void-lambda':'void unused(){value f=void (){};}',
 'anything':'Anything f()=>1;void unused(){value g=f;}',
 'optional-result':'String? f()=>null;void unused(){value g=f;}',
 'optional-callable':'void unused(){Integer()? f=null;}',
 'union-signature':'void unused(){value f=(Integer|String n)=>1;}',
 'constructor-input':'class C(Integer() f){}',
 'field':'class C(){Integer() f=()=>1;}',
 'computed':'class C(){shared Integer() f=>()=>1;}',
 'formal':'interface C{shared formal Integer() f;}',
 'conditional':'Integer() f()=>if(true) then (()=>1) else (()=>2);',
 'print':'void unused(){value f=()=>1;print(f);}',
 'template':'void unused(){value f=()=>1;print("``f``");}',
 'equality':'void unused(){value f=()=>1;print(f==f);}',
 'unused-lambda-syntax':'void unused(){value f=(){object o{}return 1;};}',
 'p2-unused':'void unused<T>(T x){value f=(){print(x);return 1;};}',
 'p2-untaken':'void unused<T>(T x){value f=(){if(false){print(x);}return 1;};}',
 'semantic-p2-template':'void unused<T>(T x){value f=()=>"``x``";}',
 'semantic-p2-equality':'void unused<T>(T x){value f=()=>x==x;}',
 'semantic-arity':'void unused(){value f=(Integer n)=>n;f();}',
 'semantic-argument':'void unused(){value f=(Integer n)=>n;f("bad");}',
 'semantic-result':'Integer() f()=>()=>"bad";',
 'semantic-return':'void unused(){value f=(){return;return 1;};}',
 'semantic-break':'void unused(){for(i in 1..2){value f=(){break;return 1;};}}',
 'semantic-continue':'void unused(){for(i in 1..2){value f=(){continue;return 1;};}}',
 'semantic-forward':'void unused(){value f=()=>n;Integer n=1;}',
 'semantic-indefinite':'void unused(Boolean b){Integer n;if(b){n=1;}value f=()=>n;}',
 'semantic-self':'void take(C() f){}class C(){take(()=>this);}',
 'semantic-private':'class C(){Integer n(Integer x)=>x;}void unused(){value f=C().n;}',
}
# Retain the same unsupported use under an untaken branch, not just an unused function.
for name,source in list(negatives.items()):
    if name.startswith('semantic-'): continue
    for opening in ('void unused(){','void unused<T>(T x){','void unused<T>(C<T> c){'):
        if opening in source:
            negatives[name+'-untaken']=source.replace(opening,opening+'if(false){',1)+'}'
            break
if a.m19_contract:
    import sys
    sys.path.insert(0,str(root/'specs/experiments/019-string-transport'))
    from migration import migrate
    mapped=[]
    for id in ('string-actual','string-actual-untaken'):
        old=negatives.pop(id)
        source=old[1] if isinstance(old,tuple) else old
        replacement=source.replace('f<String>("bad")','f<String?>(null)')
        mapped.append((id,source,replacement))
    migrate(root,evidence,dist,tool,'m16',mapped)
negroot=evidence/'negatives';negroot.mkdir()
for name,source in negatives.items():
    folder=negroot/name;folder.mkdir();(folder/'bad.ceylon').write_text(source+' shared void run(){}');(folder/'good.ceylon').write_text('shared Integer valid()=>1;')
def reject_cli(name):
    folder=negroot/name
    r=compile_dir(folder,evidence/('rejected-'+name),expected=1);assert 'Internal' not in r.stderr
with ThreadPoolExecutor(max_workers=1) as pool:list(pool.map(reject_cli,negatives))
jars=list((dist/'lib').glob('*.jar'));probeclasses=evidence/'probe-classes'
tool('javac','--release','25','-proc:none','-cp',os.pathsep.join(map(str,jars)),'-sourcepath',empty,'--module-path',empty,'-d',probeclasses,evidence/'ProductionAdmission.java')
def admission_shard(shard):
    count=sum(i%4==shard for i in range(len(negatives)))
    return tool('java','-cp',os.pathsep.join(map(str,[probeclasses,*jars])),
                'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',negroot,str(count*6),str(shard),'4',timeout=600)
with ThreadPoolExecutor(max_workers=1) as pool:list(pool.map(admission_shard,range(4)))
def reject_permutation(item):
    name,order=item;folder=negroot/name/f'permutation-{order}'
    entry=(folder/'entry.txt').read_text()
    r=compile_dir(folder,evidence/f'rejected-{name}-permutation-{order}',entry,reverse=bool(order%2),expected=1)
    assert 'Internal' not in r.stderr
    assert any(message in r.stderr for message in (folder/'diagnostics.txt').read_text().splitlines()),r
with ThreadPoolExecutor(max_workers=1) as pool:
    list(pool.map(reject_permutation,((name,order) for name in negatives for order in (4,5))))

# The API probe writes the same entry mapping for valid physical layouts.
for order in range(2,6):
    folder=evidence/'valid-permutations'/f'permutation-{order}'
    out=evidence/f'valid-permutation-cli-{order}'
    compile_dir(folder,out,(folder/'entry.txt').read_text(),reverse=bool(order%2))
    execute(out,'true\n')

# Inventory-driven collision checks cover every new signature and closure binary.
binaries=json.loads((evidence/'binaries-0.json').read_text())
for i,binary in enumerate(binaries):
    depdir=evidence/f'collision-{i}';source=depdir/'src/org/eclipse/ceylon/fenix/generated'/(binary+'.java');source.parent.mkdir(parents=True)
    source.write_text('package org.eclipse.ceylon.fenix.generated;public class '+binary+'{}');tool('javac','-d',depdir/'classes',source)
    for form in ('classes','jar'):
        dependency=depdir/'classes'
        if form=='jar':
            dependency=depdir/'input.jar';tool('jar','--create','--file',dependency,'-C',depdir/'classes','.')
        r=compile_dir(candidate,evidence/f'collision-out-{i}-{form}','app::run',dependencies=[dependency],expected=2);assert 'collides' in r.stderr

existing=evidence/'canonical-0'
before={str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in existing.rglob('*') if p.is_file()}
r=tool('java','-cp',cp,dist/'compile.java','--source-root',candidate,'--out',existing,'--entry','app::run',*sorted(candidate.rglob('*.ceylon')),expected=2)
assert not r.stdout and r.stderr and before=={str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in existing.rglob('*') if p.is_file()}
case_inputs=[*evidence.rglob('*.ceylon'),harness,identity_harness,src,* (dep/'classes').rglob('*.class')]
(evidence/'source-input-sha256.json').write_text(json.dumps({str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in case_inputs},indent=2))

for path,digest in json.loads((evidence/'input-sha256.json').read_text()).items():assert hashlib.sha256(Path(path).read_bytes()).hexdigest()==digest
for jar in (dist/'lib').glob('*.jar'):assert jar.read_bytes()==(root/'cli/build/parser/lib'/jar.name).read_bytes()
assert not (home/'.ceylon').exists() and not list(evidence.glob('.fenix-staging-*'))
summary={'m19_contract':a.m19_contract,'m19_ledger':'m19-migrations/ledger.json' if a.m19_contract else None,'result':'PASS','commands':len(records),'oracle_lines':len(oracle.splitlines()),'negative_families':len(negatives),'api_batches':len(negatives)*6,'complete_library_closures':0}
(evidence/'summary.json').write_text(json.dumps(summary,indent=2));print(json.dumps(summary),flush=True)
