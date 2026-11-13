"""Sequential current M11 acceptance: named JUnit matrix, then retained processes.

The old production.py default remains available solely for baseline comparison.
"""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import time
import uuid
import shutil
import xml.etree.ElementTree as ET

def require_complete_matrix(xml):
    suite = ET.parse(xml).getroot()
    cases = suite.findall('testcase')
    if (len(cases) != 280 or len({c.attrib['name'] for c in cases}) != 280
            or any(c.find('failure') is not None or c.find('error') is not None or c.find('skipped') is not None for c in cases)):
        raise SystemExit('Incomplete M11 matrix; expected 280 distinct passing, unskipped cases')
    return cases


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--jdk', required=True, type=Path)
    args = parser.parse_args()
    root = Path.cwd()
    evidence = root / 'build/feedback-m11' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
    evidence.mkdir(parents=True)
    env = os.environ.copy()
    env['JAVA_HOME'] = str(args.jdk.resolve())
    started = time.perf_counter()
    print('Evidence:', evidence, flush=True)
    events = []

    def run(phase, command):
        began = time.perf_counter()
        with (evidence / (phase + '.log')).open('w', encoding='utf-8') as log:
            result = subprocess.run(command, env=env, stdout=log, stderr=subprocess.STDOUT)
        event = dict(phase=phase, command=list(map(str, command)), elapsed_seconds=time.perf_counter()-began, exit=result.returncode)
        events.append(event)
        with (evidence / 'events.jsonl').open('a', encoding='utf-8') as log:
            log.write(json.dumps(event) + '\n')
        if result.returncode:
            raise SystemExit('Failed ' + phase + '; see ' + str(evidence))

    wrapper = str(root / ('gradlew.bat' if os.name == 'nt' else 'gradlew'))
    # --rerun is scoped to the acceptance task: dependency compilation stays incremental.
    run('junit', [wrapper, ':cli:prepareCompiler', ':cli:m11Acceptance', '--rerun', '--offline', '--console=plain'])
    xml = root / 'cli/build/test-results/m11Acceptance/TEST-org.eclipse.ceylon.fenix.jvm.M11AcceptanceTest.xml'
    cases = require_complete_matrix(xml)
    shutil.copy2(xml, evidence / xml.name)
    inputs = list((root / 'cli/build/parser/lib').glob('*.jar'))
    inputs += list((root / 'specs/experiments/011-interface-chains/candidate').rglob('*.ceylon'))
    inputs += [root / name for name in ('cli/src/test/resources/m11-negative-cases.txt', 'cli/compile.java',
        'cli/src/test/java/org/eclipse/ceylon/fenix/jvm/M11AcceptanceTest.java', 'cli/build.gradle',
        'specs/experiments/011-interface-chains/candidate.expected.txt',
        'specs/experiments/011-interface-chains/acceptance.py', 'specs/experiments/011-interface-chains/production.py')]
    (evidence / 'input-sha256.json').write_text(json.dumps({str(p.relative_to(root)): hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted(inputs)}, indent=2))
    run('external', [sys.executable, str(root / 'specs/experiments/011-interface-chains/production.py'), '--jdk', str(args.jdk), '--retained-only'])
    summary = dict(elapsed_seconds=time.perf_counter()-started, phases=events,
                   matrix_cases=len(cases),
                   environment=dict(jdk=str(args.jdk), root=str(root), platform=os.name),
                   cache='fresh acceptance task; incremental dependency build; no clean; sequential suites')
    (evidence / 'summary.json').write_text(json.dumps(summary, indent=2))
    print('M11 acceptance passed:', json.dumps(summary), flush=True)


if __name__ == "__main__":
    main()
