# M213 Float indexed collections

## 2026-11-26 Implementation and focused verification

The `--float-indexed` runtime links the original checked
`Iterable.getFromFirst` loop. It opens one cursor and advances its
counter with each pull until a matching item or the canonical Finished.
Matching a null returns it immediately. A negative index follows the
same loop and can reach an abrupt pull. The List declaration retains its
actual formal indexed slot. The exact Float source class implements
List and Iterable as independent JVM interfaces, so calls through both
owners reach its actual indexed method. Widening returns the same object.
[Contract](../../specs/r4-float-indexed-collections.md) |
[Provenance](../../IMPORTS.md#m213-checked-indexed-collections)

The existing List companion now supplies the checked rest and live
Sublist view. It reads the virtual size for the guard and again for the
upper bound when a tail is needed. The view captures bounds and delegates
reads to the original list. Nested tails narrow the stored bounds, and
fresh cursors traverse the view without opening the original list's
iterator. Empty tails and exhausted pulls use the original canonical
objects. The List rest return uses a covariant JVM type parameter with
the same erased descriptor, which makes the pinned Array rest slot
compatible with this interface. Array publication is scheduled separately.

The maintained Float case reuses its two independent Ceylon compilations,
two packaged launches and loader observer. The 133-line application
oracle is preserved. The observer checks exact List and Iterable
dispatch, Float? and absence carriers, one direct size read, two ordered
rest size reads, live mutation, canonical Empty and Finished, a plain
Iterable with ordered pulls, an early null and exact abrupt failure
identity. The original source list's iterator throws when opened.
The reflection and bytecode checks verify the dual interface,
bridge, both erased call owners, and the independently compiled classes
under ordinary and registered loaders. A substituted List is refused
at compilation and registration with preserved digests. The earlier
text/List, Float and Byte cases still run.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The focused wrapper passed in 22 seconds. Its JUnit XML is in
`build/m213/round-1-focused/CompileCommandTest.xml`. The investigator archive at
`build/r4-post203-plan/m213-index-probe.zip` has SHA-256
`add669744e9624fdd5ac8652e7a63cde35a2ee4bf03494367e0557f1548e80d1`.

### Matched batch-baseline comparison

The wrapper took 55.689 seconds, up 0.842 from M212 and 5.984 from
M203. The Float case took 19.175 seconds, up 0.511 and 4.923 seconds
against the same baselines. Its cumulative increase was 34.5 percent
and 0.077 seconds below the absolute threshold. The Byte replay and
boxed ownership cases moved by no more than 1.060 seconds against
either baseline. All three fresh cases passed. Logs and XML are in
`build/m213/round-1-matched-timing/`.

## 2026-11-26 Frozen completion, round 1

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **542.3524442 seconds**, 87.6475558 seconds
under budget. All 27 tasks executed and all 688 tests ran freshly
(96 CLI, 421 JVM and 171 typechecker) without failure, error or skip.
Test identities match M212. Windows 11 Pro build 26200, Ryzen 9
5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 used four workers.
Both 844-path input manifests match at SHA-256
`ec829a1d3823d749e98e984fa90cd416f5a9eab7e973387ba430ba72da27746a`.
The five reviewed documentation hashes match. The base is
`a4d62079f80926824210da4e64375b6e29e3a34b`.

The clean wrapper increased 0.537 seconds from M212. The Float case
took 19.561 seconds, up 0.904 seconds, and Byte replay took 28.762,
up 0.226. The CLI check finished last, followed by compiler staging.
M203's incremental case duration is 5.626 seconds shorter than the
M213 clean case. The matched comparison used the same three-case
command on both candidates and measured +4.923 seconds. Reports
and comparisons are in `build/m213/round-1-completion/`.

### Round 1 staged runtime reconciliation

`python build/m213/replay.py` rebuilt the 147-entry M212 runtime exactly
at SHA-256
`0830fc54c8ffc65631c8de61a809c88e03842ef8b1611ad258ca15eda0606aaf`.
The 150-entry M213 successor was
`362373a034ca31b5736138cf366b96b811efda1aa0d9e845ec8943c78e104867`.
It adds the binding record and two Sublist classes. Of the shared
entries, 141 match byte-for-byte. The changes to Mapped and its cursor
have the same disassembled instructions and descriptors.

The staged products ran the 133-line formatter oracle in both successor
launch modes and the previous registered launch. M212 refused separate
List and Iterable callers before publication. The archived runtime
identity and slot probe passed. The isolated pinned native List branches
for sum, product, min and max each made one size call and three ordered
indexed reads on the actual Ceylon Float list. The isolated Array
projection linked its original rest slot, observed the live
storage-backed tail, and consumed the source List with one size
call and three iterator pulls in the constructor. Runtime and ABI
evidence is in `build/m213/round-1-replay/`.

## 2026-11-26 Independent review round 1

**CHANGES REQUIRED**

The checked Iterable index loop and List override dispatch pass for
the frozen 844-path candidate at
`ec829a1d3823d749e98e984fa90cd416f5a9eab7e973387ba430ba72da27746a`.
The compiler reproduces the exact M212 predecessor and the 150-entry
M213 runtime at SHA-256
`362373a034ca31b5736138cf366b96b811efda1aa0d9e845ec8943c78e104867`.
The six checked or native sources match their upstream Git blobs.

1. **P2. Preserve the original type detail for a live tail's null slot.**
   The cursor in FloatIndexedRuntimeProduct emits the original assertion
   headline and condition alone. A separately compiled Float list creates
   a tail while its length is four, shrinks to one, and pulls the existing
   cursor. The original List.getElement path runs `assert (is Element null)`
   and includes the detailed type mismatch. The pinned legacy
   AssertMessageDetail.ceylon fixture exercises the same assertion for
   Integer and confirms that the actual type is spelled
   `ceylon.language::null`. The Float instantiation must append
   `expression has type ceylon.language::null which is not a subtype of ceylon.language::Float`
   with the original indentation and line separator. The assertion class,
   captured range and postincrement are correct. Keep those semantics and
   the nullable element case when correcting the text.
2. **P3. Reconcile the successor's omission ledger.** The M213
   library-omissions.tsv is byte-identical to M212 and says Iterable only
   projects iterator and map and that the List companion only supplies
   startsWith. The same artifact emits indexed Iterable, List rest and
   live Sublist. Update the successor wording and pins and retain the
   exact predecessor ledger.

Separate Ceylon artifacts exercised both erased indexed call owners,
identity-preserving widening, signed Float transport, direct size,
two ordered rest size reads, bounds assertions, live payloads, nested
tails, fresh cursors and canonical Empty and Finished. The plain
Iterable default returned a matching null before the next pull and
preserved the exact exception on a negative index. The runtime
wildcard retained its original erased List return. Previous String
prefix, Singleton, Empty and formatter behavior stayed observable in
ordinary and registered launches. The genuine predecessor refused
the new call, and a missing marker and reindexed predecessor
Iterable failed input admission before output.
Both changed Mapped classes retained the same JVM instructions and
descriptors. All twelve protected artifact digests matched.

~~~powershell
python build/m213/review-round-1/provenance.py
python build/m213/review-round-1/probe.py
~~~

The canonical wrapper freshly executed 688 tests with the same JUnit
identities as M212 and no failure, error or skip. CLI check finished
last, followed by compiler staging. The wrapper took 542.352 seconds,
up 0.537 from M212. The Float case took 19.561 seconds, up 0.904,
and Byte replay took 28.762 seconds, up 0.226. No clean growth
threshold was crossed.

The matched Float case took 19.175 seconds, up 0.511 from M212 and
4.923 from M203. The matched wrapper took 55.689 seconds, up 0.842
and 5.984. The unchanged Byte replay and boxed owner controls
shifted by at most 1.060 seconds. No matched threshold was crossed.

## 2026-11-26 Round 1 fixes and focused verification

The live cursor now reports the full legacy failed type assertion when
a non-null Float disappears from the original list. It uses the checked
runtime descriptor for the expected type. The original
null type spelling comes from the pinned compiler's
`AssertMessageDetail.ceylon` fixture. The maintained Ceylon FloatList
shrinks after capturing a tail and opening its cursor. The observer
gets a null through indexed access and the exact reified assertion
message from each failing cursor pull. The next pull after both
failures reaches the canonical Finished, proving that the index
advances on failure.

The successor now describes indexed Iterable, the two independent JVM
interfaces and the live List rest in its omission ledger. The focused
case checks those entries and all existing refusal and origin checks.
The earlier runtime versions keep their existing records.

The same focused Float wrapper passed in 24 seconds. Its report is
in `build/m213/focused/CompileCommandTest.xml`. The matched three-case
wrapper took 55.553 seconds, up 0.706 from M212 and 5.847 from M203.
The expanded Float case took 19.098 seconds, up 0.434 and 4.846.
The absolute growth threshold is 5 seconds. The two unchanged control
cases moved by at most 0.939 seconds from either baseline. All three
cases passed on the new frozen inputs. The logs and XML are in
`build/m213/matched-timing/`.
[Matched timing](development-feedback.md#2026-11-26-m213-matched-timing-comparison)

## 2026-11-26 Frozen completion, round 2

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **544.8901443 seconds**, 85.1098557 seconds under
budget. All 27 tasks executed and all 688 tests ran freshly (96 CLI,
421 JVM and 171 typechecker), with zero failures, errors or skips.
Test identities match M212. Windows 11 Pro build 26200, Ryzen 9 5950X,
Temurin 25.0.4.1+1 and Gradle 9.2.1 used four workers. All 844 before
and after inputs and the five frozen documentation hashes match. The
input manifest SHA-256 is
`309c6404ba7cbf43f037d55dbfde1f078bcdb62d2f46754349b4cdb0406839ab`.
Reports and timing comparisons are in `build/m213/completion/`.

The clean wrapper increased 3.074 seconds from M212. The Float case
took 19.218 seconds, up 0.561. Byte replay took 28.846 seconds, up
0.310. CLI check finished last, followed by compiler staging. The
M203 incremental wrapper and case measurements use a different
command. The equivalent three-case timing showed 4.846 seconds of
Float growth and 5.847 seconds of wrapper growth. The comparable
clean and matched comparisons stayed within their thresholds.
[Timing and coverage](development-feedback.md#2026-11-26-m213-round-2-indexed-float-clean-validation)

### Round 2 staged runtime reconciliation

The staged replay rebuilt the 147-entry M212 runtime byte-for-byte at
SHA-256
`0830fc54c8ffc65631c8de61a809c88e03842ef8b1611ad258ca15eda0606aaf`.
The 150-entry M213 successor SHA-256 is
`ae6c82c13bc205a77e01f543cb04f9bc1b2e6e0a002eb33de3b0e8c2b1e76961`.
It adds the binding record and two Sublist classes. The shared
Iterable, List and List companion classes change, as do the entry
index and omission ledger. Both Mapped classes retain the same
disassembled instructions and descriptors. The other 140 shared
entries match byte-for-byte.

The staged replay again verifies the pinned source hashes, compiler
and JVM indexed owners, all 133 lines under both successor launch
modes and the original M212 registered launch. M212 refuses both
new indexed routes before publication. The actual source class
and the isolated native List branches and Array rest ABI controls
all pass. Reports and disassembly are in `build/m213/replay/`.

## 2026-11-26 Independent review round 2

**APPROVED**

The corrected 844 frozen paths match the canonical and matched
manifests at SHA-256
`309c6404ba7cbf43f037d55dbfde1f078bcdb62d2f46754349b4cdb0406839ab`.
Six input files changed since round 1. The six upstream source
comparisons and the five reviewed document hashes still match.

The separately compiled mutable Float list reproduced the original
scenario. After the source shrank, direct indexed access to the
captured tail returned null. Its cursor threw the exact Ceylon
AssertionError, including the legacy null-versus-Float type line.
After the source grew back, the same cursor resumed at the next index.
The maintained fixture also verifies two successive failures on a
shrunken source and the following repeatable canonical Finished.
The independent replays preserved the selected nullable case, bounds
diagnostic and original exception identity. The default Iterable
loop, dual interface dispatch, live reads and wildcard ABI passed
the same independent controls as in round 1.

The staged 150-entry product at SHA-256
`ae6c82c13bc205a77e01f543cb04f9bc1b2e6e0a002eb33de3b0e8c2b1e76961`
keeps the binding inventory intact.
Only the companion, its cursor, the omission ledger and entry index
changed from round 1. All 149 entry index rows and the new pinned
payloads match. Five omission rows now describe the projected indexed
Iterable, source Float dual interface and checked List size and live
rest paths. The staged M212 predecessor is byte-identical, including
its ledger. Both products retain the earlier String prefix and Float
formatter controls in ordinary and registered launches.

The genuine predecessor still rejected the new indexed call.
A missing binding, substituted initial omissions and reindexed
substitutions of the predecessor Iterable, initial cursor and
initial omissions were refused before compilation output or
registered witness execution. All twelve protected artifact
hashes matched.

~~~powershell
python build/m213/review-round-2/provenance.py
python build/m213/review-round-2/probe.py
~~~

The canonical wrapper executed 688 fresh tests with zero failures,
errors or skips. The JUnit identities match M212 and round 1. CLI
check finished last, followed by compiler staging. The wrapper took
544.890 seconds, up 2.538 from round 1 and 3.074 from M212. The
Float case took 19.218 seconds, down 0.343 from round 1 and up
0.561 from M212. No clean growth threshold was crossed.

The matched Float case took 19.098 seconds, down 0.077 from round 1,
up 0.434 from M212 and up 4.846 from M203. The matched wrapper took
55.553 seconds, down 0.137 from round 1, up 0.706 from M212 and up
5.847 from M203. The two controls changed by less than one second
against M212 and M203. No matched growth threshold was crossed.

## 2026-11-26 Closure

[Independent round 2](#2026-11-26-independent-review-round-2) approved
M213 after verifying the live-tail assertion and successor ledger
fixes. All 844 working and staged inputs match the reviewed manifest at
SHA-256 `309c6404ba7cbf43f037d55dbfde1f078bcdb62d2f46754349b4cdb0406839ab`.
The five reviewed documentation hashes match. The clean offline check
passed 688 fresh tests in 544.8901443 seconds. The matched Float case
took 19.098 seconds, 0.434 above M212 and 4.846 above M203. Both packaged
launches retained all 133 witness lines. The staged predecessor rebuild
and the separately exercised native List and Array rest ABI passed.

M214 takes up the first runnable Array dependency group.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
