from pathlib import Path
from zipfile import ZipFile
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess

parser = argparse.ArgumentParser(description="Rebuild and replay both R4 Float witnesses from independent source trees.")
parser.add_argument("output", type=Path, help="new directory for isolated builds and evidence")
parser.add_argument("--commit", default="HEAD", help="source revision (defaults to HEAD)")
parser.add_argument("--manifest", type=Path, help="exact frozen input manifest for a test-only working candidate")
args = parser.parse_args()
project = Path.cwd()
root = args.output.resolve()
root.mkdir(parents=True)
logs = root / 'logs'
logs.mkdir()
fixture = Path('cli/src/test/resources/programs/language-slice')
libs = Path('cli/build/parser/lib')
generated = 'org.eclipse.ceylon.fenix.generated.'
launchers = [f'org/eclipse/ceylon/fenix/generated/RegisteredProgram{suffix}.class'
             for suffix in ('', '$ArtifactLoader', '$Fingerprint', '$Registration')]
entry_index = 'META-INF/ceylon-fenix/library-entries.tsv'
omissions = 'META-INF/ceylon-fenix/library-omissions.tsv'
provenance = 'META-INF/ceylon-fenix/library-sources.tsv'
binding = 'META-INF/ceylon-fenix/float-complete-owner.tsv'
predecessor_binding = 'META-INF/ceylon-fenix/float-aggregate-bindings.tsv'
predecessor_sha = 'd742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0'
complete_sha = 'dea7377efb25db3efbe9307dc3f105caf126a4c7695b1d57363a93e31a8dcfb5'
float_owner = 'ceylon/language/Float.class'
base_sources = ['singleton-map/run.ceylon', 'singleton-map/combined.ceylon', 'float-singleton/withFloat.ceylon',
                'byte-singleton/withByte.ceylon', 'byte-singleton/numeric.ceylon', 'float-singleton/replay.ceylon',
                'float-singleton/replayPrelude.ceylon']
float_sources = [
    'withFloatAggregates', 'withFloatDirect', 'withFloatExtrema', 'withFloatParseResult', 'withFloatParserInputs',
    'withFloatParser', 'withStringBuilder', 'withFormatterInputs', 'withFormatter', 'withArray',
    'withNativeAggregates', 'withNativeExtrema', 'withCheckedFloatCalls', 'withStandaloneFloatStreams',
    'withFloatCallables', 'withFormatterCallables', 'withReifiedFloatAbsence',
]
base_sources += ['float-singleton/' + name + '.ceylon' for name in float_sources]
oracle_sources = ['singleton-map/combined.out', 'float-singleton/float.out', 'byte-singleton/byte.out',
                  'byte-singleton/numeric.out', 'float-singleton/replay.out']
float_oracles = [
    'float-aggregates', 'float-direct', 'float-stream-extrema', 'float-parse-result', 'float-parser-inputs',
    'float-parse', 'string-builder', 'formatter-inputs', 'formatter', 'array', 'native-aggregates',
    'native-extrema', 'checked-float-calls', 'standalone-float-streams', 'float-callables', 'formatter-callables',
    'reified-float-absence',
]
byte_source = 'byte-singleton/ByteSingletonObserver.java'
float_observer_source = 'float-singleton/FloatSingletonObserver.java'
number_source = 'number-protocols/NumberProtocolObserver.java'
float_source = 'float-singleton/FloatWitness.java'
float_adapter = 'replay/FloatWitness.class'


def digest(value):
    return hashlib.sha256(value).hexdigest()


def run(label, arguments, cwd, exit_code=0):
    environment = dict(os.environ)
    for key in ['CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS']:
        environment.pop(key, None)
    command = [str(arg) for arg in arguments]
    with (root / 'commands.jsonl').open('a', encoding='utf-8') as history:
        history.write(json.dumps({'label': label, 'cwd': str(cwd), 'command': command}) + '\n')
    result = subprocess.run(command, cwd=cwd, capture_output=True, env=environment, timeout=300)
    (logs / (label + '.out')).write_bytes(result.stdout)
    (logs / (label + '.err')).write_bytes(result.stderr)
    assert result.returncode == exit_code, (label, result.returncode, result.stdout, result.stderr)
    return result.stdout.replace(b'\r\n', b'\n'), result.stderr.replace(b'\r\n', b'\n')


