"""M18 complete production acceptance. Sequential commands, isolated copied compiler, fresh evidence."""
import argparse, datetime, hashlib, json, os, re, shutil, subprocess, time, uuid, zipfile
from pathlib import Path
from copy import copy as clone_zip_info

p=argparse.ArgumentParser();p.add_argument('--m19-contract',action='store_true',help='Approved String successes and adjacent M19 rejections');p.add_argument('--jdk',required=True,type=Path)
p.add_argument('--smoke',action='store_true',help='Incomplete checkpoint: canonical CLI/API proof only')
p.add_argument('--preflight',action='store_true',help='Incomplete checkpoint: canonical and complete API rejection matrix, no external matrices')
p.add_argument('--execution-only',action='store_true',help='Incomplete checkpoint: skip rejection matrix, retain runtime/artifact cases')
a=p.parse_args();root=Path.cwd();fixture=root/'specs/experiments/018-original-and-or'
evidence=root/'build/acceptance-original-and-or'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8]);evidence.mkdir(parents=True)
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
assert len(oracle.splitlines())==26 and oracle.endswith('\n')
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
    binaries=sorted(x.stem for x in (out/'classes').rglob('*.class'))
    physical=tool('javap','-p','-c','-l','-classpath',out/'classes',*[main+x[len('Program'):] for x in binaries]).stdout
    for proof in proofs.values():assert 'Method '+proof['factory']+':' in physical
    assert 'TypeDescriptor' not in physical and 'ceylon/language/' not in physical
    inventory={str(x.relative_to(out)):hashlib.sha256(x.read_bytes()).hexdigest() for x in out.rglob('*') if x.is_file()}
    result=dict(predicates=proofs,binaries=binaries,sha256=inventory)
    (evidence/(name+'-inventory.json')).write_text(json.dumps(result,indent=2));(evidence/(name+'-bytecode.txt')).write_text(physical)
    return result
out=evidence/'canonical';compile_dir(candidate,out);execute(out,oracle);proof=inspect(out,'canonical')
assert len(proof['predicates'])==2
jar=evidence/'canonical.jar';tool('jar','--create','--file',jar,'--main-class',main,'-C',out/'classes','.')
r=tool('java','-jar',jar);assert r.stdout==oracle and not r.stderr
assert tool('jdeps','--print-module-deps',jar).stdout=='java.base\n'
assert tool('jdeps','--print-module-deps',out/'classes').stdout=='java.base\n'
empty=evidence/'empty';empty.mkdir()
dep=evidence/'throw-helper';src=dep/'src/demo/Fail.java';src.parent.mkdir(parents=True)
src.write_text('package demo;public final class Fail{public static long number(){System.out.println("throw");throw new IllegalStateException("m17-boom");}}')
tool('javac','--release','25','-proc:none','-cp',empty,'-sourcepath',empty,'--module-path',empty,'-d',dep/'classes',src)
# Both callback slots: frontend failures and frontend-valid backend domain/exactness failures.
base='class Sample(){}Boolean yes(Sample x)=>true;'
negatives={}
for op in ('and','or'):
    for actual,decl,arg in [('Integer','', '1'),('Boolean','', 'true'),('String','', '"x"'),('Sample?','class Sample(){}','null')]:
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
if a.smoke or a.execution_only:negatives={}
if a.m19_contract and not (a.smoke or a.execution_only):
    import sys
    sys.path.insert(0,str(root/'specs/experiments/019-string-transport'))
    from migration import migrate
    mapped=[]
    for id in ('and-domain-String','or-domain-String','and-domain-String-untaken','or-domain-String-untaken'):
        old=negatives.pop(id)
        source=old[1] if isinstance(old,tuple) else old
        replacement='class Box<T>(T x){} '+source.replace('String','Box<Integer>').replace('("x")','(Box<Integer>(1))')
        mapped.append((id,source,replacement))
    migrate(root,evidence,dist,tool,'m18',mapped)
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
if a.smoke or a.preflight:
    print('PASS incomplete M18 checkpoint smoke',flush=True);raise SystemExit(0)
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
summary=dict(m19_contract=a.m19_contract,m19_ledger='m19-migrations/ledger.json' if a.m19_contract else None,result='PASS incomplete execution checkpoint' if a.execution_only else 'PASS',commands=len(records),seconds=time.monotonic()-started,negative_families=len(negatives),api_batches=6*len(negatives),original_files=2,original_bodies=2,pins=pins,baseline_not_separate=True,domain='M16 non-null source references',adaptations=0)
(evidence/('execution-checkpoint.json' if a.execution_only else 'summary.json')).write_text(json.dumps(summary,indent=2));print(json.dumps(summary),flush=True)
