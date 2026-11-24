"""Reproduce the c39a473 R4 planning tables. Run from the Fenix root."""
import argparse
import collections
import csv
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile


UPSTREAM = "060c4faecbcf0f334565832354683b4bb1d31e2c"
FENIX = "c39a473be843d998e00d465a6668869b2ad251e5"
PRODUCT = "65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b"
BOOT = "typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/"
JVM = "jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/"
LANG = "language/src/ceylon/language/"
NATIVE = "language/runtime/ceylon/language/"
META = "model/src/org/eclipse/ceylon/compiler/java/metadata/"
RECORD = "META-INF/ceylon-fenix/"
HERE = Path(__file__).resolve().parent


def git(repo, *args, data=None):
    return subprocess.run(["git", "-C", str(repo), *args], check=True, input=data, stdout=subprocess.PIPE).stdout


def tree(repo, revision):
    result = {}
    for row in git(repo, "ls-tree", "-r", revision).decode().splitlines():
        info, name = row.split("\t", 1)
        result[name] = info.split()[2]
    return result


def contents(repo, file_tree, paths):
    paths = sorted(paths)
    request = "".join(file_tree[path] + "\n" for path in paths).encode()
    result = {}
    stream = io.BytesIO(git(repo, "cat-file", "--batch", data=request))
    for path in paths:
        oid, kind, size = stream.readline().decode().split()
        assert oid == file_tree[path] and kind == "blob"
        result[path] = stream.read(int(size))
        assert stream.read(1) == b"\n"
    return result


def sha(data):
    return hashlib.sha256(data).hexdigest()


def write_table(path, header, rows):
    with path.open("w", encoding="utf-8", newline="") as out:
        writer = csv.writer(out, delimiter="\t", lineterminator="\n")
        writer.writerow(header)
        writer.writerows([value if value != "" else "-" for value in row] for row in rows)


def source_role(path, group, replacements, wrappers):
    if path in replacements:
        return "native declaration contract", ", ".join(replacements[path])
    if path.startswith("language/src/"):
        if PurePosixPath(path).name in ("module.ceylon", "package.ceylon"):
            return "module/package metadata input", ""
        return "JVM-selected Ceylon unit", ""
    if path in wrappers:
        return "template output", wrappers[path]
    if path.startswith("language/template/"):
        return "maintained array generator input", ""
    if group == "ide-launcher-excluded":
        return "excluded IDE launcher", ""
    if path.startswith("language/runtime/"):
        return "JVM library implementation/support", ""
    if group == "metadata":
        return "metadata support source", ""
    if path in ("language/LICENSE", "model/LICENSE"):
        return "packaged component license", ""
    if path.startswith("langtools-classfile/"):
        return "obsolete reader/reference", ""
    if "package-list." in path:
        return "obsolete JDK package index", ""
    if path.startswith(("common/src/", "model/src/")):
        return "candidate support, closure to resolve", ""
    return "build/provenance reference", ""


def local_candidates(path):
    if path.startswith("language/src/"):
        yield BOOT + path.removeprefix("language/src/")
    if path.startswith(("model/src/", "common/src/")):
        rel = path.split("/src/", 1)[1]
        yield "model/src/main/java/" + rel
        yield JVM + "library/" + rel
    if path.startswith("language/runtime/"):
        yield JVM + "library/" + path.removeprefix("language/runtime/")
        if path.startswith(NATIVE):
            yield JVM + "numeric/" + path.removeprefix(NATIVE)
            if path == NATIVE + "Integer.java":
                yield JVM + "numeric/Integer.box"
    if path == LANG + "OverflowException.ceylon":
        yield JVM + "numeric/OverflowException.java"
    if path in ("common/LICENSE", "language/LICENSE", "model/LICENSE"):
        name = path.split("/")[0] + "-LICENSE"
        yield "licenses/" + name
        yield JVM + "library/META-INF/licenses/" + name
        if path == "language/LICENSE":
            yield JVM + "numeric/LICENSE"


