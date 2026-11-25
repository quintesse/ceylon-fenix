# M187 linked binary predicates through original everyPair

## 2026-11-25 Checked ABI probe and implementation

M187 starts from M186 commit `f5e81074afe7f2d4c02a0e1f0d646bbcffda70e3`
under the approved batch. The checked model of the original List.startsWith
body gives `everyPair<Element,Anything>` with a
`Boolean(Element,Anything)` predicate. Its argument tuple has outer
Element type Anything, first position Element and a tail of [Anything].
For [Character,Character?], the outer element is Character?, the first
position is Character and the tail is [Character?]. The probe in
`build/m187/PairShape.java` inspected the checked model and its nominal
Tuple arguments. The logical Anything type has Object and Null cases.

The builder selects the pinned everyPair unit and verifies the ordered
iterator acquisitions, separate left and right Finished guards, selecting
argument identities and Boolean returns before emission. The emitted loop
invokes both Iterable.iterator slots, pulls left first, then invokes the
native two-Object Callable slot for a complete pair. Exhausting the left
skips the right pull. Exhausting the right leaves the already performed
left pull intact. Data null passes to the predicate and its exception
propagates unchanged.

The successor runtime uses the original native AbstractCallable and
Callable classes. Its bounded descriptor variant adds Character|Null and a
distinct nominal Anything marker for the erased Object payload. The ordered
two-position descriptor is represented by nested Tuples. Existing Integer
callable and map admission stay on their checked projections.
[Source and descriptor provenance](../../IMPORTS.md#m187-original-everypair-and-fixed-binary-descriptors) ·
[Approved scope](../../specs/r4-text-list-witness-proposal.md#m187--fixed-binary-callable-through-original-everypair)


## 2026-11-25 Focused and clean validation

The focused CLI run passed the independent producer/consumer witness,
the linked String witness, packaged map dispatch, and fixed-unary
Callable cases. The original paired-stream JVM class passed in a
49.3690395-second focused wrapper run.

The observer executed the real Ceylon binary closure for supplementary
Character data in the independently linked consumer. It verified both
orders of Character and Character?, the Character/Anything descriptor
and its erased non-Character payload, a real Ceylon cursor that yields
data null, the exact acquisition and pull trace, and exception identity.
The standalone Ceylon application also accepted both canonical empty
inputs. Source rejection probes checked the incompatible predicate,
unavailable variadic predicate and unsupported Iterable carrier without
publishing outputs.

The clean offline check passed all 678 fresh tests in 477.0801786
seconds. The 733-input before and after manifests match SHA-256
`5981e31f3e48bc2885d07a1de8484d19b60b5af9e7a0ab14088942290d2bce5f`.
All 677 M186 identifiers are retained.
[Timed validation and coverage](development-feedback.md#2026-11-25-m187-everypair-clean-validation)


## 2026-11-25 Isolated replay

The isolated checkout staged all 15 tasks offline in 18 seconds using
only the frozen inputs. It rebuilt the M186 predecessor byte for byte,
then reproduced the 104-entry everyPair runtime with SHA-256
`341870b7a9117f309688afa4ebe9f4071f9f00e1148b1ee660a23f627b59cea4`.
All 103 indexed entries reconcile with the JAR. The native descriptor
is the only changed predecessor class. The Anything marker and
everyPair owner are the two new classes.

Working and isolated builds produced the same five producer classes,
one consumer class, eight application classes and three observer
classes. The relocated witnesses ran with full verification and only
`java.base`. Disassembly confirms two ordered Iterator.next sites,
the binary Callable slot, Boolean boxing and unboxing, and the nominal
Anything and nullable Character descriptor constructors. The
independently recompiled String and map controls produced the previous
24- and 27-line oracles against the successor. Absent, predecessor and
substituted owner inputs left no published outputs.

~~~powershell
python build/m187/reproduce.py build/m187/completion/inputs-before.json --output build/m187/replay
~~~

Class digests, runtime inventory and disassembly are in
`build/m187/replay/products/`. Independent review is next.


## 2026-11-25 Independent round 1 and closure

Independent review approved the frozen 733-input candidate at SHA-256
`5981e31f3e48bc2885d07a1de8484d19b60b5af9e7a0ab14088942290d2bce5f`.
The reviewer confirmed the clean 678-test result at 477.0801786 seconds
and the exact isolated replay. Additional probes exercised acquisition of
the two input values followed by the predicate expression, direct calls
with nullable Character and Anything operands, and the located refusals
of named and defaulted forms. Probe sources and generated outputs are in
`build/m187/reviewer/`. The approved runtime and supporting evidence
are identified in the preceding replay record.

M187 is closed within the approved fixed-binary everyPair scope. M188
is next in the approved batch.
[M188 scope](../../specs/r4-text-list-witness-proposal.md#m188--original-list-prefix-dispatch-in-the-packaged-witness)
