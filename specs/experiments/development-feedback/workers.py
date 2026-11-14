"""Small alternating one/two-process M11 experiment, one aggregate at a time."""
import argparse
import json
from pathlib import Path
import subprocess
import sys
import time
import uuid

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--jdk', required=True, type=Path)
    args = parser.parse_args()
    evidence = Path.cwd() / 'build/feedback-workers' / ('run-' + uuid.uuid4().hex[:8])
    evidence.mkdir(parents=True)
    print('Evidence:', evidence, flush=True)
    records = []
    selection = '(?x) ^(block-getter|multiple-parents|typed-no-implementor|semantic-wrong-type)/'
    for sample, workers in enumerate((1, 2, 2, 1)):
        command = [sys.executable, 'specs/experiments/011-interface-chains/acceptance.py',
                   '--jdk', str(args.jdk), '--workers', str(workers), '--matrix-only', '--case', selection]
        begin = time.perf_counter()
        result = subprocess.run(command, capture_output=True, text=True, timeout=180)
        record = dict(workers=workers, seconds=time.perf_counter()-begin, exit=result.returncode,
                      command=command, stdout=result.stdout, stderr=result.stderr)
        records.append(record)
        (evidence/'results.json').write_text(json.dumps(records,indent=2))
        if result.returncode: raise SystemExit('Failed worker experiment: '+str(evidence))
        print('Sample',sample,'workers',workers,'seconds',record['seconds'],flush=True)

if __name__ == '__main__': main()
