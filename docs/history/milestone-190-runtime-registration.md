# M190 explicit language runtime registration

## 2026-11-25 Implementation

Starting from `59c2f0717469b3d59e41de87b822929e4ffd1a8d`, an application
compiled against the verified descriptor-bearing runtime and with no
additional Java dependency inputs gets an opt-in registered launcher.
The compiler embeds the digest of the runtime index it already verified
against its pinned artifact. The launcher's explicit local JAR input
must match that index digest and every listed payload before the
launcher defines any runtime class or opens the application loader.

Each registration holds the verified bytes and gives its runtime
loader the canonical artifact origin. The runtime loader uses the JDK
platform loader as parent. A separate application loader loads the
same `Program` class used by ordinary classpath launch. Registration
exposes package declarations, defining-class ownership and resources
from the snapshot. A conflicting path cannot replace an established
registration. Resource lookups return defensive copies of their bytes.
[Approved scope](../../specs/r4-language-descriptors-proposal.md#m190--register-the-explicit-artifact-for-runtime-metadata-lookup) ·
[Usage](../usage/jvm-language-library.md#launch-with-explicit-language-runtime-registration)

## 2026-11-25 Focused and clean validation

The focused combined CLI case passed in 33.980 seconds through wrapper
exit. It runs the application and existing Java observer oracles and adds
registration, loader and refusal coverage within the same fixture. The
observer checks the boxed String and Finished owners against the canonical
runtime JAR, the separate application owner, declared package visibility
and the exact license bytes. Both ambient and adjacent decoys remain
absent from runtime lookup. A rejected conflicting path preserves prior
ownership and resources. Subsequent class and resource lookup keeps using
the verified snapshot after the source artifact is replaced.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --offline --console=plain --max-workers=4
~~~

The clean offline wrapper passed all 681 tests in 461.8085026 seconds
with all 27 tasks executed. The 749 input paths and hashes match before
and after at manifest SHA-256
`2dc40baf9acf1e20a730fb3d8cc2b9269e6b684ade911ac438d644c2ad74130f`.
The runtime growth review found no threshold crossings.
[Timed validation and coverage](development-feedback.md#2026-11-25-m190-registered-runtime-clean-validation)

## 2026-11-25 Isolated replay

All 15 staging tasks ran offline in the isolated checkout built from the
749 frozen inputs, with no sibling legacy checkout. The runtime reproduced
the unchanged M189 JAR at SHA-256
`4a7bce448e41d4c81a30c321c07cd8a294a0c7cefda3917394c1bf6fc2bb1849`.
The 35 original application classes match M189 byte for byte. The
application adds four launcher classes, whose bytes also match between
the two checkouts. The separate source libraries and observer
reproduce their class payloads. The existing six checkout path fields
account for the remaining raw resource differences in the libraries.

The relocated JAR matched the 46-line application oracle both through
ordinary `Program` and through `RegisteredProgram` with only the
application JAR on the JVM classpath. The Java observer matched its
four-line oracle and passed the registration assertions. The launches
used only `java.base` and `-Xverify:all`, and Jdeps found `java.base`
as the sole module dependency. The M188 list-prefix product still runs
the ordinary app, and registration rejects it alongside the missing,
unrelated and altered artifacts. A tampered Class entry with a recomputed
self-index failed against the compiler-verified index digest. All six
refusal processes exited 2 with empty standard output.

~~~powershell
python build/m190/reproduce.py build/m190/completion/inputs-before.json --output build/m190/replay
~~~

The archive inventories, diagnostics and launch logs are in
`build/m190/replay/products/`.

## 2026-11-25 Independent round 1 and closure

Independent review approved all 749 frozen inputs at manifest SHA-256
`2dc40baf9acf1e20a730fb3d8cc2b9269e6b684ade911ac438d644c2ad74130f`.
The reviewer confirmed the 681-test clean result and runtime growth
comparison against M189 and the M188 batch start. Ordinary and
registered launches from class directories and JARs matched the
46-line oracle from an unrelated working directory. Registered launch
accepted the relocated runtime path containing a space and a percent
sign. Removing the indexed license while keeping the verified index
failed before application output. The observer and Jdeps probes also
passed with `java.base`. A compile with an additional explicit Java
dependency retained the ordinary application and omitted the registered
launcher. Logs are in `build/m190/review round 1/`.

M190 is closed within the approved explicit runtime registration scope.
[Clean validation](development-feedback.md#2026-11-25-m190-registered-runtime-clean-validation)

## 2026-11-25 Batch reassessment

M189 and M190 are closed. The descriptor-bearing artifact and its
registered launcher cover package metadata, language class ownership
and the exercised resource path for the combined packaged witness.
R4 remains open for the complete JVM product. The next investigation
should measure the dependency closure and execution cost of a first
model-bearing consumer or a bounded original JVM native group and use
that evidence to propose a scope for approval.
[Current R4 gate audit](r4-gate-audit.md#2026-11-25-reassessment-after-explicit-runtime-registration)
