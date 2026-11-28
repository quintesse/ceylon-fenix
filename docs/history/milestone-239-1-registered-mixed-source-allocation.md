# M239.1 registered mixed-source allocation

## 2026-11-28 implementation

The baseline is the independently reviewed M238.10 commit
`4fa9c1c0395a53f6ec58874b3189934e51c9383b`. Its two isolated registered
source export builds match JAR SHA-256
`16fcbcf20a0922efcd137dc40cbbe06c608d4c0595e34428c6d06d838ca56563`.
The 69,825-byte index has SHA-256
`e1e1770a24bb76b2660d3832e424bfffa61ec4852a63af01e9c127c837234238`.
The complete checked Iterable ledger stays at 129 data rows.
[Contract](../../specs/r4-registered-mixed-source-allocation.md)

The same checked declaration graph supplies the Iterable source
reservation, the six loop defaults and their existing dispatch proofs.
The physical handle also attaches the checked map, skip and take anchors
and the existing Coalesced, cursor and anonymous owners. The builder
binds these finalized Java bytes after all contributors run and removes
the source from the ordinary generated writer. The allocation writes it
once and supplies its path to the same isolated javac as the unaffected
sources.

The two native reservations use the pinned registered catalog entries
and exact export bytes. These entries supply the existing provenance and
native-whole binding rows. The explicit edges include the allocated
Iterable and AbstractArrayIterable, and Array, String, BaseIterable and
AbstractArrayIterator from their established paths. Named owners and
physical providers are resolved against the existing staged Java parser.
The actual classfiles establish the required slots, SourceFile and
anonymous owner evidence. The Iterable and native refinement edges stay
in the same javac input group. The ordering/numeric schedule and its
17-unit and 29-owner invariant remain unchanged.

The initial standard build from an explicit export matched the approved
archive byte-for-byte with the three reservations emitted together near
the end of the existing Java input list. That choice leaves other source
writers and the shared publication path in their original order. The
existing JVM fixture verifies duplicate reservations and byte writers,
case aliases, erased slot conflicts, unadmitted native rows, bad native
bytes and an external writer at the wrong physical path. The existing
CLI case checks that missing or changed native provider inputs refuse
publication into an absent destination and preserve the completed JAR.
The final focused preparation and CLI check passed in 1m19s and the
expanded JVM allocation/native check passed in 11s.

## 2026-11-28 round one frozen validation

All 28 tasks executed freshly and the wrapper exited 0 in
644.7342855 seconds on Windows 11, Temurin 25.0.4.1+1 and Gradle
9.2.1. CLI finished last. All 694 prior IDs passed without failures,
errors or skips (99 CLI, 421 JVM, 174 typechecker). The approved
batch override covers the 14.7342855 seconds above the normal cap.
The before and after manifests match for 1,167 inputs, SHA-256
`082fe199f8a781dd5bc502cf571ee4ab2dc8d3cae5b29b4f349fd29384cc24d1`.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper fell 12.2643849 seconds from M238.10. The registered
case grew 4.315 seconds to 86.161 seconds after adding two native
provider refusal processes. The unchanged selected case fell 0.730
seconds to 26.481. Other CompileCommandTest cases fell 14.040
summed seconds. No preceding-milestone threshold fired. Relative to
M229 the wrapper is 75.5425036 seconds higher, with the two cumulative
case signals at +53.068 and +12.660 seconds. The detailed screens and
critical-path timings are in `build/m239-1/completion/timing.json` and
`build/m239-1/critical-path.log`.

## 2026-11-28 independent review and round two repair

Round one required changes on manifest
`082fe199f8a781dd5bc502cf571ee4ab2dc8d3cae5b29b4f349fd29384cc24d1`.
Superclass constructors were bound, but the native ObjectArrayIterable
overrides for `take`, `skip` and `by` and both wrappers' descriptor
factory calls lacked explicit path and slot checks. The native wrapper
plan now records the exact super delegates and projected TypeDescriptor
source path. It also checks the linked BaseIterable and
AbstractArrayIterator constructors, original assertion constructor
and empty cursor, Callable arities and Boolean unboxing. The
existing bytecode audit verifies each actual invoking slot, target
descriptor and opcode.

The shared native source planning method finalizes both genuine raw
wrapper units for the builder and the focused staging probe. The probe
writes the exact pinned AbstractArrayIterator provider at its normal
path, confirms that the planned constructor binds there, and then
removes it. It also retries with the same authentic bytes at a different
path. Both attempts fail in the builder's staged-provider verifier.
Competing paths for the same native slot are rejected. The full
registered build and publisher still accept the valid source plan.

