# M119 closed original Entry member references

## 2026-11-22 implementation

[Approved M119 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M118 at `4a3c957ac7aa1bc6e7e8437bb94119ab5a3f2977`.
The JVM accepts the original stored key and item as unbound unary
references when supplied directly to a non-generic, single-list
top-level helper. The checked callable signature must have the
required original Entry receiver and its exact applied member type.
The helper invokes the callback directly with the receiver at that
call site. The adapter captures nothing and calls the existing
stored-member getter on its unary receiver.

The nullable item result uses the closed String? carrier, retaining
both null and non-null results. The bounded parameter path also
accepts equivalent explicit functional and callable-value parameter
syntax. Standalone reference values, transfers to another helper,
and wider callable inputs continue to produce unsupported diagnostics.
Entry map application remains the M120 scope.

The implementation uses the pinned `Entry.ceylon` introduced in
[M111](milestone-111-closed-entry.md). No language source bytes changed
for M119. The adapter routes to the original key and item declaration
identities and their original source-map coordinates.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.originalEntryMemberReferences*' --tests '*StreamCompilerTest.originalEntryConstructorCallback*' --tests '*StreamCompilerTest.closedEntry*' --tests '*StreamCompilerTest.originalEntryPair*' :cli:test --tests '*CompileCommandTest.originalEntryProducers*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused checks passed. The JVM test uses the same adapter with
two distinct Entry receivers, changes their order for the item
adapter, and checks both null and non-null item results. The lowered
adapters have no captures and use their sole parameter to call the
original carrier getter. The source map identifies the original key
and item declarations at lines 25 and 28 of `Entry.ceylon`.
The checked negative cases exercise standalone values, callback
forwarding, local saves, a source-defined homonym, a callable input
that would need variance, and alternate lambdas or functions.
All report located unsupported diagnostics and leave fresh output
absent.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types build/m119/initial.ceylon
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m119/staged build/m119/initial.ceylon
java --limit-modules java.base -cp build/m119/staged/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The staged checker, compiler and application exited 0 with empty
stderr. The application printed `one`, `two`, `11`, `22`,
`missing`, and `present`. The `javap -p -c` output identifies
each unary adapter and its getter call on the argument carrier.
The fixture, stdout, stderr, source map and disassembly are in
`build/m119/`.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, the PowerShell stopwatch recorded **583.5930979
seconds** through wrapper exit 0. This leaves 16.4069021 seconds
under the 600-second limit. The freshly executed CLI, JVM and
typechecker tasks passed **561 tests** with zero failures, errors or
skips. The tasks ran 57, 339 and 165 tests respectively.

Both 550-input manifests match SHA-256
`919af270cab669269d5e72b2dd69832324f61a7cd3d7cf21e8a5ab0329a3fde7`.
The two added JVM cases cover original member invocation and rejection
boundaries. All prior test identifiers remain. Wrapper timing,
manifests, copied XML and deltas are in `build/m119/`.
The working inputs match the frozen manifest and
`git -c core.whitespace=cr-at-eol diff --check` passed.
The candidate is ready for independent review.

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The reviewer matched all 550 frozen inputs and confirmed
561 fresh tests in 583.5930979 seconds. Independent probes exercised
receiver choice and transport, nullable results, getter identity and
closed callable boundaries. The checker accepts an additional
inferred nullable spelling for saved Iterator transport, which remains
a separate compiler boundary. Probe results are in
`build/m119/review-round-1/probes.json` and `receiver-transport.json`.

M119 is closed within the approved direct-helper scope. The batch
proceeds to the original Iterable map projection in M120.
