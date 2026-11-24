# M150 linked Comparison runtime

An application can pass the [M149 boxed Comparison JAR](149-standalone-comparison-runtime.md)
to the existing `--language-runtime` option or provide its path in
`JvmCompileOptions`. The compiler recognizes the complete reviewed
inventory and verifies the size and SHA-256 of each file entry,
including source provenance, entry inventory, omission record,
public owners and private holders. Repacking with different ZIP
order or timestamps preserves eligibility.
[Investigation and validation](../docs/history/milestone-150-linked-comparison-runtime.md)

The original checked Comparison base and case declarations use the
JAR's four owners. This shares case identity across singleton reads,
aliased imports, admitted numeric comparisons, original comparison
and ordering functions, reversal, sorting and the switch forms of
[M147](147-exhaustive-singleton-switch-statements.md) and
[M148](148-exhaustive-singleton-switch-expressions.md).
The compiler uses the existing standalone `get_()`, `getString()`
and `getReversed()` bindings. The JAR supplies the Comparison
classes at execution. Application classes and JARs carry their
own user declarations and the existing generated support.

Independently compiled applications that delegate to the same
runtime-defining loader share its case instances. A separate runtime
loader owns its own instances. Embedded applications and applications
using the minimal or boxed Integer runtime retain their private
Comparison owners.

Modified, missing, unexpected or duplicate entries and runtime-owned
dependency collisions fail before publication. Existing input and
output policies apply. M151 covers the Comparison extension for
`className`.
