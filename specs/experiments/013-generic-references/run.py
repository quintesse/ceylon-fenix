"""M12 planning baseline. No production changes, imports or Fenix generic execution."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import uuid

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
assert Path.cwd().resolve() == ROOT, "Run from ceylon-fenix"
p = argparse.ArgumentParser()
p.add_argument("--jdk", required=True, type=Path)
a = p.parse_args()
out = ROOT / "build/investigation-013" / (datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d-%H%M%S") + "-" + uuid.uuid4().hex[:8])
out.mkdir(parents=True)
print(out, flush=True)
env = dict(os.environ)
for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"):
    env.pop(key, None)
records = []


def tool(name):
    return a.jdk / "bin" / (name + (".exe" if os.name == "nt" else ""))


def run(name, argv, expected=0):
    argv = list(map(str, argv))
    r = subprocess.run(argv, cwd=ROOT, env=env, capture_output=True, text=True, encoding="utf-8", timeout=300)
    (out / (name + ".stdout.txt")).write_text(r.stdout, encoding="utf-8")
    (out / (name + ".stderr.txt")).write_text(r.stderr, encoding="utf-8")
    records.append(dict(name=name, argv=argv, expected=expected, actual=r.returncode))
    (out / "commands.json").write_text(json.dumps(records, indent=2), encoding="utf-8")
    assert r.returncode == expected, (name, r.stdout[-5000:], r.stderr[-5000:])
    print(name, r.returncode, flush=True)
    return r


run("head", ["git", "rev-parse", "HEAD"])
run("jdk", [tool("java"), "-version"])
lib = out / "compiler-lib"
shutil.copytree(ROOT / "cli/build/parser/lib", lib)
assert len(list(lib.glob("*.jar"))) == 5
shutil.copy2(ROOT / "cli/compile.java", out / "compile.java")
shutil.copy2(Path(__file__), out / "run.py")
shutil.copy2(HERE / "BoundaryProbe.java", out / "BoundaryProbe.java")
cp = str(lib / "*")
cases = out / "cases"
shutil.copytree(HERE / "candidate", cases / "candidate")
rows = ["candidate\ttrue"]
fixtures = {
    "closure": (True, 'Integer(Integer) offset(Integer n) => (Integer x) => n+x; shared void run(){ value f=offset(2); print(f(3)); }'),
    "initialization": (True, 'class Counter(){print("init"); variable Integer n=0; shared Integer next(){n=n+1; return n;}} shared void run(){value c=Counter();print(c.next());}'),
    "reference-property": (True, 'class Label(shared String name){} class Box(shared Label item){} shared void run(){print(Box(Label("a")).item.name);}'),
    "scalar-generic": (True, 'T carry<T>(T x)=>x; shared void run(){print(carry<Integer>(1));}'),
    "generic-unused": (True, 'class Box<T>(shared T item){} shared void run(){print(1);}'),
    "generic-untaken": (True, 'T carry<T>(T x)=>x; shared void run(){if(false){print(carry<Integer>(1));}}'),
    "invariant-invalid": (False, 'interface Named{} class Label() satisfies Named{} class Box<T>(shared T item){} shared void run(){Box<Named> b=Box<Label>(Label());}'),
}
for name, (semantic, source) in fixtures.items():
    folder = cases / name
    folder.mkdir()
    (folder / "run.ceylon").write_text(source + "\n", encoding="utf-8")
    rows.append(name + "\t" + str(semantic).lower())
(cases / "cases.tsv").write_text("\n".join(rows) + "\n", encoding="utf-8")
empty = out / "empty"
empty.mkdir()
classes = out / "probe-classes"
run("javac-probe", [tool("javac"), "--release", "25", "-proc:none", "-sourcepath", empty,
                     "--module-path", empty, "-cp", cp, "-d", classes, out / "BoundaryProbe.java"])
run("boundaries", [tool("java"), "-cp", str(classes) + os.pathsep + cp,
                   "org.eclipse.ceylon.fenix.jvm.BoundaryProbe", cases])
sources = sorted((cases / "candidate").rglob("*.ceylon"))
r = run("cli-candidate", [tool("java"), "-cp", cp, out / "compile.java", "--source-root", cases / "candidate",
                          "--out", out / "candidate-output", "--entry", "app::run", *sources], 1)
assert not r.stdout and not (out / "candidate-output").exists()
assert not list(out.rglob(".fenix-staging-*"))
shutil.copy2(HERE / "ErasedPrototype.java", out / "ErasedPrototype.java")
shutil.copy2(HERE / "candidate.expected.txt", out / "candidate.expected.txt")
prototype = out / "prototype-classes"
run("javac-prototype", [tool("javac"), "--release", "25", "-proc:none", "-sourcepath", empty,
                        "--module-path", empty, "-cp", empty, "-d", prototype, out / "ErasedPrototype.java"])
r = run("prototype", [tool("java"), "-cp", prototype, "ErasedPrototype"])
assert r.stdout == (HERE / "candidate.expected.txt").read_text(encoding="utf-8")
r = run("prototype-bridge", [tool("javap"), "-p", "-v", "-cp", prototype, "ErasedPrototype$Fixed"])
assert "ACC_BRIDGE" in r.stdout and "()Ljava/lang/Object;" in r.stdout
shutil.copy2(ROOT / "examples/jvm/squares.ceylon", out / "squares.ceylon")
run("fenix-control-compile", [tool("java"), "-cp", cp, out / "compile.java", "--out", out / "control",
                              "--entry", "run", out / "squares.ceylon"])
r = run("fenix-control-run", [tool("java"), "-cp", out / "control/classes", "org.eclipse.ceylon.fenix.generated.Program"])
assert r.stdout == "sum of squares: 55\ntrue\n-2\n-1\n"
hashes = {str(f.relative_to(out)): hashlib.sha256(f.read_bytes()).hexdigest()
          for folder in (lib, cases) for f in folder.rglob("*") if f.is_file()}
(out / "input-sha256.json").write_text(json.dumps(hashes, indent=2), encoding="utf-8")
(out / "summary.json").write_text(json.dumps(dict(cases=len(rows), api_rejections=2*len(rows),
    candidate_parse=True, candidate_semantic=True, candidate_fenix_execution=False,
    prototype_execution=True, existing_fenix_control=True, complete_library_closures=0,
    sibling_inputs=False), indent=2), encoding="utf-8")
print("PASS: investigation baseline only", flush=True)