def origins():
    # Reviewed against LanguageLibraryBuilder, NativeNumbers and IMPORTS.md.
    result = {}
    def register(names, kind, *inputs):
        for name in names.split():
            result["ceylon/language/" + name + ".class"] = (kind, inputs)
    register("Finished finished_", "Ceylon projection", LANG + "Finished.ceylon")
    register("NativeAnnotation$annotation$ SharedAnnotation$annotation$", "annotation projections",
             LANG + "annotations.ceylon")
    register("Comparable", "Ceylon projection", LANG + "Comparable.ceylon")
    register("Comparison equal_ equal_$$holder larger_ larger_$$holder smaller_ smaller_$$holder",
             "Ceylon projection", LANG + "Comparison.ceylon")
    for name in ("largest", "smallest"):
        register(name + "_", "Ceylon projection", LANG + name + ".ceylon")
    register("className_", "unaltered Java and checked header", NATIVE + "className_.java", LANG + "className.ceylon")
    register("Integer", "adapted native excerpts", NATIVE + "Integer.java", JVM + "numeric/Integer.java",
             JVM + "numeric/Integer.box")
    for name in ("AssertionError", "Exception"):
        register(name, "adapted native counterpart", NATIVE + name + ".java", JVM + "numeric/" + name + ".java")
    register("OverflowException", "adapted Java counterpart of Ceylon declaration",
             LANG + "OverflowException.ceylon", JVM + "numeric/OverflowException.java")
    for name in ("Ceylon", "Ignore", "Method", "Name", "TypeInfo"):
        entry = META.removeprefix("model/src/") + name
        result[entry + ".class"] = ("unaltered Java", (META + name + ".java",))
    result["org/eclipse/ceylon/fenix/runtime/NumericValue.class"] = (
        "Fenix bridge", (JVM + "numeric/NumericValue.java",))
    for component in ("language", "model"):
        result["META-INF/licenses/" + component + "-LICENSE"] = ("unaltered license", (component + "/LICENSE",))
    for name in ("entries", "sources", "omissions"):
        result[RECORD + "library-" + name + ".tsv"] = ("generated product record", ())
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--upstream", required=True, type=Path)
    parser.add_argument("--jar", required=True, type=Path)
    parser.add_argument("--out", required=True, type=Path)
    args = parser.parse_args()
    source_tree = tree(args.upstream, UPSTREAM)
    fenix_tree = tree(".", FENIX)
    inventory = json.loads(git(".", "show", FENIX + ":specs/experiments/language-library-reuse/inventory.json"))
    files = {r["path"]: r for r in inventory["files"]}
    assert inventory["revision"] == UPSTREAM
    assert {p for p in source_tree if p.startswith(tuple(inventory["roots"]))} <= files.keys()
    upstream = contents(args.upstream, source_tree, files)
    local_paths = {p for src in files for p in local_candidates(src) if p in fenix_tree}
    local_paths.update((BOOT + "sources.txt", JVM + "numeric/NumericValue.java"))
    local = contents(".", fenix_tree, local_paths)
    bootstrap = set(local[BOOT + "sources.txt"].decode().splitlines())
    copies = {p.removeprefix(BOOT) for p in local if p.startswith(BOOT) and p.endswith(".ceylon")}
    assert copies == bootstrap
    assert all(sha(data) == files[p]["sha256"] for p, data in upstream.items())
    build = ET.fromstring(upstream["language/build.xml"])
    replacements = {}
    for rule in build.find(".//target[@name='ceylon.language.java']/ceylon-compile/files"):
        name = rule.attrib["name"]
        if rule.tag == "exclude":
            contract = "language/src/" + name
            replacements[contract] = []
        elif "*" not in name and rule.tag == "include":
            replacements[contract].append("language/runtime/" + name)
    assert set(replacements) - files.keys() == {LANG + "suppressedExceptions.ceylon"}
    assert {p for values in replacements.values() for p in values if p not in files} == {NATIVE + "suppressedExceptions_.java"}
    wrappers = {r["output"]: r["input"] for r in inventory["generators"]}
    assert sha(args.jar.read_bytes()) == PRODUCT
    expected = origins()
    with zipfile.ZipFile(args.jar) as jar:
        names = jar.namelist()
        assert len(names) == len(set(names)) and set(names) == expected.keys()
        payload = {path: jar.read(path) for path in names}
    manifest = list(csv.DictReader(payload[RECORD + "library-entries.tsv"].decode().splitlines(), delimiter="\t"))
    assert len(manifest) == len(payload) - 1
    assert {r["path"] for r in manifest} == payload.keys() - {RECORD + "library-entries.tsv"}
    assert all(sha(payload[r["path"]]) == r["sha256"] and len(payload[r["path"]]) == int(r["bytes"]) for r in manifest)
    source_records = payload[RECORD + "library-sources.tsv"].decode().splitlines()
    assert source_records[0] == "upstream-revision\t" + UPSTREAM
    for record in source_records[1:]:
        digest, path = record.split("\t")
        assert sha((local if path in local else upstream)[path]) == digest

    args.out.mkdir(parents=True, exist_ok=True)
    source_rows, artifact_rows = [], []
    mapped = collections.defaultdict(list)
    for entry, (kind, inputs) in sorted(expected.items()):
        artifact_rows.append((entry, len(payload[entry]), sha(payload[entry]), kind, ", ".join(inputs)))
        for path in inputs:
            mapped[path].append(entry)
    for path, record in sorted(files.items()):
        role, related = source_role(path, record["group"], replacements, wrappers)
        links = []
        for candidate in local_candidates(path):
            if candidate in local:
                state = "identical" if local[candidate] == upstream[path] else "adapted"
                links.append(state + " " + candidate)
        source_rows.append((path, sha(upstream[path]), record["group"], role, related, ", ".join(links),
                            ", ".join(mapped[path])))
    write_table(args.out / "sources.tsv", ("upstream_path", "sha256", "group", "input_role",
                "selection_or_generator_link", "fenix_source_paths", "ordering_jar_entries"), source_rows)
    write_table(args.out / "product.tsv", ("entry", "bytes", "sha256", "origin_kind", "source_paths"), artifact_rows)

    with tempfile.TemporaryDirectory() as stage:
        snapshot = Path(stage) / "sources.zip"
        with zipfile.ZipFile(snapshot, "w") as z:
            for path, data in sorted(upstream.items()):
                if path.startswith("language/src/") or (path.endswith(".java") and not path.startswith("language/template/")):
                    z.writestr(path, data)
        result = subprocess.run(["java", "-cp", "cli/build/parser/lib/*", str(HERE / "Declarations.java"),
                                 str(snapshot)], check=True, stdout=subprocess.PIPE, encoding="utf-8")
    declarations = [row.split("\t") for row in result.stdout.splitlines()]
    declarations.sort(key=lambda r: (r[0], int(r[1]), r[2], r[3]))
    write_table(args.out / "declarations.tsv", ("upstream_path", "line", "syntax_kind", "source_name",
                "backend_annotation"), declarations)
    print(f"{len(source_rows)} pinned paths, {len(declarations)} source declarations, "
          f"{len(payload)} product entries, {len(source_records) - 1} verified product input hashes")


if __name__ == "__main__":
    main()
