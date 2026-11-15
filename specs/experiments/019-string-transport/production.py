"""M19 complete production acceptance. Sequential commands, isolated copied compiler, fresh evidence."""
import argparse, datetime, hashlib, json, os, re, shutil, subprocess, time, uuid, zipfile
from pathlib import Path
from copy import copy as clone_zip_info

p=argparse.ArgumentParser();p.add_argument('--jdk',required=True,type=Path)
p.add_argument('--smoke',action='store_true',help='Incomplete checkpoint: canonical, transport and null proofs; no full logical/artifact matrix')
p.add_argument('--preflight',action='store_true',help='Incomplete checkpoint: canonical and complete API rejection matrix, no external matrices')
p.add_argument('--execution-only',action='store_true',help='Incomplete checkpoint: skip logical-type matrix, retain null/runtime/artifact cases')
a=p.parse_args();root=Path.cwd();fixture=root/'specs/experiments/019-string-transport'
evidence=root/'build/acceptance-string-transport'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8]);evidence.mkdir(parents=True)
print('Evidence:',evidence,flush=True)
env=os.environ.copy()
for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS'):env.pop(key,None)
home=evidence/'empty-home';home.mkdir();env['JAVA_HOME']=str(a.jdk);env['HOME']=env['USERPROFILE']=str(home)
records=[];started=time.monotonic()
def tool(name,*args,expected=0,cwd=evidence,timeout=180):
    cmd=[str(a.jdk/'bin'/(name+('.exe' if os.name=='nt' else ''))),*(['-Duser.home='+str(home)] if name=='java' else []),*map(str,args)]
    assert not any('ceylon-eclipse' in x for x in cmd),cmd
    before=time.monotonic();r=subprocess.run(cmd,cwd=cwd,env=env,capture_output=True,text=True,encoding='utf-8',errors='replace',timeout=timeout)
    row=dict(command=cmd,cwd=str(cwd),expected=expected,actual=r.returncode,stdout=r.stdout,stderr=r.stderr,seconds=time.monotonic()-before)
    records.append(row);(evidence/'commands.json').write_text(json.dumps(records,indent=2))
    assert r.returncode==expected,{**row,'stdout':r.stdout[-8000:]}
    return r
assert tool('java','-version').stderr.startswith('openjdk version "25')
dist=evidence/'distribution';shutil.copytree(root/'cli/build/parser/lib',dist/'lib');shutil.copy2(root/'cli/compile.java',dist/'compile.java')
cp=str(dist/'lib/*');main='org.eclipse.ceylon.fenix.generated.Program';origin='org/eclipse/ceylon/fenix/bootstrap/ceylon/language/not.ceylon'
pin='b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584'
assert len(list((dist/'lib').glob('*.jar')))==5
tc=next((dist/'lib').glob('typechecker-*.jar'))
raw=(root/'typechecker/src/main/resources'/origin).read_bytes()
with zipfile.ZipFile(tc) as z:assert z.read(origin)==raw
assert len(raw)==716 and hashlib.sha256(raw).hexdigest()==pin
(evidence/'resource.json').write_text(json.dumps(dict(source=origin,bytes=len(raw),sha256=pin,repository_equals_jar=True),indent=2))
pins=[('not',716,pin),('and',784,'75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee'),('or',782,'42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6')]
for op,size,digest in pins:
    path=origin.replace('not.ceylon',op+'.ceylon');data=(root/'typechecker/src/main/resources'/path).read_bytes()
    with zipfile.ZipFile(tc) as z:assert z.read(path)==data
    assert len(data)==size and hashlib.sha256(data).hexdigest()==digest
(evidence/'resources.json').write_text(json.dumps(pins,indent=2))
shutil.copytree(fixture/'candidate',evidence/'candidate');candidate=evidence/'candidate';oracle=(fixture/'candidate.expected.txt').read_text()
assert len(oracle.splitlines())==20 and oracle.endswith('\n')
shutil.copy2(fixture/'ProductionProof.java',evidence/'ProductionProof.java');shutil.copy2(fixture/'production.py',evidence/'production.py')
initial=[* (dist/'lib').glob('*.jar'),dist/'compile.java',*candidate.rglob('*.ceylon'),fixture/'candidate.expected.txt',evidence/'ProductionProof.java',evidence/'production.py',fixture/'TextProof.java',fixture/'transport/app/run.ceylon']
hashes={str(x):hashlib.sha256(x.read_bytes()).hexdigest() for x in initial}
(evidence/'input-sha256.json').write_text(json.dumps(hashes,indent=2))
def compile_dir(folder,out,entry='app::run',dependencies=(),expected=0,lib=cp,reverse=False):
    files=sorted(folder.rglob('*.ceylon'),reverse=reverse)
    r=tool('java','-cp',lib,dist/'compile.java','--source-root',folder,'--out',out,'--entry',entry,
           *[s for d in dependencies for s in ('--java-dependency',d)],*files,expected=expected)
    if expected==0:assert not r.stderr and r.stdout==f'Compiled to {out}; main class: {main}\n',r
    else:
        assert not r.stdout and not out.exists(),r
        if expected==1:assert re.search(r':\d+:\d+: error:',r.stderr) and 'Entry function not found' not in r.stderr and 'Internal' not in r.stderr,r
    return r
