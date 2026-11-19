# M42 standalone boxed Integer

## 2026-11-19 approval and scope

The user approved M42–M43 from closed M41 at
`e1ffc4f4d61f760b9c660aaa71a59cf8b97822f2` and authorized local commits
after independent review and verified closure of each milestone.
M42 builds and exercises the standalone boxed Integer owner from Java.
M43 follows with explicit Ceylon linkage.
[Approved batch](../../specs/jvm-language-library-next-batch.md#m42--build-the-boxed-integer-owner)

## 2026-11-19 implementation and focused evidence

The staged builder accepts `--boxed-integer <new-output.jar>` and exposes
`buildWithBoxedInteger(Path)`. It validates the existing native Integer sources
and the selected upstream boxing excerpt before staging. The combined Integer
owner retains the primitive implementation and exposes the pinned constructor,
factory and accessor. The same isolated javac invocation compiles the original
`className_.java` and checks its binding and the boxed factory and accessor
descriptors before publication. The builder's one-argument entry point still
produces the M41-compatible artifact.
[Build instructions](../usage/jvm-language-library.md#build-the-boxed-integer-slice-for-java)

The two build paths share the original runtime code and licenses under
`library/`. The five added binary owners are Integer, AssertionError,
Exception, OverflowException and NumericValue. The adapted source inputs
have repository-relative paths in the expanded artifact's
`META-INF/ceylon-fenix/library-sources.tsv`. The upstream source checks
under `build/m42/provenance.json` match all four selected Integer members
after reversing metadata name qualification. All six existing legacy Java
inputs and both license files match their upstream blobs byte-for-byte.
[Source provenance and omissions](../../IMPORTS.md#m42-standalone-boxed-integer)

This focused command passed five tests. It covered the original CLI builds
and linkage, a missing boxed excerpt, a mismatched static Integer input,
an existing destination, and the application native input pins. The focused
selector matched the original slice methods. The expanded slice's separate
Java consumer ran in the relocated replay below. Focused XML and wrapper
log are under `build/m42/focused/` and `build/m42/focused.log`.

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest' --tests '*JvmCompilerTest.*Pinned*' :cli:test --tests '*CompileCommandTest.*LanguageSlice*' --offline --console=plain
~~~

## 2026-11-19 relocated product and M43 handoff

Run `python build/m42/relocated.py` from the project root with the compiler
JARs already staged. The replay copied the staged compiler to a temporary
directory with its own home, built both variants, recompiled the Java
consumer with only the expanded slice on its classpath and ran it in a
separate process limited to `java.base`. The shipped builder and the consumer
used only the staged resources and explicit local inputs. The sibling checkout
was used to inspect upstream Git blobs during the separate provenance check.

The consumer round-tripped zero, minus seven, and both signed 64-bit
boundaries through `Integer.instance(long)` and `longValue()`. Across all
four inputs the original `className` printed `ceylon.language.Integer`.
The same process exercised primitive addition, exponentiation, both selected
native failure paths, Finished identity and string rendering, and the native
names for Finished and null. A second boxed build against the same output
path exited 1 and preserved the original bytes. `jdeps` printed `java.base`.

The original JAR matched all 13 verified M41 entries. The expanded one
matches 12 of those entries, adds the five owners and has an updated source
record. Its SHA-256 is
`10a9c7c9541aa606213601bed4ccd4e8135daf16ef0f6ab42c4ab1076b11a69f`.
Both JARs, complete entry size and SHA-256 inventories, subprocess commands
and output, source record, and binding descriptors are under
`build/m42/relocated/`. M43 can use `boxed-entries.json` for verifying the
expanded artifact as a whole and the five new binary owners for numeric
source staging decisions.

## 2026-11-19 frozen candidate and completion

The incremental offline suite applies to the builder, resource and test
changes with the existing build and generator configuration. The wrapper
exited 0 after **501.6692615 seconds**, and all **390** tests ran freshly
with zero failures, errors or skips. The 497 code, build and fixture inputs
matched before and after. Manifest SHA-256
`421e29da0d273452eddc3abcce7ad31f121ff486882ea9c86cc3aa994dc83512`.
This candidate awaits independent review.
[Canonical command, timing and XML counts](development-feedback.md#2026-11-19-m42-offline-completion)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 497 inputs against the candidate
manifest and confirmed 390 fresh passes in 501.6692615 seconds. Review
verified the pinned upstream boxing members, the two JAR inventories and the
separate Java consumer. In an independent staged-resource probe, removing
or altering `Integer.box` failed before staging an output. Each altered
compiler could still reproduce the original slice, and each preserved an
existing destination. The probe results are in
`build/m42-review-round1.json`. Review found no actionable issues.

## 2026-11-19 milestone closure

**M42 is closed** under the user's batch authorization. Closure matched all
497 working-tree inputs and staged blobs to the reviewed SHA-256 manifest.
The completed run supplies the suite evidence for those inputs. Closure
verification is in `build/m42/closure/verification.json`. M43 follows with
explicit compiler linkage to the boxed Integer owner.

[Independent approval](#2026-11-19-independent-review-round-1) ·
[Canonical validation](#2026-11-19-frozen-candidate-and-completion) ·
[M43 artifact handoff](#2026-11-19-relocated-product-and-m43-handoff)