def entries(file):
    with ZipFile(file) as jar:
        contents = {item.filename: jar.read(item) for item in jar.infolist() if not item.is_dir()}
        assert len(contents) == sum(not item.is_dir() for item in jar.infolist())
        return contents


def jar_inventory(path, replacements=None):
    payloads = entries(path)
    if replacements:
        assert replacements.keys() <= payloads.keys()
        payloads.update(replacements)
    with ZipFile(path) as jar:
        return {'order': jar.namelist(), 'payloads': hashes(payloads)}


def compiler_inventory(checkout):
    # ANTLR generates getGrammarFileName with the absolute source path. Compare
    # every byte of these two classes apart from that one UTF-8 constant each.
    grammar = str(checkout / 'typechecker/src/main/antlr/Ceylon.g')
    units = grammar.encode('utf-16-be')
    modified_utf8 = ''.join(chr(int.from_bytes(units[i:i + 2], 'big'))
                            for i in range(0, len(units), 2)).encode('utf-8', 'surrogatepass')
    prefix = b'\x01' + len(modified_utf8).to_bytes(2, 'big') + modified_utf8
    relative = b'typechecker/src/main/antlr/Ceylon.g'
    constant = b'\x01' + len(relative).to_bytes(2, 'big') + relative
    archives = {}
    path_constants = {}
    for jar in sorted((checkout / libs).glob('*.jar')):
        edited = {}
        if jar.name.startswith('typechecker-'):
            with ZipFile(jar) as archive:
                for owner in ('CeylonLexer', 'CeylonParser'):
                    entry = 'org/eclipse/ceylon/compiler/typechecker/parser/' + owner + '.class'
                    original = archive.read(entry)
                    assert original.count(prefix) == 1, entry
                    edited[entry] = original.replace(prefix, constant)
                    path_constants[entry] = digest(original)
        archives[jar.name] = jar_inventory(jar, edited)
    assert len(path_constants) == 2
    return archives, {'grammar': grammar, 'rawSHA256': path_constants}


def files(directory):
    return {p.relative_to(directory).as_posix(): p.read_bytes() for p in sorted(directory.rglob('*')) if p.is_file()}


def hashes(contents):
    return {name: {'size': len(data), 'sha256': digest(data)} for name, data in sorted(contents.items())}


def copy_class(root, name, data):
    dest = root / name
    dest.parent.mkdir(parents=True, exist_ok=True)
    with dest.open('xb') as output:
        output.write(data)


def report(name, data):
    (root / (name + '.json')).write_text(json.dumps(data, indent=2) + '\n')


archive = root / 'source.zip'
run('archive', ['git', 'archive', '--format=zip', '-o', archive, args.commit], project)
source_revision, _ = run('commit', ['git', 'rev-parse', args.commit], project)
manifest = json.loads(args.manifest.read_bytes()) if args.manifest else None
if args.manifest:
    shutil.copyfile(args.manifest, root / 'verified-inputs.json')


def copy_sources(label):
    checkout = root / label / 'ceylon-fenix'
    checkout.mkdir(parents=True)
    with ZipFile(archive) as sources:
        sources.extractall(checkout)
    if manifest is not None:
        for item in manifest:
            name = item['path']
            target = checkout / name
            if not target.exists() or digest(target.read_bytes()) != item['sha256']:
                assert name.startswith('cli/src/test/') or name == 'scripts/replay-r4-witnesses.py', name
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(project / name, target)
            data = target.read_bytes()
            assert len(data) == item['bytes'] and digest(data) == item['sha256'], name
    assert not (checkout.parent / 'ceylon-eclipse').exists()
    assert not any(checkout.glob('*/build')) and not (checkout / '.gradle').exists()
    wrapper = checkout / ('gradlew.bat' if os.name == 'nt' else 'gradlew')
    if os.name != 'nt':
        wrapper.chmod(0o755)
    run(label + '-stage', [wrapper, ':cli:prepareCompiler', '--offline', '--no-build-cache', '--console=plain',
                           '--max-workers=4', '--no-daemon', '--project-cache-dir', checkout / '.gradle'], checkout)
    return checkout


