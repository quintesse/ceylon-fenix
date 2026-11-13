"""Small sequential launch probe; requires an already staged local compiler."""
import argparse
import collections
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import time
import uuid

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--jdk', required=True, type=Path)
parser.add_argument('--historical-root', type=Path)
args = parser.parse_args()
root = Path.cwd()
lib = root / 'cli/build/parser/lib'
jars = sorted(lib.glob('*.jar'))
if len(jars) != 5:
    parser.error('Run from the project root with the existing five-JAR distribution staged.')
out = root / 'build/feedback-profile' / ('run-' + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
shutil.copy2(Path(__file__).with_name('LaunchProbe.java'), out)
env = os.environ.copy()
for key in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'):
    env.pop(key, None)
cp = str(lib / '*')
suffix = '.exe' if os.name == 'nt' else ''
java = args.jdk.resolve() / 'bin' / ('java' + suffix)
javac = args.jdk.resolve() / 'bin' / ('javac' + suffix)
records = []


def run(command, expected=0):
    command = list(map(str, command))
    start = time.perf_counter()
    process = subprocess.run(command, cwd=root, env=env, capture_output=True,
                             text=True, timeout=30)
    seconds = time.perf_counter() - start
    records.append({'command': command, 'seconds': seconds, 'exit': process.returncode,
                    'stdout': process.stdout, 'stderr': process.stderr})
    (out / 'commands.json').write_text(json.dumps(records, indent=2), encoding='utf-8')
    if process.returncode != expected:
        raise AssertionError((command, process.returncode, process.stderr))
    return seconds, process


results = {'distribution_sha256': {p.name: hashlib.sha256(p.read_bytes()).hexdigest() for p in jars}}
_, version = run([java, '-version'])
results['jdk_version'] = version.stderr
if 'version "25' not in version.stderr:
    raise AssertionError('This probe requires JDK 25')
run([javac, '-cp', cp, '-d', out, out / 'LaunchProbe.java'])
cases = {'help': (['--help'], 0)}
for name, source in [('syntax', 'object box {} shared void run(){}'),
                     ('semantic', 'shared void run(){absent();}')]:
    file = out / (name + '.ceylon')
    file.write_text(source, encoding='utf-8')
    cases[name] = (['--out', str(out / (name + '-unused-output')),
                    '--entry', 'run', str(file)], 1)
results['java_version_seconds'] = [run([java, '-version'])[0] for _ in range(5)]
for name, (operands, expected) in cases.items():
    source_times, compiled_times = [], []
    for _ in range(3):
        source_times.append(run([java, '-cp', cp, root / 'cli/compile.java', *operands], expected)[0])
        compiled_times.append(run([java, '-cp', str(out) + os.pathsep + cp,
                                   'LaunchProbe', 'once', *operands], expected)[0])
    _, batch = run([java, '-cp', str(out) + os.pathsep + cp, 'LaunchProbe',
                    'batch', str(expected), *operands])
    results[name] = {'source_seconds': source_times, 'compiled_seconds': compiled_times,
                     'in_process_seconds': list(map(float, batch.stdout.splitlines()))}
    print(name, json.dumps(results[name]), flush=True)
    (out / 'results.json').write_text(json.dumps(results, indent=2), encoding='utf-8')

if args.historical_root:
    inventory = []
    for path in sorted(args.historical_root.glob('build/acceptance-*/20261113-*/commands.json')):
        counts = collections.Counter()
        for record in json.loads(path.read_text(encoding='utf-8-sig')):
            command = record.get('command', record.get('argv', []))
            if not command:
                counts['unknown'] += 1
                continue
            tool = Path(command[0]).stem
            category = 'source_java' if tool == 'java' and any(str(x).endswith('.java') for x in command) else tool
            counts[category] += 1
        inventory.append({'path': str(path.relative_to(args.historical_root)), 'counts': dict(counts)})
    # Includes incomplete attempts; select completed gates explicitly before aggregating.
    results['historical_command_inventory'] = inventory
(out / 'results.json').write_text(json.dumps(results, indent=2), encoding='utf-8')
print('Evidence:', out)
