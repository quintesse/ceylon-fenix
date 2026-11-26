# R4.1 descriptor-aware JVM frontend

M220 adds the trusted `VerifiedLanguageSourceSet.check(Path)` entry point
for the pinned `ceylon.language/1.3.4-SNAPSHOT` source revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The supplied directory
contains the original `language/src` and `language/runtime` paths.
The frontend reads the exact inventory and verifies every selected byte
stream before analysis. Additional files in the caller's source export
have no role in the selection. Missing or changed input fails with the
pinned path.

The seven original descriptors establish the module coordinates, six
package identities and visibility, and the JVM-only `java.base "7"` import.
The installed JDK system module at `jrt:/java.base` provides the Java symbols.
The historical version string remains on the import model. Module descriptor
coordinates require no network or legacy repository. The `ceylon.language.impl`
package is private, and the other five packages are shared.

The JVM semantic pass checks 223 whole Ceylon units. Within a unit, the
declaration inventory identifies common declarations, native headers,
explicit JVM declarations and declarations in excluded backend subtrees.
It records active JVM bodies paired with their headers when one exists.
Header members with a default implementation such as `operatingSystem.name`
remain selected when the JVM branch inherits them. An explicit JVM
implementation replaces a matching default such as `operatingSystem.version`.
A JVM-only member such as `NativeMap.m` has no header requirement.
For a selected JVM alternate, the native header supplies only the default
body statements chosen by the JVM merge. Replaced body declarations and
the original header signature remain contracts. For example, the
`StringTokens` initializer uses the five JVM declarations, and the
`Contextual` and `NativeMap` type parameters belong to the selected JVM
signature.

The pinned build selection supplies Java implementation files for 24
Ceylon contracts. Their 27 original Java files are hash-verified and
returned as explicit counterparts. `vmArguments.ceylon` is semantically
checked as a contract while `vmArguments_.java` is selected as the
implementation. This selection is separate from compiling or reconciling
the Java runtime.

M220 checks the whole `identityHash.ceylon`, `infinity.ceylon`,
`operatingSystem.ceylon`, `parseFloat.ceylon` and `formatFloat.ceylon`
units. Their selected bodies respectively bind to the real JDK
`System.identityHashCode(Object)`, `Double.POSITIVE_INFINITY`,
`System.lineSeparator()`, `Double.parseDouble(String)` and
`Math.log10(double)`. The result reports source locations and exact JVM
member descriptors, field and method identities, and declared exceptions
for these bound uses.

The application source checker and bounded library builder continue through
their existing entry points. The whole-library result reports the remaining
unit diagnostics for M221 and M222. Mixed-runtime emission and the final clean semantic check remain open.
