# 006: bounded nullable text through explicit Java utilities

Status: **implementation in progress**, starting from clean HEAD
`cea40bb93cd433097e1a5db9081890f9e6c1a232`. Milestones 1–5 remain closed;
PLAN 5.4's 178 tests, 190 acceptance processes and 11 review processes are historical evidence.

## Approved contract

Enable reading, transforming and writing text through explicitly supplied Java
utility façades, including absent results. The façade owns I/O, resource lifetime
and exceptions. Checking and compilation never execute dependency code.

```ceylon
import demo { Text }
String? readText(String path) => Text.read(path);
shared void run() {
    String? text = readText("input.txt");
    if (exists text) {
        Text.write("output.txt", "read: ``text``");
    } else {
        print("No text");
    }
    while (exists line = Text.nextLine()) {
        Text.writeLine(line);
    }
}
```

All owner, signature, invocation and dependency restrictions in specs 004/005
remain, except exact platform `java.lang.String` results join long/boolean/void.
Recognize String by symbol identity and java.base provenance. An unannotated
result has the genuine invocation-owned bootstrap String model, unchecked-null
state and an invocation-owned type with underlying java.lang.String carrier.
It is neither String? nor guaranteed non-null. Do not mutate cached/shared types.
Java String parameters remain genuine String?. Extend the raw annotation gate
to String-result methods and result-only owners, including owner/package/method/
parameter/type-use, invisible annotations and absent annotation classes.
Primitive-only behavior, whole-owner admission, fresh models and identity-bound
physical targets remain unchanged.

Admit exact String? locals, required source parameters and explicitly declared
source results; eager immutable/mutable nullable locals; assignment, forwarding,
returns, inferred optional locals and unchecked String locals/copies; genuine
built-in null in nullable transport contexts; Java String calls in transport,
exists tests and existing invocation-result discard contexts. Support grouping
and imported type aliases with String? syntax, not arbitrary union syntax or
user type-alias declarations. Preserve frontend restrictions, including rejection
of shorthand narrowing of mutable variables (capture a new binding instead).

Track possible null separately from nominal frontend type. Possibly-null values
may enter nullable storage/assignment, String? source parameters/results, Java
String parameters, admitted exists tests and invocation-result discard. Reject
them in non-null declarations/assignments, non-null source parameters/results,
print, templates, concatenation, equality and all other scalar operations.
Successful exists narrowing permits non-null operations. Reject fence-requiring
execution before javac with source-located UNSUPPORTED explaining nullable
storage or exists narrowing. Ordinary checking may accept it. No requireNonNull,
universal fences, null-to-text conversion or new assertion/exception policy.

Admit one positive exists condition in if/while, both `exists name` and
`exists name = expression`. Evaluate an if initializer once and a while
initializer once per test, including the final null test; bind its snapshot,
never reinvoke. Use declaration identity for present, synthetic else and
frontend GuardedVariable post-guard bindings. Unchecked local copies retain
unchecked state; narrowing clears it. A null view may be Nothing + unchecked
or a separate Null declaration. Admit these only through their originating
condition and identities, never arbitrary Nothing or spelling lookup. Captures
of mutable sources retain their snapshot after reassignment.

Represent nullable text with Java String references/null, no runtime artifact.
Preserve empty/control/supplementary Unicode text exactly; left-to-right single
evaluation and abrupt completion. Runtime exceptions, errors, linkage and static
initialization failures propagate normally. Java bodies own null arguments.

Excluded: annotation interpretation, implicit fences, general null print/equality,
optional Integer/Boolean, explicit Null/Nothing declarations, inferred standalone
null locals, negated/multiple narrowing, assert/is/nonempty/default/conditional
expressions, safe navigation, ranges/general iteration/break/continue,
constructors/instances/broader JDK/collections, reusable binaries/stable ABI,
named modules/JPMS. Preserve JDK 25, explicit compile and separate runtime roots,
whole-batch admission, names/source maps, javac isolation, rechecks and
nonreplacing publication. No remote discovery, CMR, JBoss, .car or legacy build.

## API and validation

Add STRING to public JavaResultKind; Java clients with exhaustive enum switches
must rebuild/update them. Preserve JavaStaticTarget descriptor invariants and
all high-level APIs/options/CLI syntax. IR distinguishes non-null text,
possibly-null text and null, and identity-bound captured exists conditions.
Audit local/assignment/source argument/result/Java argument/print/template/
operator boundaries. Keep original syntax admission before semantics and whole
typed-batch admission before emission; neighboring syntax remains excluded.
Emit ordinary Java temporaries/null tests; while evaluates, exits on null,
binds present value, then executes body. Every type reference remains registered.

Acceptance includes real/fresh model probes; annotation-result controls;
source-only nullable transport; Java present/absent and repeated-read execution;
all consumption fences; synthetic null/post-guard identities and mutable
snapshots; text fidelity/order/failures; copied-distribution directory/JAR CLI
checks; full clean offline regression and existing isolation/publication tests.
Record exact observed commands/counts, not historical targets. Implementation
validation does not close M6; independent review is separate.

## Implementation record

The existing semantic pipeline and compiler lifecycle were traced before changes:
CeylonTypechecker installs fresh Java models before declarations/imports and
validates resolved targets afterward; SemanticPipeline retains the imported
phase ordering. PreparedJavaDependencies already records raw visible/invisible,
parameter and type-use annotation presence, and package-info across explicit
roots; the reader now applies that same gate to result-bearing signatures.
JavaBindings retains identity maps and JavaStaticTarget still derives the exact
descriptor vector. No new loader, cache, runtime or dependency policy was added.

JavaSymbolReader recognizes String results through the same actual java.base
String symbol check as parameters. JavaInterop clones the result type and marks
the invocation's method unchecked. Initial backend execution was explicitly
rejected while those models were inspected; no unchecked result was passed
through the former non-null execution path.

ScalarLowering now records runtime carrier/null state per declaration separately
from nominal frontend type, admits exact optional text, and validates every
consumption boundary. Capture records connect admitted condition identities to
present/else/post-guard views. Present views must also have genuine non-null
String models; synthetic null views are admitted only via the captured condition.
JavaEmitter emits one String temporary and a null test; while uses an internal
exit test before its body. Every physical type reference still uses canonical
registration and source maps remain attached to emitted statements.

CeylonJvmCompiler, GeneratedJavaFileManager, OutputPublication and CLI APIs/options
are unchanged. Original syntax still gates semantic execution; negated/multiple
conditions are rejected there, and all supplied typed declarations are admitted
before emission. No imported sources changed; IMPORTS remains unchanged.
README/example commands were executed before adding implemented usage.

Model probes, focused tests and copied-distribution experiments are recorded in
[006 evidence](experiments/006-nullable-text/README.md). Final clean/regression
counts and commands are recorded in PLAN's M6 section; independent review and
milestone closure remain pending.
