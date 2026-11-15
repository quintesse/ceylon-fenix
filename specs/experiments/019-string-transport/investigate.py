"""Planning evidence only. Never edits/stages production classes or library bytes.

Run from the Fenix root after :cli:prepareCompiler. --prototype compiles a
disposable ScalarLowering overlay; successes with it are NOT production support.
"""
import argparse
import difflib
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time
from zipfile import ZipFile

p = argparse.ArgumentParser()
p.add_argument('--jdk', type=Path, default=Path(os.environ['JAVA_HOME']))
p.add_argument('--prototype', action='store_true')
a = p.parse_args()
root = Path(__file__).resolve().parents[3]
assert Path.cwd().resolve() == root
fixture = Path(__file__).resolve().parent
parent = root / 'build/investigation-019'
parent.mkdir(parents=True, exist_ok=True)
work = Path(tempfile.mkdtemp(dir=parent))
print(work, flush=True)
jdk = a.jdk.resolve() / 'bin'
env = os.environ.copy()
for key in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS'):
    env.pop(key, None)
home = work / 'home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
lib = work / 'lib'
shutil.copytree(root / 'cli/build/parser/lib', lib)
for name in ('compile.java', 'typecheck.java'):
    shutil.copyfile(root / 'cli' / name, work / name)
log = []
observations = []
main = 'org.eclipse.ceylon.fenix.generated.Program'


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def run(tool, args, expected):
    argv = [str(jdk / tool), *map(str, args)]
    start = time.monotonic()
    r = subprocess.run(argv, cwd=work, env=env, capture_output=True, text=True, timeout=90)
    log.append(dict(argv=argv, seconds=round(time.monotonic() - start, 3),
                    exit=r.returncode, stdout=r.stdout, stderr=r.stderr))
    (work / 'commands.json').write_text(json.dumps(log, indent=2) + '\n')
    assert r.returncode == expected, log[-1]
    return r


run('java', ['-version'], 0)
pins = {}
with ZipFile(next(lib.glob('typechecker-*.jar'))) as archive:
    for name in ('not', 'and', 'or', 'functions', 'Finished', 'Iterator'):
        path = 'org/eclipse/ceylon/fenix/bootstrap/ceylon/language/' + name + '.ceylon'
        data = archive.read(path)
        assert data == (root / 'typechecker/src/main/resources' / path).read_bytes()
        pins[name] = hashlib.sha256(data).hexdigest()

canonical = (fixture / 'candidate/app/run.ceylon').read_text()
oracle = (fixture / 'candidate.expected.txt').read_text()
cases = [
    ('canonical', canonical, oracle),
    ('identity', 'class Label(shared String text){}shared void run(){print(identity<Label>(Label("x")).text);}', None),
    ('body-control', 'class Label(shared String text){}T carry<T>(T x)=>x;'
     'shared void run(){print(carry<Label>(Label("x")).text);}', 'x\n'),
    ('finished', 'shared void run(){print(finished.string);}', None),
    ('iterator', 'class Once<T>(T x) satisfies Iterator<T>{variable Boolean done=false;'
     'shared actual T|Finished next(){if(done){return finished;}done=true;return x;}}shared void run(){}', None),
    ('transport', 'T carry<T>(T x)=>x;class Box<T>(shared T item){}'
     'shared void run(){print(carry<String>("text"));print(Box<String>("stored").item);}', 'text\nstored\n'),
    ('dispatch', (fixture / 'transport/app/run.ceylon').read_text(), 'stored\ndispatch\ndispatch\n'),
    ('nested', 'T apply<T>(T(T) f,T x)=>f(x);T again<T>(T(T) f,T x)=>apply<T>(f,x);'
     'T()(T) lift<T>(T(T) f)=>(T x)=>()=>f(x);String echo(String s)=>s;'
     'shared void run(){print(again<String>(echo,"forward"));print(lift<String>(echo)("nested")());}',
     'forward\nnested\n'),
    ('optional', 'Boolean p(String? x)=>true;shared void run(){print(not<String?>(p)(null));}', None),
    ('integer', 'Boolean p(Integer x)=>true;shared void run(){print(not<Integer>(p)(1));}', None),
    ('opaque', 'T carry<T>(T x){print(x);return x;}shared void run(){carry<String>("x");}', None),
    ('projection', 'class Box<T>(T x){}Boolean wide(Box<out String> x)=>true;'
     'Boolean use<T>(Boolean(Box<T>) f,Box<T> x)=>f(x);'
     'shared void run(){print(use<String>(wide,Box<String>("x")));}', None),
]
control = fixture.parent / '018-original-and-or'
cases.append(('m18-control', (control / 'candidate/app/run.ceylon').read_text(),
              (control / 'candidate.expected.txt').read_text()))


