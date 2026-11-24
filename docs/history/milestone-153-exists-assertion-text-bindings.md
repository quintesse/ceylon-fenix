# M153 exists assertion text bindings

## 2026-11-24 investigation and implementation

The checked program in `build/next-batch-investigator-151/exists.ceylon`
isolated a positive String assertion binding. M152 provided the
source-derived assertion message and the original failure class.
The existing checked `exists` lowering provided a view of a captured
nullable value.

[Spec 153](../../specs/153-exists-assertion-text-bindings.md) uses that
view for an exact String? input and checked String binding. It saves the
input once, applies the shared assertion guard, and introduces the
String local on the normal path. The same proof applies to the checker's
implicit existing-name narrowing. Closures use the established local
capture path.

An exploratory class-body probe showed that a binding read by another
member needs a stored field whose lifetime extends beyond construction.
Direct class-body assertion bindings now receive a located diagnostic.
The probe and checked scope inspection are in `build/m153/`.

The JVM tests exercise explicit and implicit forms, capture after an
explicit source reassignment, and located rejection of other domains and
shapes. The CLI case checks one read, exact source text and assertion
failure before closure use under `--limit-modules java.base`.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest' :cli:test --tests '*CompileCommandTest.existsAssertion*' --tests '*CompileCommandTest.orderedBooleanAssertions*' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused run passed all 29 cases (27 JVM and two CLI) in
75.7549832 seconds with exit 0 and zero failures, errors or skips.
The explicit and implicit cases matched their seven-line trace.
The independent null CLI process printed only `read`, exited 1
and reported the original assertion class, description and exact
condition span. Focused logs and XML are in `build/m153/`.

A follow-up class-body probe exposed a preceding Boolean assertion
scope that hid the direct initializer scope. The superseded full
run was stopped at 144.9641819 seconds before changing code.
Lowering now follows the checked condition scopes back to the
enclosing executable scope. The initializer tests cover both
direct cases and cases following a Boolean assertion.

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.assertionRequires*' --tests '*JvmCompilerTest.existsAssertion*' :cli:test --tests '*CompileCommandTest.existsAssertion*' --offline --no-build-cache --console=plain --max-workers=4
~~~

The final focused run passed all three selected cases in
22.183699 seconds with exit 0 and zero failures, errors or skips.
The earlier wrapper and manifest are archived in
`build/m153/superseded/`.

## 2026-11-24 completion validation

The final frozen candidate passed 631 fresh tests (71 CLI, 395 JVM and
165 checker) in 536.6683286 seconds with exit 0 and zero failures, errors
or skips. It retains all 629 M152 test identifiers. The before and after
615-input manifests match SHA-256
`e28c7a6f0b39c906141c2515d331576ef42566831af80b7a0edf20f050fbb74a`.
Run `python build/m153/verify-closure.py` to verify the working inputs
and frozen documentation. The command, environment and report locations
are in the
[development feedback history](development-feedback.md#2026-11-24-m153-exists-assertion-text-bindings).

The candidate is ready for independent review against `1855e3a`.

## 2026-11-24 independent review round 1 and documentation fix

Round 1 requested a documentation correction because the Java interop
guide still excluded assertion narrowing in its nullable text section.
The guide now describes the exact checked String? input and positive
local binding, with the remaining boundaries listed separately.

The independent runtime probe used Java-produced checked nullable text
in a nested executable block within a constructor and captured the
successful binding in a closure. Its linked null case used the existing
AssertionError owner and stopped after one Java read. The direct
class-body binding received a located diagnostic. The source and
outputs are in `build/m153/review-round-1/`.

The documentation correction preserves every one of the 615 frozen
compiler, build, test and fixture inputs, so the 631-test completion
result matches the round 2 candidate. The interop guide fingerprint
is recorded in `build/m153/review-round-2-docs.json` and checked by
`build/m153/verify-closure.py`.

## 2026-11-24 independent review round 2 and closure

Independent review round 2 **approved** M153 against `1855e3a`. The
reviewer verified all 615 frozen compiler, build, test and fixture inputs
and reused the 631-test completion result. The revised Java interop guide
matched SHA-256
`9f9e609f17130a9912e8dbe9ee9f1bcece8008a393be163072f45c1fdc22b556`.
Closure matched both the working and staged files to the approved
candidate.
