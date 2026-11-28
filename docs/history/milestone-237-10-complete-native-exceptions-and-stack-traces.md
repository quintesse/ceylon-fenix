# M237.10 native exceptions and stack traces

## 2026-11-28 implementation

Base cf16b1e53d07b588d06dc5b9d42bd9fe408b8b0c is the independently
approved M236.17 registered source build. Its two 283-file exports
reproduced the same 591-payload archive with 499 classes.
[M236.17 closure](milestone-236-17-checked-searchable-list-inclusion-ranges.md#2026-11-28-closure)

The registered builder stages the original whole AssertionError and
printStackTrace Java files, including both native anonymous classes.
Exception keeps every original constructor and member. Its only source
adaptation is the published Java-string overload and its message branch.
This overload calls RuntimeException(String), leaves cause initialization
available and retains a null Java message. The boxed constructors keep
the original fallback to the cause description. The mapped Throwable
reference is also pinned. The selected JVM type is java.lang.Throwable
and the stub class receives no output.

The authenticated trace ledger records the original spans, native source
and output hashes, exact invokes, descriptor fields and Tuple class
literal. The native default writer gets its reified result and argument
from the existing Anything and Empty owners and the real Tuple.
The compiler uses the same unary Callable path for inline, saved and
forwarded String writers. It leaves the upstream Throwable catch warning
in place. A real ArraySequence wraps the fresh JDK suppression snapshot,
with canonical Empty for the empty case. This preserves object references
and uses the existing generated Array with its reference storage arm.

The maintained typed witness checks both relocated runtime forms, the
original native constructors and metadata, JDK cause and suppression
identity, exact arbitrary-writer and standard-error rendering, and the
same-object writer failure. The ordinary caller constructs, throws,
catches and traces the same actual exception with application frames.
The separately compiled caller binds the genuine runtime explicitly.
[Implementation contract](../../specs/r4-complete-native-exceptions-and-stack-traces.md)

## Frozen validation

Windows 11 and Eclipse Temurin JDK 25.0.4.1+1 ran the standalone offline
wrapper.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 28 tasks executed. The wrapper exited 0 in 639.4230264 seconds, with
CLI last. The batch timing override applies to this result. CLI 99, JVM 421
and typechecker 174 made 694 IDs identical to M236.17, with zero failures,
errors and skips. The 1,190 frozen input hashes stayed exact at
`5a2f5aa5f304ee46dba4994f87021191daa0f1bc863d88c4c2fbfea787e21025`.
The preceding focused run covered the expanded registered CLI test and the
existing catch, suppression and native-input guards in 1m22s.

Two independent 283-file source exports reproduced the same 896,982-byte
archive at SHA-256
`bd30cb2c0b95c06acf3e7b18c2b7ec3b1f30a93bc226beca8605c42af9dc214d`.
The 595 authenticated payloads contain 502 classes. The index is 72,633
bytes with SHA-256
`258559e3357dfeb5192b142e2c24e25e08bca6841e066db286d00e54ebaec3e6`.
The allocation inventory and scoped first-missing records also reproduce.
There are three extra classfiles, one additional ledger and no removed
payloads. All 494 unchanged classfiles match the predecessor byte for
byte. The five updated owners preserve existing public and protected
members, descriptors and staticness. Earlier receipts that include the
full Array class digest carry the new digest and retain their bindings.
The range, fixed-index and Correspondence receipts retain their bytes.

Independent javac compilation reproduced the unchanged whole AssertionError
class and all three printStackTrace classes byte for byte. Moving the raw
writer to a different filename returned the exact pinned-source failure
and created no archive. The replay harness initially expected a different
wording for that failure. The raw exit and diagnostic were retained, and
the corrected check verified the absence of output before resuming the
remaining strict replay and ABI checks. Evidence is in `build/m237-10/repro`.
The replay logged 70 strict JVM launches, including 34 successes and 36
expected refusals. Earlier registered images, mixed numerics, range and
private carrier witnesses retain their original behavior.

Against M236.17, the full wrapper increased by 11.8290096 seconds.
Registered linkage moved from 83.576 to 85.106 seconds. The unchanged
selected case moved from 24.863 to 25.344 seconds, and the remaining
CompileCommand cases increased by 8.706 seconds together. Against M229,
the cumulative wrapper increase is 70.2312445 seconds. Registered and
selected linkage account for 52.013 and 11.523 seconds of that increase.

Three interleaved pairs across 23 matched phases moved from 49.8623247
to 49.9522166 seconds in summed medians, a 0.0898919-second increase.
The registered source build moved +0.024359, ordinary Ceylon compilation
+0.075657, separate Ceylon compilation +0.037920 and the two-loader typed
witness +0.004577 seconds. Selected source build time moved -0.046355
seconds with identical publication bytes. The broader wrapper movement
did not recur in the matched phases. Raw evidence is in
`build/m237-10/completion` and `build/m237-10/matched phases`.

## 2026-11-28 closure

Independent round 1 approved all 1,190 inputs at
`5a2f5aa5f304ee46dba4994f87021191daa0f1bc863d88c4c2fbfea787e21025`.
The reviewer independently ran the ordinary and separately compiled paths
under strict JAR and directory registration. The probes checked ordinary
named and stored writers, nullable cause and description, optional
suppression identity, prior OverflowException and ParseException
behavior, the default stderr path, and same-object rethrow of a JVM
IOException. Separate supplied and default writers passed, including the
exact Unicode, suppression and shared-frame format and same-object writer
failure. The exploratory separate bound method reference retains the
pre-existing direct-call admission restriction. Separate calls via an
explicit callable parameter are covered.

The exact frozen bytes were retained, including two final Java CRLFs
and one final fixture blank line. The review verified the independently
reproduced artifacts, the strict relocation and predecessor controls, and
the matched growth disposition. M236.18 is next. M239, M240 and the full
R4.2 target remain open.