def compile_case(name, source, expected, prototype=False, dependency=None):
    folder = work / name
    file = folder / 'app/run.ceylon'
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(source, encoding='utf-8')
    inputs = ['--source-root', folder, file]
    if dependency is not None:
        inputs += ['--java-dependency', dependency]
    cp = os.pathsep.join([str(work / 'overlay'), str(lib / '*')]) if prototype else str(lib / '*')
    java = ['-Duser.home=' + str(home), '-cp', cp]
    run('java', [*java, 'typecheck.java', *inputs], 0)
    out = work / (name + '-out' + ('-prototype' if prototype else ''))
    result = run('java', [*java, 'compile.java', '--entry', 'app::run', '--out', out, *inputs],
                 0 if expected is not None else 1)
    observations.append(dict(case=name, route='prototype' if prototype else 'production',
                             frontend=0, compile=result.returncode, diagnostics=result.stderr))
    if expected is None:
        assert not out.exists() and not result.stdout and ': error:' in result.stderr
        return
    jar = out / 'app.jar'
    run('jar', ['--create', '--file', jar, '--main-class', main, '-C', out / 'classes', '.'], 0)
    launchcp = os.pathsep.join(map(str, [out / 'classes', dependency])) if dependency else out / 'classes'
    launches = [['-cp', launchcp, main]] if dependency else [['-cp', launchcp, main], ['-jar', jar]]
    for launch in launches:
        result = run('java', ['-Duser.home=' + str(home), *launch], 0)
        assert result.stdout == expected and not result.stderr, log[-1]
    if dependency is None:
        assert run('jdeps', ['--print-module-deps', jar], 0).stdout.strip() == 'java.base'
    if name in ('canonical', 'm18-control'):
        maps = (out / 'source-map.tsv').read_text()
        for op, line in [('and', 19), ('or', 19)] + ([('not', 17)] if name == 'canonical' else []):
            assert f'bootstrap/ceylon/language/{op}.ceylon\t{line}\t' in maps
        javafiles = list(out.rglob('Program.java'))
        assert len(javafiles) == 1
        if prototype:
            assert '((java.lang.String)(' in javafiles[0].read_text()
    if prototype and name == 'canonical':
        binaries = sorted(out.joinpath('classes').rglob('*.class'))
        names = [str(b.relative_to(out / 'classes').with_suffix('')).replace(os.sep, '.') for b in binaries]
        bytecode = run('javap', ['-classpath', out / 'classes', '-p', '-c', '-l', *names], 0)
        (out / 'javap.txt').write_text(bytecode.stdout)


for name, source, expected in cases:
    compile_case(name, source, expected if name in ('m18-control', 'body-control') else None)

if a.prototype:
    original = root / 'jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java'
    before = original.read_text()
    after = before
    replacements = [
        ('if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter) return;',
         'if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter\n'
         '                || declaration == unit.getStringDeclaration()) return;'),
        ('value.type() instanceof Variable || value.type() instanceof Reference)) return;',
         'value.type() instanceof Variable || value.type() instanceof Reference || value.type() == Kind.STRING)) return;'),
        ('&& target instanceof Reference)\n            return make(target, "cast"',
         '&& (target instanceof Reference || target == Kind.STRING))\n            return make(target, "cast"'),
        ('rawKind == Kind.ERASED && signature.result().carrier() instanceof Reference)',
         'rawKind == Kind.ERASED && (signature.result().carrier() instanceof Reference || signature.result().carrier() == Kind.STRING))'),
    ]
    for old, new in replacements:
        assert after.count(old) == 1, old
        after = after.replace(old, new)
    probe = work / 'prototype-src/ScalarLowering.java'
    probe.parent.mkdir()
    probe.write_text(after, encoding='utf-8')
    (work / 'prototype.diff').write_text(''.join(difflib.unified_diff(before.splitlines(True),
        after.splitlines(True), fromfile='baseline/ScalarLowering.java', tofile='disposable/ScalarLowering.java')))
    run('javac', ['--release', '25', '-proc:none', '-sourcepath', home, '--module-path', home,
                  '-cp', lib / '*', '-d', work / 'overlay', probe], 0)
    for name, source, expected in cases:
        if name not in ('m18-control', 'body-control'):
            compile_case(name, source, expected, prototype=True)
    # Existing unchecked-Java-text boundary must survive the new erased channel.
    helper = work / 'helper/src/demo/Text.java'
    helper.parent.mkdir(parents=True)
    helper.write_text('package demo; public final class Text {'
                     'public static String read(boolean present){System.out.println("read");'
                     'return present ? "value" : null;} }')
    dep = work / 'helper/classes'
    run('javac', ['--release', '25', '-proc:none', '-cp', home, '-sourcepath', home,
                  '-d', dep, helper], 0)
    prefix = 'import demo {Text} T carry<T>(T x)=>x;'
    compile_case('unchecked', prefix + 'shared void run(){print(carry<String>(Text.read(true)));}',
                 None, prototype=True, dependency=dep)
    compile_case('narrowed', prefix + 'shared void run(){if(exists s=Text.read(true)){print(carry<String>(s));}'
                 'if(exists s=Text.read(false)){print(carry<String>(s));}else{print("absent");}}',
                 'read\nvalue\nread\nabsent\n', prototype=True, dependency=dep)
    assert original.read_text() == before

summary = dict(baseline=subprocess.run(['git', 'rev-parse', 'HEAD'], cwd=root,
    capture_output=True, text=True, check=True).stdout.strip(),
    commands=len(log), seconds=round(sum(r['seconds'] for r in log), 3),
    compiler_jars={x.name: digest(x) for x in sorted(lib.glob('*.jar'))}, pins=pins,
    fixture_sha256=digest(fixture / 'candidate/app/run.ceylon'),
    oracle_sha256=digest(fixture / 'candidate.expected.txt'), observations=observations,
    prototype=a.prototype)
(work / 'summary.json').write_text(json.dumps(summary, indent=2) + '\n')
print(json.dumps(dict(commands=summary['commands'], seconds=summary['seconds'], evidence=str(work)), indent=2))
