"""Exercise the shipped tar on a native Linux filesystem, never repair its contents."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import time


def verify(archive, collection, interop, report):
    started = time.monotonic()
    native_build = Path.home() / "build/ceylon-fenix-posix"
    native_build.mkdir(parents=True, exist_ok=True)
    root = Path(tempfile.mkdtemp(prefix="run-", dir=native_build))
    build = root / "build"
    build.mkdir()
    report = Path(report)
    report.mkdir(parents=True, exist_ok=True)
    records = []
    passed = False
    env = os.environ.copy()
    for key in ("CLASSPATH", "FENIX_RUNTIME_LIB", "JAVA_OPTS", "JAVA_TOOL_OPTIONS",
                "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS", "CEYLON_HOME"):
        env.pop(key, None)
    env["JAVA_HOME"] = str(Path(shutil.which("javac")).resolve().parent.parent)
    env["PATH"] = env["JAVA_HOME"] + "/bin:" + env["PATH"]

    def run(cwd, args, expected=None, code=0, extra_env=None):
        tick = time.monotonic()
        result = subprocess.run([str(a) for a in args], cwd=cwd,
                                env=env | (extra_env or {}), capture_output=True,
                                text=True, encoding="utf-8", timeout=120)
        record = dict(cwd=str(cwd), command=[str(a) for a in args],
                      exit=result.returncode, seconds=round(time.monotonic() - tick, 3),
                      stdout=result.stdout, stderr=result.stderr)
        records.append(record)
        print(f"[{len(records)}] {record['seconds']}s: {args}", flush=True)
        assert result.returncode == code, record
        if expected is not None:
            assert result.stdout == expected, record
        return result.stdout

    try:
        filesystem = run(root, ["findmnt", "-n", "-o", "FSTYPE", "-T", root]).strip()
        assert filesystem not in ("9p", "drvfs", "virtiofs"), filesystem
        assert not str(root.resolve()).startswith("/mnt/"), root
        print(f"Linux workspace: {root} ({filesystem})", flush=True)
        run(root, ["uname", "-a"])
        run(root, ["java", "-version"])
        run(root, ["javac", "-version"])
        # Copy the archive BEFORE extraction. SDK dependencies also live on Linux.
        tar = root / "distribution.tar"
        shutil.copyfile(archive, tar)
        sdk = root / "local SDK"
        sdk.mkdir()
        shutil.copyfile(collection, sdk / "ceylon.collection.jar")
        shutil.copyfile(interop, sdk / "ceylon.interop.java.jar")
        installed = root / "installed ceylon"
        installed.mkdir()
        run(root, ["tar", "-xf", tar, "-C", installed])
        home, = installed.iterdir()
        ceylon = home / "bin/ceylon"
        # Execute directly: a missing executable bit or CRLF shebang must fail.
        assert os.access(ceylon, os.X_OK), "tar launcher is not executable"
        assert b"\r" not in ceylon.read_bytes(), "CRLF in POSIX launcher"
        assert b"\r" not in (home / "contrib/ceylon-completion.bash").read_bytes(), "CRLF in Bash adapter"

        def command(cwd, *args, **kwargs):
            return run(cwd, [ceylon, *args], **kwargs)

        assert "compile" in command(build, "help")
        assert "--module-path" in command(build, "help", "compile")
        link = build / "ceylon link"
        link.symlink_to(os.path.relpath(ceylon, build))
        run(build, [link, "help", "compile"], extra_env={"JAVA_HOME": ""})
        for sample, module, expected in (
            ("helloworld", "com.example.helloworld", "Hello, World!\n"),
            ("interop-java", "com.example.interop", "Hello, World!\nHello again, World!\n"),
            ("with-module", "com.example.withmodule", None),
            ("no-module", "default", "Look, Ma! No module!\n"),
        ):
            project = home / "samples" / sample
            command(project, "compile", "-p", sdk, module)
            output = command(project, "run", "-p", f"modules:{sdk}", module, expected=expected)
            if sample == "with-module":
                assert len(output.splitlines()) == 21 and output.startswith("a->") and "adipiscing" in output, output
            classpath = ":".join(str(p) for p in (project / "modules" / f"{module}.jar", *sorted(sdk.glob("*.jar"))))
            command(project, "run", "--classpath-mode", "-cp", classpath, module, expected=output)
            description = json.loads(command(project, "describe", "--json"))
            assert (description == [] if module == "default" else description[0]["name"] == module), description

        for template, expected in (("hello-world", "Hello, World!\n"),
                                   ("java-interop", "Java Interop Test\n"),
                                   ("module", ""), ("simple", "")):
            project = build / ("new " + template)
            project.mkdir()
            module = "example." + template.replace("-", "_")
            if template == "module":
                command(project, "new", template, module, "2.3")
            else:
                command(project, "new", template, "--module-name", module,
                        "--module-version", "2.3", project)
            command(project, "compile", "-p", sdk, module)
            command(project, "run", "-p", f"modules:{sdk}", module, expected=expected)

        project = build / "tool project"
        source = project / "source/app"
        source.mkdir(parents=True)
        (source / "package.ceylon").write_text('shared package app;\n')
        (source / "run.ceylon").write_text('''import ceylon.language.meta { modules, type }
"POSIX entry."
shared void run() {
    assert (exists m=modules.find("app", "2")); print(m.version);
    print(type("text").declaration.name);
    for (arg in process.arguments) { print("[" + arg + "]"); }
}
''')
        lib = project / "source/lib"
        lib.mkdir()
        (lib / "module.ceylon").write_bytes(b'// keep CRLF\r\nmodule lib "1" {}\r\n')
        (source / "module.ceylon").write_text('"POSIX API." module app "1" { import lib "1"; }\n')
        command(project, "version", expected="app/1\nlib/1\n")
        command(project, "version", "--set=2", "--confirm=none")
        assert (lib / "module.ceylon").read_bytes() == b'// keep CRLF\r\nmodule lib "2" {}\r\n'
        assert 'import lib "2"' in (source / "module.ceylon").read_text()
        command(project, "version", expected="app/2\nlib/2\n")
        command(project, "compile", "lib", "app")
        arguments = ("Fénix🙂", "", "--help", "hello world!")
        expected = "2\nString\n[Fénix🙂]\n[]\n[--help]\n[hello world!]\n"
        command(project, "run", "app", *arguments, expected=expected)
        command(project, "fat-jar", "--out", "application jar.jar", "app/2")
        run(project, ["java", "-jar", "application jar.jar", *arguments], expected=expected)
        command(project, "doc", "-p", "modules", "--out", "API docs", "--source-code", "--ignore-missing-doc",
                "--ignore-missing-throws", "app")
        api = project / "API docs/app/2/module-doc/api"
        assert "POSIX API" in (api / "index.html").read_text()
        assert "POSIX entry" in (api / "index.html").read_text()
        assert (api / "run.ceylon.html").is_file()
        command(project, "bash-completion", "--cword=1", "--", "ceylon", "fat", expected="fat-jar \n")
        (project / "output folders/nested dir").mkdir(parents=True)
        # Source and call the actual shipped adapter; process substitution/arrays,
        # empty words and paths with spaces cross the shell/Java boundary here.
        adapter = home / "contrib/ceylon-completion.bash"
        bash = '''source "$1" "$2"
COMP_WORDS=(ceylon ""); COMP_CWORD=1; __ceylon_complete
printf '%s\\n' "${COMPREPLY[@]}"
COMP_WORDS=(ceylon compile '--out=output folders/nest'); COMP_CWORD=2
__ceylon_complete
printf '<%s>\\n' "${COMPREPLY[@]}"
'''
        completion = run(project, ["bash", "-c", bash, "completion", adapter, ceylon])
        assert "doc\n" in completion and "new\n" in completion, completion
        assert "<--out=output folders/nested dir/ >\n" in completion, completion
        command(project, "--java=-Dfenix.posix=true", "help", "compile")
        passed = True
        print(f"PASS: {len(records)} POSIX commands in {time.monotonic() - started:.3f}s", flush=True)
    finally:
        data = dict(passed=passed, workspace=str(root), seconds=round(time.monotonic() - started, 3), commands=records)
        (build / "results.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
        shutil.copyfile(build / "results.json", report / "results.json")
        print(f"Retained Linux workspace: {root}; report: {report / 'results.json'}", flush=True)


if __name__ == "__main__":
    verify(*sys.argv[1:])
