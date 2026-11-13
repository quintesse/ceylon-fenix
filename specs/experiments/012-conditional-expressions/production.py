"""Production M12 acceptance using copied Fenix binaries and the exact candidate."""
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

parser = argparse.ArgumentParser()
parser.add_argument('--jdk', required=True, type=Path)
args = parser.parse_args()
root = Path.cwd()
fixtures = root / 'specs/experiments/012-conditional-expressions'
evidence = root / 'build/acceptance-conditional-expressions' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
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
    result = subprocess.run(command, cwd=cwd, env=env, capture_output=True, encoding='utf-8', errors='replace', timeout=timeout)
    record=dict(command=command, cwd=str(cwd), expected=expected, actual=result.returncode,
                stdout=result.stdout, stderr=result.stderr)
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
oracle = (fixtures / 'candidate.expected.txt').read_text(encoding='utf-8')
assert len(sources) == 2 and len(oracle.splitlines()) == 26 and oracle.endswith('\n')
main = 'org.eclipse.ceylon.fenix.generated.Program'
work = evidence / 'runtime'; work.mkdir()
inputs = list((dist/'lib').glob('*.jar')) + sources
for name in ('production.py','ProductionAdmission.java'):
    shutil.copy2(fixtures/name,evidence/name)
    inputs.append(evidence/name)
hashes = {str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in inputs}
(evidence/'input-sha256.json').write_text(json.dumps(hashes,indent=2))
print('Evidence:', evidence, flush=True)

def compile_batch(folder, output, entry='run', dependencies=(), reverse=False, expected=0):
    files = sorted(folder.rglob('*.ceylon'), reverse=reverse)
    dep_args = [v for d in dependencies for v in ('--java-dependency',d)]
    result=tool('java','-cp',classpath,dist/'compile.java','--source-root',folder,
                '--out',output,'--entry',entry,*dep_args,*files,expected=expected)
    if expected==0:
        assert result.stdout == f'Compiled to {output}; main class: {main}\n',result
    return result

def execute(output, expected, dependencies=()):
    cp = os.pathsep.join(map(str,[output/'classes',*dependencies]))
    result = tool('java','-cp',cp,main,cwd=work)
    assert result.stdout == expected and not result.stderr, result

def program(name, source, expected, dependencies=()):
    folder=evidence/name; folder.mkdir(); (folder/'run.ceylon').write_text(source,encoding='utf-8')
    output=evidence/(name+'-output'); result=compile_batch(folder,output,dependencies=dependencies)
    execute(output,expected,dependencies)
    return folder,output,result

for order in range(2):
    output=evidence/f'canonical-{order}'
    compile_batch(source_root,output,'app::run',reverse=bool(order)); execute(output,oracle)
    assert tool('jdeps','--print-module-deps',output/'classes').stdout == 'java.base\n'
    archive=evidence/f'canonical-{order}.jar'
    tool('jar','--create','--file',archive,'--main-class',main,'-C',output/'classes','.')
    assert tool('java','-jar',archive,cwd=work).stdout == oracle
    assert tool('jdeps','--print-module-deps',archive).stdout == 'java.base\n'
    binaries=sorted(p.relative_to(output/'classes').as_posix() for p in (output/'classes').rglob('*.class'))
    assert binaries == ['org/eclipse/ceylon/fenix/generated/Program$$t0.class',
                        'org/eclipse/ceylon/fenix/generated/Program$$t1.class',
                        'org/eclipse/ceylon/fenix/generated/Program.class'],binaries
    assert sorted(p for p in tool('jar','--list','--file',archive).stdout.splitlines() if p.endswith('.class'))==binaries
    for suffix in ('','$$t0','$$t1'):
        physical=tool('javap','-p','-s','-v','-classpath',output/'classes',main+suffix).stdout
        assert 'ACC_BRIDGE' not in physical and 'ACC_SYNTHETIC' not in physical
        assert 'java/util/function' not in physical and 'java/lang/Long' not in physical