### Frozen round two validation

The targeted CLI and JVM cases passed in 1m21s. The same offline
clean command executed all 28 tasks and exited 0 in 642.3639008
seconds with CLI last. All 694 existing IDs passed freshly, with
zero failures, errors or skips (99 CLI, 421 JVM, 174 typechecker).
The batch override covers 12.3639008 seconds over the normal cap.
The before and after manifests match for the 1,167 frozen inputs,
SHA-256
`9638057d6f0dae68d5bbd7ee488a68b02fd7867a6110a68d865748800b2f9580`.

The wrapper fell 2.3703847 seconds from round one and 14.6347696
seconds from closed M238.10. The registered case was 84.373 seconds
(86.161 in round one, 81.846 at M238.10); the selected case was
26.371 (26.481 and 27.211). The remaining CLI compile-command cases
fell 14.900 summed seconds versus M238.10. The cumulative differences
from M229 are +73.1721189 wrapper, +51.280 registered case and
+12.550 selected case. No immediate or round-one threshold fired.
See `build/m239-1/round-2/completion/timing.json`.

### Round two source reproduction and relocation

Two independently exported 280-file inputs reproduced the exact
861,855-byte approved M238.10 artifact. Both JARs, the complete
572-payload index, all 486 classfiles, and the 129-row Iterable
ledger are identical to that baseline. The archive and index
hashes are recorded above. The Iterable ledger SHA-256 remains
`366e6147a8b6be838dc3980370213f4297d5b1765011114bfe52df9a9a5242a7`.

The 94-command replay exercised current ordinary and separate
Ceylon and typed Java with just the relocated application and
registered input, using JVM verification and `java.base` in both
exact layouts. The existing loop, absent receiver, native array,
module and import, and open nominal witnesses passed. The approved
M238.10 application and archived predecessor applications passed.
Independent javac reproduced the two exact native wrapper sources'
three classfiles including the anonymous iterator. The inherited
ABI and registration refusals passed. See
`build/m239-1/round-2/repro/commands.json`.

### Round two matched runtime growth

Three alternating pairs rebuilt the exact approved registered and
selected artifacts on both profiles. The sum of 21 phase medians
fell from 47.097096 to 46.998925 seconds (−0.098171). The registered
source build changed −0.067687, the unchanged selected build
+0.011340, separate Ceylon compilation −0.014891, typed javac
+0.001771 and the two authenticated typed launches −0.041522.
The source allocation and added audits did not produce detectable
growth in those matched steps. The clean registered case includes
the two additional native input refusal subprocesses. The cumulative
M229 signals continue to track the previously expanded registered and
selected behavior families. See
`build/m239-1/round-2/matched phases/comparisons.json`.

### Physical source and rejection evidence

The normal builder was observed staging the three Java files before
javac and cleaning its temporary workspace afterward. The staged
Iterable.java was 13,480 bytes, SHA-256
`0c0efe11da74cc436057599ddcec0cf82c72437010916e5d08b0491fc7a67460`.
The two staged native files matched their unmodified pinned byte counts
and hashes. The before and after captures match for all three sources,
their 13 output classfiles, and nine companion provider paths. The
trace includes the projected binary-callable TypeDescriptor source.

Replaying the two new builder refusals took 3.277501 seconds for a
missing AbstractArrayIterable source and 2.595037 for an altered
ObjectArrayIterable source. The first left the destination absent.
The second preserved every byte of the completed artifact. Both
refusals left the temporary workspace clean. These real checks
account for the additional coverage within the registered case,
alongside the matched normal phases. The captures and commands are in
`build/m239-1/round-2/source-trace/comparison.json`.

## 2026-11-28 closure

Independent round two approved the exact candidate at
`4fa9c1c0395a53f6ec58874b3189934e51c9383b` with 1,167 frozen inputs
and manifest SHA-256
`9638057d6f0dae68d5bbd7ee488a68b02fd7867a6110a68d865748800b2f9580`.
The review confirmed the actual selected native slot and source-path
checks, the real missing and misplaced selected-plan provider
refusals, and the unchanged full published artifact with 572 indexed
entries and 486 classfiles. It accepted all 694 fresh clean tests in
642.3639008 seconds under the batch override and the matched change
of −0.0981708 seconds. Working and staged frozen inputs were verified
against the approved manifest before the local commit.

This closes the M239.1 allocation groundwork. M236.13 is next for
checked cardinality, native enumerations and tokens. M239 full-target
integration and wider R4.2 remain open.
