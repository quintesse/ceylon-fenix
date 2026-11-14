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
import re
import xml.etree.ElementTree as ET

def expected_case_ids():
    resource = Path(__file__).resolve().parents[3] / 'cli/src/test/resources/m11-negative-cases.txt'
    result = []
    for family in re.findall(r'^=== (.+)$', resource.read_text(), re.MULTILINE):
        for variant in range(1 if family.startswith('semantic-') else 4):
            for order in range(2): result.append(f'{family}/v{variant}/order{order}')
    if len(result) != 280 or len(set(result)) != 280: raise SystemExit('Invalid canonical case inventory')
    return result


def require_complete_matrix(xml, expected=None):
    paths = [xml] if isinstance(xml, Path) else xml
    cases = [case for path in paths for case in ET.parse(path).getroot().findall('testcase')]
    names = [case.attrib['name'] for case in cases]
    expected = set(expected_case_ids() if expected is None else expected)
    if (not expected or len(names) != len(expected) or set(names) != expected
            or any(c.find('failure') is not None or c.find('error') is not None or c.find('skipped') is not None for c in cases)):
        raise SystemExit('Incomplete M11 matrix; expected the exact distinct passing, unskipped case union')
    return cases


def require_isolated_workers(xml, workers):
    lines = [line for path in xml for line in (ET.parse(path).getroot().findtext('system-out') or '').splitlines()
             if line.startswith('M11 worker ')]
    identities = [re.search(r'pid=(\d+) shard=(\d+) ', line) for line in lines]
    if (len(identities) != workers or any(identity is None for identity in identities)
            or len({identity[1] for identity in identities}) != workers
            or {int(identity[2]) for identity in identities} != set(range(workers))):
        raise SystemExit('M11 requires one distinct process per assigned shard')
    return lines


def require_assigned_matrix(xml, workers, focused=False):
    expected = expected_case_ids()
    if focused:
        # Java owns regex semantics. Focused evidence is a known unique subset,
        # never a claim that the full acceptance inventory was executed.
        expected = [case.attrib['name'] for path in xml for case in ET.parse(path).getroot().findall('testcase')]
        if not set(expected).issubset(expected_case_ids()): raise SystemExit('Unknown focused case ID')
    cases = require_complete_matrix(xml, expected)
    for shard, path in enumerate(xml):
        assigned = [case for i, case in enumerate(expected_case_ids()) if i % workers == shard and case in expected]
        require_complete_matrix(path, assigned)
    return cases


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--jdk', required=True, type=Path)
    parser.add_argument('--workers', type=int, choices=(1, 2), default=1)
    parser.add_argument('--matrix-only', action='store_true', help='worker comparison only, not complete acceptance')
    parser.add_argument('--case', help='focused Java regex; requires --matrix-only; select both shards for workers=2')
    args = parser.parse_args()
    if args.case and not args.matrix_only: parser.error("--case requires --matrix-only; partial runs are not acceptance")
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
    command = [wrapper, ':cli:prepareCompiler', ':cli:m11Acceptance', '--rerun',
               f'-PfenixM11Workers={args.workers}', f'--max-workers={args.workers}', '--offline', '--console=plain']
    if args.case:
        selector = evidence / 'case-selector.txt'
        selector.write_text(args.case, encoding='utf-8')
        # Never send regex syntax through the Windows batch launcher's cmd parser.
        command.append('-PfenixM11CaseFile=' + str(selector))
    run('junit', command)
    reports = root / f'cli/build/test-results/m11Acceptance-workers{args.workers}'
    classes = ['M11AcceptanceSingleTest'] if args.workers == 1 else ['M11AcceptanceShard0Test', 'M11AcceptanceShard1Test']
    xml = [reports / f'TEST-org.eclipse.ceylon.fenix.jvm.{name}.xml' for name in classes]
    cases = require_assigned_matrix(xml, args.workers, focused=bool(args.case))
    for path in xml:
        shutil.copy2(path, evidence / path.name)
    worker_resources = require_isolated_workers(xml, args.workers)
    inputs = list((root / 'cli/build/parser/lib').glob('*.jar'))
    inputs += list((root / 'specs/experiments/011-interface-chains/candidate').rglob('*.ceylon'))
    inputs += [root / name for name in ('cli/src/test/resources/m11-negative-cases.txt', 'cli/compile.java',
        'cli/src/test/java/org/eclipse/ceylon/fenix/jvm/M11AcceptanceTest.java', 'cli/build.gradle',
        'cli/src/test/java/org/eclipse/ceylon/fenix/jvm/M11AcceptanceSingleTest.java',
        'cli/src/test/java/org/eclipse/ceylon/fenix/jvm/M11AcceptanceShard0Test.java',
        'cli/src/test/java/org/eclipse/ceylon/fenix/jvm/M11AcceptanceShard1Test.java',
        'specs/experiments/011-interface-chains/candidate.expected.txt',
        'specs/experiments/011-interface-chains/acceptance.py', 'specs/experiments/011-interface-chains/production.py')]
    if args.case: inputs.append(selector)
    (evidence / 'input-sha256.json').write_text(json.dumps({str(p.relative_to(root)): hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted(inputs)}, indent=2))
    if not args.matrix_only: run('external', [sys.executable, str(root / 'specs/experiments/011-interface-chains/production.py'), '--jdk', str(args.jdk), '--retained-only'])
    summary = dict(elapsed_seconds=time.perf_counter()-started, phases=events,
                   matrix_cases=len(cases), workers=args.workers, complete_acceptance=not args.matrix_only,
                   case_ids=[case.attrib['name'] for case in cases],
                   worker_resources=worker_resources,
                   environment=dict(jdk=str(args.jdk), root=str(root), platform=os.name),
                   cache='fresh acceptance task; incremental dependency build; no clean; sequential suites')
    (evidence / 'summary.json').write_text(json.dumps(summary, indent=2))
    print('M11 matrix experiment passed:' if args.matrix_only else 'M11 acceptance passed:', json.dumps(summary), flush=True)


if __name__ == "__main__":
    main()
