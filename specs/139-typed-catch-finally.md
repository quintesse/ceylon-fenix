# M139 finalizers on typed catches

The approved M138–M140 batch extends the [M136 application try shape](136-typed-catch-and-throw.md)
with an optional `finally` block. It still uses one explicit checked
`ceylon.language::OverflowException` catch, including import aliases.
[Investigation and validation](../docs/history/milestone-139-typed-catch-finally.md)

~~~ceylon
shared void run() {
    value saved = OverflowException("saved");
    try {
        print("before");
        throw saved;
    } catch (OverflowException caught) {
        print(caught === saved);
    } finally { print("cleanup"); }
    print("done");
}
~~~

The application exits 0 with empty stderr and prints `before`, `true`,
`cleanup` and `done` on separate lines.

## Execution and admission

Run cleanup once after protected-block fallthrough or a matched handler,
and once before propagating an unmatched failure or a rethrown instance.
Keep the body, handler and cleanup in their own scopes, and preserve the
source locations of the clause and its statements. A normally completed
cleanup leaves a pending transfer or failure intact. A called cleanup
operation can itself fail, in which case that failure propagates with the
ordinary JVM `finally` semantics. Generate one Java `finally` block and
use the established exception ownership and staging paths.

M139 rejects resources, multiple catches, unsupported catch types,
a missing catch and source-library uses. [M156](156-catchless-try-finally.md)
adds the catchless shape. A source
`return`, `break`, `continue` or explicit `throw` that would leave the
cleanup's control scope is outside this increment. Returns inside a nested
lambda, loop control targeting a loop in the same cleanup, and admitted
throws caught within the same cleanup are supported.

## Verification

Use the typed catch and Java interop test families to check cleanup once
on normal fallthrough, a handled failure, a handler rethrow and an
unmatched Java exception. Check object identity both inside a matching
handler and after propagation. Check the invoked cleanup failure and its
effect ordering, normal nested control, cleanup source mappings, and
located rejection before emission or publication. Retain the M136 tests for
the original no-finally shape. M140 owns the packaged Entry-map capstone.
