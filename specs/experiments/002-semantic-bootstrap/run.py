"""Compile and run the bounded semantic-bootstrap investigation in temporary storage.

This is investigation tooling, not the production build or bootstrap loader.
Requires Python 3.10+, a JDK 25+, and already staged Milestone 1 runtime JARs.
"""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile


def extract_method(text, name):
    match = re.search(r"    (?:public|private) static [^\n]+\b" + name + r"\([^\n]*", text)
    if match is None:
        raise ValueError("Missing original method: " + name)
    start = text.index("{", match.start())
    depth, end = 1, start + 1
    while depth:
        if text[end] == "{":
            depth += 1
        elif text[end] == "}":
            depth -= 1
        end += 1
    return text[match.start():end]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--legacy", type=Path, required=True)
    parser.add_argument("--fenix", type=Path, required=True)
    parser.add_argument("--jdk", type=Path, required=True)
    parser.add_argument("--exclude", default="impl,serialization")
    parser.add_argument("--reverse", action="store_true")
    args = parser.parse_args()
    legacy, fenix, jdk = args.legacy.resolve(), args.fenix.resolve(), args.jdk.resolve()
    root = Path(tempfile.mkdtemp(prefix="ceylon-semantic-probe-"))
    print("Probe outputs:", root, flush=True)
    src, classes = root / "src", root / "classes"
    classes.mkdir()
    base = Path("org/eclipse/ceylon/compiler/typechecker")
    original = legacy / "typechecker/src"
    files = sorted(p for p in (original / base / "analyzer").glob("*.java")
                   if not p.name.startswith("Module"))
    files += [original / base / p for p in
              ("tree/TreeUtil.java", "util/NativeUtil.java", "util/Levenshtein.java",
               "util/NormalizedLevenshtein.java")]
    imported = []
    for source in files:
        relative = source.relative_to(original)
        if (fenix / "typechecker/src/main/java" / relative).exists():
            continue
        target = src / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        code = source.read_text(encoding="utf-8")
        helper = "org.eclipse.ceylon.compiler.typechecker.util.SourceNames"
        code = code.replace("org.eclipse.ceylon.model.loader.JvmBackendUtil", helper)
        code = code.replace("org.eclipse.ceylon.model.loader.NamingBase", helper)
        code = code.replace("JvmBackendUtil.", "SourceNames.").replace("NamingBase.", "SourceNames.")
        duplicated = f"import {helper};\nimport {helper};"
        code = code.replace(duplicated, f"import {helper};")
        target.write_text(code, encoding="utf-8")
        imported.append(source.relative_to(legacy).as_posix())
    (root / "imported-java.txt").write_text("\n".join(imported) + "\n", encoding="utf-8")
    naming = (legacy / "model/src/org/eclipse/ceylon/model/loader/NamingBase.java").read_text(encoding="utf-8")
    jvm = (legacy / "model/src/org/eclipse/ceylon/model/loader/JvmBackendUtil.java").read_text(encoding="utf-8")
    header = naming[:naming.index("package ")]
    helper_code = header + "package org.eclipse.ceylon.compiler.typechecker.util;\npublic final class SourceNames {\n"
    for name in ("capitalize", "getJavaBeanName", "constant_case_toCamelCase", "is_CONSTANT_CASE"):
        helper_code += extract_method(naming, name) + "\n"
    for name in ("isInitialLowerCase", "isLowerCase"):
        helper_code += extract_method(jvm, name) + "\n"
    helper_path = src / base / "util/SourceNames.java"
    helper_path.parent.mkdir(parents=True, exist_ok=True)
    helper_path.write_text(helper_code + "}\n", encoding="utf-8")
    shutil.copyfile(Path(__file__).with_name("Probe.java"), src / "Probe.java")
    sources = sorted(src.rglob("*.java"))
    argfile = root / "sources.txt"
    argfile.write_text("\n".join('"' + p.as_posix() + '"' for p in sources), encoding="utf-8")
    jars = fenix / "cli/build/parser/lib"
    if not jars.is_dir():
        raise RuntimeError("First run the Milestone 1 :cli:prepareParser task")
    suffix = ".exe" if os.name == "nt" else ""
    java, javac = jdk / "bin" / ("java" + suffix), jdk / "bin" / ("javac" + suffix)
    compile_result = subprocess.run([str(javac), "-encoding", "UTF-8", "--release", "25", "-cp",
                                     str(jars / "*"), "-d", str(classes), "@" + str(argfile)],
                                    capture_output=True, text=True, encoding="utf-8", errors="replace")
    (root / "compile.log").write_text(compile_result.stdout + compile_result.stderr, encoding="utf-8")
    print(f"Imported Java files: {len(imported)}; extracted helper: 1; probe driver: 1", flush=True)
    print(compile_result.stdout + compile_result.stderr, end="", flush=True)
    compile_result.check_returncode()
    result = subprocess.run([str(java), "-Dfile.encoding=UTF-8",
                             "-Dprobe.exclude=" + args.exclude,
                             "-Dprobe.reverse=" + str(args.reverse).lower(),
                             "-Dprobe.languageSource=" + str(legacy / "language/src"),
                             "--class-path", str(classes) + os.pathsep + str(jars / "*"), "Probe"],
                            capture_output=True, text=True, encoding="utf-8", errors="replace")
    (root / "probe.log").write_text(result.stdout + result.stderr, encoding="utf-8")
    print(result.stdout + result.stderr, end="")
    result.check_returncode()
    if "PROBE PASS:" not in result.stdout:
        raise RuntimeError("Probe did not reach its assertions")


if __name__ == "__main__":
    main()
