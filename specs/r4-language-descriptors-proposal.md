# R4 language descriptors and local runtime registration

Approved on 2026-11-25 for implementation, independent review and local
closure commits at each milestone.

## M189 — Build and verify the original descriptors

Extend the packaged map and List prefix product with the module descriptor
and all six package descriptors from upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Read these byte-pinned units
through the trusted builder and validate their parsed declarations, package
identity and visibility. Resolve the JVM-only `java.base "7"` import against
the installed JDK while preserving the declared version in the artifact.

An independent reader must recover `ceylon.language/1.3.4-SNAPSHOT`,
the Maven namespace and group `org.ceylon-lang`, the six package names
with only `ceylon.language.impl` private, and annotations including
`tagged` and `since`. The artifact must reproduce from frozen offline
inputs. Missing, altered, or inconsistent descriptor inputs must fail before
publication. Ordinary source batches retain their existing descriptor policy.
The compiler must admit the verified artifact by its explicit runtime input
and the packaged M188 application and observer must still match their
oracles.

## M190 — Register the explicit artifact for runtime metadata lookup

Use the verified M189 artifact to exercise local module and package metadata
registration and runtime lookup. Keep registration tied to the explicit
artifact and its defining loader.

The relocated combined application must run through an opt-in registered
launcher on JDK 25 with `java.base` and `-Xverify:all`. The launcher verifies
the local runtime against the identity established by the compiler before
any application output. An observer checks declared package visibility,
boxed String and canonical Finished ownership, and exact registered
resource bytes. A missing resource remains absent in the presence of
ambient and adjacent copies. Two registrations of the same artifact
use distinct defining loaders, and a conflicting registration leaves the
original state intact. Plain classpath launch retains the M188 oracle.

Refuse missing, substituted, predecessor and altered artifacts before
application execution, including altered artifacts that recompute their
own index. Use the verified snapshot for subsequent class and resource
lookup. The milestone covers this one language runtime and the existing
combined witness. A general module loader, model-backed reflection and
Ceylon resource or service APIs remain outside this milestone.
