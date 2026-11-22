# M129 method type parameters on generic source owners

## 2026-11-22 implementation

The [approved contract](../../specs/129-generic-owner-methods.md) follows
[M128 closure](milestone-128-reference-variance.md#2026-11-22-independent-review-round-1-and-closure).
The bounded ordinary generic-owner family admits value inputs of owner or
method parameters and source reference types, and a result of the method
parameter. Method actuals require closed source reference types. The dispatch
family also covers a nongeneric actual that fixes its generic parent's owner
argument. Existing nongeneric-owner methods and verified stream projection
rules keep their prior admission paths.

Lowering uses the checker's typed applied parameter references and follows the
existing refinement identities. The owner parameter keeps its existing erased
carrier and the method parameter has its own variable kind, shared between the
root and alpha-renamed actual. The fixed actual recovers its source reference
input from the erased root slot. Direct calls, inherited default calls and
retained calls use the same erased descriptors. The root method parameter and
the concrete generic owner's owner parameter deliberately share the spelling
`U` in the fixture. The alpha-renamed actual introduces its own `X`.

The four-package fixture checks explicit and inferred calls with different
reference types, result identity, fixed input recovery, and once-only receiver
capture before later argument evaluation. The classfile proof checks one
erased method per declaring owner and virtual default forwarding. Located
rejections cover a bad alpha-renamed refinement, scalar method actuals,
symbolic forwarding and a constrained method. No original language-library
source changed.

## 2026-11-22 focused and staged validation

The first classfile assertion selected the generated control-flow helper
before reaching the actual interface invocation. The corrected assertion
selects the virtual method by the checked dispatch binding and verifies
its opcode and descriptor.

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.genericOwnerMethods*' --tests '*GenericReferenceCompilerTest.reference*' --tests '*GenericCallableCompilerTest' --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' :cli:prepareCompiler --offline --console=plain --max-workers=2
$sourceRoot = 'jvm/src/test/resources/programs/generic-owner-methods'
$inputs = Get-ChildItem -LiteralPath $sourceRoot -Filter '*.ceylon' -File -Recurse | Sort-Object FullName | ForEach-Object FullName
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $sourceRoot --out build/m129/cli-final --entry app::run $inputs
java --limit-modules java.base -cp build/m129/cli-final/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The corrected focused run exited 0 in 43 seconds of Gradle-reported time.
All 22 cases passed, including the existing generic Callable family, M127
and M128 witnesses and the original method projection scenario. The staged
CLI and isolated application both exited 0 and matched all 21 stdout lines.
The receiver marker appears once, before the retained-call marker and
subsequent argument and actual-body effects. Logs are in `build/m129/`.

## 2026-11-22 frozen candidate

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, the [fresh offline completion command](development-feedback.md#2026-11-22-m129-method-type-parameters-on-generic-source-owners)
exited 0. The wrapper took 591.6140573 seconds, and all 579 tests passed.
Two JVM cases extend the integrated generic reference family. All earlier
test identifiers remain, including the generic projection regression.

The 573 frozen inputs match SHA-256
`0c26bcc28a63ffea919bca577595c42a6f5fb6a3a42434fee790e59f70e5bc29` before
and after the run. Timing, task output, copied XML and input and test deltas
are in `build/m129/`. Independent review is pending.

## 2026-11-22 independent review round 1 and closure

Independent round 1 **approved** the frozen candidate with no findings. The
reviewer reconciled all 573 input paths and hashes and the 579 fresh results.
A separate eight-line staged application used a standalone generic class
with no inherited method family, closed `Box` applications as owner and
method arguments, an inferred method actual and a retained
`take<Box<Token>>` call. It preserved the receiver's once-only effect and
the exact box identity. A nested symbolic method type passed semantic
checking and received located backend rejection, with no output publication.
The reviewer preserved the probe and outputs under `build/m129/round1-review/`.

The user authorized one local commit per completed milestone in the first R2
batch. M129 is closed within spec 129. This closes A–C, including
[M127 refinements](milestone-127-reference-refinement-bridges.md#2026-11-22-independent-review-round-2-and-closure)
and [M128 variance](milestone-128-reference-variance.md#2026-11-22-independent-review-round-1-and-closure).

## 2026-11-22 R2 batch reassessment

The batch runs an ordinary source interface bridge with a concrete input and
narrower result, covariant and contravariant source views, and generic owner
and method substitutions in one required list. It verifies cross-package
identity, default and retained dispatch and physical application slots.
These proofs cover the source-application dispatch increments of R2(a) and
R2(b). No original language-library files changed.

R2 remains open. The next proposed checkpoint is one ordinary concrete parent
and child. Use an effectful superclass argument derived from the constructor
input, a parent initializer, a child initializer and a virtual read through a
parent or interface view. The argument and both initializers must execute in
order. Failed argument, parent or child evaluation must stop later effects.
The first implementation must distinguish ordinary superclass metadata from
singleton ownership, replace the single literal super-argument assumption for
the ordinary edge, and make superclass/holder emission and collision checks
follow those distinctions. Generic and abstract edges remain a subsequent
proof in D if needed.

E and F still need first-access values and objects, remembered failure and
cycle behavior, and defining-loader ownership. G still needs a separately
executable library-mode declaration and bridge fixture, a pinned structural
comparison and a consumer run from its artifact. The application bridge
witnesses supply evidence for lowering behavior. Library declaration layout
and artifact linking need their own proof. The final batch suite leaves
8.39 seconds of timing headroom. D–G remain proposals for the next approval.