def project_run(label, checkout):
    output = root / (label + ' build output')
    output.mkdir()
    home = output / 'empty home'
    home.mkdir()
    local_fixture = output / 'fixture'
    shutil.copytree(checkout / fixture, local_fixture)
    empty = output / 'empty'
    empty.mkdir()
    runtime = output / 'language.jar'
    cp = checkout / libs / '*'
    java_compiler = ['java', f'-Duser.home={home}', '-cp', cp, checkout / 'cli/compile.java']
    jdk_compiler = ['javac', '--release', '25', '-proc:none', '-implicit:none', '-Xlint:unchecked', '-Werror',
                    '--source-path', empty, '--module-path', empty]

    def execute(task, arguments, exit_code=0):
        return run(label + '-' + task, arguments, local_fixture, exit_code)

    builder = ['java', f'-Duser.home={home}', '-cp', cp, 'org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder']
    execute('runtime', [*builder, '--complete-float-owner', runtime])
    predecessor = output / 'm203-runtime.jar'
    execute('predecessor', [*builder, '--float-aggregates', predecessor])
    assert digest(runtime.read_bytes()) == complete_sha
    assert digest(predecessor.read_bytes()) == predecessor_sha
    checked = ['--language-runtime', runtime]
    library_sources = {
        'byte-producer': ('byte-singleton', ['byte-singleton/byteproducer/Producer.ceylon']),
        'byte-consumer': ('byte-singleton', ['byte-singleton/byteconsumer/Consumer.ceylon']),
        'number': ('number-protocols', ['number-protocols/witness/Step.ceylon']),
        'float-producer': ('float-singleton', sorted(str(path.relative_to(local_fixture))
                           for path in (local_fixture / 'float-singleton/producer').glob('*.ceylon'))),
        'float-consumer': ('float-singleton', sorted(str(path.relative_to(local_fixture))
                           for path in (local_fixture / 'float-singleton/consumer').glob('*.ceylon'))),
    }
    libraries = {}
    for name, (source_root, sources) in library_sources.items():
        library = output / (name + '.jar')
        execute(name, [*java_compiler, '--library', '--source-root', source_root, '--out', library, *checked, *sources])
        libraries[name] = library

    assert sum(name.endswith('.class') for name in entries(libraries['float-producer'])) == 8
    assert sum(name.endswith('.class') for name in entries(libraries['float-consumer'])) == 18
    scalar = output / 'scalar'
    execute('scalar', [*java_compiler, '--out', scalar, '--entry', 'run', *checked, 'boxed.ceylon'])
    scalar_classes = scalar / 'classes'
    observers = output / 'observers'
    observer_cp = os.pathsep.join(map(str, [runtime, scalar_classes, *libraries.values()]))
    execute('observers', [*jdk_compiler, '-cp', observer_cp, '-d', observers, byte_source, number_source, float_source, float_observer_source])
    adapter = output / 'adapter'
    copy_class(adapter, float_adapter, (observers / float_adapter).read_bytes())
    application = output / 'combined'

    def compile_combined(out, runtime_path, *other):
        options = [arg for source in [adapter, *other] for arg in ('--java-dependency', source)]
        return [*java_compiler, '--out', out, '--entry', 'withReifiedFloatAbsence', '--language-runtime', runtime_path, *options, *base_sources]

    execute('combined', compile_combined(application, runtime))
    classes = application / 'classes'
    untouched_classes = files(classes)
    assert not any('RegisteredProgram' in name for name in untouched_classes)
    assert {name for name in files(scalar_classes) if 'RegisteredProgram' in name} == set(launchers)
    launcher_text, _ = execute('launcher-javap', ['javap', '-v', '-p', '-cp', scalar_classes, generated + 'RegisteredProgram'])
    runtime_contents = entries(runtime)
    for application_files in (files(scalar_classes), untouched_classes):
        assert not application_files.keys() & runtime_contents.keys()
    index_fingerprint = digest(runtime_contents[entry_index])
    assert f'ConstantValue: String {index_fingerprint}'.encode() in launcher_text
    for name in launchers:
        copy_class(classes, name, (scalar_classes / name).read_bytes())
    for name in ('byte-producer', 'byte-consumer', 'float-producer', 'float-consumer'):
        for path, value in entries(libraries[name]).items():
            if path.endswith('.class'):
                copy_class(classes, path, value)
    copy_class(classes, float_adapter, (adapter / float_adapter).read_bytes())
    copy_class(classes, 'ByteSingletonObserver.class', (observers / 'ByteSingletonObserver.class').read_bytes())
    for path in sorted(observers.glob('FloatSingletonObserver*.class')):
        copy_class(classes, path.name, path.read_bytes())
    assert not {name for name in files(classes) if name.endswith('.class')} & runtime_contents.keys()

    prefix = b''.join((local_fixture / name).read_bytes().replace(b'\r\n', b'\n') for name in oracle_sources)
    assert len(prefix.splitlines()) == 70
    suffix = b''.join((local_fixture / 'float-singleton' / (name + '.out')).read_bytes().replace(b'\r\n', b'\n')
                      for name in float_oracles)
    assert len(suffix.splitlines()) == 307
    assert digest(prefix + suffix) == '7fb150c762d77c687d4424b3486d1271328aa08faad834f5129376cbf84d9a96'
    scalar_oracle = (local_fixture / 'boxed.out').read_bytes().replace(b'\r\n', b'\n')
    assert len(scalar_oracle.splitlines()) == 41
    assert digest(scalar_oracle) == '218f032dba19a7dac905146b90efc0d000b0348208ae01ed8e8e8a599c70b16b'
    jar_paths = {}
    for name, directory in [('scalar', scalar_classes), ('combined', classes)]:
        jar = output / (name + '.jar')
        jar_paths[name] = jar
        execute(name + '-package', ['jar', '--create', '--file', jar, '-C', directory, '.'])
        packaged = entries(jar)
        assert 'META-INF/MANIFEST.MF' in packaged
        assert {n: b for n, b in packaged.items() if n != 'META-INF/MANIFEST.MF'} == files(directory)

    relocated = root / (label + ' relocated %')
    relocated.mkdir()
    launch_home = relocated / 'empty home'
    launch_home.mkdir()
    vm = ['java', f'-Duser.home={launch_home}', '--limit-modules', 'java.base', '-Xverify:all']

    def launch(task, arguments, exit_code=0):
        return run(label + '-' + task, [*vm, *arguments], relocated, exit_code)

    def relocate(path):
        target = relocated / path.name
        return Path(shutil.move(path, target))

    runtime, predecessor = relocate(runtime), relocate(predecessor)
    scalar, application, observers = relocate(scalar), relocate(application), relocate(observers)
    libraries = {name: relocate(path) for name, path in libraries.items()}
    jar_paths = {name: relocate(path) for name, path in jar_paths.items()}
    scalar_classes, classes = scalar / 'classes', application / 'classes'
    for name, directory, expected in [('scalar', scalar_classes, scalar_oracle), ('combined', classes, prefix + suffix)]:
        jar = jar_paths[name]
        for form, app in [('directory', directory), ('jar', jar)]:
            for registered in [False, True]:
                mode = 'registered' if registered else 'ordinary'
                options = (['-Dfenix.replay.application=' + str(app), '-Dfenix.replay.runtime=' + str(runtime),
                            '-Dfenix.replay.registered=' + str(registered).lower()] if name == 'combined' else [])
                arguments = ([app, generated + 'RegisteredProgram', runtime] if registered else
                             [os.pathsep.join(map(str, (app, runtime))), generated + 'Program'])
                stdout, stderr = launch('-'.join((name, form, mode)), [*options, '-cp', *arguments])
                assert not stderr and stdout == expected, (name, form, mode, stdout, stderr)

    byte_observer_cp = os.pathsep.join(map(str, (observers, runtime, libraries['byte-producer'],
                                                      libraries['byte-consumer'], jar_paths['combined'])))
    stdout, stderr = launch('byte-observer', ['-cp',
        byte_observer_cp, 'ByteSingletonObserver', runtime, libraries['byte-producer'], libraries['byte-consumer'], jar_paths['combined']])
    assert not stderr and stdout == b'independent Byte Singleton transport preserves payload, descriptors and Finished\n'
    float_observer_cp = os.pathsep.join(map(str, (observers, runtime, libraries['float-producer'],
                                                       libraries['float-consumer'], jar_paths['combined'])))
    stdout, stderr = launch('float-observer', ['-cp',
        float_observer_cp, 'FloatSingletonObserver', runtime, libraries['float-producer'], libraries['float-consumer'],
        jar_paths['combined']])
    assert not stderr and stdout == b'independent Float Singleton transport preserves payload, descriptors and Finished\n'
    number_observer_cp = os.pathsep.join(map(str, (observers, libraries['number'], runtime)))
    stdout, stderr = launch('number-observer', ['-cp',
        number_observer_cp, 'NumberProtocolObserver', runtime, libraries['number']])
    assert not stderr and stdout == b'linked numeric defaults and distinct exponent dispatch\n'

    for test, lookup, owner in [('combined', classes, generated + 'Program'), ('adapter', adapter, 'replay.FloatWitness'),
                                ('consumer', libraries['float-consumer'], 'consumer.Consumer'),
                                ('cursor', libraries['float-producer'], 'producer.Cursor'),
                                ('runtime-float', runtime, 'ceylon.language.Float')]:
        execute('javap-' + test, ['javap', '-p', '-s', '-c', '-l', '-cp', lookup, owner])
    consumer_calls = (logs / (label + '-javap-consumer.out')).read_bytes()
    for call in [b'Number.getSign:()J', b'Number.getFractionalPart:()Ljava/lang/Object;',
                 b'Exponentiable.power:(Ljava/lang/Object;)Ljava/lang/Object;',
                 b'Float.sum:(Lceylon/language/Iterable;)D', b'Float.product:(Lceylon/language/Iterable;)D']:
        assert call in consumer_calls, call
    runtime_calls = (logs / (label + '-javap-runtime-float.out')).read_bytes()
    for call in [b'Iterable.iterator:()Lceylon/language/Iterator;', b'Iterator.next:()Ljava/lang/Object;',
                 b'finished_.get_:()Lceylon/language/Finished;']:
        assert call in runtime_calls, call
    runtime_abi, _ = execute('runtime-float-abi', ['javap', '-p', '-s', '-cp', runtime, 'ceylon.language.Float'])
    methods = []
    for method, descriptor in re.findall(rb'^  .*?([\w.$<>]+)\([^\n]*\);\n    descriptor: (\([^\n]+)$',
                                         runtime_abi, re.MULTILINE):
        methods.append((b'<init>' if method == b'ceylon.language.Float' else method, descriptor))
    assert len(set(methods)) == len(methods) == 122, methods
    bindings = runtime_contents[binding].splitlines()
    assert bindings[0] == b'owner\tmember\tdescriptor\tselection'
    method_bindings = [tuple(row.split(b'\t')) for row in bindings[1:]]
    assert len(method_bindings) == 42
    assert all(owner == b'ceylon.language.Float' and (name, desc) in methods
               for owner, name, desc, selection in method_bindings)
    assert sum(selection.startswith(b'checked ') for owner, name, desc, selection in method_bindings) == 38
    assert b'replay/FloatWitness.observe:()V' in (logs / (label + '-javap-combined.out')).read_bytes()

    if label == 'first':
        refused = output / 'new-output'
        refusals = output / 'scratch refusal copies'
        refusals.mkdir()
        protected = [runtime, predecessor, *jar_paths.values(), *libraries.values()]
        def snapshot():
            items = {str(path): digest(path.read_bytes()) for path in protected}
            for package in [scalar, application, observers]:
                items.update({package.name + '/' + name: digest(value) for name, value in files(package).items()})
            return items
        initial = snapshot()
        refusal_report = {}

        def reject(subtype, artifact, compiler_message, launcher_message, *extra):
            stdout, stderr = execute('refused-' + subtype + '-compile', compile_combined(refused, artifact, *extra), 2)
            assert not stdout and compiler_message in stderr and not refused.exists(), (subtype, stdout, stderr)
            if launcher_message:
                for app in [classes, jar_paths['combined']]:
                    form = 'jar' if app.suffix == '.jar' else 'directory'
                    stdout, stderr = launch('refused-' + subtype + '-' + form,
                        ['-cp', app, generated + 'RegisteredProgram', artifact], 2)
                    assert not stdout and b'Cannot register language runtime: ' in stderr and launcher_message in stderr, (subtype, stdout, stderr)
            assert snapshot() == initial and not refused.exists(), subtype
            refusal_report[subtype] = {'compiler': compiler_message.decode(), 'launcher': launcher_message.decode()}

        def mutated(name, values):
            target = refusals / (name + '.jar')
            with ZipFile(target, 'x') as archive:
                for key, value in values.items():
                    archive.writestr(key, value)
            return target
        absent = refusals / 'absent-runtime.jar'
        reject('missing-runtime', absent, b'absent-runtime.jar', b'absent-runtime.jar')
        missing = mutated('missing-owner', {n: b for n, b in runtime_contents.items() if n != float_owner})
        reject('missing-owner', missing, b'missing entries [ceylon/language/Float.class]',
               b'Missing language runtime entries: [ceylon/language/Float.class]')
        conflict = mutated('conflicting-owner', {float_owner: runtime_contents[float_owner]})
        reject('conflicting-owner', runtime, b'conflicting-owner.jar!ceylon/language/Float.class:?:?: error: Reserved binary package: ceylon.language', b'', conflict)
        changed_float = mutated('changed-float', runtime_contents | {float_owner: b'changed Float'})
        reject('changed-float', changed_float, b'entry fingerprint mismatch: ceylon/language/Float.class',
               b'entry fingerprint mismatch: ceylon/language/Float.class')
        substitute = b'changed complete Float owner binding\n'
        changed_binding = runtime_contents | {binding: substitute}
        mismatch = b'entry fingerprint mismatch: ' + binding.encode()
        reject('changed-binding', mutated('changed-binding', changed_binding), mismatch, mismatch)
        index = runtime_contents[entry_index]
        old_row = next(row for row in index.splitlines() if row.startswith(binding.encode() + b'\t'))
        new_row = f'{binding}\t{len(substitute)}\t{digest(substitute)}'.encode()
        forged = mutated('forged-index', changed_binding | {entry_index: index.replace(old_row, new_row)})
        reject('forged-index', forged, mismatch, b'entry index fingerprint mismatch')
        report('refusals', {'protectedArtifacts': initial, 'cases': refusal_report})

    index_rows = runtime_contents[entry_index].decode().splitlines()
    expected_index = {parts[0]: {'size': int(parts[1]), 'sha256': parts[2]}
                      for parts in (row.split('\t') for row in index_rows[1:])}
    assert len(expected_index) == len(index_rows) - 1 == 159
    assert expected_index == hashes({n: b for n, b in runtime_contents.items() if n != entry_index})
    for table, count in [(provenance, 104), (omissions, 75)]:
        assert len(runtime_contents[table].decode().splitlines()) == count + 1
    source_rows = runtime_contents[provenance].decode().splitlines()
    assert source_rows[0] == 'upstream-revision\t060c4faecbcf0f334565832354683b4bb1d31e2c'
    checked_sources = []
    attribution_only = []
    for row in source_rows[1:]:
        expected, path = row.split('\t')
        target = checkout / path
        if path.startswith('language/src/'):
            target = checkout / 'typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap' / path.removeprefix('language/src/')
            assert target.is_file(), target
        if path == 'language/runtime/ceylon/language/Float.java':
            target = checkout / 'jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/numeric/Float.complete'
        if target.is_file():
            assert digest(target.read_bytes()) == expected, target
            checked_sources.append(path)
        else:
            attribution_only.append(path)
    descriptor_rows = runtime_contents['META-INF/ceylon-fenix/language-descriptors.properties'].decode().splitlines()
    assert {'module.name=ceylon.language', 'module.version=1.3.4-SNAPSHOT', 'package.count=6'} <= set(descriptor_rows)
    assert {row.split('=')[1] for row in descriptor_rows if row.startswith('package.') and '.name=' in row} == {
        'ceylon.language', 'ceylon.language.impl', 'ceylon.language.meta', 'ceylon.language.meta.declaration',
        'ceylon.language.meta.model', 'ceylon.language.serialization'}
    compiler_stage, path_constants = compiler_inventory(checkout)
    return {'runtime': runtime, 'predecessor': predecessor, 'runtime_entries': runtime_contents,
            'verifiedSourceRows': checked_sources, 'attributionOnlySourceRows': attribution_only,
            'compilerStage': compiler_stage, 'compilerGrammarPaths': path_constants,
            'oracleSHA256': {'scalar': digest(scalar_oracle), 'combined': digest(prefix + suffix)},
            'libraries': {name: jar_inventory(path) for name, path in libraries.items()},
            'scalar_classes': hashes({n: b for n, b in files(scalar_classes).items() if n.endswith('.class')}),
            'combined_classes': hashes({n: b for n, b in files(classes).items() if n.endswith('.class')}),
            'adapter': hashes(files(adapter)), 'observers': hashes(files(observers)), 'scalar_sources': hashes({n: b for n, b in files(scalar).items() if not n.startswith('classes/')}),
            'combined_sources': hashes({n: b for n, b in files(application).items() if not n.startswith('classes/')}),
            'applications': {name: jar_inventory(path) for name, path in jar_paths.items()}}


