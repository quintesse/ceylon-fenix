"""M17 complete production acceptance. Sequential commands, isolated copied compiler, fresh evidence."""
import argparse, datetime, hashlib, json, os, re, shutil, subprocess, time, uuid, zipfile
from pathlib import Path

p=argparse.ArgumentParser();p.add_argument('--m19-contract',action='store_true',help='Approved String successes and adjacent M19 rejections');p.add_argument('--jdk',required=True,type=Path)
p.add_argument('--smoke',action='store_true',help='Incomplete checkpoint: canonical CLI/API proof only')
p.add_argument('--preflight',action='store_true',help='Incomplete checkpoint: canonical and complete API rejection matrix, no external matrices')
p.add_argument('--m18-contract',action='store_true',help='Approved M18 migration of four reference-valid partial applications')
a=p.parse_args();root=Path.cwd();fixture=root/'specs/experiments/017-original-not'
evidence=root/'build/acceptance-original-not'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8]);evidence.mkdir(parents=True)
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
    assert r.returncode==expected,row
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
shutil.copytree(fixture/'candidate',evidence/'candidate');candidate=evidence/'candidate';oracle=(fixture/'candidate.expected.txt').read_text()
assert oracle=='select\nready\nfirst\nfalse\nsecond\ntrue\n'
shutil.copy2(fixture/'ProductionProof.java',evidence/'ProductionProof.java');shutil.copy2(fixture/'production.py',evidence/'production.py')
initial=[* (dist/'lib').glob('*.jar'),dist/'compile.java',*candidate.rglob('*.ceylon'),fixture/'candidate.expected.txt',evidence/'ProductionProof.java',evidence/'production.py']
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
    folder=evidence/name;(folder/'app').mkdir(parents=True);(folder/'app/run.ceylon').write_text(source)
    out=evidence/(name+'-out');compile_dir(folder,out,dependencies=dependencies);execute(out,expected,dependencies);return out
