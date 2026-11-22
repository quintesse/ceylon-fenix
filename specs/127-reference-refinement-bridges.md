# M127 ordinary reference refinement bridges

The user approved [milestone A](r2-closure-roadmap.md#a-ordinary-reference-refinement-bridges)
on 2026-11-22 as the first increment of the R2 batch. The baseline is closed
M126 at `b1e3d2e2e68f43e2d0196b60dff62b8299a11ba5`. Closure requires the fresh
offline suite within 600 seconds and independent review.

## Checked contract

For a source-defined method, the actual input types must equal the inherited
input types after owner substitution. An ordinary erased owner parameter may
then receive a checked concrete source reference at the implementation boundary.
The declared result of a method or read-only property may be a narrower
admitted source reference if the checked type is a subtype of the applied
inherited result and the JVM reference hierarchy can represent that refinement.
Existing exact-signature refinements and established protocol adaptations remain
supported. Carrier changes outside these rules still receive located diagnostics
during full-batch admission.

Direct calls and already supported closed bound method values use the declaration
chosen by the checker. A single-parent interface default dispatches to the same
actual method on the original receiver. Calls preserve receiver-before-argument
evaluation, once-only effects and returned identity. A failing actual stops
subsequent effects.

In application output, the erased root method accepts Object. The implementation
uses one checked cast in its entry to recover the source input before the body.
The implementation's reference result lets javac supply the erased result
forwarder when needed. A getter uses the same result refinement without an input
cast. The source map records the actual parameter and bodies and the inherited
default expression. Bindings follow declaration identity across source packages.

## Acceptance

- Run the cross-package `Port<I,O>`, `Forward<I,O>`, `Channel`, `Label` and
  `Named` witness. Exercise the direct concrete method and getter, both inherited
  views, closed direct and inherited method values, and independent same-named
  declarations. Exercise a narrower result on an ordinary non-erased interface
  method and getter too.
- Verify the ordered stdout, method and getter identity through the erased
  interface, and that an actual throwing after its visible effect aborts the
  continuation. Inspect the root and actual descriptors, each result bridge's
  flags and forwarding target, the one input cast, and the source-map origins.
- Require a semantic diagnostic for a wrong actual input and an unsupported
  diagnostic for an unused semantically legal input conversion beyond the
  admitted carrier pair. Both must leave the requested output absent.

This is an application-layout increment. Ordinary user contravariance and
generic methods on generic owners are M128 and M129. Superclass construction,
effectful global initialization and library-mode comparison remain open under R2.
