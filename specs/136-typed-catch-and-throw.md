# M136 typed catch and explicit throw

The approved application milestone adds an explicit throw and one typed catch.
Its witness uses the existing one-String constructor of
`ceylon.language::OverflowException`. The handler must receive the same
instance, later effects in the protected block must be skipped, and an
unmatched failure must propagate to the caller. The pinned subclass and its
parent passed the two runtime probes in the
[investigation](../docs/history/milestone-136-typed-catch-and-throw.md).

## Application behavior

Accept a plain `try` block followed by one `catch (OverflowException name)`
block. Resolve the catch type and constructor by checked declaration identity,
including an import alias. Construct an instance from exactly one positional
non-null String expression. Allow an immutable local, a required function
parameter and the catch binding to carry the concrete exception. An explicit
`throw expression;` evaluates its admitted exception operand once and throws
that instance. The catch binding is the JVM-delivered object and supports the
existing source identity operator. Effects in the protected block and handler
retain source order. An ordinary fallthrough runs past the handler. A handler
may throw its bound instance again.

```ceylon
Integer fail(OverflowException failure) {
    throw failure;
}
shared void run() {
    value saved = OverflowException("saved");
    try {
        print("before");
        print(fail(saved));
        print("after");
    } catch (OverflowException caught) {
        print(caught === saved);
    }
    print("done");
}
```

Published class-directory and JAR executions must print `before`, `true`
and `done` on separate lines with exit 0 and empty stderr. Calling a throwing
function in the protected block keeps the subsequent print legal Ceylon and
makes its omission observable. The nonvoid helper also exercises the
backend's nonvoid epilogue. A second witness calls a throwing utility from
inside the same catch shape. Let the caller retain the utility's original
failure and check its identity on propagation. A separate marker in the
handler and after the failing call detects execution of either wrong path.

The boundaries are one explicit concrete catch, application compilation and
the one-String constructor. Keep ordinary source diagnostics for resource
lists, multiple catches, finally clauses, inferred or other catch types,
bare throw, and other constructor argument shapes. Source-library exports
and general Throwable members, causes, custom subclasses and foreign
exception matching remain separate. The original library declarations keep
their full signatures.

## Runtime ownership and implementation

The embedded physical closure consists of `ceylon.language.OverflowException`
and its existing `ceylon.language.Exception` superclass, which extends
`java.lang.RuntimeException`. The generated application must use its
verified local boxed Integer runtime's definitions when that JAR supplies
them. The earlier Finished-only runtime lacks both owners and uses the
embedded closure. Preserve the established collision checks and language
license for embedded sources. An exception-only application must not acquire
the Byte, Integer or Float numeric implementations through this feature.
An application that already uses a numeric operation keeps its established
numerical dependencies. This milestone executes zero new unchanged original
library bodies.

Extend the existing syntax visitor and checked statement lowering in
`ScalarLowering`. Admit the four grammar nodes `TryCatchStatement`,
`TryClause`, `CatchClause` and `CatchVariable` through a structural check.
Lower each branch as a block with a fresh declaration-based catch binding.
Keep the verified Integral assertion and other original-library throw sites
working. Use a concrete JVM exception carrier with the existing identity
emission. Record the JVM type reference for constructor, catch and type
positions so isolated javac, collision checks and staging see it. Emit a JVM
typed catch with the regular source maps for both blocks. Ensure that an
explicit terminal throw compiles in a nonvoid function with the emitter's
synthetic epilogue.

In `CeylonJvmCompiler`, separate direct exception demand from demand for
the existing native number set when selecting from
`NativeNumbers.embeddedOwners(runtime)`. Include the subclass's actual
parent and subtract runtime-owned classes before local staging. Use the
existing pins and staged license. The public runtime signatures, byte
fingerprints and CLI options need no changes.

## Verification

Extend the established JVM and packaged CLI behavior families. Exercise the
same Ceylon source in embedded and boxed-linked applications. Inspect actual
class ownership, match source-map locations for the throw and catch, and
check output and failure identity. Probe ordinary fallthrough, rethrow of the
catch binding and the published output of an independently named source.
Exercise representative fences before javac and require no published output
on rejection. Run the applicable integrated completion command once on
frozen code, build and fixture inputs and record its measured evidence.
