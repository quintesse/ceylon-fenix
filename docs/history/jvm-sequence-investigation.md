# Investigation of original Iterable.sequence()

## 2026-11-19 source comparison

The SHA-256 hashes of the bootstrap `Iterable.ceylon`, `Array.ceylon`,
`ArraySequence.ceylon`, `Empty.ceylon`, `Sequence.ceylon`,
`Sequential.ceylon` and `List.ceylon` each matched the corresponding
`language/src/ceylon/language/` file in the read-only legacy reference
checkout at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

## 2026-11-19 M46 baseline probes

Baseline `2c4ce5d` was clean before investigation. From the repository root
with Temurin 25.0.4.1, `.\gradlew.bat :cli:prepareCompiler --offline
--console=plain` exited 0 with all 15 tasks up to date. The staged compiler
then checked and attempted to compile these two variants of the same fixture:

```ceylon
shared void run() {
    {Integer+} input = {1, 2};
    [Integer+] result = input.sequence();
    for (item in result) { print(item); }
}
```

The possibly-empty variant uses `{Integer*}` and `[Integer*]`. Both variants
were also run with `value result`. Sources remain under the ignored
`build/m47-planning/exact/` and `build/m47-planning/maybe/` directories.
For each source (`probe.ceylon` or `inferred.ceylon`) the commands were:

```powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java $source
java --class-path "cli/build/parser/lib/*" cli/compile.java --out $classes --entry run $source
```

All four source checks exited 0. Both explicit annotations failed JVM
compilation with `Unsupported JVM scalar syntax: TupleType`. Both inferred
variants failed with `Unsupported JVM scalar type: [Integer+]`. All compiler
diagnostics pointed to line 3, column 5. All four compiles exited 1 and
published no class directory. This establishes separate syntax and carrier
gaps for both receiver types. No fixture reached execution. These were
planning probes, with M46 completion evidence recorded separately.

The same typecheck command also exited 0 for
`build/m47-planning/array-route.ceylon`. That fixture constructs
`Array<Integer>` from a `{Integer*}`, reads its size, iterates it, assigns
`snapshot.sequence()` to `[Integer*]`, widens that result to `{Integer*}`
and iterates again. It also assigns `[]` to an explicit `[]` local and
reads its size. This confirms the proposed Array route is valid at the
source level.

Each of the three Ceylon examples in the
[batch proposal](../../specs/jvm-sequence-next-batch.md) also exited 0 under
the same source checker. The extracted fixtures are
`build/m47-planning/milestone-example-1.ceylon` through
`milestone-example-3.ceylon`. Their expected runtime outputs are acceptance
targets for the proposed milestones.
