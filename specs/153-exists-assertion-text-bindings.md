# M153 exists assertion text bindings

An application executable block can assert one positive `exists`
condition whose input has checked type `String?` and whose binding has
checked type `String`. Both an explicit binding and the checker's
implicit narrowing of an existing immutable name are supported.
[Investigation and validation](../docs/history/milestone-153-exists-assertion-text-bindings.md)

~~~ceylon
String? readLabel(Boolean present) {
    print("read");
    return present then "label" else null;
}
shared void run() {
    "need a label"
    assert (exists label = readLabel(true));
    value deferred = () => label;
    print(deferred());
}
~~~

The input runs once. Its present value supplies the immutable local
binding in the following statements and in admitted closure captures.
An explicit binding snapshots the value even when the source
variable is subsequently reassigned. If the input is null, the
genuine `ceylon.language.AssertionError` uses the
[M152](152-ordered-scalar-boolean-assertions.md) description and
source-text format and stops later work.

M153 supports one condition. [M154](154-ordered-mixed-assertion-conditions.md)
extends this form to ordered mixed conditions. Negated and unrelated
assertion shapes receive located diagnostics. Direct class-body
assertion fields and cross-member bindings remain outside this
local-binding scope.
