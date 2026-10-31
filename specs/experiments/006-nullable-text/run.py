"""Copied-distribution M6 acceptance. Run from the Fenix root; local JDK only."""
import argparse
import datetime
import os
from pathlib import Path
import shutil
import subprocess
import uuid

parser = argparse.ArgumentParser()
parser.add_argument('--jdk', required=True, type=Path)
args = parser.parse_args()
root = Path.cwd()
evidence = root / 'build/experiments/006-nullable-text' / (datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-'+uuid.uuid4().hex[:8])
evidence.mkdir(parents=True)
env = os.environ.copy()
for name in ('CLASSPATH', 'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'):
    env.pop(name, None)
env['JAVA_HOME'] = str(args.jdk)
home = evidence / 'fresh home'
home.mkdir()
env['HOME'] = env['USERPROFILE'] = str(home)
count = 0

def tool(name, *arguments, expected=0):
    global count
    executable = args.jdk / 'bin' / (name + ('.exe' if os.name == 'nt' else ''))
    command = [str(executable), *map(str, arguments)]
    result = subprocess.run(command, cwd=evidence, env=env, capture_output=True, timeout=45, encoding='utf-8', errors='replace')
    count += 1
    (evidence / f'{count:03}-{name}.log').write_text(f'{command!r}\nexit={result.returncode}\nstdout:\n{result.stdout}\nstderr:\n{result.stderr}', encoding='utf-8')
    assert result.returncode == expected, (command, result.returncode, result.stdout, result.stderr)
    return result

# Staging is an explicit prerequisite, never modified by this runner.
dist = evidence / 'copied distribution'
shutil.copytree(root / 'cli/build/parser/lib', dist / 'lib')
assert len(list((dist / 'lib').glob('*.jar'))) == 5
for script in ('parse.java', 'typecheck.java', 'compile.java'):
    shutil.copy2(root / 'cli' / script, dist / script)
cp = str(dist / 'lib/*')
deps = evidence / 'dependency with spaces'
deps.mkdir()
java = evidence / 'Text.java'
java.write_text('''package demo;
public final class Text {
    private static long count;
    private static long transformations;
    public static String read(String path) {
        try {var p=java.nio.file.Path.of(path); return java.nio.file.Files.exists(p)?java.nio.file.Files.readString(p):null;}
        catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
    public static String upper(String text){transformations++;return text.toUpperCase(java.util.Locale.ROOT);}
    public static long transforms(){return transformations;}
    public static void write(String path,String text) {
        try {java.nio.file.Files.writeString(java.nio.file.Path.of(path),text);}
        catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
    public static String nextLine(){return ++count==1?"one":count==2?"":null;}
    public static long calls(){return count;}
    public static void writeLine(String line){System.out.println(line==null?"ABSENT":line);}
}''', encoding='utf-8')
tool('javac', '--release', '25', '-proc:none', '-d', deps, java)
jar = evidence / 'text.jar'
tool('jar', '--create', '--file', jar, '-C', deps, '.')
source = evidence / 'run.ceylon'
source.write_text('''import demo { Text }
String? readText(String path)=>Text.read(path);
String? forward(String? text)=>text;
shared void run() {
    String? text=readText("input.txt");
    if(exists text){
        if(exists transformed=Text.upper(text)){Text.write("output.txt","read: ``transformed``");}
    } else {print("No text"); forward(text);}
    print(Text.transforms());
    while(exists line=Text.nextLine()){Text.writeLine(line);}
    print(Text.calls());
    value unchecked=Text.read("missing.txt"); value copy=unchecked;
    if(exists copy){print(copy);} else {Text.writeLine(copy);}
    Text.writeLine(null); Text.read("missing.txt");
}''', encoding='utf-8')
for label, dependency in (('dir', deps), ('jar', jar)):
    tool('java', '-cp', cp, dist/'typecheck.java', '--java-dependency', dependency, source)
    app = evidence / (label+'-app')
    tool('java', '-cp', cp, dist/'compile.java', '--java-dependency', dependency, '--out', app, '--entry', 'run', source)
    assert not (evidence/'output.txt').exists(), 'Compiler executed I/O'
    runtime_cp = str(app/'classes')+os.pathsep+str(dependency)
    present = 'hello\t😀é\r\n'
    (evidence/'input.txt').write_bytes(present.encode('utf-8'))
    ran = tool('java', '-cp', runtime_cp, 'org.eclipse.ceylon.fenix.generated.Program')
    assert ran.stdout == '1\none\n\n3\nABSENT\nABSENT\n', ran.stdout
    assert (evidence/'output.txt').read_bytes() == ('read: '+present.upper()).encode('utf-8')
    (evidence/'input.txt').unlink()
    (evidence/'output.txt').unlink()
    absent = tool('java', '-cp', runtime_cp, 'org.eclipse.ceylon.fenix.generated.Program')
    assert absent.stdout == 'No text\n0\none\n\n3\nABSENT\nABSENT\n', absent.stdout
    assert not (evidence/'output.txt').exists()
    assert not (app/'classes/demo').exists()
    tool('java', '-cp', app/'classes', 'org.eclipse.ceylon.fenix.generated.Program', expected=1)
    bytecode = tool('javap', '-c', '-p', '-classpath', app/'classes', 'org.eclipse.ceylon.fenix.generated.Program')
    assert 'demo/Text.nextLine:()Ljava/lang/String;' in bytecode.stdout
    for index, body in enumerate(('String s=Text.read("missing.txt");', 'print(Text.read("missing.txt"));',
                                  'value raw=Text.read("missing.txt"); value copy=raw; print(copy);')):
        negative = evidence / (label+str(index)+'.ceylon')
        negative.write_text('import demo {Text} shared void run(){'+body+'}', encoding='utf-8')
        tool('java', '-cp', cp, dist/'typecheck.java', '--java-dependency', dependency, negative)
        output = evidence / (label+str(index)+'-rejected')
        failure = tool('java', '-cp', cp, dist/'compile.java', '--java-dependency', dependency, '--out', output, '--entry', 'run', negative, expected=1)
        assert 'nullable storage or exists narrowing' in failure.stderr
        assert ':1:' in failure.stderr and not output.exists()
assert not list(evidence.glob('.fenix-staging-*'))
jar.rename(evidence/'released-text.jar')
(evidence/'summary.txt').write_text(f'{count} processes passed; Windows/JDK 25; copied five-JAR distribution; directory/JAR present/absent I/O.\n', encoding='utf-8')
print(f'{count} processes passed: {evidence}')