def inspect(out,name):
    source=(out/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text()
    lines=source.splitlines();smap=(out/'source-map.tsv').read_text()
    anchors=[int(row.split('\t')[0]) for row in smap.splitlines() if row.endswith('\t'+origin+'\t17\t13')]
    assert len(anchors)==1,(anchors,smap)
    line=anchors[0];assert '$invoke(' in lines[line-1] and '!' in lines[line-1],lines[line-1]
    stage=re.findall(r'private static final class (\$closure\d+)', '\n'.join(lines[:line]))[-1]
    construction=source.index('new '+stage+'(')
    factory=re.findall(r'private static [\w.$]+ (\$b\d+)\(',source[:construction])[-1]
    caller_lines=[i+1 for i,text in enumerate(lines) if factory+'(' in text and not text.startswith('private static ')]
    assert len(caller_lines)==1 and source.count('new '+stage+'(')==1,(factory,caller_lines)
    assert any(row.startswith(str(caller_lines[0])+'\t') and origin not in row for row in smap.splitlines()),smap
    if name=='canonical':assert any(row.startswith(str(caller_lines[0])+'\t') and row.endswith('\t14\t22') for row in smap.splitlines()),smap
    code=tool('javap','-p','-c','-l','-classpath',out/'classes',main+'$'+stage).stdout
    assert 'invokeinterface' in code and '$invoke:(Ljava/lang/Object;)Z' in code and 'ifne' in code and f'line {line}:' in code,code
    assert 'private final' in code and '$invoke(java.lang.Object)' in code,code
    binaries=sorted(x.stem for x in (out/'classes').rglob('*.class'))
    physical=tool('javap','-p','-c','-l','-classpath',out/'classes',*[main+x[len('Program'):] for x in binaries]).stdout
    assert 'Method '+factory+':' in physical and 'class '+main.replace('.','/')+'$'+stage in physical,physical
    assert 'TypeDescriptor' not in physical and 'ceylon/language/' not in physical
    inventory={str(x.relative_to(out)):hashlib.sha256(x.read_bytes()).hexdigest() for x in out.rglob('*') if x.is_file()}
    proof=dict(factory=factory,caller_java_lines=caller_lines,stage=stage,java_line=line,source=origin,source_line=17,source_column=13,binaries=binaries,sha256=inventory)
    (evidence/(name+'-inventory.json')).write_text(json.dumps(proof,indent=2));(evidence/(name+'-bytecode.txt')).write_text(physical)
    return proof
out=evidence/'canonical';compile_dir(candidate,out);execute(out,oracle);proof=inspect(out,'canonical')
assert len(proof['binaries'])==8,proof
jar=evidence/'canonical.jar';tool('jar','--create','--file',jar,'--main-class',main,'-C',out/'classes','.')
r=tool('java','-jar',jar);assert r.stdout==oracle and not r.stderr
assert tool('jdeps','--print-module-deps',jar).stdout=='java.base\n'
assert tool('jdeps','--print-module-deps',out/'classes').stdout=='java.base\n'
empty=evidence/'empty';empty.mkdir()
dep=evidence/'throw-helper';src=dep/'src/demo/Fail.java';src.parent.mkdir(parents=True)
src.write_text('package demo;public final class Fail{public static long number(){System.out.println("throw");throw new IllegalStateException("m17-boom");}}')
tool('javac','--release','25','-proc:none','-cp',empty,'-sourcepath',empty,'--module-path',empty,'-d',dep/'classes',src)
throw=evidence/'throw';(throw/'app').mkdir(parents=True)
(throw/'app/run.ceylon').write_text('import demo {Fail} class Sample(){}Boolean predicate(Sample s){Fail.number();return true;}Boolean(Sample) select(){print("select");return predicate;}shared void run(){value f=not(select());print("ready");print(f(Sample()));print("LATER");}')
thrown=evidence/'throw-out';compile_dir(throw,thrown,dependencies=[dep/'classes']);trace=execute(thrown,'select\nready\nthrow\n',[dep/'classes'],exit=1)
tp=inspect(thrown,'throw');assert f"Program${tp['stage']}.$invoke(Program.java:{tp['java_line']})" in trace.stderr and 'm17-boom' in trace.stderr,trace
# Negative cases include semantically valid calls beyond M16's reference-only domain.
base='class Sample(){}Boolean yes(Sample x)=>true;'
negatives={
 'integer':('typed','Boolean p(Integer x)=>true;void unused(){not<Integer>(p)(1);}'),
 'boolean':('typed','Boolean p(Boolean x)=>true;void unused(){not<Boolean>(p)(true);}'),
 'string':('typed','Boolean p(String x)=>true;void unused(){not<String>(p)("x");}'),
 'nullable-string':('typed','Boolean p(String? x)=>true;void unused(){not<String?>(p)(null);}'),
 'nullable-reference':('typed','class X(){}Boolean p(X? x)=>true;void unused(){not<X?>(p)(null);}'),
 'projected':('typed','class X(){}class Box<T>(T x){}Boolean p(Box<out X> x)=>true;void unused(){not<Box<X>>(p);}'),
 'generic-function-value':('typed',base+'void unused(){value f=not<Sample>;}'),
 'and':('typed',base+'void unused(){and<Sample>(yes,yes);}'),
 'or':('typed',base+'void unused(){or<Sample>(yes,yes);}'),
 'unrelated':('typed','void unused(){identity<String>("x");}'),
 'user-doc':('typed','"doc" Boolean local()=>true;'),
 'user-tagged':('typed','tagged("Functions") Boolean local()=>true;'),
 'user-since':('typed','since("1.1.0") Boolean local()=>true;'),
 'parameter-doc':('typed','Boolean local("doc" Boolean p)=>p;'),
 'parameter-modifier':('typed','Boolean local(variable Boolean p)=>p;'),
 'wrong-arity':('semantic',base+'void unused(){not<Sample>();}'),
 'wrong-callback-argument':('semantic',base+'class Other(){}Boolean p(Other x)=>true;void unused(){not<Sample>(p);}'),
 'wrong-callback-result':('semantic',base+'Integer p(Sample x)=>1;void unused(){not<Sample>(p);}'),
 'wrong-stage-argument':('semantic',base+'void unused(){not<Sample>(yes)(1);}'),
 'wrong-result':('semantic',base+'void unused(){String result=not<Sample>(yes)(Sample());}'),
}
for name,(boundary,source) in list(negatives.items()):
    if 'void unused(){' in source and boundary=='typed':negatives[name+'-untaken']=(boundary,source.replace('void unused(){','void unused(){if(false){',1)+'}')
migrated={}
if a.m18_contract:
    for name in ('and','or','and-untaken','or-untaken'):
        migrated[name]=negatives.pop(name)
        op=name.split('-')[0]
        text='Boolean yes(Integer x)=>true;void unused(){'+op+'<Integer>(yes,yes);}'
        if name.endswith('-untaken'):text=text.replace('void unused(){','void unused(){if(false){')+'}'
        negatives[name+'-integer']=('typed',text)
if a.smoke:negatives={};migrated={}
if a.m19_contract and not a.smoke:
    import sys
    sys.path.insert(0,str(root/'specs/experiments/019-string-transport'))
    from migration import migrate
    mapped=[]
    for id in ('string','string-untaken'):
        old=negatives.pop(id)
        source=old[1] if isinstance(old,tuple) else old
        replacement='import demo {Text} '+source.replace('not<String>(p)("x")','not<String>(p)(Text.read())')
        mapped.append((id,source,replacement))
    migrate(root,evidence,dist,tool,'m17',mapped)
negroot=evidence/'negatives';negroot.mkdir()
for name,(_,source) in negatives.items():(negroot/(name+'.ceylon')).write_text(source)
(evidence/'migrated-cases.tsv').write_text(''.join(name+'\t'+source+'\n' for name,(_,source) in migrated.items()))
(evidence/'negative-cases.tsv').write_text(''.join(name+'\t'+boundary+'\n' for name,(boundary,_) in negatives.items()))
classes=evidence/'proof-classes';jars=sorted((dist/'lib').glob('*.jar'))
tool('javac','--release','25','-proc:none','-cp',os.pathsep.join(map(str,jars)),'-sourcepath',empty,'--module-path',empty,'-d',classes,evidence/'ProductionProof.java')
tool('java','-cp',os.pathsep.join(map(str,[classes,*jars])),'org.eclipse.ceylon.fenix.jvm.ProductionProof',evidence,timeout=600)
for i in range(2):
    api=evidence/f'api-canonical-{i}';execute(api,oracle)
    api_jar=evidence/f'api-canonical-{i}.jar';tool('jar','--create','--file',api_jar,'--main-class',main,'-C',api/'classes','.')
    r=tool('java','-jar',api_jar);assert r.stdout==oracle and not r.stderr
execute(evidence/'api-forged','true\nfalse\n')
if a.smoke or a.preflight:
    print('PASS incomplete M17 checkpoint smoke',flush=True);raise SystemExit(0)
# Alias, inference, two concrete actuals, callback identity/count, deferred body and independent captures.
program('alias','import ceylon.language {invert=not} '+base+'shared void run(){print(invert(yes)(Sample()));}','false\n')
program('identity-count','''class Sample(shared Boolean accepted){variable Integer n=0;shared void touch(){n=n+1;}shared Integer count=>n;}class Other(){}
class Counter(){variable Integer factories=0;variable Integer calls=0;
shared Boolean(Sample) select(Sample expected){factories=factories+1;return (Sample actual){calls=calls+1;actual.touch();print(expected.count);return actual.accepted;};}
shared Integer selected=>factories;shared Integer applied=>calls;}
Boolean other(Other x)=>false;
shared void run(){value counter=Counter();value x=Sample(true);value y=Sample(false);value first=not(counter.select(x));value second=not(counter.select(y));
print(counter.selected);print(counter.applied);print(first(x));print(first(x));print(second(y));print(counter.applied);print(not<Other>(other)(Other()));}''',
        '2\n0\n1\nfalse\n2\nfalse\n1\ntrue\n3\ntrue\n')
# Exactly one original body for distinct admitted instantiations.
multi=(evidence/'identity-count-out/source-map.tsv').read_text();assert multi.count('\t'+origin+'\t17\t13')==1,multi
program('homonym',base+'Boolean not<in Value>(Boolean(Value) p)(Value val)=>p(val);shared void run(){print(not<Sample>(yes)(Sample()));}','true\n')
program('mixed','import ceylon.language {invert=not} '+base+'Boolean not<in Value>(Boolean(Value) p)(Value val)=>p(val);shared void run(){print(not(yes)(Sample()));print(invert(yes)(Sample()));}','true\nfalse\n')
no=program('no-use','shared void run(){print(true);}','true\n');assert origin not in (no/'source-map.tsv').read_text()
imp=program('import-only','import ceylon.language {invert=not} shared void run(){print(true);}','true\n');assert '\t'+origin+'\t17\t13' in (imp/'source-map.tsv').read_text()
for pkg in ('ceylon/language','ceylon/language/forged'):
    folder=evidence/('reserved-'+pkg.replace('/','-'));(folder/pkg).mkdir(parents=True);(folder/pkg/'run.ceylon').write_text('shared void run(){}')
    r=compile_dir(folder,folder.with_name(folder.name+'-out'),expected=2);assert 'Reserved bootstrap package' in r.stderr,r
# A complete byte-identical ordinary user copy keeps ordinary documentation admission.
copy=evidence/'user-copy';(copy/'user').mkdir(parents=True);(copy/'app').mkdir();(copy/'user/not.ceylon').write_bytes(raw)
(copy/'app/run.ceylon').write_text('import user {invert=not} '+base+'shared void run(){print(invert(yes)(Sample()));}')
r=compile_dir(copy,evidence/'user-copy-out',expected=1);assert 'AnonymousAnnotation' in r.stderr,r
# Same path on an explicit dependency is neither parsed nor substituted for the compiler resource.
dep_resource=dep/'classes'/origin;dep_resource.parent.mkdir(parents=True);dep_resource.write_bytes(b'not compiler source')
resourcejar=evidence/'resource-dependency.jar';tool('jar','--create','--file',resourcejar,'-C',dep/'classes','.')
for dependency in (dep/'classes',resourcejar):
    out=evidence/('dependency-'+dependency.name);compile_dir(candidate,out,dependencies=[dependency]);execute(out,oracle);inspect(out,'dependency-'+dependency.name)
# Corrupt compiler copies fail closed before lowering, even with a colliding dependency resource.
for mode in ('doc','body','missing'):
    lib=evidence/('corrupt-'+mode);shutil.copytree(dist/'lib',lib)
    target=lib/tc.name;original=target.read_bytes()
    temp=target.with_suffix('.tmp')
    with zipfile.ZipFile(target) as source,zipfile.ZipFile(temp,'w') as dest:
        for item in source.infolist():
            data=source.read(item.filename)
            if item.filename==origin:
                if mode=='missing':continue
                data=data.replace(b'Returns',b'returns',1) if mode=='doc' else data.replace(b'!p(val)',b' p(val)',1)
                assert data!=raw and len(data)==len(raw)
            dest.writestr(item,data)
    temp.replace(target)
    r=compile_dir(candidate,evidence/('corrupt-out-'+mode),dependencies=[resourcejar],expected=3,lib=str(lib/'*'))
    assert 'BootstrapException' in r.stderr and 'Cannot initialize bundled language' in r.stderr,r
    assert not list(evidence.glob('.fenix-staging-*'))
for name,(_,source) in migrated.items():
    folder=evidence/('cli-migrated-'+name);(folder/'app').mkdir(parents=True)
    (folder/'app/a.ceylon').write_text(source)
    (folder/'app/z.ceylon').write_text('class Good(){}Boolean ok(Good x)=>true;shared void run(){print(not<Good>(ok)(Good()));}')
    output=evidence/('cli-migrated-out-'+name);compile_dir(folder,output,reverse=True);execute(output,'false\n')
    op=name.split('-')[0]
    smap=(output/'source-map.tsv').read_text();assert '/'+op+'.ceylon\t19\t' in smap
    generated=(output/'src/org/eclipse/ceylon/fenix/generated/Program.java').read_text().splitlines()
    anchor=next(row for row in smap.splitlines() if '/'+op+'.ceylon\t19\t12' in row)
    body=generated[int(anchor.split('\t')[0])-1];assert body.count('$invoke(')==2 and ('&&' if op=='and' else '||') in body
for name,(_,bad) in negatives.items():
    folder=evidence/('cli-negative-'+name);(folder/'app').mkdir(parents=True)
    (folder/'app/a.ceylon').write_text(bad)
    (folder/'app/z.ceylon').write_text('class Good(){}Boolean ok(Good x)=>true;shared void run(){print(not<Good>(ok)(Good()));}')
    compile_dir(folder,evidence/('cli-rejected-'+name),expected=1,reverse=True)
# Physical filename, package and declaration-order permutations with a genuine call.
for order in range(4):
    folder=evidence/f'layout-{order}';pkg='alpha' if order%2 else 'zeta';(folder/pkg).mkdir(parents=True)
    text=(candidate/'app/run.ceylon').read_text();entry=text.index('shared void run()')
    if order>=2:text=text[entry:]+'\n'+text[:entry]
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
summary=dict(m19_contract=a.m19_contract,m19_ledger='m19-migrations/ledger.json' if a.m19_contract else None,m18_contract=a.m18_contract,migrated_api_batches=6*len(migrated),migrated_cli_batches=len(migrated),result='PASS',commands=len(records),seconds=time.monotonic()-started,negative_families=len(negatives),api_batches=6*len(negatives),original_files=1,original_bodies=1,source=origin,sha256=pin,domain='M16 non-null source references',adaptations=0)
(evidence/'summary.json').write_text(json.dumps(summary,indent=2));print(json.dumps(summary),flush=True)
