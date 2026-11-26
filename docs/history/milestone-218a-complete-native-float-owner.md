# M218a complete native JVM Float owner

## 2026-11-26 Implementation and focused verification

The verified `--complete-float-owner` runtime compiles the complete
pinned Float.java against the genuine published runtime owners. It
restores Java Comparable and its erased bridge, Serializable, boxed
Integer overloads, primitive helper overloads, power helpers and Java
valueOf. The original metadata and the 118 constructor and method
descriptors remain present, including all 18 bridges. The native
parser and formatter forward to the real source-backed holders from
M209 and M212. The runtime retains the four Fenix service methods.
[Contract](../../specs/r4-complete-native-float-owner.md) |
[Provenance](../../IMPORTS.md#m218a-complete-native-jvm-float-owner)

The source adaptation is five diff hunks from the pinned Float.java.
It imports NumericValue and adds the interface, retains the M217
iterator minimum correction, accepts Fenix private numeric carriers
in the existing mixed equality method, and adds the NumericValue
methods and scalar compare overload. Native Integer and Float
equality retain their original cases and precision bound. The scalar
comparison uses the boxed Ceylon exception message. The stored native
source and the original Float.ceylon retain their upstream bytes.

The maintained Float case passed in a 22-second focused wrapper.
It independently compiles the unmodified upstream Float.java with
strict javac and an empty sourcepath and module path. It compares
all original method and constructor descriptors, flags and generic
signatures, fields, and visible annotations and parameter annotation
values. It reconciles 38 checked declaration bindings and four Fenix
service rows. The runtime observer checks the actual Java Comparable
ordering and erased cast, original Serializable contract, reciprocal
Float/Integer equality and compiler carrier matching, all three power
helpers, valueOf syntax, and actual parser and formatter behavior.
The two packaged launch routes retain the 173-line oracle and the
M217 traversal and absence witnesses.

### Scope split and remaining source forms

The supplied audit archive has SHA-256
`32efc764b20f013a36e77130470e0fec5cb705a5b560bef0b1366e619c657c72`.
The unmodified complete source compiled against M217 with strict
javac and the actual holders, Array, List and Iterable. M217 exposed
104 constructor and method descriptors. The original has 118 and
adds 18 keys to M217's 104, with exactly four M217 keys supplied by
Fenix. This established a runnable native owner boundary.

The 53-source matrix found 47 well-typed inputs and 6 semantic
refusals on M217. Only six well-typed forms compiled, including the
existing numeric equality, import alias construction and bound Float
member plus three established controls. The verified native owner
keeps those same outcomes. The 41 backend refusals across the two
products cover Object values and nonnumeric equality, named and
aliased calls, constructor and unbound references, first-class
statics and formatter arities, open Absent and polymorphic extrema
references, and standalone Float producers. Ordinary constructor,
unbound, defaulted-callable and constrained generic controls also
expose shared compiler gaps. These outcomes are preserved in
`build/m218/baseline/probes.log` and
`build/m218a/source-audit/probes.log`. M218a records them as source
compiler omissions. The remaining M218 scope stays open.
[Approved checkpoint split](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)

### Isolated runtime reconciliation

`python build/m218a/replay.py build/m218a/replay-final` builds with a
copied compiler and empty home. It reproduced the exact 159-entry M217
artifact at SHA-256
`2262ccd9dfe3bfcb74dc13a82b9f7edd3eb606f40a6a8821f37f3d4eb68c3d16`.
The 160-entry successor SHA-256 is
`f3346b1eaf72242ea1568e8aabb73846d623726ae2720d7c0cd703d536d1c668`.
The complete-owner record is the single new entry. Float.class and the
entry, omission and source ledgers change. The other 155 entries match
byte-for-byte. An isolated javac compile of the attributed generated
candidate against the verified M217 dependencies reproduced its exact
Float.class and `jdeps` found no missing dependencies.

The normal Program classes match byte-for-byte across deployments.
The ordinary and registered successor runs and genuine M217 replay
produce the same 173 lines. A typed Java valueOf caller compiles
only with the successor. The typed runtime observer validates both
loaders. A damaged complete-owner ledger and substituted genuine
M217 Float.class fail compilation and registered admission before
output. Five protected artifact hashes match.

### Matched timing and growth reconciliation

The frozen matched command passed all three cases. The Float case took
21.000 seconds, up 0.450 from M217 and 6.748 seconds (47.3 percent) from
M203. The wrapper took 59.534 seconds, up 2.930 from M217. The two
unchanged controls increased 1.957 seconds for Byte and 0.575 seconds
for boxed Float. The preliminary matched Float case took 20.340
seconds. Four authored line endings were normalized between that run
and the frozen run. The normalized source, before and after hashes,
and the preliminary result are archived together.

The 6.298 seconds already present at M217 cover the previously reviewed
Float operations, original parser and formatter, collection and Array
flows, and native aggregates and extrema. Their independent compile,
loader and refusal controls still run.
[M217 growth reconciliation](milestone-217-native-float-extrema.md#growth-reconciliation)

Six fresh registered complete-owner ledger refusals took 0.202–0.220
seconds, with median 0.205. Six strict original-owner javac compilations
took 0.061–0.100 seconds after the observer compile, with median 0.069.
They establish two independent facts. The verified launcher rejects
a damaged complete-owner ledger, and the pinned original source
compiles against the shipped owners and provides a live ABI and metadata
oracle. The earlier compile and refusal cases still run. Paired
publication changes range from −0.028 to +0.037 seconds, with median
−0.024. The 0.176-second local remainder after the two measured checks
is within both unchanged case movements and the spread between the two
M218a case observations.
Five alternating positive launch pairs preserved the same outputs
and returned median changes of minus 0.001 seconds for ordinary,
minus 0.002 for registered and minus 0.039 for the Java observer.
That comparison measures the complete packaged native owner with
the additional ABI behavior checks in the observer.
Reports are in `build/m218a/phase/`, `build/m218a/preliminary-matched/`
and `build/m218a/matched-timing/`.
[Development feedback](development-feedback.md#2026-11-26-m218a-matched-timing-comparison)

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **558.0359583 seconds**, 71.9640417 seconds
under budget. All 27 tasks ran and the 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), without skips. The test
identities match M217. The run used Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and four workers.
The 864 paths retain manifest SHA-256 `b5b5e5b7968b99c4bab65df61dc2e86c10cb953218a04b25390754424b546fd7`,
and the five documentation hashes match. The baseline is
`aa6be29d1c8ecae7cbe2601a3fcffb28850b4607`. Reports, the test
identity comparison and the timing logs are in `build/m218a/completion/`.

The wrapper changed +12.838 seconds from the comparable M217 clean.
The Float case took 20.436 seconds (+0.537), and Byte replay took
29.574 seconds (+0.236). CLI check finished last, followed by
compiler staging. The equivalent batch-start comparison is the
matched run above.
[Development feedback](development-feedback.md#2026-11-26-m218a-complete-native-float-owner-clean-validation)


## 2026-11-26 Independent review round 1

**APPROVED**

The reviewer verified all 864 inputs at SHA-256 `b5b5e5b7968b99c4bab65df61dc2e86c10cb953218a04b25390754424b546fd7`, five frozen documents and the checkpoint decision. All 688 test identities match M217. The 96 CLI, 421 JVM and 171 typechecker tests passed with no errors, failures or skips. The canonical clean wrapper took 558.0359583 seconds, up 12.838 from M217 and 71.964 below budget. The Float case took 20.436 seconds, up 0.537. CLI check and compiler staging finished last. No comparable clean timing threshold was crossed.

The original JVM and checked Ceylon sources match their upstream bytes. Independent reconstruction from the upstream file and the recorded Fenix adaptations matched the staged generated source exactly. Strict isolated javac compiled both original and adapted sources against the genuine M217 runtime. The adapted class matched the published Float.class byte-for-byte. The independent classfile comparison verified 118 original constructor and method descriptors, all 18 synthetic bridges, class and method flags, generic signatures, fields and original visible and invisible annotation values, including parameter annotations. Only the four Fenix method descriptors were added. All 38 checked declaration rows and four Fenix service rows resolve to distinct methods on the same owner.

The separate Java observer verified signed-zero serialization round trips, the Java Comparable bridge and its type check, Ceylon comparison, mixed equality and hash behavior on both sides of the Integer precision bound, both parser contracts, all five formatter arities, original power helpers, native aggregation and the corrected iterator minimum. Both loader routes used the shipped Float, Array, parser and formatter owners. The independently republished M217 artifact retains all 159 entries. The 160-entry successor has one added binding ledger and 155 byte-identical shared entries. A real Java valueOf caller failed against M217. The altered ledger and reindexed older Float owner failed compiler and registered admission before publication or witness output. Protected digests matched and `jdeps` found no missing dependencies.

All 53 source fixtures and their 100 recorded semantic and compile outcomes match M217. Independent staged recompilation checked eight representative forms on both products. Three supported forms produced the same ordinary and registered observations, and five source gaps reproduced the same diagnostics. The remaining source linkage stays explicit in the runtime omissions and roadmap. M218 source acceptance and the post-R6 original Ceylon extrema follow-up stay open. Scratch evidence is in `build/m218a/review-round-1/`.

The runtime growth finding is closed for this checkpoint. The exact matched Float case took 21.000 seconds, up 0.450 from M217 and 6.748 from M203. The prior 6.298 seconds retain the already reviewed Float call, parser, formatter, collection and independent admission coverage. Six verified fresh complete-owner registration refusals took a median 0.205 seconds and six strict original-source ABI oracle compiles took a median 0.069. These checks exercise distinct failure and original-ABI requirements. Paired publication decreased by a median 0.024 seconds and five positive launch pairs decreased by approximately 0.001 ordinary, 0.002 registered and 0.039 observer seconds. Allowing for those decreases leaves about 0.241 seconds of local movement, within both unchanged matched controls, which increased 1.957 seconds for Byte and 0.575 for boxed ownership. The preliminary Float case took 20.340 seconds before four line terminators were normalized. Its archived result is a corroborating observation alongside the exact frozen comparison. [Timing reconciliation](#matched-timing-and-growth-reconciliation)

## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M218a. The 864 working and staged inputs match the reviewed SHA-256
manifest `b5b5e5b7968b99c4bab65df61dc2e86c10cb953218a04b25390754424b546fd7`.
The five reviewed documentation hashes and the approved batch proposal
hash match. The clean offline check passed 688 fresh tests in
558.0359583 seconds. The independent replay verified the complete
native owner, original metadata and ABI, and the exact M217 predecessor.
The measured complete-owner admission check, live pinned-source ABI
oracle, and unchanged controls close the
[matched growth finding](#matched-timing-and-growth-reconciliation).

The closure preserves the original Float.complete resource bytes,
including upstream trailing whitespace. The staged whitespace check
covers the other closure paths.

The remaining M218 source checkpoints and M219 remain open.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
