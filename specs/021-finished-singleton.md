# M21 — original Finished and stateless source singletons

**Closed after independent review, 2026-11-16.**
[Closure record](../docs/history/milestone-21-finished-singleton.md#2026-11-16-milestone-closure).
Accepted for implementation on 2026-11-16. Baseline `7571332` (closed, independently reviewed M20).
[Investigation and candidate comparison](../docs/history/milestone-21-finished-singleton.md)
· [Implementor handoff](021-finished-singleton-implementation-handoff.md)

## Outcome

Execute the complete unchanged `Finished.ceylon`: its empty abstract enumerated
class, its genuine singleton object, and its original `string` refinement.
Use the same bounded source-object machinery for user declarations. This gains
**one original executable getter body and one complete unchanged file**: totals
are five bodies and five files within admitted domains. Empty class
initializers are not counted as additional algorithm bodies. This establishes
the real termination value; it does not implement Iterator or a stream algorithm.

~~~ceylon
Finished end() => finished;
Finished other() => finished;
shared void run() {
    print(end().string);
    print(end() === other());
    print(identical(end(), other()));
}
~~~

Required stdout: `finished\ntrue\ntrue\n`, exit 0, empty stderr, from both a class
directory and an executable JAR. At the planning baseline, the exact caller
typechecked but compilation rejected `Finished` and the property read. Execution
and independent verification are now recorded in the linked closure evidence.

## Bounded language support

1. Admit top-level, non-generic, abstract classes with a required empty initializer,
   an empty body, implicit Basic ancestry, and a nonempty `of` list consisting
   entirely of named top-level singleton objects from the same checked batch.
   Each case must directly extend that base. Admit one explicit superclass edge,
   not arbitrary class inheritance. Multiple singleton cases use the same rule;
   named class cases, constructor cases, intermediate bases and type-case unions
   remain outside it. Keep the frontend's exhaustiveness/subtype validation.
2. Admit the corresponding top-level `object` declarations, with empty super
   arguments, no satisfied interfaces, no eager fields, initializer statements,
   nested declarations or mutable state. Permit already supported non-generic
   member functions and non-null computed scalar getters. Their evaluation may
   have ordinary supported effects when called; construction itself is empty.
   Local/member/anonymous-expression objects and general top-level initialization
   are separate work. This shape excludes recursive/effectful initialization
   without changing its language semantics.
3. Preserve distinct checked identities for the object value and its anonymous
   final class. Reads obtain the same instance; they are never construction sites.
   Support direct/aliased reads, inferred and explicitly typed locals, parameters,
   results, and the existing source-reference storage/callable/generic transport
   forms under their existing rules. Add the admitted superclass edge to checked
   upcasts. A new singleton is an admitted source instance for M20 `===` and
   Identifiable forwarding. Do not admit arbitrary Identifiable values or runtime
   objects because their physical representation happens to be a JVM reference.
4. Lower the original checked shortcut refinement `string => "finished"` as a
   computed getter. Reuse the frontend's `SpecifierStatement.getRefinement()`,
   synthesized declaration and refined declaration. Support this `Object.string`
   refinement both in shortcut and explicit `shared actual String string => ...`
   forms, in these objects and in already admitted concrete source classes.
   Other shortcut-refinement families are not part of M21.
5. Permit explicit `.string` navigation on an admitted concrete reference with a
   checked implementation, and on an admitted enumerated base only when every
   case supplies that implementation. Resolve through the actual Object.string
   declaration/refinement family and the receiver's admitted hierarchy. Inferred
   locals are significant: their type is the base, not the anonymous object type.
   Emit ordinary virtual getter dispatch. Do not call Java `toString`, substitute
   the result by library name, or import Object's default className/hash body.
   Print and templates still accept the existing scalar types only; callers can
   explicitly read `.string` and then print/interpolate the resulting String.

The broader public library API and all original sources stay intact. These are
temporary execution boundaries, not revised Ceylon declarations.

## Accepted representation and ownership

Continue application-private source linking. Emit a private abstract JVM base,
a private final class for each singleton, and a separate lazy holder/accessor
for each value. Java class initialization can provide synchronized first access
and publication for these empty initializers. There is one instance per emitted
application and defining class loader, shared by all callers/aliases in it.
Do not allocate one per source file, call site or compiler invocation inside a
single generated program. Constructor access must remain private to generation.

The original language ties top-level reference lifetime to module loading and
specifies InitializationError for recursive initialization. This proposal keeps
the existing standalone-application boundary and admits no initializer that can
recurse. It does not define separately compiled applications' shared module
identity, general initialization failure/retry behavior, or a permanent ABI.
Those decisions must precede effectful singleton initialization or reusable
library linking. Lazy holders must still be tested for concurrent first access
in one loader, without making a new public Ceylon runtime API.

For `.string`, a private abstract dispatch slot on an admitted empty base is
acceptable when all its cases supply an original/user implementation. It is a
representation of the inherited Ceylon slot, not a new library declaration or
fallback body. Resolve symbols before emission and keep frontend objects out of
the IR/emitter. Existing concrete classes stay final; arbitrary inheritance is
not an incidental consequence of this change.

## Whole-file trust and original bytes

Pin `language/src/ceylon/language/Finished.ceylon` at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`:

- 885 bytes; SHA-256
  `23aeb048eb7e58296ef9a49cd8f81966a363ef0d7aa0946ea6824440e1acc68e`.
- The existing bootstrap resource and staged JAR match the original Git blob
  and checkout byte-for-byte. Preserve its license/header, documentation,
  annotations, API, class/object relation and line-21 implementation.
- Bind both top-level declarations, the object's anonymous class, case relation,
  supertype and synthesized getter/refined Object.string identity to each fresh
  checked invocation, on ordinary and prepared routes. The current sole-method
  handle cannot represent this unit. Add a narrow typed capability for the whole
  singleton unit; do not globally weaken existing function verification.
- Resolved uses or named imports of either Finished or finished select the whole
  unit, including aliases and types used in signatures/generic actuals. This is
  not permission to select individual siblings from arbitrary files. No use
  emits no Finished implementation. User homonyms remain ordinary user code.
- Accept docs, `shared`, `abstract`, `tagged("Streams")`, and the checked
  `see(interface Iterator)` at their verified owners only. Iterator is a
  descriptive/typechecking dependency here, not an executable one. Annotation
  permission does not enable reflection or admit user metamodel expressions.

Basic/Identifiable provide semantic ancestry; the line-21 getter evaluates a
String literal. Neither inherited equals/hash nor Object's default string body
is invoked. Require located rejection if a caller tries to execute those missing
operations. No native library import, new dependency, runtime JAR, CMR, remote
lookup, JPMS policy or legacy binary compatibility decision is needed.

## Acceptance and boundaries

First run a user counterpart, including a two-case control to prevent a
library-name/one-value implementation:

~~~ceylon
abstract class Signal() of stop | go {}
object stop extends Signal() { string => "stop"; }
object go extends Signal() { shared actual String string => "go"; }
Signal first() => stop;
Signal second() => go;
shared void run() {
    value saved = stop;
    print(saved.string);
    print(second().string);
    print(first() === saved);
    print(first() === second());
    print(identical(first(), saved));
}
~~~

Expected stdout: `stop\ngo\ntrue\nfalse\ntrue\n`. Keep a regular constructed
class with an explicit/shortcut string getter as a refinement control. A class
without a refinement must still reject `.string`; Java object names must not leak.

Additional focused acceptance, combined where it saves compiler invocations:

- A named import alias for finished, separate source callers, repeated reads and
  two independent compilations in one host process. Within each generated program
  all reads agree; frontend models and generated state do not leak between checks.
- A generic `T carry<T>(T x) => x`, existing reference storage, and
  `not<Finished>((Finished x) => x === finished)(finished)` (false). Exercise
  base-typed, inferred and erased/recovered receivers. Existing projection,
  nullability and generic-domain checks still apply.
- An effectful helper returning Finished, used as the receiver of `.string` and
  as both identity arguments. Verify receiver/argument effects once in order;
  unexecuted branches do not access the singleton. Concurrent first access through
  two callers must return one non-null object. Use a Java test harness over the
  generated artifact for concurrency, not new Ceylon thread support.
- Follow generated caller/accessor/getter identities to the real original
  `Finished.ceylon:21` expression and its map entry. Check one owner/instance
  allocation path, the superclass relationship and virtual dispatch with
  generated Java and bytecode. The expected string alone is insufficient proof.
- Preserve semantic failures for direct abstract construction and disjoint direct
  identity. Backend-reject effectful/stateful/nested objects, unsupported base
  forms, unions/narrowing/Iterator, inherited default `.string`, object print and
  templates, value equality/hash and broader Identifiable operations. Unsupported
  supplied declarations reject even when unused or in untaken branches. Require
  located diagnostics before emission and no partial/replacement publication.
- Check missing/changed/swapped pinned parser bytes, alias/homonym/source-label
  impersonation, no-use emission and unrelated metadata rejection. Keep all four
  existing original-function and M20 stringification regressions.

Iterator's `Element|Finished`, narrowing, null-as-data, elements overlapping
Finished, variance and original iterable algorithms remain separate decisions.
`Comparison`, `identity` selection, `noop`, constrained operators, automatic
stringification and general Object/Basic execution remain unapproved extensions.

## Validation and approval

Extend existing reference-object, instance-state, generic-reference,
original-selection/bootstrap and real CLI packaging behavior families. Add no
milestone exclusion matrix, migration flag or predecessor gate. Use focused
feedback while editing. The current verified baseline is **308 tests in
483.207 seconds**, leaving approximately 116.793 seconds under the ceiling;
this is measured headroom, not a forecast of M21's cost.

After implementation, freeze code/build/fixtures and run exactly one timed
`clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`
wrapper invocation. That command already runs the full suite. All participating
tests, real CLI and packaged launches must execute freshly; completion requires
less than 600 seconds. Record actual totals, environment, elapsed time, exit,
coverage changes, preservation/attribution and independence evidence. Do not run
a second full suite merely to validate the same frozen inputs. If necessary
coverage exceeds the budget, leave completion open and report the measured cost.

**Approval recorded, 2026-11-16:** the bounded stateless singleton/empty-enumeration support,
explicit checked string refinements, whole unchanged Finished unit, and private
per-application/per-loader lazy ownership above. This chooses a useful prerequisite
over the smaller identity-only selection step. General initialization, shared
library ownership and Iterator semantics stay unresolved. Implementor API/IR
naming is a routine choice; widening these semantic/ownership boundaries requires
discussion before implementation.
