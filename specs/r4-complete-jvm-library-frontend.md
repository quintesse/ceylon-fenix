# Complete descriptor-aware JVM language frontend

M222 completes R4.1 at pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The trusted frontend
processes all seven original descriptors and typechecks all 223
declaration units together using the local JDK 25 `java.base`
module. It verifies all 230 Ceylon source streams and 27 Java
counterpart streams. Ordinary application source batches retain
their existing admission rules.

The final five complete JVM units are `StringBuilder.ceylon`,
`StringTokens.ceylon`, `process.ceylon`, `runtime.ceylon` and
`system.ceylon`. The complete source set uses the existing measured
StringBuilder overloads and Java numeric and system members.
`insert(Integer,String)` and `insert(Integer,char[])` use distinct
JDK descriptors. The selected `substring` overloads retain their
JDK declaring owner and arity. Character array evidence refers to
the JDK `[C` signatures.

The Java String copy constructor consumes Ceylon `String` and
produces nominal `java.lang.String`. Its measured `length`,
`codePointAt` and `substring` methods accept the corresponding
Ceylon bridge types. The `substring` result is Ceylon `String`.
Selection stays within the requested signatures.

`process.ceylon` binds the JDK standard stream fields, print and
flush, the exact reader constructors, declared `IOException`,
`System.exit` and the environment and property lookups. The
frontend checks the concrete reader classes against the JDK
`Reader` superclass and projects `IOException` to the existing
language exception hierarchy for catches and causes. The Java line,
property and environment results retain unchecked-null information.

Acceptance checks every unit without errors or warnings. It also
exercises both builder overload families, Java and Ceylon string
types, the reader hierarchy, EOF narrowing and an exception cause.
Incorrect reader, copy-constructor and code-point argument types
produce located diagnostics. The same ordinary application inputs
have matching admission and diagnostics before and after the
trusted check. Mixed-runtime emission, artifact reconciliation and
complete execution replay remain R4.2–R4.4 work.
