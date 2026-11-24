# M170 packaged R3 witness and exit audit

Run one R3 application through the maintained CLI and compare its
exact output and status across five launch forms under
`--limit-modules java.base`.

| Application product | Launch form |
| --- | --- |
| Embedded | Class directory |
| Embedded | Executable JAR |
| Explicit ordering runtime | Classes and explicit classpath |
| Explicit ordering runtime | Plain JAR and explicit classpath |
| Explicit ordering runtime | Executable JAR with manifest classpath |

Compile the same fixture once per runtime mode. It executes optional
source-reference selection, exhaustive type dispatch, ordered
resource acquisition and typed recovery. The positive selection
skips the fallback. The absent selection evaluates it once. Both
type cases execute. On one path the body fails and the original
OverflowException survives reverse cleanup. On the other path
the final obtain fails. Both earlier Destroyables clean up before
the AssertionError handler, and the failed Obtainable has no release.
Each path runs its user finally.

The packaged class entries match their respective class directories
by name and digest. The linked application shares no class owner
with the verified ordering runtime. The application source maps
identify the three original resource protocols and user operations.
A class closure audit identifies actual class entries, origins, JVM
descriptors and resolved symbolic dependencies, and distinguishes
runtime contents from execution in the witness.

The R3 exit audit names the prior useful applications, negative
admission and checked conversion evidence. It distinguishes
source-linked application bodies from standalone executable
runtime slices. Capstone evidence applies to the agreed
representative scope. Broader conversions, unresolved ordering
and unclosed original library classes remain open for their
respective follow-on work.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Exit audit](../docs/history/r3-exit-audit.md) ·
[Implementation and validation](../docs/history/milestone-170-packaged-r3-witness.md)
