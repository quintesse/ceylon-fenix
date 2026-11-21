# M93 directional native spans on a closed Tuple

## 2026-11-21 implementation and focused validation

Implemented the [approved M93 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M92 commit `e14745ad159018280745d412b17729dea74c4177`.

- Bracket and direct prefix and suffix operations dispatch to the
  verified native Tuple slots on a closed scalar prefix. Both
  directions demand M92's inclusive copy when used by themselves.
  Source maps anchor the three native methods.
- The checker refines a literal suffix bracket to its exact fixed
  positions or exact Empty. The lowering validates that suffix
  against the receiver's checked positions. The two Integer positions
  of `["tag",1,2][1...]` survive a local binding and a typed helper.
  Dynamic brackets, direct method calls and prefix results retain
  their checked Sequential types.
- JVM terminal proxies show that a negative prefix returns Empty
  without a size read. An oversized positive suffix reads size once
  and returns Empty. A sufficiently negative suffix reads size once
  and propagates the native overflow before another size read. A
  zero suffix copies the prefix into a fresh Tuple.
- Independent test cases reject an open terminal, retained method and
  mutable widened result. The checker rejects String as the first
  element of the typed suffix, and refuses to invent positional types
  for a dynamic cut or direct call.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.*Tuple*' :jvm:test --tests '*StreamCompilerTest.closedTuple*' --tests '*StreamCompilerTest.directionalTuple*' --tests '*StreamCompilerTest.sliceRejections*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
~~~

The focused wrapper exited 0 in 26 seconds as reported by Gradle.
The collection-composition fixture adds the typed suffix, tagged
prefix and oversized direct suffix in all four packaging forms.
[Original sources and native adaptation](../../IMPORTS.md#m93-directional-native-spans-on-a-closed-tuple)

Separate staged programs exercise prefix-only and suffix-only demand
under `--limit-modules java.base`. They print `1, 2, 0` and `1, 0`
respectively, with exit 0 and empty stderr. A negative literal suffix
exits 1 with the original overflow message. An open terminal and a
String assignment from the suffix head each produce a located
diagnostic, exit 1 and no application.

~~~powershell
pwsh -NoProfile -File build/m93/probes.ps1
python build/m93/provenance.py
~~~

Seven Ceylon resources match their pinned Git blobs and the staged
checker JAR. The native Tuple and Util references match separately.
The provenance probe verifies the original directional guards and
their calls to inclusive span. Only that probe reads the sibling checkout.

## 2026-11-21 first frozen candidate

The 524-input candidate is recorded in `build/m93/inputs-before.json`
with SHA-256
`f932846d00477c08ab3953ab0cd95bc6ee7fe839c2293bd14b3beff09c899bfe`.
The first offline wrapper exited 1 after 540.7338887 seconds.
One existing JVM test expected the former diagnostic for an appended
open Tuple. The compiler still rejected that source, with the specific
closed-prefix and Empty-terminal diagnostic.

## 2026-11-21 corrected candidate and completion

The existing negative case now accepts the exact terminal diagnostic
and still checks location and publication. The focused JVM rerun,
including the existing append test and M92–M93 cases, passed in 10
seconds as reported by Gradle. The corrected manifest is in
`build/m93-final/inputs-before.json` with SHA-256
`719ba726bb6adf5811123b3005ece015af5c9babb5fbdea01888091b587b8dc9`.
The pre-run and post-run manifests match byte for byte. The offline
wrapper exited 0 with **496 passing tests** in **521.8362189 seconds**,
with zero failures, errors or skips.
[Command, environment and coverage](development-feedback.md#2026-11-21-m93-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched the 524 approved inputs
against M92 base `e14745ad159018280745d412b17729dea74c4177`.
The manifest SHA-256 is
`719ba726bb6adf5811123b3005ece015af5c9babb5fbdea01888091b587b8dc9`.
The offline suite passed 496 fresh tests in 521.8362189 seconds.

Independent CLI probes exercised signed hexadecimal `-1`, binary
and grouped hexadecimal bounds, nested exact nullable suffixes and
canonical Empty at the signed Integer maximum. The program printed
`tag, -1, 8, 8, 0`, one per line. The checker rejected assigning a
direct method result to the exact suffix type. A first bound of
`-2147483649` raised the native overflow. The previous open-Tuple
rejection independently produced the new exact terminal diagnostic.
