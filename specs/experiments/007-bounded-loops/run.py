"""Production M7 acceptance; run from the Fenix root after prepareCompiler."""
import argparse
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
fixtures = root / 'specs/experiments/007-bounded-loops'
evidence = root / 'build/acceptance-loops' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
evidence.mkdir(parents=True)
env = os.environ.copy()
for name in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'):
    env.pop(name, None)
env['JAVA_HOME'] = str(args.jdk)
home = evidence / 'fresh home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
commands = []

def tool(name, *arguments, expected=0, cwd=evidence):
    executable = args.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))
    command = [str(executable), *map(str, arguments)]
    result = subprocess.run(command, cwd=cwd, env=env, capture_output=True, timeout=45, encoding='utf-8', errors='replace')
    commands.append(dict(command=command, cwd=str(cwd), expected=expected, actual=result.returncode))
    (evidence / 'commands.json').write_text(json.dumps(commands, indent=2), encoding='utf-8')
    (evidence / f'{len(commands):03}-{name}.log').write_text(f'exit={result.returncode}\nstdout:\n{result.stdout}\nstderr:\n{result.stderr}', encoding='utf-8')
    assert result.returncode == expected, (command, result.returncode, result.stdout, result.stderr)
    return result

assert tool('java', '-version').stderr.splitlines()[0].startswith('openjdk version "25'), 'Requires verified JDK 25'
dist = evidence / 'copied distribution'
shutil.copytree(root / 'cli/build/parser/lib', dist / 'lib')
assert len(list((dist / 'lib').glob('*.jar'))) == 5
for script in ('parse.java', 'typecheck.java', 'compile.java'):
    shutil.copy2(root / 'cli' / script, dist / script)
cp = str(dist / 'lib/*')
deps = evidence / 'dependency with spaces'
deps.mkdir()
tool('javac', '--release', '25', '-proc:none', '-d', deps, fixtures/'fixture/demo/Records.java')
jar = evidence / 'records.jar'
tool('jar', '--create', '--file', jar, '-C', deps, '.')
source = evidence / 'candidate.ceylon'
shutil.copy2(fixtures / 'candidate.ceylon', source)
main = 'org.eclipse.ceylon.fenix.generated.Program'

for label, dependency in (('dir', deps), ('jar', jar)):
    work = evidence / (label+' application work')
    work.mkdir()
    report = work / 'report.txt'
    tool('java', '-cp', cp, dist/'typecheck.java', '--java-dependency', dependency, source, cwd=work)
    app = evidence / (label+'-app')
    tool('java', '-cp', cp, dist/'compile.java', '--java-dependency', dependency,
         '--out', app, '--entry', 'run', source, cwd=work)
    assert not report.exists(), 'Checking/compilation executed facade effects'
    assert sorted(p.relative_to(app/'classes').as_posix() for p in (app/'classes').rglob('*') if p.is_file()) == [main.replace('.', '/')+'.class']
    mapping = (app/'source-map.tsv').read_text(encoding='utf-8')
    for line in (5, 8, 9, 13):
        assert f'\t{source}\t{line}\t' in mapping, (line, mapping)
    failed = tool('java', '-cp', app/'classes', main, expected=1, cwd=work)
    assert 'NoClassDefFoundError: demo/Records' in failed.stderr
    assert not report.exists()
    ran = tool('java', '-cp', str(app/'classes')+os.pathsep+str(dependency), main, cwd=work)
    assert ran.stdout == 'written: 2\nreads: 5\n', ran.stdout
    assert report.read_bytes() == b'1:alpha\n3:beta\n'
    report.unlink()
    application_jar = evidence / (label+'-application.jar')
    tool('jar', '--create', '--file', application_jar, '-C', app/'classes', '.')
    listing = tool('jar', '--list', '--file', application_jar).stdout.splitlines()
    assert [p for p in listing if p.endswith('.class')] == [main.replace('.', '/')+'.class']
    ran = tool('java', '-cp', str(application_jar)+os.pathsep+str(dependency), main, cwd=work)
    assert ran.stdout == 'written: 2\nreads: 5\n'
    assert report.read_bytes() == b'1:alpha\n3:beta\n'
    bytecode = tool('javap', '-c', '-p', '-classpath', app/'classes', main).stdout
    assert 'demo/Records.read:(J)Ljava/lang/String;' in bytecode
    assert 'demo/Records.write:(Ljava/lang/String;)V' in bytecode
    for index, body in enumerate((
            'value bound=3; for(i in 1..bound){}', 'for(i in (1+1)..3){}',
            'for(Object i in 1..3){}', 'for(i in 1..3){}else{}',
            'for(i in -9223372036854775808..0){}', 'value span=1..3;',
            'for(i in (1..3).by(2)){}', 'for(i in -(9223372036854775808)..1){}')):
        negative = evidence / f'{label}-{index}.ceylon'
        negative.write_text('void unused(){'+body+'} shared void run(){}', encoding='utf-8')
        output = evidence / f'{label}-{index}-rejected'
        failure = tool('java', '-cp', cp, dist/'compile.java', '--java-dependency', dependency,
                       '--out', output, '--entry', 'run', negative, expected=1, cwd=work)
        assert ':1:' in failure.stderr and not output.exists()
        assert 'Internal' not in failure.stderr
        assert report.read_bytes() == b'1:alpha\n3:beta\n'
assert not list(evidence.glob('.fenix-staging-*'))
assert not (home/'.ceylon').exists()
(evidence/'summary.txt').write_text(f'{len(commands)} processes passed; copied distribution; directory/JAR inputs and application JARs; exact stdout/report.\n', encoding='utf-8')
print(f'{len(commands)} processes passed: {evidence}')