# Stage and execute sequentially so each build has its own project cache and products.
first = project_run('first', copy_sources('first'))
second = project_run('second', copy_sources('second'))
runtime = first.pop('runtime')
assert runtime.read_bytes() == second.pop('runtime').read_bytes()
old_runtime = first.pop('predecessor')
assert old_runtime.read_bytes() == second.pop('predecessor').read_bytes()
grammar_paths = [first.pop('compilerGrammarPaths'), second.pop('compilerGrammarPaths')]
assert grammar_paths[0]['grammar'] != grammar_paths[1]['grammar']
assert all(value != grammar_paths[1]['rawSHA256'][name] for name, value in grammar_paths[0]['rawSHA256'].items())
assert first == second, [name for name, value in first.items() if value != second.get(name)]
current = first.pop('runtime_entries')
previous = entries(old_runtime)
added = sorted(current.keys() - previous.keys())
removed = sorted(previous.keys() - current.keys())
changed = sorted(name for name in current.keys() & previous.keys() if current[name] != previous[name])
equal = len(current.keys() & previous.keys()) - len(changed)
assert (len(added), len(changed), len(removed), equal) == (31, 14, 1, 115)
assert removed == [predecessor_binding]
assert binding in added and float_owner in changed

old_ledger = (
    b'Remaining Float source linkage\tOpen Absent, first-class callable forms, Object arguments and remaining '
    b'public Float producers require compiler support\n'
)
next_row = b'runtime and system documentation and annotations\t'
current_ledger = current[omissions]
assert old_ledger not in current_ledger and current_ledger.count(next_row) == 1
historical_ledger = current_ledger.replace(next_row, old_ledger + next_row)
assert digest(historical_ledger) == 'ac224aa46c0e6d056931d1093a1f1a10676aec56afa55df295614678bf29990d'
rows = current[entry_index].splitlines(keepends=True)
position = next(i for i, row in enumerate(rows) if row.startswith(omissions.encode() + b'\t'))
rows[position] = f'{omissions}\t{len(historical_ledger)}\t{digest(historical_ledger)}\n'.encode()
historical_index = b''.join(rows)
assert digest(historical_index) == 'f05953eff2549f4990fae8ffd769eaaa9ed8a4eb3f38efd6cea48ec03b917454'
(root / 'historical-complete-omissions.tsv').write_bytes(historical_ledger)
(root / 'historical-complete-index.tsv').write_bytes(historical_index)
for name in [binding, entry_index, provenance, omissions, 'META-INF/ceylon-fenix/language-descriptors.properties']:
    (root / Path(name).name).write_bytes(current[name])

report('comparison', {
    'sourceRevision': source_revision.decode().strip(),
    'sourceArchiveSHA256': digest(archive.read_bytes()),
    'frozenManifestSHA256': digest(args.manifest.read_bytes()) if args.manifest else None,
    'runtimeJarSHA256': digest(runtime.read_bytes()),
    'runtimeEntries': list(current),
    'runtimePayloads': hashes(current),
    'classes': sum(name.endswith('.class') for name in current),
    'resources': sum(not name.endswith('.class') for name in current),
    'M203': {'sha256': digest(old_runtime.read_bytes()), 'added': added, 'changed': changed, 'removed': removed, 'equal': equal},
    'compilerGrammarPaths': grammar_paths,
    **first,
})
print(f'Runtime {digest(runtime.read_bytes())}, {len(first["scalar_classes"])} scalar classes, '
      f'{len(first["combined_classes"])} combined classes and 16 verified launches match', flush=True)