# Exact source maps, including inserted condition/branch lines, declarations and caller.
output=evidence/'canonical-0'
generated=(output/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text().splitlines()
maps={int(v[0]):(v[1],int(v[2]),int(v[3])) for row in (output/'source-map.tsv').read_text().splitlines() if len(v:=row.split('\t'))==4}
assert all(line>0 and col>0 for _,line,col in maps.values())
checks={('api/Caption.ceylon',3,5):'public default ',
        ('api/Caption.ceylon',4,16):'if (condition(',
        ('app/run.ceylon',6,9):'return ',
        ('app/run.ceylon',6,51):' = ',
        ('api/Caption.ceylon',4,19):'java.lang.String ',
        ('app/run.ceylon',34,5):'println('}
for (file,line,col),fragment in checks.items():
    assert any(value==(str(source_root/file),line,col) and fragment in generated[n-1] for n,value in maps.items()),(file,line,col,maps)

# Actual declaration/member and sorted source traversal changes, beyond reversed argv.
caption=(source_root/'api/Caption.ceylon').read_text()
caption=caption.replace('    shared formal String? text();\n','').replace('\n}', '\n    shared formal String? text();\n}')
run_source=(source_root/'app/run.ceylon').read_text()
chunks=run_source.split('\n}\n')
# Reordering whole declarations preserves their bodies and imports.
prefix,first=chunks[0].split('\n\n',1)
parts=[first+'\n}',*[c+'\n}' for c in chunks[1:-1]]]
for variant in range(2):
    folder=evidence/f'permutation-{variant}'; (folder/'api').mkdir(parents=True); (folder/'app').mkdir()
    (folder/'api/z.ceylon').write_text(caption)
    ordered=parts if variant==0 else list(reversed(parts))
    for index,part in enumerate(ordered):
        (folder/'app'/f'{index:02}.ceylon').write_text(prefix+'\n\n'+part+'\n')
    target=evidence/f'permutation-{variant}-output'; compile_batch(folder,target,'app::run'); execute(target,oracle)

# Both outcomes of each carrier, grouped paired primitives and nullable joins.
program('carriers','''Integer i(Boolean b)=>if(b) then 1 else 2;
Boolean yes(Boolean b)=>if(b) then true else false;
String s(Boolean b)=>if(b) then "a" else "b";
String? n(Boolean b)=>if(b) then "yes" else null;
String? reverse(Boolean b)=>if(b) then null else "yes";
String? both(Boolean b,String? a,String? c)=>if(b) then a else c;
Integer pair(Boolean b)=>((b then 3)) else 4;
Boolean flag(Boolean b)=>(b then true) else false;
shared void run(){print(i(true));print(i(false));print(yes(true));print(yes(false));
print(s(true));print(s(false));print(n(true) else "none");print(n(false) else "none");
print(reverse(true) else "none");print(reverse(false) else "none");
print(both(true,null,"b") else "none");print(both(false,"a",null) else "none");
print(both(true,"a",null) else "bad");print(both(false,null,"b") else "bad");
print(pair(true));print(pair(false));print(flag(true));print(flag(false));
String? a=true then "then"; String? b=false then "bad";
print(a else "none");print(b else "none");String? c=null;String? d=c else c;
print(if(exists d) then d else "nullable");
print(if(false) then "bad" else if(true) then "nested" else "bad");}
''','1\n2\ntrue\nfalse\na\nb\nyes\nnone\nnone\nyes\nnone\nnone\na\nb\n3\n4\ntrue\nfalse\nthen\nnone\nnullable\nnested\n')

program('scopes','''String? echo(String? s)=>s;
String? choose(String? s)=>if(exists s) then s else s;
String pick(String? s)=>if(exists s) then (if(exists t=echo(null)) then t else s) else "none";
shared void run(){String? s="outer";
print(if(exists t=s) then (if(exists inner=echo("inner")) then inner else "bad") else "bad");
print(pick(s));print(choose(null) else "none"); print(choose(s) else "bad");
variable String? mutable="saved";
print(if(exists snap=mutable) then snap else "bad");mutable=null;
print(if(exists snap=mutable) then snap else "missing");print(s else "bad");}
''','inner\nouter\nnone\nouter\nsaved\nmissing\nouter\n')

# Cross product of both branches and all four carriers in existing storage,
# function/member/Java arguments and return positions. Nullable properties/state
# remain excluded, so nullable transport uses methods and local storage only.
for kind,yes,no,wanted in [('Integer','1','2',['1','2']),('Boolean','true','false',['true','false']),
                          ('String','"a"','"b"',['a','b']),('String?','"a"','null',['a','none'])]:
    rendered=lambda value: '('+value+' else "none")' if kind=='String?' else value
    calls=[]; expected=[]
    for flag,value in [('true',wanted[0]),('false',wanted[1])]:
        conditional=f'if({flag}) then {yes} else {no}'
        exists_argument='"present"' if flag=='true' else 'null'
        calls += [f'{kind} init{flag}={conditional};print({rendered("init"+flag)});',
                  f'mutable={conditional};print({rendered("mutable")});',
                  f'print({rendered("take("+conditional+")")});',
                  f'print({rendered("C().take("+conditional+")")});',
                  f'print({rendered("choose("+flag+")")});',
                  f'print({rendered("block("+flag+")")});',
                  f'print({rendered("C().choose("+flag+")")});',
                  f'print({rendered("paired("+flag+")")});',
                  f'print({rendered("chooseExists("+exists_argument+")")});']
        expected += [value]*9
        if kind!='String?':
            calls += ['print("prefix:``'+conditional+'``");',f'print(({conditional})=={yes});']
            expected += ['prefix:'+value,flag]
        if kind in ('Integer','String'):
            calls += [f'print(({conditional})+{yes});']
            expected += [str(int(value)+1) if kind=='Integer' else value+'a']
    source=f'''{kind} take({kind} x)=>x;
{kind} choose(Boolean b)=>if(b) then {yes} else {no};
{kind} block(Boolean b){{return if(b) then {yes} else {no};}}
{kind} paired(Boolean b)=>b then {yes} else {no};
{kind} chooseExists(String? s)=>if(exists s) then {yes} else {no};
class C(){{shared {kind} take({kind} x)=>x; shared {kind} choose(Boolean b)=>if(b) then {yes} else {no};}}
shared void run(){{variable {kind} mutable={yes};{''.join(calls)}}}'''
    program('context-'+kind.replace('?','optional'),source,'\n'.join(expected)+'\n')

program('primitive-state','''class C(shared Integer n,shared Boolean b,shared String s){}
Integer sum(Integer a,Integer b)=>a+b;
shared void run(){value one=C(if(true) then 1 else 2,if(true) then true else false,if(true) then "a" else "b");
value two=C(if(false) then 1 else 2,if(false) then true else false,if(false) then "a" else "b");
print(one.n);print(one.b);print(one.s);print(two.n);print(two.b);print(two.s);
Integer saved=7;print(sum(saved,if(true) then 1 else 0));}
''','1\ntrue\na\n2\nfalse\nb\n8\n')

program('getter-carriers','''interface I {shared formal Boolean which;
shared default Integer n=>if(which) then 1 else 2;
shared default Boolean b=>if(which) then true else false;
shared default String s=>if(which) then "a" else "b";
shared default String? maybe()=>if(which) then s else null;
shared Integer read()=>n;shared Boolean flag()=>b;shared String label()=>s;}
class C(shared actual Boolean which) satisfies I {
shared Integer ownN=>if(which) then 3 else 4;
shared Boolean ownB=>if(which) then false else true;
shared String ownS=>if(which) then "c" else "d";}
class Override(shared actual Boolean which) satisfies I {
shared actual Integer n=>which then 7 else 8;
shared actual Boolean b=>which then false else true;
shared actual String s=>which then "over-a" else "over-b";
shared actual String? maybe()=>if(which) then "override" else null;}
void show(I i){print(i.read());print(i.flag());print(i.label());print(i.maybe() else "none");}
shared void run(){value one=C(true);value two=C(false);show(one);show(two);
print(one.ownN);print(one.ownB);print(one.ownS);print(two.ownN);print(two.ownB);print(two.ownS);
show(Override(true));show(Override(false));}
''','1\ntrue\na\na\n2\nfalse\nb\nnone\n3\nfalse\nc\n4\ntrue\nd\n7\nfalse\nover-a\noverride\n8\ntrue\nover-b\nnone\n')

_,_,warning=program('warning','String redundant(String s)=>s else "fallback"; shared void run(){print(redundant("ok"));}', 'ok\n')
assert 'warning' in warning.stderr.lower(),warning.stderr

# Existing references surround scalar regions; preserve virtual dispatch and independent calls.
program('contexts','''import ceylon.language {s=shared,a=actual,d=default}
Integer mark(String label,Integer n){print(label);return n;}
String word(String label){print(label);return label;}
interface A {s formal Integer n;s d Integer score=>if(n>0) then n else 0;
s Integer sum(Integer a,Integer b){print("body");return a+b+score;} s Boolean flag=>true then true else false;}
interface B satisfies A {s a d Integer score=>if(n>0) then n+1 else 0;}
class C(s a Integer n,s String text) satisfies B {}
A receiver(){print("receiver");return C(3,"c");}
s void run(){
variable Integer x=if(true) then 1 else 0;x=if(false) then 0 else 2;
print(receiver().sum(mark("first",x),if(true) then mark("second",3) else 0));
print(receiver().sum(if(true) then mark("first",1) else 0,mark("second",2)));
print(C(if(true) then mark("ctor",4) else 0,if(false) then "bad" else word("text")).score);
A c=C(10,"other");print(c.score);print(c.score);value saved=c.score;print(saved+saved);print(c.flag);
print(mark("left",1)+(if(true) then mark("right",2) else 0));
print(word("left")+(if(true) then word("right") else "bad"));
print("template:``mark("one",1)``:``if(true) then mark("two",2) else 0``");
if(if(true) then true else false){print("if");}
print(false && (if(true) then mark("BAD",1)>0 else false));
print(true || (if(true) then mark("BAD",1)>0 else false));
print(true && (if(true) then mark("and",1)>0 else false));
print(false || (if(false) then false else mark("or",1)>0));}
''','receiver\nfirst\nsecond\nbody\n9\nreceiver\nfirst\nsecond\nbody\n7\nctor\ntext\n5\n11\n11\n22\ntrue\nleft\nright\n3\nleft\nright\nleftright\none\ntwo\ntemplate:1:2\nif\nfalse\ntrue\nand\ntrue\nor\ntrue\n')

effects_java=evidence/'Effects.java'
effects_java.write_text('''package probe;
public final class Effects {private static long n;
public static long next(){System.out.println("test:"+(++n));return n;}
public static String text(String label,boolean absent){System.out.println(label);return absent?null:label;}
public static long number(String label,long value){System.out.println(label);return value;}
public static boolean truth(String label,boolean value){System.out.println(label);return value;}
public static String echo(String value){System.out.println(value==null?"NULL":value);return value;}
public static String failText(){System.out.println("FAIL");throw new IllegalStateException("conditional-failed");}
public static long fail(){System.out.println("FAIL");throw new IllegalStateException("conditional-failed");}
public static boolean failBoolean(){System.out.println("FAIL");throw new IllegalStateException("conditional-failed");}
public static long pair(long a,long b){System.out.println("BODY");return a+b;}}
''')
effects=evidence/'effects';tool('javac','--release','25','-proc:none','-sourcepath',work,'--module-path',work,'-d',effects,effects_java)
program('java-arguments','''import probe {Effects}
shared void run(){print(Effects.number("number",if(true) then 1 else 2));
print(Effects.truth("truth",if(false) then true else false));
print(Effects.echo(if(true) then "text" else "bad") else "BAD");
String? nullable=if(false) then "bad" else null;
print(Effects.echo(if(true) then nullable else "bad") else "none");
print(null else "explicit");String? maybe=null else nullable;
print(if(exists maybe) then maybe else "narrowed-null");}
''','number\n1\ntruth\nfalse\ntext\ntext\nNULL\nnone\nexplicit\nnarrowed-null\n',[effects])
program('nulls','''import probe {Effects}
shared void run(){
String? a=if(true) then Effects.text("null",true) else "bad";
String? b=if(false) then "bad" else Effects.text("nonnull",false);
print(a else "fallback");print(b else "bad");
String? c=Effects.text("lhs",true) else Effects.text("rhs",true);print(c else "still-null");
print((Effects.text("present",false) else Effects.failText()) else "BAD");
print(Effects.text("chain",true) else (Effects.text("chain2",true) else "end"));
print(if(exists s=Effects.text("snap",false)) then (true then s else "bad") else "bad");
String? raw=Effects.text("else",true);print(if(exists raw) then raw else (raw else "null-view"));
print((if(false) then Effects.failText() else "untaken") else "BAD");
}
''','null\nnonnull\nfallback\nnonnull\nlhs\nrhs\nstill-null\npresent\npresent\nchain\nchain2\nend\nsnap\nsnap\nelse\nnull-view\nuntaken\n',[effects])

program('loops','''import probe {Effects}
shared void run(){variable Integer count=0;
while(if(Effects.next()<4) then true else false){count=count+1;if(count<3){continue;}print("last");}
print(count);
while(if(Effects.next()>0) then true else false){break;}
for(i in 1..3){variable Integer j=0;while(if(j<2) then true else false){j=j+1;if(j==1){continue;}print(i);break;}}
variable Integer n=0;while(exists s=(if(n<2) then "yes" else null)){n=n+1;continue;}print(n);
}
''','test:1\ntest:2\ntest:3\nlast\ntest:4\n3\ntest:5\n1\n2\n3\n2\n',[effects])

# Every abrupt position has exact preceding stdout and suppresses later effects.
common='''import probe {Effects}
class C(){shared Integer pair(Integer a,Integer b){print("BODY");return a+b;}}
C receiver(){print("receiver");Effects.fail();return C();}
'''
for name,expression,trace in [
 ('condition','print(if(Effects.failBoolean()) then 1 else 2);','FAIL\n'),
 ('exists','print(if(exists s=Effects.failText()) then s else "bad");','FAIL\n'),
 ('lhs','print(Effects.failText() else "bad");','FAIL\n'),
 ('arm','print(if(Effects.truth("condition",true)) then Effects.fail() else 0);','condition\nFAIL\n'),
 ('receiver','print(receiver().pair(if(true) then Effects.number("LATER",1) else 0,0));','receiver\nFAIL\n'),
 ('first','print(C().pair(Effects.fail(),if(true) then Effects.number("LATER",2) else 0));','FAIL\n'),
 ('second','print(C().pair(Effects.number("first",1),if(true) then Effects.fail() else 0));','first\nFAIL\n'),
 ('fallback','String? result=Effects.text("lhs",true) else Effects.failText();','lhs\nFAIL\n')]:
    folder=evidence/('throw-'+name);folder.mkdir();(folder/'run.ceylon').write_text(common+'shared void run(){'+expression+'print("AFTER");}')
    target=evidence/('throw-'+name+'-output');compile_batch(folder,target,dependencies=[effects])
    result=tool('java','-cp',str(target/'classes')+os.pathsep+str(effects),main,expected=-1,cwd=work)
    assert result.stdout==trace and 'IllegalStateException: conditional-failed' in result.stderr,(name,result)

# M14 positive replacement: persistent private mutation and initializer effects.
program('instance-state','class C(){variable Integer n=0;print("init");shared Integer next(){n=n+1;return n;}} shared void run(){value c=C();print(c.next());print(c.next());}', 'init\n1\n2\n')

negative_cases={
 'then-integer':('Integer? unused(Boolean b)=>b then 1;','value x=true then 1;'),
 'then-boolean':('Boolean? unused(Boolean b)=>b then true;','value x=true then false;'),
 'numeric-default':('Integer unused(Integer? s)=>s else 1;','Integer? s=1;value x=s else 2;'),
 'boolean-default':('Boolean unused(Boolean? s)=>s else false;','Boolean? s=null;value x=s else true;'),
 'reference-if':('class C(){} C unused(Boolean b,C c)=>if(b) then c else c;','value c=C();value x=if(true) then c else c;'),
 'reference-then':('class C(){} C? unused(Boolean b,C c)=>b then c;','value c=C();value x=true then c;'),
 'reference-pair':('class C(){} C unused(Boolean b,C c)=>b then c else c;','value c=C();value x=true then c else c;'),
 'reference-default':('class C(){} C unused(C? c)=>c else C();','C? c=null;value x=c else C();'),
 'exists-reference':('class C(){} void unused(){value x=if(exists c=C()) then "yes" else "no";}',
                     'value x=if(exists c=C()) then "yes" else "no";'),
 'union':('void unused(){value x=if(true) then 1 else "x";}','value x=if(false) then 1 else "x";'),
 'null-only':('void unused(){value x=if(true) then null else null;}','value x=if(false) then null else null;'),
 'multi':('String unused(String? s)=>if(exists s,true) then s else "none";','String? s=null;value x=if(exists s,true) then s else "none";'),
 'negated':('String unused(String? s)=>if(!exists s) then "none" else s;','String? s=null;value x=if(!exists s) then "none" else s;'),
 'type-test':('String unused(String? s)=>if(is String s) then s else "none";','String? s=null;value x=if(is String s) then s else "none";'),
 'nonempty':('String unused(String[] s)=>if(nonempty s) then "yes" else "no";','String[] s=[];value x=if(nonempty s) then "yes" else "no";'),
 'safe':('class C(shared String s){} String? unused(C? c)=>c?.s;','C? c=null;value x=c?.s;'),
 'switch':('Integer unused(Boolean b)=>switch(b) case(true) 1 case(false) 2;','value x=switch(1==1) case(true) 1 case(false) 2;'),
 'let':('Integer unused()=>let(x=1) x;','value x=let(y=1) y;'),
 # M13 admits top-level generic transport; member generics remain excluded.
 'generic':('class C(){shared T unused<T>(T x)=>x;}','value x=C().unused(1);'),
 'block-getter':('class C(){shared Integer x {return 1;}}','print(C().x);'),
 'state':('class C(){shared variable Integer n=0;shared Integer f()=>n;}','print(C().f());'),
 'initializer':('class C(){assert(true);}','value x=C();'),
 'multi-parent':('interface A{} interface B{} interface D satisfies A & B{}',''),
 'untaken-body':('Integer unused()=>if(true) then 1 else 1.string.size;','print(unused());'),
 'overridden':('interface A{shared default Integer f(){value x=true then 1;return 1;}} class C() satisfies A{shared actual Integer f()=>2;}','print(C().f());'),
 'no-implementor':('interface A{shared default Integer? f()=>true then 1;}',''),
 'void-arm':('void nothing(){} void unused(){value x=if(true) then nothing() else 1;}','value x=if(true) then nothing() else 1;'),
}
semantic_cases={
 'condition':'Integer unused()=>if(1) then 1 else 2;',
 'then-optional':'String? unused(Boolean b,String? s)=>b then s;',
 'return':'Integer unused()=>if(true) then "bad" else "wrong";',
 'assignment':'void unused(){variable Integer n=1;n=if(true) then "bad" else "wrong";}',
 'argument':'void take(Integer n){} void unused(){take(if(true) then "bad" else "wrong");}',
 'scope':'void unused(){value x=if(exists s="ok") then s else "none";print(s);}',
 'unresolved':'Integer unused()=>if(true) then missing else 1;',
}
negative_root=evidence/'negative-batches';negative_root.mkdir();jobs=[]
for name,(declaration,use) in negative_cases.items():
    # Declaration-only, same-file use before/after declaration, separate mixed batch.
    variants=[(declaration,),('void use(){'+use+'}\n'+declaration,),
              (declaration+'\nvoid use(){'+use+'}',),(declaration,'void use(){'+use+'}')]
    for variant,units in enumerate(variants):
        folder=negative_root/f'{name}-{variant}';folder.mkdir()
        for index,source in enumerate((*units,'shared void run(){print("valid");}')):
            (folder/f'part{index}.ceylon').write_text(source)
        files=sorted(folder.glob('*.ceylon'))
        for order,batch in enumerate((files,list(reversed(files)))):jobs.append((folder,order,batch))
for name,source in semantic_cases.items():
    folder=negative_root/('semantic-'+name);folder.mkdir()
    (folder/'part.ceylon').write_text(source);(folder/'entry.ceylon').write_text('shared void run(){print("valid");}')
    files=sorted(folder.glob('*.ceylon'))
    for order,batch in enumerate((files,list(reversed(files)))):jobs.append((folder,order,batch))
probe=evidence/'probe-classes'
tool('javac','--release','25','-proc:none','-sourcepath',work,'--module-path',work,'-cp',classpath,'-d',probe,evidence/'ProductionAdmission.java')
api=tool('java','-cp',str(probe)+os.pathsep+classpath,'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',negative_root,len(jobs),timeout=1800)
(evidence/'admission-boundaries.txt').write_text(api.stdout)

def reject(job):
    folder,order,files=job;target=folder/f'cli-{order}'
    failure=tool('java','-cp',classpath,dist/'compile.java','--out',target,'--entry','run',*files,expected=1)
    assert not failure.stdout and ': error:' in failure.stderr and 'Internal' not in failure.stderr,(folder,failure)
    assert not target.exists() and not list(folder.glob('.fenix-staging-*'))
with ThreadPoolExecutor(max_workers=3) as pool:list(pool.map(reject,jobs))

# Physical null errors pass the checker but must fail backend admission, with explicit Java input.
raw_root=evidence/'raw-negatives';raw_root.mkdir()
for index,body in enumerate([
 'String? x=true then Effects.text("raw",false);',
 'print(true then Effects.text("raw",false) else "fallback");',
 'print(if(true) then Effects.text("raw",true) else "fallback");',
 'String x=Effects.text("a",true) else Effects.text("b",true);']):
    folder=raw_root/f'raw-reject-{index}';folder.mkdir();(folder/'run.ceylon').write_text('import probe {Effects} shared void run(){'+body+'}')
    target=evidence/f'raw-reject-{index}-output'
    result=compile_batch(folder,target,dependencies=[effects],expected=1)
    assert not result.stdout and ('nullable storage or exists narrowing' in result.stderr or 'Standalone then requires physically non-null' in result.stderr) and not target.exists(),result
raw_api=tool('java','-cp',str(probe)+os.pathsep+classpath,'org.eclipse.ceylon.fenix.jvm.ProductionAdmission',raw_root,8,effects,timeout=300)
(evidence/'raw-admission-boundaries.txt').write_text(raw_api.stdout)

# Missing/parser/lexer controls remain distinct CLI failures, never an internal backend error.
for index,source in enumerate(['shared void run( {','shared void run(){print("unterminated);}',None]):
    folder=evidence/f'input-{index}';folder.mkdir();file=folder/'run.ceylon'
    if source is not None:file.write_text(source)
    result=tool('java','-cp',classpath,dist/'compile.java','--out',folder/'out','--entry','run',file,expected=2 if source is None else 1)
    assert not result.stdout and result.stderr and 'Internal' not in result.stderr and not (folder/'out').exists()

assert not list(evidence.rglob('.fenix-staging-*')) and not (home/'.ceylon').exists()
assert hashes=={str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in inputs}
for source in sources:assert source.read_bytes()==(fixtures/'candidate'/source.relative_to(source_root)).read_bytes()
for jar in (dist/'lib').glob('*.jar'):assert jar.read_bytes()==(root/'cli/build/parser/lib'/jar.name).read_bytes()
for name in ('production.py','ProductionAdmission.java'):assert (evidence/name).read_bytes()==(fixtures/name).read_bytes()
summary=dict(commands=len(commands),api_rejections=len(jobs)+8,negative_families=len(negative_cases),semantic_families=len(semantic_cases),
             raw_negative_families=4,map_checks=len(checks),canonical_binaries=len(binaries),
             boundaries={kind:sum('boundary='+kind in line for line in api.stdout.splitlines()) for kind in ('syntax','semantic','typed')},
             oracle_lines=26,evidence=str(evidence),isolation='Copied inputs, argv, hashes, fresh home; not OS-enforced denial',library_closures=0)
(evidence/'summary.json').write_text(json.dumps(summary,indent=2))
print('M12 production acceptance passed:',json.dumps(summary),flush=True)
