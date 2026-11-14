"""Focused planning probes for aae397f. Run from the Fenix root after offline staging."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time
from zipfile import ZipFile


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


root = Path.cwd()
fixture = Path(__file__).resolve().parent
parent = root / 'build/investigation-018'
parent.mkdir(parents=True, exist_ok=True)
work = Path(tempfile.mkdtemp(dir=parent))
print(work, flush=True)
jdk = Path(os.environ['JAVA_HOME']) / 'bin'
env = os.environ.copy()
for name in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS'):
    env.pop(name, None)
home = work / 'home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
lib = work / 'lib'
shutil.copytree(root / 'cli/build/parser/lib', lib)
for launcher in ('compile.java', 'typecheck.java'):
    shutil.copyfile(root / 'cli' / launcher, work / launcher)
main = 'org.eclipse.ceylon.fenix.generated.Program'
log = []


def run(tool, args, expected):
    command = [str(jdk / tool), *map(str, args)]
    start = time.monotonic()
    result = subprocess.run(command, cwd=work, env=env, capture_output=True, text=True,
                            timeout=90)
    log.append(dict(argv=command, seconds=round(time.monotonic() - start, 3),
                    exit=result.returncode, stdout=result.stdout, stderr=result.stderr))
    (work / 'commands.json').write_text(json.dumps(log, indent=2), encoding='utf-8')
    assert result.returncode == expected, log[-1]
    return result


source = (fixture / 'candidate/app/run.ceylon').read_text()
oracle = (fixture / 'candidate.expected.txt').read_text()
# Replace only the two targets with application-owned declarations for a control.
synthetic = source.replace('import ceylon.language { either=or }',
    'Boolean bothOf<in T>(Boolean(T) p, Boolean(T) q)(T x) => p(x) && q(x);\n'
    'Boolean eitherOf<in T>(Boolean(T) p, Boolean(T) q)(T x) => p(x) || q(x);'
).replace('and<Sample>', 'bothOf<Sample>').replace('= either(', '= eitherOf(')
m17 = fixture.parent / '017-original-not'
cases = [
    ('pair', source, None),
    ('integer', 'Boolean p(Integer x)=>true; shared void run(){print(not<Integer>(p)(1));}', None),
    ('text', 'Boolean p(String x)=>true; shared void run(){print(not<String>(p)("x"));}', None),
    ('optional', 'class X(){} Boolean p(X? x)=>true; shared void run(){print(not<X?>(p)(null));}', None),
    ('finished', 'class Once<T>(T x) satisfies Iterator<T>{variable Boolean done=false;'
     'shared actual T|Finished next(){if(done){return finished;}done=true;return x;}} shared void run(){}', None),
    ('synthetic', synthetic, oracle),
    ('original-not', (m17 / 'candidate/app/run.ceylon').read_text(),
     (m17 / 'candidate.expected.txt').read_text()),
]
run('java', ['-version'], 0)
jars = sorted(lib.glob('*.jar'))
pins = {}
with ZipFile(next(lib.glob('typechecker-*.jar'))) as archive:
    for name, expected in (
        ('and', '75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee'),
        ('or', '42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6'),
        ('not', 'b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584'),
    ):
        path = 'org/eclipse/ceylon/fenix/bootstrap/ceylon/language/' + name + '.ceylon'
        data = archive.read(path)
        assert data == (root / 'typechecker/src/main/resources' / path).read_bytes()
        pins[name] = hashlib.sha256(data).hexdigest()
        assert pins[name] == expected
java = ['-Duser.home=' + str(home), '-cp', lib / '*']
for name, content, expected in cases:
    case = Path(name)
    file = case / 'app/run.ceylon'
    (work / file).parent.mkdir(parents=True)
    (work / file).write_text(content, encoding='utf-8')
    operands = ['--source-root', case, file]
    run('java', [*java, 'typecheck.java', *operands], 0)
    out = Path(name + '-out')
    compiled = run('java', [*java, 'compile.java', '--entry', 'app::run', '--out', out,
                            *operands], 1 if expected is None else 0)
    if expected is None:
        assert not compiled.stdout and ': error:' in compiled.stderr and not (work / out).exists()
        messages = {
            'pair': ('Imported declaration is outside JVM scalar scope', 'Only local scalar reads'),
            'integer': ('Generic arguments require non-null admitted source references',),
            'text': ('Generic arguments require non-null admitted source references',),
            'optional': ('Unsupported JVM scalar type: X?',),
            'finished': ('Unsupported JVM scalar syntax: UnionType',),
        }
        assert all(message in compiled.stderr for message in messages[name]), log[-1]
        continue
    classes = out / 'classes'
    jar = out / 'app.jar'
    run('jar', ['--create', '--file', jar, '--main-class', main, '-C', classes, '.'], 0)
    for launch in (['-cp', classes, main], ['-jar', jar]):
        executed = run('java', ['-Duser.home=' + str(home), *launch], 0)
        assert executed.stdout == expected and not executed.stderr, log[-1]
    assert run('jdeps', ['--print-module-deps', jar], 0).stdout.strip() == 'java.base'
    maps = (work / out / 'source-map.tsv').read_text()
    assert ('bootstrap/ceylon/language/not.ceylon\t17\t' in maps) == (name == 'original-not')
    assert 'bootstrap/ceylon/language/and.ceylon' not in maps and 'bootstrap/ceylon/language/or.ceylon' not in maps

# Separate, non-production path. The historical handoff joins checked units and
# strips method/parameter metadata on disposable ASTs. Keep its classes off every
# public compile and application classpath.
for helper in ('BodyControl.java', 'BootstrapProbe.java'):
    shutil.copyfile(m17 / helper, work / helper)
run('javac', ['--release', '25', '-proc:none', '-sourcepath', 'home', '-cp', lib / '*',
              '-d', 'probe', 'BodyControl.java', 'BootstrapProbe.java'], 0)
observed = run('java', ['-Duser.home=' + str(home), '-cp', os.pathsep.join(['probe', str(lib / '*')]),
               'org.eclipse.ceylon.fenix.jvm.BodyControl', 'pair/app/run.ceylon',
               'modified-handoff', 'and', 'or'], 0)
for name in ('and', 'or'):
    assert 'ID ceylon.language::' + name + ' ' in observed.stdout
    assert 'bootstrap/ceylon/language/' + name + '.ceylon\t19\t' in (
        work / 'modified-handoff/source-map.tsv').read_text()
classes = Path('modified-handoff/classes')
jar = Path('modified-handoff/control.jar')
run('jar', ['--create', '--file', jar, '--main-class', main, '-C', classes, '.'], 0)
for launch in (['-cp', classes, main], ['-jar', jar]):
    executed = run('java', ['-Duser.home=' + str(home), *launch], 0)
    assert executed.stdout == oracle and not executed.stderr

summary = dict(jars={p.name: digest(p) for p in jars}, pins=pins, commands=len(log),
               seconds=sum(row['seconds'] for row in log),
               fixture_sha256=digest(fixture / 'candidate/app/run.ceylon'),
               oracle_sha256=digest(fixture / 'candidate.expected.txt'))
(work / 'summary.json').write_text(json.dumps(summary, indent=2), encoding='utf-8')
print(json.dumps(summary, indent=2))
