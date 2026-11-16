"""Historical M21 planning probes. Run at closed M20; not a completion gate.

From the Fenix root, after :cli:prepareCompiler:
    python specs/experiments/021-finished/investigate.py
Only --inspect-sources reads the sibling checkout (read-only Git/byte comparison).
"""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import time
import uuid
import zipfile

ROOT = Path(__file__).resolve().parents[3]
REV = "060c4faecbcf0f334565832354683b4bb1d31e2c"
CASES = {
    "finished": '''Finished end() => finished;
Finished other() => finished;
shared void run() {
    print(end().string);
    print(end() === other());
    print(identical(end(), other()));
}
''',
    "singleton": '''abstract class End() of stop {}
object stop extends End() { string => "stop"; }
End end() => stop;
shared void run() { print(end().string); print(end() === stop); }
''',
    "shortcut": '''class Label() { string => "label"; }
shared void run() { print(Label().string); }
''',
    "explicit-string": '''class Label() { shared actual String string => "label"; }
shared void run() { print(Label().string); }
''',
    "identity": '''shared void run() { print(identity<String>("A")); }
''',
    "identity-control": '''T carry<T>(T item) => item;
class Ticket() {}
shared void run() {
    value ticket = Ticket();
    print(carry<String>("A"));
    print(identical(carry<Ticket>(ticket), ticket));
}
''',
    "noop": '''String mark() { print("argument"); return "A"; }
shared void run() { noop(mark()); print("done"); }
''',
    "comparison": '''Comparison reverse(Comparison c) => c.reversed;
shared void run() {
    print(reverse(smaller).string);
    print(reverse(larger).string);
    print(identical(reverse(equal), equal));
}
''',
    "plus": '''shared void run() { print(plus<String>("A", "B")); }
''',
    "plus-control": '''Value add<Value>(Value x, Value y)
        given Value satisfies Summable<Value> => x+y;
shared void run() { print(add<String>("A", "B")); }
''',
    "iterator": '''class Once() satisfies Iterator<String> {
    variable Boolean pending = true;
    shared actual String|Finished next() {
        if (pending) { pending = false; return "A"; }
        return finished;
    }
}
shared void run() {
    value it = Once();
    if (is String item = it.next()) { print(item); }
    if (is Finished end = it.next()) { print(end.string); }
    if (is Finished end = it.next()) { print(end.string); }
}
''',
    "finished-print": '''shared void run() { print(finished); }
''',
    "finished-construct": '''shared void run() { value bad = Finished(); }
''',
}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--inspect-sources", action="store_true")
    args = parser.parse_args()
    out = ROOT / "build" / ("m21-plan-" + uuid.uuid4().hex[:10])
    out.mkdir(parents=True)
    commands = []

    def run(argv):
        start = time.perf_counter()
        result = subprocess.run([str(a) for a in argv], cwd=ROOT, text=True,
                                encoding="utf-8", errors="replace", capture_output=True)
        record = dict(argv=[str(a) for a in argv], exit=result.returncode,
                      stdout=result.stdout, stderr=result.stderr,
                      seconds=time.perf_counter() - start)
        commands.append(record)
        (out / "commands.json").write_text(json.dumps(commands, indent=2), encoding="utf-8")
        return record

    run(["java", "-version"])
    summary = {"baseline": run(["git", "rev-parse", "HEAD"])["stdout"].strip(), "cases": {}}
    lib = "cli/build/parser/lib/*"
    for name, source in CASES.items():
        path = out / (name + ".ceylon")
        path.write_text(source, encoding="utf-8", newline="\n")
        checked = run(["java", "-cp", lib, "cli/typecheck.java", path])
        row = {"check": checked["exit"], "diagnostic": checked["stderr"]}
        if checked["exit"] == 0:
            dest = out / (name + "-app")
            compiled = run(["java", "-cp", lib, "cli/compile.java", "--out", dest,
                            "--entry", "run", path])
            row.update(compile=compiled["exit"], diagnostic=compiled["stderr"],
                       output_exists=dest.exists())
            if compiled["exit"] == 0:
                execution = run(["java", "-cp", dest / "classes", "org.eclipse.ceylon.fenix.generated.Program"])
                row.update(run=execution["exit"], stdout=execution["stdout"], stderr=execution["stderr"])
        summary["cases"][name] = row
        print(name, json.dumps(row), flush=True)

    inspect = Path(__file__).with_name("Inspect.java")
    classes = out / "inspect-classes"
    compiled = run(["javac", "-proc:none", "-cp", lib, "-d", classes, inspect])
    if compiled["exit"] != 0:
        raise RuntimeError(compiled["stderr"])
    inspected = run(["java", "-cp", str(classes) + ";" + lib,
                     "org.eclipse.ceylon.compiler.typechecker.semantic.Inspect"])
    if inspected["exit"] != 0:
        raise RuntimeError(inspected["stderr"])
    (out / "model.txt").write_text(inspected["stdout"], encoding="utf-8")
    print(inspected["stdout"], flush=True)
    if args.inspect_sources:
        sources = []
        with zipfile.ZipFile(ROOT / "cli/build/parser/lib/typechecker-0.1.0.jar") as jar:
            for name in ["Finished", "functions", "Comparison", "Summable", "plus", "Iterator",
                         "parseBoolean", "compose", "curry", "largest", "Basic", "Identifiable"]:
                relative = "language/src/ceylon/language/" + name + ".ceylon"
                blob = subprocess.check_output(["git", "-C", str(ROOT.parent / "ceylon-eclipse"),
                                                "show", REV + ":" + relative], cwd=ROOT)
                local = (ROOT.parent / "ceylon-eclipse" / relative).read_bytes()
                resource = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/" + name + ".ceylon"
                bundled = (ROOT / "typechecker/src/main/resources" / resource).read_bytes()
                staged = jar.read(resource)
                assert blob == local == bundled == staged, name
                sources.append(dict(name=name, bytes=len(blob), sha256=hashlib.sha256(blob).hexdigest(),
                                    revision=REV, original=relative, equal=True))
        summary["sources"] = sources
    summary["commands"] = len(commands)
    summary["child_seconds"] = sum(c["seconds"] for c in commands)
    (out / "summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(out)


if __name__ == "__main__":
    main()
