# M236.14 checked Iterable companion dispatch

## 2026-11-28 implementation

Approved M239.2 at 466162f8dca2b399d37115f6c7f656e8761607c0
is the baseline. [Contract](../../specs/r4-checked-iterable-companion-dispatch.md)

The registered mixed source build shares nine receiver-explicit
checked body entries between the public Iterable defaults and a
generated reified Iterable companion. The reused sequence body
accepts the real element descriptor stored by String's native
accessor. Native Array and String reductions retain their prior
refinements. The checked reduce entry retains public absence
discovery and also accepts the exact authenticated Tuple descriptor
from the native companion.

The same source allocation claims the single finalized Iterable
writer and the derived companion. The native Array, String and Tuple
owners cite the pinned original file digests and 22 source spans.
The verifier checks actual constructor, accessor and erased method
invocations in the compiled classes. It rejects a matching recursive
virtual route through a static helper. Frequencies still dispatches
coalesced and summarize virtually through their checked bodies.

The partial Tuple owner needs an explicit Java Iterable path.
An isolated javac run with that verified parent reported conflicting
List and Iterable shorterThan defaults. Delegating to the existing
Sequence default resolved the conflict. The shared Sequence parent
layout and Tuple's existing iterator are preserved.

String.take and String.skip use the native carrier in both ordinary
and separately compiled Ceylon. During selection the compiler visits
the actual receiver and Integer argument, leaving the unrelated
private ArraySequence and Empty bodies outside that dispatch.
The typed Java observer checks character traversal and value/descriptor
identity through the registered classes.

## 2026-11-28 round 1 validation and review

The 1,178-input manifest SHA-256 was
14da8eba7036fb63ffcaa8942588e2f27865b1ed0871bb91355660aa5b4afcd5.
The offline clean passed all 694 fresh test IDs in 662.5950386 seconds.
CLI finished last. The authorized batch override covers 32.5950386
seconds. Against M239.2, registered moved from 87.469 to 90.875
seconds and the unchanged selected case from 26.101 to 27.844.
The other compile-command cases rose 13.832 summed test seconds.

Independent review found two false refusals and one missed cycle.
A forwarded operation on a freshly constructed second receiver and
an explicit nonvirtual Interface.super call were refused because
their names and descriptors matched the selected operation. An
actual call back to the original receiver through a private instance
relay passed because the traversal followed static invocations only.
The prior static relay negative remained effective. The reviewer
also verified the ordinary named String-slice argument order and
supplementary Character output. Round one deferred paired timing
and dual replay after the changes-required verdict.

## 2026-11-28 round 2 repair

The staged proof now follows exact static, special and resolvable
private or final helper invocations. It traces the receiver and
relevant actual arguments into each reachable relay. The generated
companion must pass its stored receiver to the expected static body
at the correct descriptor position. A matching virtual dispatch on
the original receiver is refused, and an unproved origin is reported
separately. An explicit inherited default passes when its own
verified code has no returning dispatch to the original receiver.

Maintained fixture paths cover a fresh second receiver, an explicit
nonvirtual default, private instance and static relays, a nonvirtual
default that reenters, and an unproved conditional receiver merge.
The tracked implementation change affects the verifier itself. The
published source templates and native span selections remain the same.

Round two passed the focused gates in 1m23s and all 694 fresh tests
in 663.2598456 seconds. The 1,179-input SHA-256 was
76cad6c4727190ee6b5b1addcc1d330ca572d1b7e0c270382e32a65070beecab.
CLI finished last and the batch override covers 33.2598456 seconds.
Registered took 91.257 seconds and selected took 27.012 seconds.
Independent replay passed the prior controls and confirmed a missed
cycle through a public nonfinal helper on a newly allocated receiver.
The bytecode identifies its exact class even though the slot and
declared owner admit overriding elsewhere.

## 2026-11-28 round 3 repair

The verified bytecode route retains a fresh receiver's exact class
and carries the selected argument origins through staged calls.
Exact dispatch can follow an ordinary virtual helper on that
known class. It still uses the original private or final slot
and explicit super target where their JVM rules select them.
The maintained negative uses the public nonfinal relay through
the original receiver. A matching positive passes the fresh
relay across a helper and forwards through a distinct receiver.

Round three passed the focused gates in 1m33s and all 694 fresh
tests in 727.2609218 seconds. The 1,179-input SHA-256 was
d7ff29ef793ce25d4cffcb2d56c9a12345c09668d9b4b7842c3426a74fb6fa04.
CLI finished last. Registered took 100.433 seconds, selected took
31.677 and the other compile-command cases rose 59.732 summed
seconds against M239.2. Typechecker and JVM checks also took longer.
The batch override covers 97.2609218 seconds.

