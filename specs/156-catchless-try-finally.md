# M156 catchless try/finally

An application can execute a plain `try` block followed by a `finally`
block. The protected block and cleanup have independent lexical scopes.
[Investigation and validation](../docs/history/milestone-156-catchless-try-finally.md)

~~~ceylon
Integer score() {
    try {
        print("read");
        return 7;
    } finally {
        print("cleanup");
    }
}
shared void run() { print(score()); }
~~~

Run cleanup once when the protected block completes normally, returns,
breaks or continues an enclosing loop, or fails. A normally completed
cleanup leaves the pending result, transfer or failure intact. Nested
finalizers run from the innermost protected block outward. A failure
raised by an operation called during cleanup replaces a pending transfer
or failure and preserves the replacement's identity.

The compiler emits the ordinary JVM `try/finally` shape and maps the
cleanup back to its source. Existing single typed catches and their
optional finalizers retain the established behavior. The
[M139](139-typed-catch-finally.md) rules governing explicit control
directives within cleanup still apply. Resources, multiple catches and
the general Throwable hierarchy remain outside this scope.
