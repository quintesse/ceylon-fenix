# M233 selected JVM operatingSystem

## 2026-11-27 implementation

The selected build retains the checked operatingSystem and process syntax,
linked native headers and live platform-use objects from the explicit
export. The JVM operatingSystem object selects all six getters. Shared
name, separator and rendering bodies come from the header. JVM version
and newline replace the corresponding header declarations. The verifier
checks the actual property target and argument, the nullable lowercase
read, the ordered classification tests, source assertion conditions and
the rendering operands.

The generated `ceylon.language.operatingSystem_` uses the existing
first-access holder convention and publishes raw Java String getter
carriers. Its getter bodies perform property reads and classification
on demand. `process_.$propertyValue$(String)` is a static body binding
for the selected JVM method. It tests the native empty-key condition
before calling the real System.getProperty and preserves Java null.
No process singleton initialization is needed for this property path.

The native String extraction retains the raw emptiness check and the
pinned U+0130 expansion followed by Locale.ROOT lowercasing. The generated
name getter uses the existing virtual String.contains with boxed String
needles. The new binding table records both verified platform members and
their java.base owner origins. The selection report emits just those two
platform-use rows for the linked bodies. The original source bytes and
public Ceylon declarations are unchanged. The broader process owner,
other platform sources and descriptive metadata remain open.
[Contract](../../specs/r4-selected-operating-system.md) ·
[Provenance](../../IMPORTS.md#m233-selected-jvm-operatingsystem) ·
[Usage](../usage/jvm-language-library.md#read-the-selected-jvm-operating-system)

The Java consumer in the shared selected linkage case runs in the same
relocated child JVM after the existing witnesses. It compares all getters
and rendering with that JVM's real properties and cached newline. The
mutation window checks first singleton access with absent separators,
reference identity after mutations, all name families and precedence,
Turkish default locale, dotted I, version and separator null and empty
cases, exact source assertion text, and the empty-key property guard.
Its finally blocks restore the properties and locale. The bytecode
checks the holder initialization, actual Java calls, boxed membership,
consumer ABI and archived branch and platform attribution.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --tests '*CompileCommandTest.linksSelectedContextualAndRunsRelocatedJavaObserver' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

All four cases passed. The selected linkage case took 15.734 JUnit
seconds, runtime and system objects took 9.610, selected JVM leaves took
9.009 and Contextual took 6.466. The XML report and wrapper log are in
`build/m233/focused-cli.xml` and `build/m233/focused-final.log`.

During development, the model probe confirmed that the shared operatingSystem
bodies and explicit JVM version can resolve through the selected process
header or implementation declaration. The verifier matches the exact checked
linked pair and receiver identities. The probe is in
`build/m233/ModelProbe.java`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **573.2033036 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M232 and
M229. CLI finished last, followed by CLI check and compiler staging.

All 958 frozen code, build and fixture inputs match before and after
at SHA-256 `0040af8cd0083efc65711c127e6d908f4dfc549ac24bd7b460422d0b866036fc`
on base `5411958b78b94a9dcffd05143653edbe85d2c0df`. The manifests, XML,
wrapper log and task timeline are in `build/m233/completion/`. The
operatingSystem coverage extends the existing CLI linkage case and
shares its build and relocated child JVM.
[Feedback history](development-feedback.md#2026-11-27-m233-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 3.724 seconds longer than M232 (+0.65%) and 4.012 seconds
longer than batch-start M229 (+0.70%). CLI finished last in all three
runs. The expanded linkage case took 15.894 JUnit seconds, up 0.513 from
M232 and 2.073 from M229. No growth threshold triggered an investigation.

| Group | Cases | M229 JUnit seconds | M232 JUnit seconds | M233 JUnit seconds | Median case delta to M232 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 15.381 | 15.894 | +0.513 |
| Unchanged CLI | 98 | 538.289 | 538.249 | 540.171 | −0.0115 |
| Unchanged JVM | 421 | 758.271 | 753.519 | 757.155 | +0.002 |
| Unchanged checker | 174 | 111.308 | 110.662 | 111.543 | 0.000 |

The unchanged CLI linkage peers took 8.134 seconds for historical String,
8.217 for boxed Float, 9.594 for selected JVM leaves, 6.460 for Contextual
and 23.836 for independent Float consumers. The largest absolute peer
delta was 0.624 seconds to M232 and 1.123 to M229. Group totals sum case
timings across overlapping forks. The data are in
`build/m233/completion/timing.json`.
[M232 baseline](milestone-232-selected-sequence-view-spans.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m233/repro.py
~~~

The two source-only builds independently staged and verified all 257
pinned streams from bundled resources. They ran against explicit exports
in an isolated working directory in 6.298 and 5.816 seconds. The
artifact pairs match byte for byte.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `d1e76b7a2353d85723de36eec022396448150edecec34d08de237641951a0e67` |
| `selection.tsv` | `b1b11d11be1e4e61dbab76637cdbdcd148ce004dcc05867dbde557b32336cff3` |

The selected product contains 102 classes and 31 resources. All 132
indexed sizes and hashes match the archive. The new entries are the
operatingSystem class and holder, the process body class and the binding
ledger. The report retains 72 M232 emission rows and adds 10 declaration
rows. Both live JDK uses appear as emitted. The operatingSystem, process
and String Ceylon sources and native String source matched their pinned
streams. Selected Array, Iterable, ArraySequence and reverse view class
bytes match M232. The compiler and build use explicit local resources
and exports without references to the sibling legacy checkout.
Entry hashes and source checks are in `build/m233/repro.log`.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m233/replay.ps1
~~~

The replay compiled the Ceylon library and Java observer separately
against the new runtime. It then relocated the runtime, Ceylon programs
and Java observer and launched from the new directory with
`-Xverify:all --limit-modules java.base`. The host-property and
initialization checks passed with the existing collection assertions.
The Category application printed all seven expected Boolean lines.
The ordinary Array program printed `3`, `1`, `-1` and `3` with each
runtime. The current compiler also built the M232 producer and its
guarded slice and span readers against the preceding selected runtime.
That runtime passed the strict replay with the M232 observer.

The commands, output and emitted bytecode are in
`build/m233/replay.ps1`, `build/m233/replay.log` and
`build/m233/bytecode.txt`.

## 2026-11-27 implementation handoff

The frozen M233 candidate is ready for independent review. Use base
`5411958b78b94a9dcffd05143653edbe85d2c0df` and the 958-path manifest
`build/m233/completion/inputs-before.json` with SHA-256
`0040af8cd0083efc65711c127e6d908f4dfc549ac24bd7b460422d0b866036fc`.
Review the JVM and shared branch identities, both trusted platform
uses, property read order and String carriers, the property-only process
projection, the canonical first-access holder and compatibility.

## 2026-11-27 independent review round 1

**APPROVED.** The independent review matched all 958 frozen input hashes,
recounted the 694 fresh tests and confirmed identical identifiers and zero
failures, errors or skips. CLI finished last and the selected case took
15.894 seconds, compared with 15.381 for M232 and 13.821 for M229. No
growth threshold was met.

The reviewer inspected both identical source-only build pairs and
verified all 132 indexed payloads. The strict relocated replay passed.
A separately compiled platform probe exercised concurrent first access
and distinct defining loaders, exact property read counts and order,
exception precedence, Turkish and dotted-I normalization and an unusual
JVM startup newline. The probe is in `build/m233/review-round-1/PlatformProbe.java`.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-selected-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
958-path manifest
`0040af8cd0083efc65711c127e6d908f4dfc549ac24bd7b460422d0b866036fc`.
M233 closes all six checked JVM operatingSystem getters and the selected
process.propertyValue body. The selected product accounts for 102 classes
and 31 resources. M234 is next and targets deterministic generation and
linkage of the primitive-array wrappers.
