"""Read-only upstream verification; never passes sibling sources to a compiler."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[3]
assert Path.cwd().resolve() == ROOT
p = argparse.ArgumentParser()
p.add_argument('--legacy', required=True, type=Path)
p.add_argument('--output', required=True, type=Path)
a = p.parse_args()
revision = '060c4faecbcf0f334565832354683b4bb1d31e2c'
def git(*args):
    return subprocess.run(['git', '-C', str(a.legacy), *args], check=True, capture_output=True, timeout=30).stdout
assert git('rev-parse', 'HEAD').decode().strip() == revision
names = ('not', 'and', 'or', 'compose', 'flatten', 'functions', 'Finished', 'Iterator',
         'Iterable', 'CycledIterator', 'ChainedIterator', 'Empty', 'Entry', 'Singleton',
         'Sequence', 'Sequential', 'Tuple', 'List', 'Callable', 'loop', 'Comparison',
         'parseBoolean', 'plus', 'smallest', 'largest', 'forItem')
paths = ['language/src/ceylon/language/' + n + '.ceylon' for n in names]
paths += ['language/src/ceylon/language/impl/bases.ceylon',
          'language/runtime/ceylon/language/flatten_.java',
          'language/runtime/ceylon/language/Callable.java',
          'language/runtime/ceylon/language/String.java',
          'language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractCallable.java',
          'language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java',
          'language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java',
          'typechecker/en/modules/declarations.xml', 'typechecker/en/modules/execution.xml']
manifest = {}
for path in paths:
    blob = git('show', revision + ':' + path)
    checkout = (a.legacy / path).read_bytes()
    same = checkout.replace(b'\r\n', b'\n') == blob.replace(b'\r\n', b'\n')
    assert same, path
    bundled = ROOT / 'typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap' / path.removeprefix('language/src/')
    manifest[path] = dict(sha256=hashlib.sha256(blob).hexdigest(), bytes=len(blob),
        checkout_exact=checkout == blob, checkout_newline_equal=same,
        bundled_exact=bundled.read_bytes() == blob if bundled.is_file() else None)
a.output.parent.mkdir(parents=True, exist_ok=True)
a.output.write_text(json.dumps(dict(revision=revision, status=git('status', '--short').decode(),
    files=manifest, evidence='Read-only blobs/checkout and optional bootstrap bytes; no compilation or closure claim'), indent=2) + '\n', encoding='utf-8')
print(f'Verified {len(paths)} pinned files; output: {a.output}')
