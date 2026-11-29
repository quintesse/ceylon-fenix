# M236.25 checked fixed callable argument sequences

[Contract](../../specs/r4-checked-callable-argument-sequences.md)

The implementation starts at the reviewed M236.24 round-two commit
`5195a11f43dac21867fd4cf85cbf0fefe0781c87`. Its registered archive
contains 655 indexed payloads and 555 classes. Its SHA-256 is
`5290d7e99f80d824b9aa90e867e160fe68f7f02b5951e14e94fae4d54ad4df59`.

## Implementation choices

The registered callable boundary uses the checked fixed parameter tuple
and the actual runtime Callable and Sequential. Declaration-identity
selection follows immutable bindings, returns and checked incoming
arguments. It preserves incumbent specialized predicate, accumulator and
writer carriers used by the separate compiler. True Java boxes cross the
Callable boundary. Fixed tuple literals on this path call the existing
public Tuple factory and store nested values as individual arguments.

Ordinary sole spreads, named or positional checked apply, and the raw
unflatten wrapper share the same final Util operation. The lowering
snapshots each source operand in written order. Required arity zero
through three uses the distinct physical virtual methods. Larger cases
retain the second size read and use the original List copy and iterator
to prepare the Object array. A variadic runtime index or non-null variadic
descriptor is refused before the first sequence effect. This is necessary
even when the checker accepts a fixed-looking Callable application.

The shared source allocator owns the checked apply holder, the one Util
source and the exact native unflatten owner and anonymous class. An
additional classfile audit checks the ordered size, indexed-read, copy and
invoke targets from the actual fixed method. The applied class ledger
continues to prove the exact unary descriptor after the other valid
overloads become present. The old scoped Callable, Iterable and
runtime-registration artifacts keep their existing pins.

The checked carrier domain includes primitive-backed Integer, Character
and Boolean, native String and the checked nullable Integer, Character
and String forms. It also includes registered Empty, closed fixed tuples,
admitted Sequential applications and the erased checked Anything boundary.
General variadic dispatch and flatten remain open. The first missing
M239 report retains its three Span.by obligations.

## Round one rejection and repair

The first frozen clean run used 1,241 inputs with manifest SHA-256
`d993a5b7ebfbcf431d0da8c0311f3668fd5bec9260991568778723968648de26`.
It executed all 694 cases in 680.5278018 seconds and exited 1. All five
CLI and eight JVM failures reached the same null-site switch in the new
binding lookup. The existing native bridge supplies only a checked type
when it prepares an erased box. The repair gates the new lookup by the
authenticated profile and retains the existing no-site result.

Independent review also found that the generated optional String ternary
could evaluate a call or operand twice. The fixed indirect path now saves
the callable, boxes each argument once and reads the result through the
shared checked conversion. It casts a unary argument to Object at the
physical call boundary so raw null cannot select the Object-array slot.
The ordinary and separately compiled fixtures observe the effect counts
for present and absent text. Round-one logs, JUnit reports and inspected
inputs are retained under `build/m236-25/round-1/completion`.

## Round two rejection and repair

The second frozen clean retained 1,241 inputs with manifest SHA-256
`9ec480680238cf5e0e99ad1f0f64c7beb3a8e79ac3a0917830e918c6d5973537`.
All 694 cases passed in 715.0400993 seconds. The authorized batch timing
override applied. Independent quiet probes verified optional effects and
the variadic refusal. They also reproduced two ordinary nested sequence
failures. A native callback parameter was indexed through a private JVM
slot, and an immutable alias of the actual returned sequence was refused
by the private Tuple use checker.

The third candidate follows the verified nested inputs and results of
selected fixed callables. The checked Integer index uses the actual
Sequential.getFromFirst method and the linked result conversion. The
existing private Tuple proof still runs for unrelated values. The
maintained ordinary and separate consumers read both a nested callback
input and a saved nested result.

## Round three rejection and repair

The third frozen clean retained 1,241 inputs with manifest SHA-256
`5c62f81b106b684ac5a0a8aa72107f27f79d42dd2bd18cd8dd2d23cb0c12d6b2`.
All 694 tests passed in 711.2906951 seconds with the batch timing
override. Independent strict probes passed the round-two nested cases
and an actual nullable nested element read followed by a definite
fallback. They found three remaining transport failures. A nullable
Integer could cross neither from a nested read to a fixed callback's
return nor from an effectful ordinary helper to a listed invocation.
A nested sequence parameter passed to an existing same-source helper
still selected the private Tuple boundary.

The fourth candidate converts nullable Integer only at checked fixed
callable boundaries. Its private ordinary and public native boxes
retain null, and effectful values are saved before conversion. A
same-source helper with a proven registered nested argument selects
the same public Sequential carrier for its exact parameter and checked
incoming values. Separate source methods and immutable results use the
same public optional Integer box when they forward a registered fixed
result. These changes leave the runtime archive unchanged.

## Round four rejection and repair

The fourth frozen clean retained 1,241 inputs with manifest SHA-256
`1f4a6bada418cad0e1c0e6a1e567b060cc5879221447e3d2537e80c672f2fcfb`.
All 694 tests passed in 708.627731 seconds with the batch timing
override. Independent probes passed the previous nullable and nested
controls. A selected nested argument still could not enter an ordinary
void observer, even though the same observer worked with a private Tuple.
Separate compilation also refused a saved selected nullable Integer
passed to a same-class helper. The direct unselected helper control
compiled on both predecessor and candidate.

