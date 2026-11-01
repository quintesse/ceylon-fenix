"""M10 baseline investigation, not M11 production acceptance. Run from repo root."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import uuid

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
assert Path.cwd().resolve() == ROOT
p = argparse.ArgumentParser()
p.add_argument('--jdk', type=Path, required=True)
args = p.parse_args()
out = ROOT/'build'/'investigation-011'/(datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print('Evidence:', out, flush=True)
records = []
def tool(name):
    return args.jdk/'bin'/(name+('.exe' if os.name == 'nt' else ''))
def run(name, cmd, expected=0, stdout=None, cwd=ROOT):
    cmd = [str(x) for x in cmd]
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, encoding='utf-8', timeout=180)
    (out/(name+'.stdout.txt')).write_text(r.stdout, encoding='utf-8')
    (out/(name+'.stderr.txt')).write_text(r.stderr, encoding='utf-8')
    records.append(dict(name=name, command=cmd, cwd=str(cwd), expected_exit=expected, observed_exit=r.returncode))
    (out/'commands.json').write_text(json.dumps(records, indent=2), encoding='utf-8')
    assert r.returncode == expected, (name, r.stdout[-3000:], r.stderr[-3000:])
    if stdout is not None:
        assert r.stdout == stdout, (name, r.stdout, stdout)
    print(name, r.returncode, flush=True)
    return r
run('revision', ['git','rev-parse','HEAD'])
run('status', ['git','status','--short'])
run('java-version', [tool('java'),'-version'])
legacy = ROOT.parent/'ceylon-eclipse'
pin = '060c4faecbcf0f334565832354683b4bb1d31e2c'
run('legacy-revision', ['git','-C',legacy,'rev-parse','HEAD'], stdout=pin+'\n')
# Acquisition/inspection only. No compiler or prototype command uses this path.
paths = ['language/src/ceylon/language/'+x+'.ceylon' for x in
         ['Collection','List','Enumerable','Ordinal','Resource','Usable','Obtainable','Destroyable','Singleton','emptyOrSingleton','impl/bases']]
paths += ['language/runtime/ceylon/language/String.java', 'language/LICENSE']
hashes = {}
for path in paths:
    blob = subprocess.run(['git','-C',str(legacy),'show',pin+':'+path],capture_output=True,check=True).stdout
    target = out/'pinned'/path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(blob)
    hashes[path] = hashlib.sha256(blob).hexdigest()
(out/'pinned-sha256.json').write_text(json.dumps(hashes, indent=2), encoding='utf-8')
lib = out/'compiler-lib'
shutil.copytree(ROOT/'cli/build/parser/lib',lib)
assert len(list(lib.glob('*.jar'))) == 5
(out/'compiler-sha256.json').write_text(json.dumps({x.name:hashlib.sha256(x.read_bytes()).hexdigest() for x in lib.glob('*.jar')},indent=2))
shutil.copy2(ROOT/'cli/compile.java',out/'compile.java')
cp = str(lib/'*')
classes = out/'probe-classes'
run('javac-probe',[tool('javac'),'--release','25','-proc:none','-cp',cp,'-d',classes,HERE/'ChainProbe.java'])
probe_cp = str(classes)+os.pathsep+cp
summary = {}
def probe(name, root, reverse=False):
    r = run('probe-'+name,[tool('java'),'-cp',probe_cp,'org.eclipse.ceylon.fenix.jvm.ChainProbe',root,'reverse' if reverse else 'forward'])
    summary[name] = [line for line in r.stdout.splitlines() if line.startswith(('PARSE=','SYNTAX_GATE=','SEMANTIC=','BACKEND=','IDENTITY_'))]
    (out/'summary.json').write_text(json.dumps(summary,indent=2),encoding='utf-8')
def cli(name, root, entry='run', reverse=False):
    target=out/('app-'+name)
    r=run('cli-'+name,[tool('java'),'-cp',cp,out/'compile.java','--source-root',root,'--entry',entry,'--out',target,*sorted(root.rglob('*.ceylon'),reverse=reverse)],1,'')
    assert ': error:' in r.stderr and 'Internal' not in r.stderr and not target.exists()
    assert not list(out.glob('.fenix-staging-*'))
candidate=out/'candidate'
shutil.copytree(HERE/'candidate',candidate)
for reverse in (False,True):
    name='candidate-'+('reverse' if reverse else 'forward')
    probe(name,candidate,reverse)
    cli(name,candidate,'app::run',reverse)
cases = {
    'empty-chain':'interface A {} interface B satisfies A {} class C() satisfies B {}',
    'formal-implementation':'interface A {shared formal Integer n;} interface B satisfies A {shared actual default Integer n=>2;} class C() satisfies B {}',
    'formal-method':'interface A {shared formal Integer f(Integer n);} interface B satisfies A {shared actual default Integer f(Integer n)=>n+1;} class C() satisfies B {}',
    'reabstract':'interface A {shared default Integer n=>1;} interface B satisfies A {shared actual formal Integer n;} class C() satisfies B {shared actual Integer n=>2;}',
    'multiple-parents':'interface A {shared Integer n=>1;} interface B {shared String s=>"b";} interface D satisfies A & B {} class C() satisfies D {}',
    'passive-diamond':'interface A {shared default Integer n=>1;} interface L satisfies A {} interface R satisfies A {} class C() satisfies L & R {}',
    'redundant-ancestor':'interface A {shared default Integer n=>1;} interface B satisfies A {} class C() satisfies B & A {}',
    'competing-refinements':'interface A {shared default Integer n=>1;} interface L satisfies A {shared actual default Integer n=>2;} interface R satisfies A {shared actual default Integer n=>3;} class C() satisfies L & R {}',
    'resolved-diamond':'interface A {shared default Integer n=>1;} interface L satisfies A {shared actual default Integer n=>2;} interface R satisfies A {shared actual default Integer n=>3;} class C() satisfies L & R {shared actual Integer n=>4;}',
    'covariant':'interface P {} class Q() satisfies P {} interface A {shared default P f()=>Q();} interface B satisfies A {shared actual Q f()=>Q();} class C() satisfies B {}',
    'optional-refinement':'interface A {shared default String? f()=>null;} interface B satisfies A {shared actual String f()=>"x";} class C() satisfies B {}',
    'block-getter':'interface A {shared default Integer n {return 1;}} interface B satisfies A {} class C() satisfies B {}',
    'reference-getter':'class P() {} interface A {shared default P p=>P();} interface B satisfies A {} class C() satisfies B {}',
    'generics':'class P() {} interface A<T> {shared formal T f();} class C() satisfies A<P> {shared actual P f()=>P();}',
    'initialization':'class C() {print("init"); shared Integer n=1;}',
    'unsupported-overridden':'interface A {shared default Integer n=>[1].size;} interface B satisfies A {shared actual Integer n=>2;} class C() satisfies B {}',
    'defaulted':'interface A {shared default Integer f(Integer n=1)=>n;} interface B satisfies A {} class C() satisfies B {}',
    'illegal-nondefault':'interface A {shared Integer n=>1;} interface B satisfies A {shared actual Integer n=>2;}',
    'illegal-reopen':'interface A {shared default Integer n=>1;} interface B satisfies A {shared actual Integer n=>2;} interface D satisfies B {shared actual default Integer n=>3;}',
    'missing-actual':'interface A {shared default Integer n=>1;} interface B satisfies A {shared Integer n=>2;}',
    'missing-formal':'interface A {shared formal Integer n;} interface B satisfies A {} class C() satisfies B {}',
    'wrong-type':'interface A {shared default Integer n=>1;} interface B satisfies A {shared actual String n=>"bad";}',
    'cycle':'interface A satisfies B {} interface B satisfies A {}',
}
for name,source in cases.items():
    root=out/'cases'/name
    root.mkdir(parents=True)
    (root/'case.ceylon').write_text(source+'\nshared void run(){}\n',encoding='utf-8')
    probe(name,root)
# Same-file use order and mixed source operands: no unsupported unused declaration may leak.
decl='interface A {shared default Integer n=>1;} interface B satisfies A {} class C() satisfies B {}'
use='void unused(){B b=C(); print(b.n);}'
for before in (True,False):
    name='use-'+('before' if before else 'after')
    root=out/'matrix'/name; root.mkdir(parents=True)
    (root/'case.ceylon').write_text((use+'\n'+decl if before else decl+'\n'+use)+'\nshared void run(){}\n',encoding='utf-8')
    probe(name,root); cli(name,root)
root=out/'matrix'/'mixed'; root.mkdir(parents=True)
for name,source in [('decl',decl),('use',use),('run','shared void run(){print("valid");}')]:
    (root/(name+'.ceylon')).write_text(source,encoding='utf-8')
for reverse in (False,True):
    name='mixed-'+str(reverse)
    probe(name,root,reverse); cli(name,root,reverse=reverse)
prototype=out/'prototype-classes'
run('javac-prototype',[tool('javac'),'--release','25','-proc:none','-d',prototype,HERE/'ChainPrototype.java'])
expected=(HERE/'candidate.expected.txt').read_text(encoding='utf-8')
runtime=out/'runtime'; runtime.mkdir()
run('prototype',[tool('java'),'-Duser.home='+str(runtime),'-cp',prototype,'ChainPrototype'],stdout=expected,cwd=runtime)
jar=out/'prototype.jar'
run('jar-prototype',[tool('jar'),'--create','--file',jar,'--main-class','ChainPrototype','-C',prototype,'.'])
run('prototype-jar',[tool('java'),'-jar',jar],stdout=expected,cwd=runtime)
run('javap-prototype',[tool('javap'),'-p','-c','-s','-cp',prototype,'ChainPrototype$Root','ChainPrototype$Child','ChainPrototype$Leaf','ChainPrototype$Special'])
run('jdeps-prototype',[tool('jdeps'),'--print-module-deps',jar],stdout='java.base\n')
# Narrow executed production regression: copied M10 application, unchanged compiler.
m10=out/'m10-source'; shutil.copytree(HERE.parent/'010-interface-properties/candidate',m10)
target=out/'m10-app'
run('m10-compile',[tool('java'),'-cp',cp,out/'compile.java','--source-root',m10,'--entry','app::run','--out',target,*sorted(m10.rglob('*.ceylon'))])
run('m10-execute',[tool('java'),'-cp',target/'classes','org.eclipse.ceylon.fenix.generated.Program'],stdout=(HERE.parent/'010-interface-properties/candidate.expected.txt').read_text(encoding='utf-8'),cwd=runtime)
print('PASS',len(records),'commands;',len(summary),'baseline batches; handwritten prototype is separate',flush=True)
