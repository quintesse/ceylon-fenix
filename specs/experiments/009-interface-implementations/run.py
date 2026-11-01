"""Investigation only: real frontend, unchanged backend, handwritten Java alternatives."""
import argparse, datetime, hashlib, json, os, pathlib, shutil, subprocess, uuid

ROOT = pathlib.Path(__file__).resolve().parents[3]
HERE = pathlib.Path(__file__).resolve().parent
assert pathlib.Path.cwd().resolve() == ROOT, "Run from ceylon-fenix"
p = argparse.ArgumentParser()
p.add_argument('--jdk', type=pathlib.Path, default=pathlib.Path(os.environ.get('JAVA_HOME', '.')))
a = p.parse_args()
suffix = '.exe' if os.name == 'nt' else ''
def tool(name):
    candidate = a.jdk / 'bin' / (name + suffix)
    return str(candidate.resolve()) if candidate.exists() else shutil.which(name)
out = ROOT / 'build' / 'investigation-009' / (datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
out.mkdir(parents=True)
records = []
def run(name, cmd, expected=0, stdout=None):
    r = subprocess.run([str(x) for x in cmd], cwd=ROOT, capture_output=True, text=True, encoding='utf-8')
    (out/(name+'.stdout.txt')).write_text(r.stdout, encoding='utf-8')
    (out/(name+'.stderr.txt')).write_text(r.stderr, encoding='utf-8')
    records.append(dict(name=name, command=[str(x) for x in cmd], expected_exit=expected, observed_exit=r.returncode))
    (out/'commands.json').write_text(json.dumps(records, indent=2), encoding='utf-8')
    assert r.returncode == expected, (name, r.returncode, r.stdout[-2000:], r.stderr[-2000:])
    if stdout is not None: assert r.stdout == stdout, (name, r.stdout, stdout)
    print(name, r.returncode, flush=True)
    return r

run('revision', ['git','rev-parse','HEAD'])
run('status', ['git','status','--porcelain=v1'])
run('java-version', [tool('java'),'-version'])
legacy = ROOT.parent/'ceylon-eclipse'
pinned = '060c4faecbcf0f334565832354683b4bb1d31e2c'
assert run('legacy-revision',['git','-C',legacy,'rev-parse','HEAD']).stdout.strip() == pinned
run('legacy-status',['git','-C',legacy,'status','--porcelain=v1'])
trace_paths = ['language/src/ceylon/language/'+n+'.ceylon' for n in
               ['Comparable','Comparison','Enumerable','Ordinal','Category','Collection','Iterable','Resource']]
trace_paths += ['language/runtime/ceylon/language/String.java',
                'compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ClassTransformer.java']
trace = {}
for name in trace_paths:
    data=(legacy/name).read_bytes()
    original=subprocess.run(['git','-C',str(legacy),'show',pinned+':'+name],capture_output=True,check=True).stdout
    # A Windows checkout may expand LF to CRLF. Record both hashes and compare normalized text.
    assert data.replace(b'\r\n',b'\n') == original.replace(b'\r\n',b'\n'), name
    trace[name] = dict(checkout_sha256=hashlib.sha256(data).hexdigest(),
                       pinned_git_blob_sha256=hashlib.sha256(original).hexdigest(),
                       normalized_equal=True)
(out/'legacy-source-hashes.json').write_text(json.dumps(trace,indent=2),encoding='utf-8')
lib = ROOT/'cli/build/parser/lib'
assert len(list(lib.glob('*.jar'))) == 5, 'Stage compiler first'
copied = out/'compiler-lib'; shutil.copytree(lib, copied)
(out/'jar-sha256.json').write_text(json.dumps({x.name:hashlib.sha256(x.read_bytes()).hexdigest() for x in copied.glob('*.jar')}, indent=2))
cp = str(copied/'*')
classes = out/'probe-classes';classes.mkdir()
run('javac-model', [tool('javac'),'--release','25','-proc:none','-cp',cp,'-d',classes,HERE/'ModelProbe.java',HERE/'AdmissionProbe.java'])
probe_cp = str(classes)+os.pathsep+cp
run('candidate', [tool('java'),'-cp',probe_cp,'ModelProbe',HERE/'candidate','true'])
run('candidate-reverse', [tool('java'),'-cp',probe_cp,'ModelProbe',HERE/'candidate','true','reverse'])

cases = {
 'flags': (True, 'interface I {shared formal String name; shared default String f()=>name; shared String get()=>this.f();} class C(shared actual String name) satisfies I {}'),
 'override': (True, 'interface I {shared default String f()=>"base";} class C() satisfies I {shared actual String f()=>"actual";} String test(I i)=>i.f();'),
 'chain': (True, 'interface I {shared default String f()=>"base";} interface J satisfies I {} class C() satisfies J {} String test(C c)=>c.f();'),
 'chain-refinement': (True, 'interface I {shared default String f()=>"base";} interface J satisfies I {shared actual default String f()=>"child";} class C() satisfies J {} String test(C c)=>c.f();'),
 'diamond': (True, 'interface I {shared default String f()=>"base";} interface L satisfies I {} interface R satisfies I {} class C() satisfies L & R {} String test(C c)=>c.f();'),
 'diamond-refinement': (True, 'interface I {shared default String f()=>"base";} interface L satisfies I {shared actual default String f()=>"left";} interface R satisfies I {} class C() satisfies L & R {} String test(C c)=>c.f();'),
 'diamond-conflict': (False, 'interface I {shared default String f()=>"base";} interface L satisfies I {shared actual default String f()=>"left";} interface R satisfies I {shared actual default String f()=>"right";} class C() satisfies L & R {}'),
 'diamond-resolved': (True, 'interface I {shared default String f()=>"base";} interface L satisfies I {shared actual default String f()=>"left";} interface R satisfies I {shared actual default String f()=>"right";} class C() satisfies L & R {shared actual String f()=>"class";}'),
 'unrelated-defaults': (False, 'interface L {shared default String f()=>"left";} interface R {shared default String f()=>"right";} class C() satisfies L & R {}'),
 'unrelated-actual': (False, 'interface L {shared default String f()=>"left";} interface R {shared default String f()=>"right";} class C() satisfies L & R {shared actual String f()=>"class";}'),
 'disjoint': (True, 'interface L {shared String f()=>"left";} interface R {shared String get()=>"right";} class C() satisfies L & R {}'),
 'computed': (True, 'interface I {shared formal Integer size; shared default Boolean empty=>size==0;} class C(shared actual Integer size) satisfies I {}'),
 'covariant': (True, 'interface P {} class Q() satisfies P {} interface I {shared default P get()=>Q();} class C() satisfies I {shared actual Q get()=>Q();}'),
 'nondefault-override': (False, 'interface I {shared String f()=>"base";} class C() satisfies I {shared actual String f()=>"actual";}'),
 'missing-formal': (False, 'interface I {shared formal String name; shared String f()=>name;} class C() satisfies I {}'),
 'wrong-type': (False, 'interface I {shared default String f()=>"base";} class C() satisfies I {shared actual Integer f()=>1;}'),
 'defaulted-argument': (True, 'interface I {shared default String f(String s="x")=>s;} class C() satisfies I {} void before(){C().f();}'),
}
for name,(ok,source) in cases.items():
    case=out/'cases'/name;case.mkdir(parents=True)
    (case/'case.ceylon').write_text(source+'\nshared void run(){}\n', encoding='utf-8')
    run('model-'+name,[tool('java'),'-cp',probe_cp,'ModelProbe',case,str(ok).lower()])

# Actual unchanged compiler: frontend success is not execution support.
sources=sorted((HERE/'candidate').rglob('*.ceylon'))
target=out/'candidate-app'
r=run('baseline-candidate',[tool('java'),'-cp',cp,ROOT/'cli/compile.java','--source-root',HERE/'candidate','--out',target,'--entry','app::run',*sources],1)
assert not target.exists() and ': error:' in r.stderr

for name in ['flags','chain','computed','covariant','defaulted-argument']:
    case=out/'cases'/name/'case.ceylon'
    for order in ['before','after']:
        original=case.read_text(encoding='utf-8')
        call={'flags':'C("name").get();','chain':'C().f();','computed':'print(C(0).empty);',
              'covariant':'C().get();','defaulted-argument':'C().f(); C().f("explicit");'}[name]
        use='void unused(){'+call+'}\nshared void run(){}\n'
        declarations=original.replace('shared void run(){}','')
        source=declarations+use if order=='after' else use+declarations
        path=out/(name+'-'+order+'.ceylon');path.write_text(source,encoding='utf-8')
        target=out/(name+'-'+order+'-app')
        r=run('baseline-'+name+'-'+order,[tool('java'),'-cp',cp,ROOT/'cli/compile.java','--out',target,'--entry','run',path],1)
        assert not target.exists() and ': error:' in r.stderr and not r.stdout

run('api-admission',[tool('java'),'-cp',probe_cp,'org.eclipse.ceylon.fenix.jvm.AdmissionProbe',out])

run('javac-semantics',[tool('javac'),'--release','25','-proc:none','-d',classes,HERE/'JavaSemantics.java'])
run('java-semantics',[tool('java'),'-cp',classes,'JavaSemantics'],stdout='left\nclass\ntrue\n')
bridge=run('javap-bridge',[tool('javap'),'-classpath',classes,'-p','-s','JavaSemantics$Covariant'])
assert 'JavaSemantics$Child get()' in bridge.stdout and 'JavaSemantics$Parent get()' in bridge.stdout

java_classes=out/'java-classes';java_classes.mkdir()
run('javac-alternatives',[tool('javac'),'--release','25','-proc:none','-d',java_classes,HERE/'LoweringPrototype.java'])
expected=(HERE/'candidate.expected.txt').read_text(encoding='utf-8')
for mode in ['defaults','helpers']:
    run('java-'+mode,[tool('java'),'-cp',java_classes,'LoweringPrototype',mode],stdout=expected)
jar=out/'alternatives.jar'
run('jar',[tool('jar'),'--create','--file',jar,'--main-class','LoweringPrototype','-C',java_classes,'.'])
for mode in ['defaults','helpers']:
    run('jar-'+mode,[tool('java'),'-jar',jar,mode],stdout=expected)
print('PASS',len(records),'logged commands plus',len(trace_paths),'Git blob comparisons; evidence:',out,flush=True)
