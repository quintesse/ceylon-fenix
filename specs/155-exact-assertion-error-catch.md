# M155 exact AssertionError catch and throw

An application can construct the original checked
`ceylon.language::AssertionError` with one positional non-null String,
carry it in an immutable local, required function parameter or catch
binding, and explicitly throw that instance. An application
`try` can use one explicit `catch (AssertionError error)`, including
an import alias of the original declaration.
[Investigation and validation](../docs/history/milestone-155-exact-assertion-error-catch.md)

~~~ceylon
import ceylon.language { Failure=AssertionError }

shared void run() {
    value saved = Failure("invalid score");
    try {
        try { throw saved; }
        catch (Failure first) { throw first; }
        finally { print("cleanup"); }
    } catch (Failure last) {
        print(last === saved);
    }
}
~~~

The handler receives the exact instance from either an explicit throw or
an admitted assertion. A throw evaluates its operand once and stops the
rest of the protected block. A rethrow preserves identity. The established
statement order, catch scopes, finalizer semantics and source locations
also apply when nested handlers use the two different admitted types.
During cleanup an explicit throw can target a matching handler within
that cleanup's control scope. The checker retains its warning that this
catch type is outside the Ceylon Exception hierarchy.

Use the pinned runtime AssertionError owner. Embedded and Finished-only
applications stage that owner and its license when needed. The verified
boxed Integer and boxed Comparison runtime JARs already provide it.
The declaration maps to `java.lang.Error` through the existing Ceylon
runtime class. A handler for either concrete failure lets the other
type propagate unchanged.

Cause arguments, throwable members and arbitrary throwable types,
multiple catches, catchless try/finally and source-library exception
APIs remain outside this scope.
