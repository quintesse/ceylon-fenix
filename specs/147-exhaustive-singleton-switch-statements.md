# M147 exhaustive singleton switch statements

An application can use a switch statement whose selector has the exact
checked base type of an already supported source enumeration or the
original `ceylon.language::Comparison`. Each arm names one declared
singleton of that base. The names may be imported aliases or
package-qualified references. The arms must cover every declared case
exactly once.
[Investigation and validation](../docs/history/milestone-147-exhaustive-singleton-switch-statements.md)

~~~ceylon
import ceylon.language { low = smaller }

Comparison read(Comparison c) { print("read"); return c; }
void classify(Comparison c) {
    switch (read(c))
    case (low) { print("down"); }
    case (equal) { print("same"); }
    case (larger) { print("up"); }
}
~~~

Calling `classify` with `low`, `equal` and `larger` prints `read` before
`down`, `same` and `up`, respectively. The selector evaluates once. The
chosen arm is determined by singleton identity. The arm runs in its own
scope, including any implicit narrowing of the original selector name.
Return, break and continue keep their ordinary source targets.

The checker diagnoses a missing or duplicate case in this form. Switch
expressions, explicit selector bindings, grouped or overlapping cases,
type and pattern cases, else arms and union selectors are outside this
milestone. Unsupported statements receive a source diagnostic before
publishing output.
