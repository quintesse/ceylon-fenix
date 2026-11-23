# M130 ordinary superclass construction and dispatch

Closed on 2026-11-23 after independent review round 2. All 580 tests ran
freshly and passed in 610.7852431 seconds.
[Review and closure](../docs/history/milestone-130-ordinary-superclass-construction.md#2026-11-23-independent-review-round-2-and-closure)

The first concrete edge in [R2-D](r2-closure-roadmap.md#later-milestones-and-dependencies)
starts from closed M129 at `d0d420bf9936b6b082a920399cb812ebff9c5f5b`.
The user authorized this bounded increment through independent review and
local closure. Application compilation and the staged CLI accept an ordinary
nongeneric concrete source class extending an ordinary nongeneric concrete
source parent, including a parent that implements a source interface. Both
classes use their usual single required positional parameter list. The parent
may be constructed directly. Zero or more listed superclass arguments use the
parent's checked parameter declarations and the existing expression and
constructor boundaries.

## Construction and dispatch

1. Evaluate the child's call-site arguments once, left to right. Within the
   child constructor, evaluate the listed superclass arguments once, left to
   right. References to incoming child parameters, including shared parameters,
   use their incoming bindings in this phase. Conditional arguments evaluate
   only the selected branch. An argument may call admitted code on a parameter.
2. Invoke the actual parent constructor on the same instance. The parent owns
   its parameter storage, eager state and ordered initializer statements.
   After normal parent return, store the child parameters and run its own eager
   state and initializer statements in source order. An exception during a
   superclass argument, parent initialization or child initialization propagates
   to the caller. No remaining effects in the failed stage or a later stage run.
   A caller receives an instance only on normal completion.
3. A child may refine an ordinary parent's shared default method and computed
   getter using the checked refinement identities. Callers through the parent
   and its interface reach the child's actual bodies. The child may read
   inherited shared state through the parent's accessor. Two constructions have
   distinct identities and retain their own parent and child state.

Use the existing frontend's definite-initialization, access and self-escape
checks across the entire batch. Preserve located rejection of unsupported
source before emission and the existing all-or-nothing output publication.
Generic and abstract superclass edges, explicit `super.member` expressions,
named or defaulted constructor forms and more elaborate hierarchy shapes are
outside the closing witness. First-access values and objects (E–F) and
library-mode declaration/linkage proof (G) remain open. No original
`ceylon.language` changes are required.

## Implementation handoff

- In `ScalarLowering`, register checked ordinary parent identities in the
  invocation-local graph before lowering any body. Reuse source ancestry,
  member roots, applied signatures, reference upcasts and stored getters.
  Admit class `default` on the supported methods and computed getters.
  Keep ordinary and enumerated-case admission distinct.
- Lower the extends invocation with the existing listed-argument and type
  boundary machinery. Its checked primary is `Tree.ExtendedTypeExpression`;
  it shares `getTarget()` with ordinary calls on `Tree.MemberOrTypeExpression`.
  The current constructor argument checker casts to the narrower
  `StaticMemberOrTypeExpression`. Scope incoming-binding lookup to super
  evaluation and key it by declaration identity. Normal parameter reads in
  members use the existing instance storage.
- Replace the optional String literal in `ScalarIr.ObjectType` with ordered,
  typed superclass arguments. Make singleton ownership independent of the
  superclass. Preserve the explicit ownership of synthetic library objects as
  well as the checked empty/literal arguments of existing enumerated cases.
- Run superclass operands through `ExpressionRegions` as one ordered list. A
  later operand with statement preludes must preserve an earlier operand's
  value and effects. JDK 25 permits local computations before the explicit
  constructor invocation. Emit them without reading or escaping the child
  receiver, then invoke the parent and emit the existing child initializer.
  Preserve source locations for argument effects and both source initializers.
- In `JavaEmitter`, allow real parent classes to be extended and emit their
  constructor calls and refinable slots. Base the holder/accessor emission and
  `CeylonJvmCompiler`'s binary collision reservation on the same ownership
  fact. Ordinary children reserve only the names they actually emit. Keep
  existing protection for real singleton holders.

## Acceptance and validation

- Extend the existing object/state family. Use a parent with two stored
  references implementing a small interface and a child with independent
  retained state. A source-only staged JDK 25 probe accepted
  `extends Base(mark("left",incoming), if (pick) then mark("right",extra) else mark("untaken",incoming))`
  with a private `incoming`, shared `extra`, parent `shared actual default`
  members and child `shared actual` refinements. Execute a witness of this
  shape. Assert exact order of call-site, left/right, parent and child effects
  and caller continuation. Check distinct child identities, retained reference
  identities and both refinements from both static views. Include a direct
  parent observation so a missing override would be distinguishable. Run the
  positive fixture through the staged CLI and isolated generated program.
- In the same compiled program where practical, trigger failures in a
  superclass argument, a parent initializer and a child initializer. Assert
  the propagated cause and exact effect prefix for each, including absence of
  the next argument, later initializer statements and caller publication as
  applicable. A Java observer may invoke independently failing attempts from
  one class loader. General Ceylon exception syntax is unnecessary.
- Exercise the previously rejected ordinary empty-argument edge as a valid
  case. Update the stale blanket inheritance refusal. Preserve the existing
  forward-state and self-escape semantic tests, and verify a located
  pre-initialization misuse in the extends context. Existing Finished and
  Comparison witnesses continue to prove identity, enumeration state and
  literal/empty superclass admission. Check class/holder ownership using the
  existing binary collision and generated-output family, including a dependency
  named like an ordinary child's hypothetical holder.
- Run affected cases while editing. Freeze implementation inputs, time the
  [single offline suite](../docs/usage/development-feedback.md) to wrapper exit,
  record totals and elapsed time, and obtain independent review before local
  closure. Completion requires less than 630 seconds. M129 took 591.61 seconds.
  Reuse compatible fixtures,
  a single compilation for failure observations and existing singleton
  regressions. Leave the milestone open if required coverage exceeds the budget.
