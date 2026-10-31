"""Planning probes only. Stage the unchanged compiler first; run from the project root."""
import argparse
from pathlib import Path
import subprocess
import uuid

parser = argparse.ArgumentParser()
parser.add_argument("--jdk", required=True)
args = parser.parse_args()
root = Path.cwd()
probe = root / "specs/experiments/008-text-predicates"
out = root / "build/experiments/008-planning" / uuid.uuid4().hex[:8]
out.mkdir(parents=True)
java = Path(args.jdk) / "bin/java.exe"
javac = Path(args.jdk) / "bin/javac.exe"
dep = out / "dependency"
dep.mkdir()

def run(name, command, cwd=out):
    completed = subprocess.run([str(x) for x in command], cwd=cwd, capture_output=True,
                               encoding="utf-8", errors="replace", timeout=240)
    (out / (name + ".log")).write_text(completed.stdout + completed.stderr, encoding="utf-8")
    with (out / "commands.txt").open("a", encoding="utf-8") as log:
        log.write(repr([str(x) for x in command]) + "\ncwd=" + str(cwd) + "\n")
    if completed.returncode:
        raise AssertionError(name + ": " + completed.stdout + completed.stderr)
    return completed.stdout

run("fixture", [javac, "--release", "25", "-proc:none", "-d", dep, probe / "fixture/demo/Lines.java"])
model = run("models", [java, "--class-path", root / "cli/build/parser/lib/*",
            probe / "ModelProbe.java", out / "models", dep, probe / "candidate.ceylon"])
assert "PASS 14 frontend/backend cases" in model
assert not (out / "report.txt").exists(), "checking/compilation executed facade code"
control = run("standalone", [java, "--class-path", dep, probe / "StandaloneProbe.java"])
assert "PASS standalone controls" in control
assert (out / "report.txt").read_bytes() == b"ERROR disk full\n"
literal = run("literal", [java, "--class-path", out / "models/literal_control-app/classes",
                        "org.eclipse.ceylon.fenix.generated.Program"])
assert literal.splitlines() == ["3", "2", "1"]
print("PASS 4 processes; 14 frontend/backend cases; standalone controls; " + str(out))
