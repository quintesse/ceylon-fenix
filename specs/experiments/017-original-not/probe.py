"""Run at the Fenix root after offline staging. Writes only fresh planning evidence."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
assert Path.cwd().resolve() == ROOT
prefix = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/"
hashes = {
    "not": "b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584",
    "and": "75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee",
    "or": "42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6",
}
parent = ROOT / "build/investigation-017"
parent.mkdir(parents=True, exist_ok=True)
out = Path(tempfile.mkdtemp(dir=parent))
print(out, flush=True)
lib = out / "lib"
shutil.copytree(ROOT / "cli/build/parser/lib", lib)
jars = sorted(lib.glob("*.jar"))
assert len(jars) == 5
classpath = os.pathsep.join(map(str, jars))
sources = {}
with zipfile.ZipFile(next(lib.glob("typechecker-*.jar"))) as jar:
    for name, expected in hashes.items():
        path = prefix + name + ".ceylon"
        raw = jar.read(path)
        assert hashlib.sha256(raw).hexdigest() == expected
        assert raw == (ROOT / "typechecker/src/main/resources" / path).read_bytes()
        sources[name] = raw.decode()
        print(name, len(raw), expected)

env = os.environ.copy()
for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"):
    env.pop(key, None)
home = out / "home"
home.mkdir()
env["USERPROFILE"] = env["HOME"] = str(home)
jdk = Path(env["JAVA_HOME"]) / "bin"
records = []


def run(label, args, expected=0):
    command = list(map(str, args))
    start = time.monotonic()
    result = subprocess.run(command, cwd=out, env=env, text=True, encoding="utf-8",
                            capture_output=True, timeout=240)
    records.append(dict(label=label, argv=command, seconds=round(time.monotonic()-start, 2),
                        exit=result.returncode))
    (out / "commands.json").write_text(json.dumps(records, indent=2))
    for ext, stream in (("stdout", result.stdout), ("stderr", result.stderr)):
        (out / (label + "." + ext)).write_text(stream, encoding="utf-8")
    print(label, result.returncode, records[-1]["seconds"], flush=True)
    if result.returncode != expected:
        raise RuntimeError(result.stdout + result.stderr)
    return result


java = [jdk / "java", "-Duser.home=" + str(home)]
main = "org.eclipse.ceylon.fenix.generated.Program"
candidate = (HERE / "candidate/app/run.ceylon").read_text()
oracle = (HERE / "candidate.expected.txt").read_text()
all_calls = """class Sample() {}
Boolean yes(Sample x) { print("yes"); return true; }
Boolean no(Sample x) { print("no"); return false; }
shared void run() {
    value x = Sample();
    print(and<Sample>(no, yes)(x));
    print(and<Sample>(yes, no)(x));
    print(or<Sample>(yes, no)(x));
    print(or<Sample>(no, yes)(x));
}
"""
unbound = "Only local scalar reads"
generic_guard = "Generic arguments require non-null admitted source references"
flip = "Boolean flip<in T>(Boolean(T) p)(T x)=>!p(x);\n"
scalar = "shared void run(){print(flip<Integer>((Integer i)=>true)(1));}"
nullable = "Boolean accepts(String? x)=>true; shared void run(){print(flip<String?>(accepts)(null));}"
cases = [
    ("canonical", candidate, unbound, "not"),
    ("and-or", all_calls, unbound, "and,or"),
    ("alias", "import ceylon.language { invert=not }\n" + candidate.replace("not<", "invert<"),
     "Imported declaration", "not"),
    ("integer", scalar.replace("flip<", "not<"), unbound, "not"),
    ("nullable", nullable.replace("flip<", "not<"),
     "Callable signatures/captures require admitted non-null types", "not"),
    ("control-integer", flip + scalar, generic_guard),
    ("control-nullable", flip + nullable, "Callable signatures/captures require admitted non-null types"),
    ("wrong-callback", "class A(){} class B(){} shared void run(){print(not<A>((B x)=>true)(A()));}",
     "assignable"),
    ("full-user-copy", sources["not"] + "\n" + candidate, "AnonymousAnnotation"),
    ("parameter-doc", 'Boolean test("Parameter doc" Boolean x)=>x; shared void run(){}', "AnonymousAnnotation"),
    ("tag-only", 'tagged("Functions") shared void run(){}', "Unsupported annotation"),
    ("finished", "class Once<T>(T x) satisfies Iterator<T>{variable Boolean done=false;"
     "shared actual T|Finished next(){if(done){return finished;}done=true;return x;}} shared void run(){}",
     "UnionType"),
]
for label, source, *_ in cases:
    (out / (label + ".ceylon")).write_text(source, encoding="utf-8")
(out / "cases.tsv").write_text("".join("\t".join([label, *fields])+"\n" for label, _, *fields in cases))
empty = out / "empty"
empty.mkdir()
classes = out / "probe"
run("jdk", [*java, "-version"])
run("javac-probes", [jdk / "javac", "--release", "25", "-proc:none", "-sourcepath", empty, "--module-path",
                    empty, "-cp", classpath, "-d", classes, HERE / "BootstrapProbe.java", HERE / "BoundaryProbe.java",
                    HERE / "BodyControl.java"])
run("boundaries", [*java, "-cp", str(classes)+os.pathsep+classpath, "org.eclipse.ceylon.fenix.jvm.BoundaryProbe", out])
cli = shutil.copy2(ROOT / "cli/compile.java", out)


def compile_app(label, source, code=0):
    folder = out / label / "app"
    folder.mkdir(parents=True)
    path = folder / "run.ceylon"
    path.write_text(source, encoding="utf-8")
    dest = out / (label + "-output")
    result = run(label+"-compile", [*java, "-cp", classpath, cli, "--source-root", folder.parent,
                                    "--entry", "app::run", "--out", dest, path], code)
    if code:
        assert not dest.exists() and unbound in result.stderr and not result.stdout
    return dest


compile_app("genuine", candidate, 1)
# Ordinary user functions: these controls measure body/representation cost only.
pair = ("Boolean both<in T>(Boolean(T) p, Boolean(T) q)(T x)=>p(x) && q(x);\n"
        "Boolean either<in T>(Boolean(T) p, Boolean(T) q)(T x)=>p(x) || q(x);\n")
controls = [
    ("synthetic-not", flip + candidate.replace("not<", "flip<"), oracle),
    ("synthetic-pair", pair + all_calls.replace("and<", "both<").replace("or<", "either<"),
     "no\nfalse\nyes\nno\nfalse\nyes\ntrue\nno\nyes\ntrue\n"),
    ("user-shadow", "Boolean not<in T>(Boolean(T) p)(T x)=>p(x);\n" + candidate,
     "select\nready\nfirst\ntrue\nsecond\nfalse\n"),
]
def inspect_and_run(label, dest, expected, body_files):
    artifacts = sorted(p.name for p in (dest / "classes").rglob("*.class"))
    print(label, "classes", len(artifacts), artifacts)
    generated = next(dest.rglob("Program.java")).read_text()
    mapping = (dest / "source-map.tsv").read_text()
    assert "$invoke" in generated
    mapped = {line.split("\t")[1] for line in mapping.splitlines() if prefix in line}
    assert mapped == {prefix + name + ".ceylon" for name in body_files}
    for name in body_files:
        line = "17" if name == "not" else "19"
        assert any(fields[1] == prefix+name+".ceylon" and fields[2] == line
                   for fields in (row.split("\t") for row in mapping.splitlines()))
    for mode in ("classes", "jar"):
        if mode == "classes":
            args = ["-cp", dest / "classes", main]
        else:
            artifact = out / (label + ".jar")
            run(label+"-package", [jdk / "jar", "--create", "--file", artifact, "--main-class", main,
                                    "-C", dest / "classes", "."])
            args = ["-jar", artifact]
        result = run(label+"-"+mode, [*java, *args])
        assert result.stdout == expected and not result.stderr
    assert run(label+"-deps", [jdk / "jdeps", "--print-module-deps", dest / "classes"]).stdout == "java.base\n"


for label, source, expected in controls:
    inspect_and_run(label, compile_app(label, source), expected, [])
# Measure body feasibility independently of the absent production trust and metadata path.
for case, names, expected in (("canonical", ["not"], oracle), ("and-or", ["and", "or"], controls[1][2])):
    label = "ast-control-" + case
    dest = out / (label + "-output")
    run(label+"-compile", [*java, "-cp", str(classes)+os.pathsep+classpath,
                           "org.eclipse.ceylon.fenix.jvm.BodyControl", out / (case+".ceylon"), dest, *names])
    inspect_and_run(label, dest, expected, names)

assert not list(out.rglob(".fenix-staging-*"))
inputs = jars + list(out.glob("*.ceylon")) + [HERE / f for f in (
    "probe.py", "BootstrapProbe.java", "BoundaryProbe.java", "BodyControl.java",
    "candidate/app/run.ceylon", "candidate.expected.txt")]
inputs += [Path(cli), out / "cases.tsv"]
(out / "inputs.json").write_text(json.dumps({str(f): hashlib.sha256(f.read_bytes()).hexdigest()
                                              for f in inputs}, indent=2))
print("PASS", out)