The fifth candidate identifies owned method bodies independently of
their Return nodes. Its existing declaration worklist follows genuine
selected nested and nullable values into closed positional helper
parameters, including the separate caller's applied parameter check.
The two nullable fixtures preserve the native box and prove the actual
exists branch and null fallback. A separate bound method reference
such as `this.echo` remains subject to the source library's existing
located direct-call restriction. Independent callable inputs and
ordinary named function references execute through the fixed path.

Before the final freeze, an adjacent native unflatten result reproduced
the same storage gap. The worklist now records a linked listed call's
checked result after proving its Callable carrier. The narrow proof
covers native nested and optional results through the wrapper and
their existing checked reads and same-source helper calls.

## Round five frozen validation

The focused suite passed 18 cases, including all 13 round-one failures
and the incumbent private variadic and Tuple-use controls. The final
1,241 inputs have manifest SHA-256
`2fa17bfd4acb158e0d2fb8b649b7c437acb80893aada11b65934e6c2702aba99`.
The clean offline wrapper exited 0 after 663.1305766 seconds, with
99 CLI, 421 JVM and 174 typechecker cases and identical test identifiers
to M236.24. No case failed or was skipped. CLI finished last. The
authorized batch timing override applied.

The runtime archive fingerprint is
`330b87bba7185414906148bae4d6273e9e2cbf9d26f17168063db520c8483c85`.
Its authenticated index has 659 payloads and 558 classes. It adds the
three callable classes and their binding record. Util is the only
changed predecessor class. The applied class unary ledger retains its
exact predecessor bytes. The two prior ledgers that hash Util report
the verified new class bytes, alongside updated provenance and native
source inventory.


## Reproduction and caller replay

Two source-only builds independently assembled the 283 checked source
files and reproduced the exact registered JAR and archive index.
All 659 indexed payloads were checked against their complete bytes.
The source allocation inventories matched each other at
`2e3bf9934a3f83ed3e51e8ac8b3dd1ec3593c361657892a9f707b42372a52474`.
The first-missing report retained the predecessor bytes and three
scoped Span.by rows. The audit found 554 unchanged predecessor
classes. The changed Util class retains every prior visible member
and adds the exact List and Java array overload needed by the
original larger-arity sequence branch.

The relocated replay ran 71 commands with 66 successes and five
expected refusals. Both registered layouts passed the typed 91-line
and ordinary 46-line controls, including independently compiled
callables, nested sequence read and return, distinct stored native
unflatten results, and nullable boxed input/output. The replay checks
runtime-to-Java overload dispatch, once-only callable and argument
effects, exact wrapper descriptors, and variadic refusal before
touching the argument sequence. It also runs the earlier registered
typed artifact, prior fixed-unary profile, old Tuple controls, missing
registration and digest refusal, and refusal to publish on missing
native source. The raw commands, strict output, and exact diagnostics
are in `build/m236-25/round-5/repro/commands.json`. The archive audit
and ABI details are in its adjacent evidence files.

The complete reproduction is `python build/m236-25/round-5/repro.py`.
It uses the explicit local source builder and a relocated runtime.
Strict launches use a clean home, an explicit isolated class path
and `--limit-modules java.base`. No sibling checkout is involved in
building or executing these artifacts.

## Matched runtime growth

Three alternating pairs on the exact M236.24 and M236.25 inputs
covered all 23 existing phases. Summed per-phase medians moved from
55.1769498 to 55.4756318 seconds (+0.2986820). The typed Ceylon program
compile with checked Nothing and Entry was +0.2598877 seconds, the
separate caller +0.0944564 and the typed javac +0.0553943. The
explicit source build moved -0.2255110. The typed JAR and expanded
launches were +0.0055587 and +0.0173637 respectively. The current
caller runs the additional fixed-call coverage. Both sides still run
the earlier selected runtime and refusals. The matched marginal and
the independently faster unchanged controls support retaining all
coverage under the authorized batch timing override. Run
`python build/m236-25/round-5/phase-timing.py`. Raw samples and
comparisons are in `build/m236-25/round-5/matched phases`.

## 2026-11-29 closure

Independent round five approved the 1,241 inputs at
`5195a11f43dac21867fd4cf85cbf0fefe0781c87` with SHA-256
`2fa17bfd4acb158e0d2fb8b649b7c437acb80893aada11b65934e6c2702aba99`.
The working and staged inputs were reverified against this freeze.
The reviewer independently replayed the exact void observer and
separate nullable helper controls by ordinary and separately bound
entry points, including present/null results from the original native
unflatten, single evaluation and stored nested results. Both strict
layouts preserved all tested physical arities and earlier private
Tuple and ordinary observer paths. Earlier separate bound function
reference restrictions still apply. True variadic callable targets
remain outside this fixed-arity tranche.

The final clean passed all 694 tests in 663.1305766 seconds under the
batch timing override. Both source builds reproduced 659 authenticated
payloads and 558 classes. The 71-command replay passed 66 commands
and reproduced all five expected refusals. The summed median of 23
matched phases increased by 0.2986820 seconds. M236.26 takes up true
variadic argument sequences and Sequential suffix slicing. M239,
M240 and R4.2 remain open.
