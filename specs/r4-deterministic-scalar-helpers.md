# M202 deterministic private scalar helper names

Compiling the unchanged scalar witness in fresh processes with the same
ordered sources, runtime and JDK must produce the same named class files
and bytes in working and isolated checkouts. Both ordinary and registered
launches must reproduce the 41-line oracle. [Approved scope](r4-float-witness-next-batch.md#m202--stabilize-scalar-helper-numbering) ·
[Investigation and isolated probe](../docs/history/milestone-202-deterministic-scalar-helpers.md)

## Compiler change

The three affected helpers correspond to the refined roots for
Iterable.collect, Iterable.map and Iterable.reduce. The generic-member
initialization pass in `ScalarLowering.lower` currently allocates names by
walking an identity-backed set. Order the **first allocation for a distinct
refined generic root** deterministically. Preserve declaration identity and
refinement sharing for method type variables. A root and its overrides use
the same binding; distinct roots with the same spelling keep distinct
bindings.

A stable walk of checked declarations, or an explicit order of root owners
and their declarations, can provide this order. The probe used the refined
root's qualified name and the declaration's position by identity in the
owner's member list. Resolve ties without filesystem locations, object
hashes or JVM iteration order. Keep input source order, executable
statement order, overload resolution, evaluation order and source mappings.
No particular numeric suffix constitutes a public calling convention.

## Acceptance and timing

- Compile the unchanged `cli/src/test/resources/programs/language-slice/boxed.ceylon`
  in independent fresh compiler processes, including relocated output
  and a source-only isolated checkout with the same provisioned inputs.
  Use the same logical source name when comparing the location maps.
  Compare the complete named class inventory and SHA-256 of every class
  in both directions, generated source and full disassembly with descriptors,
  instructions and line numbers.
- Run the unchanged 41-line oracle against the verified runtime through
  ordinary and registered launch under full verification and `java.base`.
  Retain the existing generic-root/refinement, overload identity, operand
  evaluation and source-location coverage. Use the existing emission and
  replay behavior families. Keep separate compilation where it measures
  cross-process determinism.
- Confirm that the runtime reproduces. Capture any residual class
  difference separately and diagnose it before broadening this compiler
  change. JAR container timestamps and stable input ordering across
  deliberately reordered source sets are outside this contract.
- On frozen production inputs run the clean offline completion command
  and compare wrapper, affected cases and critical path with M201
  (532.834938 seconds) and batch-start M197 (524.359 seconds). Record the
  coverage and timing analysis before independent review.
  [Development feedback](../docs/usage/development-feedback.md)