Independent review confirmed the original controls and found a
missed cycle when a fresh receiver inherited overlapping interface
default declarations. Its base interface appeared first in the
classfile, but the JVM selected the more-specific interface.
That implementation dispatches back to the original receiver.
Round three deferred dual and matched replay after the verdict.

## 2026-11-28 round 4 repair

The verifier checks declared and inherited class methods before
resolving maximally specific interface methods. It refuses an
ambiguous staged default and follows the actual more-specific
override regardless of classfile interface order. A virtual call
to the same operation on the original receiver is invalid even
when a final method makes its body exact. The matching distinct
receiver and inherited nonvirtual paths still pass.

## 2026-11-28 round 4 validation

The affected CLI and JVM cases passed together in 1m29s. The
offline clean wrapper passed all 694 earlier test IDs with no
failures, errors or skips (99 CLI, 421 JVM, 174 typechecker).
All 28 tasks executed and CLI finished last at 706.0386753 wrapper
seconds. The authorized batch override covers 76.0386753 seconds.
The working and staged SHA-256 of 1,179 executable input records
is fca376a9229f3c7b0e977ad49a0ab1e31232d6f8b986f83db27ce7009a31e306.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Two relocated source directories each supplied 283 original input
files and produced the same 879,155-byte registered JAR with 583
authenticated payloads and 494 classes. SHA-256 is
d9e2a095781a304f977e80ad75fdcdd4d46a9666653329a478c9138058f7c3b3.
The 71,244-byte authenticated index SHA-256 is
6d9aa6bc1eb0590ff2f6d037392e5b7702bffc82333cfdfe6994e4a52e4718b1.
All 31 companion ledger rows match the verified allocation receipts.
The nine body routes bind exact static calls from the derived source
to the existing Iterable source. All three native original input files
match the pinned upstream Git blobs. The first-missing report retains
its predecessor digest.

The independent probe verified the nine real product entries
and all earlier receiver controls. It rejects the most-specific
interface and exact final forwarding cycles, allows their valid
distinct receivers, and confirms the named ordinary String slice
and actual supplementary Character iteration.

The relocated verifier replay passed 59 commands and observed
46 expected refusals. An additional ordinary named String caller
compiled once against the authenticated JAR and launched its same
output against both the JAR and expanded directory. The normal typed
observer exercises ordinary and separate source and the native Java
consumer against both layouts. It also retains the previous registered
and standalone profiles and checks refusal of altered class or ledger
bytes, missing entries and changed raw inputs. Isolated javac verifies
the original helper classes.

The predecessor ABI comparison found 479 exact classfiles and
preserved public and protected field and method slots across all
14 changed classfiles. Those changes belong to the three native
owners, Iterable and the previously published implementation helpers.
The two added payloads are the derived companion class and its
authenticated native span and checked dispatch ledger.

Compared with M239.2 on Windows 11, Temurin 25.0.4.1+1 and Gradle
9.2.1, the clean wrapper rose 62.5130653 seconds. Registered rose
11.205, selected rose 3.446 and the other compile-command cases rose
44.828 summed test seconds. The unchanged JVM interface collision
test rose 5.070 seconds. It uses an ordinary compiler configuration
without a registered language runtime. Unchanged JVM and typechecker
groups also took longer. Against M229 the wrapper, registered and
selected deltas were +136.8468934, +65.581 and +15.726 seconds.

Three interleaved pairs using the exact archived compiler inputs for
M239.2 and exact R4 candidate inputs compare 23 isolated phases. The
sum of phase medians rose from 51.7464495 to 52.0484266 seconds
(+0.3019771). The source build with inspection rose +0.2312748,
independent Ceylon caller compilation +0.0444583 and typed javac
+0.0296069. The unchanged selected source build reproduced both
previous outputs and fell 0.0403368 seconds. The broad clean
slowdown did not reproduce under the paired conditions. All earlier
coverage remains enabled.

## 2026-11-28 closure

Independent round four approved the 1,179 working and staged inputs
at base 466162f8dca2b399d37115f6c7f656e8761607c0 and manifest
fca376a9229f3c7b0e977ad49a0ab1e31232d6f8b986f83db27ce7009a31e306.
The reviewer verified all nine actual staged body entries, 19 pinned
forwarders and three accessors, and the exact receiver proof against
the earlier cycle and safe dispatch controls. Both relocated builds
reproduced the same authenticated 583-payload, 494-class archive.
The previous ABI remains available and the strict current and
predecessor checks passed with both registration layouts.

The reviewer accepted all 694 fresh tests in 706.0386753 seconds
under the batch override and the +0.3019771-second matched
comparison. Working and staged executable inputs were reverified
against the approved manifest for the local commit.

M236.15 is next for the checked Correspondence companion. The
full-target M239, M240 and wider R4.2 remain open.
