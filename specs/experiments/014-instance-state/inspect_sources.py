"""Read-only pinned-source evidence; separate from compiler/ execution probes."""
import argparse
import datetime
import hashlib
import json
from pathlib import Path
import subprocess
import uuid

ROOT = Path(__file__).resolve().parents[3]
assert Path.cwd().resolve() == ROOT, 'Run from ceylon-fenix'
p = argparse.ArgumentParser()
p.add_argument('--legacy', required=True, type=Path)
a = p.parse_args()
revision = '060c4faecbcf0f334565832354683b4bb1d31e2c'
commands = []

def git(*args):
    command = ['git', '-C', str(a.legacy), *args]
    result = subprocess.run(command, check=True, capture_output=True)
    commands.append(command)
    return result.stdout

assert git('rev-parse', 'HEAD').decode().strip() == revision
status = git('status', '--short').decode()
names = ('ChainedIterator', 'CycledIterator', 'Singleton', 'Iterator', 'Iterable',
         'Finished', 'Empty', 'Sequence', 'List', 'Entry', 'functions', 'not', 'compose',
         'Callable', 'flatten', 'Tuple', 'Sequential')
paths = ['language/src/ceylon/language/' + name + '.ceylon' for name in names]
paths += [
    'language/src/ceylon/language/impl/bases.ceylon',
    'language/runtime/ceylon/language/Callable.java',
    'language/runtime/ceylon/language/String.java',
    'language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractCallable.java',
    'language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java',
    'language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java',
    'typechecker/en/modules/execution.xml',
    'typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/SpecificationVisitor.java',
    'typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/SelfReferenceVisitor.java',
]
manifest = {}
for path in paths:
    data = git('show', revision + ':' + path)
    working = (a.legacy / path).read_bytes()
    # Git checkout line endings may differ; hash pinned bytes and report both tests.
    manifest[path] = dict(sha256=hashlib.sha256(data).hexdigest(), bytes=len(data),
                          checkout_exact=working == data,
                          checkout_equal_after_newline_normalization=working.replace(b'\r\n', b'\n') == data.replace(b'\r\n', b'\n'))
    assert manifest[path]['checkout_equal_after_newline_normalization'], path
graph_path = ROOT / 'specs/experiments/language-library-reuse/semantic-graph.json'
graph = json.loads(graph_path.read_text())
adj = {}
for edge in graph['edges']:
    adj.setdefault(edge['source'], set()).add(edge['target'])
closure = {}
for name in ('ChainedIterator', 'CycledIterator', 'Singleton', 'Entry', 'not', 'compose', 'functions'):
    start = 'ceylon/language/' + name + '.ceylon'
    seen, pending = set(), [start]
    while pending:
        node = pending.pop()
        if node not in seen:
            seen.add(node)
            pending.extend(adj.get(node, ()))
    closure[name] = dict(direct=sorted(adj.get(start, ())), reachable_including_self=len(seen),
                         reachable_files=sorted(seen),
                         scc_size=next((len(s) for s in graph['strongly_connected_components'] if start in s), 1))
out = ROOT / 'build/investigation-014-sources' / (datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S') + '-' + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
report = dict(revision=revision, legacy_status=status, commands=commands, pinned_files=manifest,
    graph_sha256=hashlib.sha256(graph_path.read_bytes()).hexdigest(), graph_evidence=graph['evidence'],
    graph_recomputed=False, closure=closure,
    warning='Reachability over prior frontend file graph; NOT a minimal executable/JVM closure. No library code compiled.')
(out / 'source-evidence.json').write_text(json.dumps(report, indent=2), encoding='utf-8')
print(out)
print('Pinned files:', len(manifest))
for name, row in closure.items():
    print(name, 'direct=', len(row['direct']), 'reachable=', row['reachable_including_self'], 'SCC=', row['scc_size'])
