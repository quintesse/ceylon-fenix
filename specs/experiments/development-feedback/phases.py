"""Run small sequential JFR phase samples against the staged compiler; never builds it."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time
import uuid

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--jdk', required=True, type=Path)
    parser.add_argument('--events', choices=('enabled', 'disabled', 'none', 'compare'), default='enabled')
    parser.add_argument('--lib', type=Path, default=Path('cli/build/parser/lib'), help='explicit local compiler JAR directory')
    parser.add_argument('--samples', type=int, default=2, help='fresh JVMs per mode')
    parser.add_argument('--calls', type=int, default=4, help='calls per fresh JVM, first is cold')
    args = parser.parse_args()
    if args.samples < 1 or args.calls < 2: parser.error('samples >= 1 and calls >= 2 required')
    root = Path.cwd()
    evidence = root / 'build/feedback-phases' / ('run-' + uuid.uuid4().hex[:8])
    evidence.mkdir(parents=True)
    print('Evidence:', evidence, flush=True)
    suffix = '.exe' if os.name == 'nt' else ''
    env = os.environ.copy()
    for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS'): env.pop(key,None)
    def run(command):
        begin = time.perf_counter()
        result = subprocess.run(list(map(str,command)), env=env, capture_output=True, text=True, timeout=180)
        record = dict(command=list(map(str,command)), seconds=time.perf_counter()-begin, exit=result.returncode, stdout=result.stdout, stderr=result.stderr)
        with (evidence/'events.jsonl').open('a',encoding='utf-8') as log: log.write(json.dumps(record)+'\n')
        if result.returncode: raise RuntimeError(record)
        return record
    cp = str(args.lib.resolve()/'*')
    run([args.jdk/'bin'/('javac'+suffix),'-cp',cp,'-d',evidence,root/'specs/experiments/development-feedback/PhaseProbe.java'])
    records=[]
    settings = ("none", "enabled", "enabled", "none") if args.events == "compare" else [args.events] * args.samples
    for sample, events in enumerate(settings):
        for mode in ('syntax','semantic','success'):
            output=evidence/(mode+'-'+str(sample))
            records.append(run([args.jdk/'bin'/('java'+suffix),'-cp',str(evidence)+os.pathsep+cp,'PhaseProbe',output,args.calls,mode,events]))
    inputs=list(args.lib.resolve().glob('*.jar'))+[root/'specs/experiments/development-feedback/PhaseProbe.java']
    (evidence/'summary.json').write_text(json.dumps(dict(records=records,input_sha256={str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in inputs},environment=dict(jdk=str(args.jdk),root=str(root),events=args.events,lib=str(args.lib.resolve())),cache='fresh JVM per mode/sample, call0 cold compiler state; subsequent calls warm; recording startup excluded from call durations'),indent=2))
    print('Completed:',evidence,flush=True)

if __name__=='__main__': main()
