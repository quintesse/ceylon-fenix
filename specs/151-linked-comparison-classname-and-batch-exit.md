# M151 linked Comparison className and batch exit

With the verified [boxed Comparison runtime](150-linked-comparison-runtime.md),
one positional `className` argument may have the exact checked type
of the original Comparison base or one of its cases. The call passes
the existing reference to the original Java
`ceylon.language.className_.className(Object)`.
For example, `className(smaller.reversed)` returns
`ceylon.language.larger_`.
[Implementation and validation](../docs/history/milestone-151-linked-comparison-classname-and-batch-exit.md)

| Checked input | JVM representation | Defining owner | Conversion for `className` |
| --- | --- | --- | --- |
| Original non-null Comparison, including an alias of the base type | `ceylon.language.Comparison` reference | Boxed Comparison runtime loader | Widen the same instance to Java Object |
| Original non-null singleton case type | `equal_`, `smaller_` or `larger_` reference | Boxed Comparison runtime loader | Widen the same instance to Java Object |
| Original Comparison in embedded, minimal or boxed Integer modes | Private generated base and case references | Application loader | Located rejection |
| Original Finished base or sentinel with an explicit runtime | `ceylon.language.Finished` reference or its case view | Runtime loader | Widen the same instance to Java Object |
| Checked non-null Integer with a boxed runtime | JVM `long` | Primitive value with a runtime-owned bridge | Call `Integer.instance(long)` and pass the result |
| Checked Null with an explicit runtime | Java null | No class owner | Pass null |
| Nullable Comparison, unrelated source or Java references | Outside the admitted checked types | Depends on the value | Located rejection |

The linked operations feeding this boundary share the following carriers.

| Operation | Checked type | Representation and conversion |
| --- | --- | --- |
| Singleton read or imported case alias | Exact original case | Call that runtime case's `get_()` |
| Admitted native Integer or Float comparison | Original Comparison | Give the native comparison operation the three runtime case references |
| Original comparison function or `reversed` property | Original Comparison | Preserve the comparison result reference across the call or return it from `getReversed()` |
| Switch selector and implicit case view | Exact checked base and selected case | Snapshot the reference once, compare by identity and cast the matched reference to its checked case view inside the arm |

The [portable program](../cli/src/test/resources/programs/comparison/run.ceylon)
uses an imported case alias, switch statements and expressions,
identity and reversal, and a numeric selector with a visible
effect. Its selected failing arm prevents later argument evaluation
and function entry. The portable oracle runs with embedded
Comparison and with both earlier runtime JARs. The
[linked entry](../cli/src/test/resources/programs/comparison/linked-batch-exit.ceylon)
adds the `className` calls, including an effectful operand. Its
combined oracle runs from application classes, a plain application
JAR on a classpath with the runtime, and an executable JAR whose
manifest names the runtime. All three linked launches use
`--limit-modules java.base`.

The generated application source map locates the new calls in
the application source. The standalone runtime retains the original
Comparison source digest and owns all four classes in linked mode.
Rejected calls publish no application output. The broader reference
conversion audit and additional R3 and R4 capabilities stay open.
