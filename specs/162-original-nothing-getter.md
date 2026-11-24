# M162 original `nothing` getter

The JVM application compiler executes the complete original
`ceylon.language::nothing` getter. A resolved direct read or an explicit
named import, including an alias, selects the checked library
declaration. The application contains one private computed accessor.
Every evaluation calls that accessor and creates a new assertion
failure. Importing the declaration or starting the application leaves
the getter unevaluated, as does an untaken conditional arm.

A source application may also define an immutable top-level block
getter of exact checked type `Nothing`. It can contain admitted
effects followed by an unconditional supported throw or an assertion
whose only condition is the checked language value `false`. Reads
use the M161 value positions and abrupt completion rules. A source
homonym uses its own checked declaration. The existing stored-value
initialization and failure-caching rules apply to stored attributes.

The original bootstrap unit is the 858-byte file
`language/src/ceylon/language/nothing.ceylon` at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` and Git blob
`f794436970a85c5b3d5ab5b864b4bf1df6021cdf`. The bundled SHA-256 is
`4a3eb129d7c7ae28d59485a1705cb31b23f3188ee1073bc89c93e7841969282b`.
Bootstrap verifies the bytes and the checked getter, assertion,
description and condition. The existing assertion lowering receives
the verified unit's source text and preserves its source origin
even when an application input uses the same display name.

An uncaught read raises `ceylon.language.AssertionError`. Its message
is `Assertion failed: nothing may not be evaluated`, followed by the
platform line separator and a tab followed by `violated false`. The
source map includes the original assertion at
`ceylon/language/nothing.ceylon:21` and a separate application read.

The capstone runs under `--limit-modules java.base` from an embedded
class directory and an application JAR with the verified ordering
runtime explicitly on the classpath. Both print `ok`, `cleanup` and
`false` on separate lines, exit 0 and produce empty program stderr.
The embedded application carries the original AssertionError owner,
and the linked application uses the runtime JAR's owner. The
compiled getter belongs to the application in both modes.

This adds one complete original Ceylon unit to application execution.
The pre-existing AssertionError implementation is its dependency.
Other block getter result types, mutable or settable bottom properties,
standalone getter publication, library API changes and new runtime
owners remain outside the milestone.

[Approved proposal](jvm-nothing-results-and-original-getter-proposal.md) ·
[Implementation and validation](../docs/history/milestone-162-original-nothing-getter.md)