def execute(out,expected,dependencies=(),exit=0):
    r=tool('java','-cp',os.pathsep.join(map(str,[out/'classes',*dependencies])),main,expected=exit)
    assert r.stdout==expected,r
    if not exit:assert not r.stderr,r
    return r
def program(name,source,expected,dependencies=()):
    folder=evidence/name;(folder/'app').mkdir(parents=True);(folder/'app/run.ceylon').write_text(source,encoding='utf-8')
    out=evidence/(name+'-out');compile_dir(folder,out,dependencies=dependencies);execute(out,expected,dependencies);return out
def inspect(out,name):
    source=(out/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
    lines=source.splitlines();rows=(out/'source-map.tsv').read_text().splitlines();proofs={}
    for op,jump in (('and','ifeq'),('or','ifne')):
        path=origin.replace('not.ceylon',op+'.ceylon')
        anchors=[row.split('\t') for row in rows if '\t'+path+'\t19\t' in row]
        assert {int(row[-1]) for row in anchors}=={12,22},anchors
        linenos={int(row[0]) for row in anchors};assert len(linenos)==1,anchors
        line=next(iter(linenos));assert lines[line-1].count('$invoke(')==2 and ('&&' if op=='and' else '||') in lines[line-1]
        stage=re.findall(r'private static final class (\$closure\d+)', '\n'.join(lines[:line]))[-1]
        construction=source.index('new '+stage+'(')
        factory=re.findall(r'private static [\w.$]+ (\$b\d+)\(',source[:construction])[-1]
        assert source.count('new '+stage+'(')==1
        caller_lines=[i+1 for i,text in enumerate(lines) if factory+'(' in text and not text.startswith('private static ')]
        assert caller_lines and all(any(row.startswith(str(i)+'\t') and '/bootstrap/' not in row for row in rows) for i in caller_lines),(factory,caller_lines)

        code=tool('javap','-p','-c','-l','-classpath',out/'classes',main+'$'+stage).stdout
        assert code.count('invokeinterface')==2 and jump in code and f'line {line}:' in code,code
        assert code.count('private final')==2 and code.count('aload_1')>=2,code
        (evidence/(name+'-'+op+'-bytecode.txt')).write_text(code)
        proofs[op]=dict(stage=stage,factory=factory,caller_java_lines=caller_lines,java_line=line,source=path,source_line=19,columns=[12,22])
    anchors=[row.split('\t') for row in rows if '\t'+origin+'\t17\t13' in row]
    assert len(anchors)==1,anchors
    line=int(anchors[0][0]);assert '!(' in lines[line-1] or '!' in lines[line-1]
    stage=re.findall(r'private static final class (\$closure\d+)', '\n'.join(lines[:line]))[-1]
    construction=source.index('new '+stage+'(');factory=re.findall(r'private static [\w.$]+ (\$b\d+)\(',source[:construction])[-1]
    assert source.count('new '+stage+'(')==1
    code=tool('javap','-p','-c','-l','-classpath',out/'classes',main+'$'+stage).stdout
    assert code.count('invokeinterface')==1 and f'line {line}:' in code and code.count('private final')==1
    (evidence/(name+'-not-bytecode.txt')).write_text(code)
    proofs['not']=dict(stage=stage,factory=factory,java_line=line,source=origin,source_line=17,columns=[13])
    binaries=sorted(x.stem for x in (out/'classes').rglob('*.class'))
    physical=tool('javap','-p','-c','-l','-classpath',out/'classes',*[main+x[len('Program'):] for x in binaries]).stdout
    for proof in proofs.values():assert 'Method '+proof['factory']+':' in physical
    assert 'TypeDescriptor' not in physical and 'ceylon/language/' not in physical
    assert re.search(r'checkcast[^\n]*java/lang/String',physical),physical
    assert 'java/lang/Long.valueOf' not in physical and 'java/lang/Boolean.valueOf' not in physical
    inventory={str(x.relative_to(out)):hashlib.sha256(x.read_bytes()).hexdigest() for x in out.rglob('*') if x.is_file()}
    result=dict(predicates=proofs,binaries=binaries,sha256=inventory)
    (evidence/(name+'-inventory.json')).write_text(json.dumps(result,indent=2));(evidence/(name+'-bytecode.txt')).write_text(physical)
    return result
out=evidence/'canonical';compile_dir(candidate,out);execute(out,oracle);proof=inspect(out,'canonical')
assert len(proof['predicates'])==3
assert 'java/lang/String' in (evidence/'canonical-bytecode.txt').read_text()
jar=evidence/'canonical.jar';tool('jar','--create','--file',jar,'--main-class',main,'-C',out/'classes','.')
r=tool('java','-jar',jar);assert r.stdout==oracle and not r.stderr
assert tool('jdeps','--print-module-deps',jar).stdout=='java.base\n'
assert tool('jdeps','--print-module-deps',out/'classes').stdout=='java.base\n'
empty=evidence/'empty';empty.mkdir()
dep=evidence/'throw-helper';src=dep/'src/demo/Fail.java';src.parent.mkdir(parents=True)
src.write_text('package demo;public final class Fail{public static long number(){System.out.println("throw");throw new IllegalStateException("m17-boom");}}')
textsrc=src.with_name('Text.java');textsrc.write_text('package demo;public final class Text{private static long n;public static String read(boolean present){System.out.println("read");n++;return present?new String("value"):null;}public static long calls(){return n;}public static String echo(String s){return s;}}')
tool('javac','--release','25','-proc:none','-cp',empty,'-sourcepath',empty,'--module-path',empty,'-d',dep/'classes',src,textsrc)
textjar=evidence/'text-dependency.jar';tool('jar','--create','--file',textjar,'-C',dep/'classes','.')
# Both callback slots: frontend failures and frontend-valid backend domain/exactness failures.
base='class Sample(){}Boolean yes(Sample x)=>true;'
negatives={}
for op in ('and','or'):
    for actual,decl,arg in [('Integer','', '1'),('Boolean','', 'true'),('Sample?','class Sample(){}','null')]:
        negatives[op+'-domain-'+actual.replace('?','optional')]=('typed',decl+'Boolean p('+actual+' x)=>true;void unused(){'+op+'<'+actual+'>(p,p)('+arg+');}')
    negatives[op+'-callable-actual']=('typed','Boolean p(Boolean() x)=>true;void unused(){'+op+'<Boolean()>(p,p);}')
    negatives[op+'-generic-value']=('typed',base+'void unused(){value f='+op+'<Sample>;}')
    for slot in (0,1):
        for kind,decl,callback in [('type','class Other(){}Boolean bad(Other x)=>true;','bad'),('result','Integer bad(Sample x)=>1;','bad'),('arity','Boolean bad()=>true;','bad')]:
            args=['yes','yes'];args[slot]=callback
            negatives[f'{op}-{slot}-{kind}']=('semantic',base+decl+'void unused(){'+op+'<Sample>('+','.join(args)+');}')
        args=['yes','yes'];args[slot]='bad'
        negatives[f'{op}-{slot}-projection']=('typed','class X(){}class Box<T>(T x){}Boolean yes(Box<X> x)=>true;Boolean bad(Box<out X> x)=>true;void unused(){'+op+'<Box<X>>('+','.join(args)+');}')
        params=['Boolean(Sample) p','Boolean(Sample) q'];params[slot]='"doc" '+params[slot]
        negatives[f'{op}-{slot}-user-doc']=('typed','class Sample(){}Boolean local('+','.join(params)+')(Sample x)=>p(x);')
for name,text in [('tagged','tagged("Functions") Boolean f()=>true;'),('since','since("1.1.0") Boolean f()=>true;'),('unrelated','void unused(){identity<String>("x");}'),('wildcard','import ceylon.language {...}'),('user-copy-and',(root/'typechecker/src/main/resources'/origin.replace('not.ceylon','and.ceylon')).read_text()),('user-copy-or',(root/'typechecker/src/main/resources'/origin.replace('not.ceylon','or.ceylon')).read_text())]:
    negatives[name]=('typed',text)
for name,(boundary,text) in list(negatives.items()):
    if 'void unused(){' in text:negatives[name+'-untaken']=(boundary,text.replace('void unused(){','void unused(){if(false){',1)+'}')
for op in ('not','and','or'):
    for slot in range(1 if op=='not' else 2):
        args=['yes'] if op=='not' else ['yes','yes'];args[slot]='bad'
        negatives[f'{op}-string-projection-{slot}']=('typed','class Box<T>(T x){}Boolean yes(Box<String> x)=>true;Boolean bad(Box<out String> x)=>true;void unused(){'+op+'<Box<String>>('+','.join(args)+');}')
for id,boundary,operation in (('print','typed','print(x);'),('equality','semantic','value y=x==x;'),('template','semantic','value y="``x``";'),('string','semantic','value y=x.string;'),('hash','semantic','value y=x.hash;'),('type-test','typed','if(is String x){}')):
    negatives['opaque-'+id]=(boundary,'void opaque<T>(T x){'+operation+'}void unused(){if(false){opaque<String>("x");}}')
if a.smoke or a.execution_only:negatives={}
negroot=evidence/'negatives';negroot.mkdir()
for name,(_,source) in negatives.items():(negroot/(name+'.ceylon')).write_text(source)

(evidence/'negative-cases.tsv').write_text(''.join(name+'\t'+boundary+'\n' for name,(boundary,_) in negatives.items()))
classes=evidence/'proof-classes';jars=sorted((dist/'lib').glob('*.jar'))
tool('javac','--release','25','-proc:none','-cp',os.pathsep.join(map(str,jars)),'-sourcepath',empty,'--module-path',empty,'-d',classes,evidence/'ProductionProof.java')
tool('java','-cp',os.pathsep.join(map(str,[classes,*jars])),'org.eclipse.ceylon.fenix.jvm.ProductionProof',evidence,timeout=600)
for api_name in ('api-canonical-0','api-canonical-1','api-public'):
    api=evidence/api_name;execute(api,oracle);inspect(api,api_name)
    api_jar=evidence/(api_name+'.jar');tool('jar','--create','--file',api_jar,'--main-class',main,'-C',api/'classes','.')
    r=tool('java','-jar',api_jar);assert r.stdout==oracle and not r.stderr
    assert tool('jdeps','--print-module-deps',api_jar).stdout=='java.base\n'
for op in ('not','and','or'):execute(evidence/('forged-'+op),'true\n')
for op in ('and','or'):execute(evidence/('mixed-forged-'+op),'false\ntrue\n')
# Production checkpoint 1 and independently retained nested String values.
transport=program('transport',(fixture/'transport/app/run.ceylon').read_text(),'stored\ndispatch\ndispatch\n')
transport_names=sorted(x.stem for x in (transport/'classes').rglob('*.class'))
transport_code=tool('javap','-p','-c','-s','-v','-classpath',transport/'classes',*[main+x[len('Program'):] for x in transport_names]).stdout
assert 'ACC_BRIDGE, ACC_SYNTHETIC' in transport_code and 'descriptor: ()Ljava/lang/Object;' in transport_code and 'descriptor: Ljava/lang/Object;' in transport_code
assert re.search(r'checkcast[^\n]*java/lang/String',transport_code)
(evidence/'transport-bytecode.txt').write_text(transport_code)
program('nested-text','''import ceylon.language {Text=String} class Box<T>(shared T item){}
T carry<T>(T x)=>x;T pass<T>(T(T) f,T x)=>f(x);T again<T>(T(T) f,T x)=>pass<T>(f,x);
T()(T) lift<T>(T(T) f)=>(T x)=>()=>f(x);Text echo(Text x)=>x;
shared void run(){print(Box(Box<Text>(carry("a😀"))).item.item);print(again<Text>(echo,""));
value a=lift<Text>(echo)("first");value b=lift<Text>(echo)("second");print(b());print(a());}''','a😀\n\nsecond\nfirst\n')
program('nested-callable-text','''class Box<T>(shared T item){}
T()(T(T)) forward<T>(T()(T(T)) factory)=>factory;
U() use<U>(U()(U(U)) factory,U(U) f)=>factory(f);
String echo(String x){print("echo");return x;}
String() factory(String(String) f){print("factory");return ()=>f("nested");}
Box<T>(Box<T>) boxes<T>(Box<T>(Box<T>) f)=>f;
Box<Box<String>> boxEcho(Box<Box<String>> x)=>x;
shared void run(){value f=forward<String>(factory);print("ready");value saved=use<String>(f,echo);
print("later");print(saved());print(saved());
print(boxes<Box<String>>(boxEcho)(Box<Box<String>>(Box<String>("box"))).item.item);}''','ready\nfactory\nlater\necho\nnested\necho\nnested\nbox\n')
program('string-curried-lifetime','''T() keep<T>(T x)=>()=>x;T()()(T) nested<T>(T first)=>(T second)=>()=>()=>first;
T last<T>(T first)()(T last){print("body");return last;}
shared void run(){value a=keep<String>("first");value b=keep<String>("second");print(b());print(a());
print(nested<String>("saved")("shadow")()());value stage=last<String>("initial");
variable String(String) selected=stage();selected=last<String>("other")();print(selected("final"));print(stage()("again"));}''','second\nfirst\nsaved\nbody\nfinal\nbody\nagain\n')
mixedout=program('text-and-reference','''class Sample(){}Boolean ref(Sample x)=>true;Boolean text(String x)=>x!="";
shared void run(){print(not<String>(text)(""));print(not<Sample>(ref)(Sample()));print(and<String>(text,text)("x"));print(or<Sample>(ref,ref)(Sample()));}''','true\nfalse\ntrue\ntrue\n')
inspect(mixedout,'mixed-text-reference')
program('string-identity-types','''import ceylon.language {Text=String} class String(shared Text name){}class Other(shared Text name){}
class Box<T>(shared T item){} T carry<T>(T x)=>x;
shared void run(){print(carry<Text>("text"));print(carry<String>(String("source")).name);print(carry<Other>(Other("other")).name);print(Box<Box<Text>>(Box("nested")).item.item);}''','text\nsource\nother\nnested\n')
identityout=program('string-value-identity','class Box<T>(shared T item){}shared void run(){print(Box<String>("literal").item);}','literal\n')
probe=evidence/'StringIdentity.java';probe.write_text('''import java.lang.reflect.*;public class StringIdentity{public static void main(String[]args)throws Exception{
Class<?> box=null;for(Class<?> c:Class.forName("org.eclipse.ceylon.fenix.generated.Program").getDeclaredClasses())for(Field f:c.getDeclaredFields())if(f.getType()==Object.class)box=c;
if(box==null)throw new AssertionError("erased box");Constructor<?> ctor=box.getDeclaredConstructor(Object.class);ctor.setAccessible(true);
Method read=null;for(Method m:box.getDeclaredMethods())if(m.getParameterCount()==0&&m.getReturnType()==Object.class)read=m;
if(read==null)throw new AssertionError("erased getter");read.setAccessible(true);
for(String value:new String[]{new String(""),new String("same"),new String("same"),new String("a\\ud83d\\ude00")})if(read.invoke(ctor.newInstance(value))!=value)throw new AssertionError("identity lost");}}
''')
tool('javac','-proc:none','-d',evidence/'identity-probe',probe)
tool('java','-cp',os.pathsep.join(map(str,[evidence/'identity-probe',identityout/'classes'])),'StringIdentity')
shutil.copy2(fixture/'TextProof.java',evidence/'TextProof.java')
for dependency in (dep/'classes',textjar):
    target=evidence/('canonical-prepared-'+dependency.name);compile_dir(candidate,target,dependencies=[dependency]);execute(target,oracle)
    archive=evidence/(target.name+'-app.jar');tool('jar','--create','--file',archive,'--main-class',main,'-C',target/'classes','.')
    r=tool('java','-jar',archive);assert r.stdout==oracle and not r.stderr
tool('javac','-proc:none','-cp',os.pathsep.join(map(str,jars)),'-d',classes,evidence/'TextProof.java')
tool('java','-cp',os.pathsep.join(map(str,[classes,*jars])),'org.eclipse.ceylon.fenix.jvm.TextProof',evidence,timeout=600)
# Source-launch null admission uses the same physical dependency forms and dormant positions.
for form,dependency in (('classes',dep/'classes'),('jar',textjar)):
    for index,body in enumerate(('carry<String>(Text.read(false));','value raw=Text.read(false);Box(raw);','value raw=if(true) then Text.read(false) else "x";Box(raw);','apply<String>((String x)=>x,Text.read(false));','hold<String>(Text.read(false));','value raw=Text.read(false);value f=()=>Box<String>(raw);')):
        for untaken in (False,True):
            folder=evidence/f'null-cli-{form}-{index}-{untaken}';(folder/'app').mkdir(parents=True)
            source='import demo {Text} T carry<T>(T x)=>x;class Box<T>(shared T item){}T apply<T>(T(T) f,T x)=>f(x);T() hold<T>(T x)=>()=>x;void unused(){'+('if(false){' if untaken else '')+body+('}' if untaken else '')+'}shared void run(){}'
            (folder/'app/run.ceylon').write_text(source,encoding='utf-8')
            r=compile_dir(folder,folder.with_name(folder.name+'-out'),dependencies=[dependency],expected=1)
            assert 'nullable storage or exists narrowing' in r.stderr or 'Unchecked nullable capture' in r.stderr,r
for form in ('classes','text-dependency.jar'):
    target=evidence/('api-prepared-'+form);execute(target,oracle);inspect(target,target.name)
    archive=evidence/(target.name+'.jar');tool('jar','--create','--file',archive,'--main-class',main,'-C',target/'classes','.')
    r=tool('java','-jar',archive);assert r.stdout==oracle and not r.stderr
    assert tool('jdeps','--print-module-deps',archive).stdout=='java.base\n'
if a.smoke or a.preflight:
    print('PASS incomplete M19 checkpoint smoke',flush=True);raise SystemExit(0)
# Every selection subset, with no-use and import-only distinguished from execution.
for mask in range(8):
    selected=[op for i,op in enumerate(('not','and','or')) if mask&(1<<i)]
    imports=('import ceylon.language {'+','.join('f'+str(i)+'='+op for i,op in enumerate(selected))+'} ') if selected else ''
    out=program('subset-'+str(mask),imports+'shared void run(){print(true);}','true\n')
    smap=(out/'source-map.tsv').read_text()
    for op in ('not','and','or'):assert ('/'+op+'.ceylon\t' in smap)==(op in selected)
nested=program('nested-actual','class X(){}class Box<T>(shared T item){}Boolean p(Box<X> x)=>true;shared void run(){print(and<Box<X>>(p,p)(Box(X())));print(or<Box<X>>(p,p)(Box(X())));}','true\ntrue\n')
for op in ('and','or'):assert (nested/'source-map.tsv').read_text().count('/'+op+'.ceylon\t19\t12')==1
for op in ('and','or'):
    # Same-named user functions, aliases and genuine composition.
    program(op+'-mixed','import ceylon.language {original='+op+'} '+base+'Boolean '+op+'<in T>(Boolean(T) p,Boolean(T) q)(T x)=>false;shared void run(){print('+op+'(yes,yes)(Sample()));print(original(yes,yes)(Sample()));print(not(original(yes,yes))(Sample()));}', 'false\ntrue\nfalse\n')
    # Distinct stages, eager factories, reference identity, argument once, two actuals and generic forwarder.
    out=program(op+'-state','''class Sample(){variable Integer n=0;shared void touch(){n=n+1;}shared Integer count=>n;}class Other(){}
Boolean other(Other x)=>true;
Boolean(T) forward<T>(Boolean(T) p,Boolean(T) q)=>OP<T>(p,q);
class Counter(){variable Integer n=0;shared Sample argument(Sample s){print("argument");return s;}
shared Boolean(Sample) select(Sample expected,Boolean result){n=n+1;print(n);return (Sample actual){actual.touch();print(expected.count);return result;};}}
shared void run(){value c=Counter();value x=Sample();value y=Sample();value a=OP(c.select(x,true),c.select(x,false));value b=forward(c.select(y,false),c.select(y,true));print("ready");print(a(c.argument(x)));print(b(y));print(a(x));print(OP<Other>(other,other)(Other()));}'''.replace('OP',op),
        '1\n2\n3\n4\nready\nargument\n1\n2\nfalse\n1\nfalse\n3\n4\nfalse\ntrue\n' if op=='and' else '1\n2\n3\n4\nready\nargument\n1\ntrue\n1\n2\ntrue\n2\ntrue\ntrue\n')
    smap=(out/'source-map.tsv').read_text();assert smap.count('/'+op+'.ceylon\t19\t12')==1
    # Abrupt completion: left, taken/skipped right, factory ordering, argument ordering.
    for kind in ('left','right','skipped','factory','rightfactory','argument'):
        left='true' if op=='and' else 'false'
        if kind=='skipped':left='false' if op=='and' else 'true'
        text='''import demo {Fail} class Sample(){}
Boolean p(Sample s){print("left");LEFTreturn LEFTRESULT;}
Boolean q(Sample s){print("right");Fail.number();return true;}
Boolean(Sample) selectLeft(){print("factory L");FACTORYreturn p;}
Boolean(Sample) selectRight(){print("factory R");RIGHTFACTORYreturn q;}
Sample arg(){print("argument");ARGUMENTreturn Sample();}
shared void run(){value f=OP(selectLeft(),selectRight());print("ready");print(f(arg()));print("later");}'''.replace('OP',op).replace('LEFTRESULT',left).replace('LEFT','Fail.number();' if kind=='left' else '').replace('RIGHTFACTORY','Fail.number();' if kind=='rightfactory' else '').replace('FACTORY','Fail.number();' if kind=='factory' else '').replace('ARGUMENT','Fail.number();' if kind=='argument' else '')
        text=text.replace('class Sample(){}','').replace('Sample()', '"text"').replace('Sample','String')
        folder=evidence/(op+'-throw-'+kind);(folder/'app').mkdir(parents=True);(folder/'app/run.ceylon').write_text(text)
        out=evidence/(folder.name+'-out');compile_dir(folder,out,dependencies=[dep/'classes'])
        expected='factory L\n'
        if kind=='factory':expected+='throw\n'
        else:
            expected+='factory R\n'
            if kind=='rightfactory':expected+='throw\n'
            else:expected+='ready\nargument\n'
            if kind=='argument':expected+='throw\n'
            elif kind!='rightfactory':
                expected+='left\n'
                if kind=='left':expected+='throw\n'
                elif kind=='skipped':expected+=left+'\nlater\n'
                else:expected+='right\nthrow\n'
        trace=execute(out,expected,[dep/'classes'],exit=0 if kind=='skipped' else 1)
        if kind in ('left','right'):
            smap=(out/'source-map.tsv').read_text().splitlines();anchor=next(row for row in smap if '/'+op+'.ceylon\t19\t12' in row);line=int(anchor.split('\t')[0])
            java=(out/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text().splitlines();stage=re.findall(r'private static final class (\$closure\d+)', '\n'.join(java[:line]))[-1]
            assert f"Program${stage}.$invoke(Program.java:{line})" in trace.stderr and 'm17-boom' in trace.stderr
# not's String callback throws through the original line 17 stage.
notfolder=evidence/'not-text-throw';(notfolder/'app').mkdir(parents=True)
(notfolder/'app/run.ceylon').write_text('import demo {Fail} Boolean p(String s){print("callback");Fail.number();return true;}shared void run(){value f=not<String>(p);print("ready");print(f("x"));print("later");}')
notout=evidence/'not-text-throw-out';compile_dir(notfolder,notout,dependencies=[dep/'classes'])
trace=execute(notout,'ready\ncallback\nthrow\n',[dep/'classes'],exit=1)
row=next(row for row in (notout/'source-map.tsv').read_text().splitlines() if '/not.ceylon\t17\t13' in row);line=int(row.split('\t')[0])
source=(notout/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text().splitlines();stage=re.findall(r'private static final class (\$closure\d+)', '\n'.join(source[:line]))[-1]
assert f"Program${stage}.$invoke(Program.java:{line})" in trace.stderr
# Independent original stages interleaved on two String inputs and a source actual.
for op in ('and','or'):
    expected='factory aL\nfactory aR\nfactory bL\nfactory bR\nready\n'
    expected+=('aL:one\naR:one\nfalse\nbL:two\nfalse\naL:two\naR:two\nfalse\ntrue\n' if op=='and' else 'aL:one\ntrue\nbL:two\nbR:two\ntrue\naL:two\ntrue\ntrue\n')
    expected+='factory fL\nfactory fR\nfL:zero\n'+('false\n' if op=='and' else 'fR:zero\nfalse\n')
    stages=program(op+'-string-stages','''class Sample(){}Boolean ref(Sample x)=>true;
Boolean(String) predicate(String tag,Boolean answer){print("factory "+tag);return (String text){print(tag+":"+text);return answer;};}
shared void run(){value a=OP<String>(predicate("aL",true),predicate("aR",false));
value b=OP<String>(predicate("bL",false),predicate("bR",true));value c=OP<Sample>(ref,ref);
print("ready");print(a("one"));print(b("two"));print(a("two"));print(c(Sample()));
print(OP<String>(predicate("fL",false),predicate("fR",false))("zero"));}'''.replace('OP',op),expected)
    assert (stages/'source-map.tsv').read_text().count('/'+op+'.ceylon\t19\t12')==1
program('not-string-stages','''class Sample(){}Boolean ref(Sample x)=>true;
Boolean(String) predicate(String tag,Boolean answer){print("factory "+tag);return (String text){print(tag+":"+text);return answer;};}
shared void run(){value a=not<String>(predicate("a",true));value b=not<String>(predicate("b",false));value c=not<Sample>(ref);
print("ready");print(a("one"));print(b("two"));print(a("two"));print(c(Sample()));}''','factory a\nfactory b\nready\na:one\nfalse\nb:two\ntrue\na:two\nfalse\nfalse\n')
for pkg in ('ceylon/language','ceylon/language/forged'):
    folder=evidence/('reserved-'+pkg.replace('/','-'));(folder/pkg).mkdir(parents=True);(folder/pkg/'run.ceylon').write_text('shared void run(){}')
    r=compile_dir(folder,folder.with_name(folder.name+'-out'),expected=2);assert 'Reserved bootstrap package' in r.stderr,r
# A complete byte-identical ordinary user copy keeps ordinary documentation admission.
copy=evidence/'user-copy';(copy/'user').mkdir(parents=True);(copy/'app').mkdir();(copy/'user/not.ceylon').write_bytes(raw)
(copy/'app/run.ceylon').write_text('import user {invert=not} '+base+'shared void run(){print(invert(yes)(Sample()));}')
r=compile_dir(copy,evidence/'user-copy-out',expected=1);assert 'AnonymousAnnotation' in r.stderr,r
# Same path on an explicit dependency is neither parsed nor substituted for the compiler resource.
for op,_,_ in pins:
    dep_resource=dep/'classes'/origin.replace('not.ceylon',op+'.ceylon');dep_resource.parent.mkdir(parents=True,exist_ok=True);dep_resource.write_bytes(b'not compiler source')
resourcejar=evidence/'resource-dependency.jar';tool('jar','--create','--file',resourcejar,'-C',dep/'classes','.')
for dependency in (dep/'classes',resourcejar):
    out=evidence/('dependency-'+dependency.name);compile_dir(candidate,out,dependencies=[dependency]);execute(out,oracle);inspect(out,'dependency-'+dependency.name)
# Corrupt compiler copies fail closed before lowering, even with a colliding dependency resource.
for op,size,digest in pins:
  for mode in ('doc','body','missing','swap'):
    lib=evidence/('corrupt-'+op+'-'+mode);shutil.copytree(dist/'lib',lib)
    target=lib/tc.name;original=target.read_bytes()
    temp=target.with_suffix('.tmp')
    with zipfile.ZipFile(target) as source,zipfile.ZipFile(temp,'w') as dest:
        for item in source.infolist():
            data=source.read(item.filename)
            if item.filename==origin.replace('not.ceylon',op+'.ceylon'):
                if mode=='missing':continue
                original_data=data
                if mode=='swap':data=source.read(origin.replace('not.ceylon',('or' if op!='or' else 'and')+'.ceylon'))
                elif mode=='doc':data=data.replace(b'Returns',b'returns',1)
                else:data=data.replace(b'!p(val)',b' p(val)',1) if op=='not' else data.replace(b'&&',b'||') if op=='and' else data.replace(b'||',b'&&')
                assert data!=original_data
            dest.writestr(clone_zip_info(item),data)
    temp.replace(target)
    r=compile_dir(candidate,evidence/('corrupt-out-'+op+'-'+mode),dependencies=[resourcejar],expected=3,lib=str(lib/'*'))
    assert 'BootstrapException' in r.stderr and 'Cannot initialize bundled language' in r.stderr,r
    unused=evidence/('subset-0');compile_dir(unused,evidence/('unused-corrupt-'+op+'-'+mode),expected=3,lib=str(lib/'*'))
    assert not list(evidence.glob('.fenix-staging-*'))
for name,(_,bad) in negatives.items():
    folder=evidence/('cli-negative-'+name);(folder/'app').mkdir(parents=True)
    (folder/'app/a.ceylon').write_text(bad)
    (folder/'app/z.ceylon').write_text('class Good(){}Boolean ok(Good x)=>true;shared void run(){print(not<Good>(ok)(Good()));}')
    compile_dir(folder,evidence/('cli-rejected-'+name),expected=1,reverse=True)
# Physical filename, package and declaration-order permutations with a genuine call.
for order in range(4):
    folder=evidence/f'layout-{order}';pkg='alpha' if order%2 else 'zeta';(folder/pkg).mkdir(parents=True)
    text=(candidate/'app/run.ceylon').read_text();entry=text.index('shared void run()')
    if order>=2:
        header,body=text.split('\n',1);entry=body.index('shared void run()');text=header+'\n'+body[entry:]+'\n'+body[:entry]
    (folder/pkg/('a.ceylon' if order%2 else 'z.ceylon')).write_text(text)
    (folder/'other').mkdir();(folder/'other/spare.ceylon').write_text('shared Integer unused()=>1;')
    out=evidence/f'layout-out-{order}';compile_dir(folder,out,pkg+'::run',reverse=bool(order%2));execute(out,oracle)
# All generated binary names participate in collision admission (directories and jars).
for i,binary in enumerate(proof['binaries']):
    depdir=evidence/f'collision-{i}';src=depdir/'src/org/eclipse/ceylon/fenix/generated'/(binary+'.java');src.parent.mkdir(parents=True)
    src.write_text('package org.eclipse.ceylon.fenix.generated;public class '+binary+'{}');tool('javac','-proc:none','-d',depdir/'classes',src)
    jar=depdir/'dep.jar';tool('jar','--create','--file',jar,'-C',depdir/'classes','.')
    for form,dependency in (('classes',depdir/'classes'),('jar',jar)):
        r=compile_dir(candidate,evidence/f'collision-out-{i}-{form}',dependencies=[dependency],expected=2);assert 'collides' in r.stderr,r
# Existing outputs are byte-for-byte preserved on invalid input, including an ordinary negative batch.
existing=evidence/'canonical';before={str(x):hashlib.sha256(x.read_bytes()).hexdigest() for x in existing.rglob('*') if x.is_file()}
r=tool('java','-cp',cp,dist/'compile.java','--source-root',candidate,'--out',existing,'--entry','app::run',candidate/'app/run.ceylon',expected=2)
assert not r.stdout and before=={str(x):hashlib.sha256(x.read_bytes()).hexdigest() for x in existing.rglob('*') if x.is_file()}
for path,digest in hashes.items():assert hashlib.sha256(Path(path).read_bytes()).hexdigest()==digest
assert not (home/'.ceylon').exists() and not list(evidence.glob('.fenix-staging-*'))
(evidence/'case-input-sha256.json').write_text(json.dumps({str(x):hashlib.sha256(x.read_bytes()).hexdigest() for x in evidence.rglob('*') if x.is_file() and x.suffix in ('.ceylon','.java','.jar','.class','.tsv')},indent=2))
summary=dict(physical_null_api_summary=(evidence/'text-summary.txt').read_text().strip(),physical_null_cli_batches=len(list(evidence.glob('null-cli-*'))),canonical_api_primary_variants=5,canonical_cli_primary_variants=3,result='PASS incomplete execution checkpoint' if a.execution_only else 'PASS',commands=len(records),seconds=time.monotonic()-started,negative_families=len(negatives),api_batches=6*len(negatives),original_files=3,original_bodies=3,new_original_files=0,new_original_bodies=0,pins=pins,baseline_not_separate=True,domain='M13/M16 source references plus non-null String',adaptations=0)
(evidence/('execution-checkpoint.json' if a.execution_only else 'summary.json')).write_text(json.dumps(summary,indent=2));print(json.dumps(summary),flush=True)
