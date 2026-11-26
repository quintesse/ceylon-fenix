# R4 witness replay on the complete Float runtime

M219 completes the approved M204–M219 Float batch. The proof rebuilds the
current compiler and the explicit `--complete-float-owner` runtime in two
independent source-only directories. Each rebuild uses a fresh local Gradle
project directory and no sibling legacy checkout or precompiled project
classes. Both then compile the scalar application and the combined witness
with the original Ceylon test bodies. The test fixture starts the Float
observation chain through the combined witness prelude so the first 50
shared observations execute once.

- The scalar output retains exactly 41 lines. The combined output retains
  all 70 M203 lines and adds the 307 chronological Float observations from
  M204–M218f, for 377 lines with normalized LF SHA-256
  `7fb150c762d77c687d4424b3486d1271328aa08faad834f5129376cbf84d9a96`.
- The rebuilds compare runtime archive bytes, ordered payloads, source and
  entry indexes, all generated application files and source maps, and the
  separately compiled Byte, Float and numeric source-library payloads.
  Application ZIP metadata can vary by timestamp.
- Both applications run after relocation as a class directory and JAR,
  ordinary and registered, with full JVM verification and explicit runtime
  paths. The combined fixture uses the existing Java witness adapter and the
  four guarded launcher classes from that build's scalar application. The
  launcher index fingerprint matches the runtime before copying. Class
  collisions are rejected. This is fixture packaging only.
- Defining loader and code source are checked for the real runtime Float and
  traversal owners and the independently compiled producer and consumer.
  Missing inputs, conflicting owners, and altered owner, binding and index
  bytes are exercised with protected output checks.
- Reconcile current checked Float bindings, native owner and adapted source,
  original bodies and the historical and current omission ledgers. Keep
  the genuine predecessor controls in the integrated suite.

The maintained Float transport case verifies the new oracle and preserves
its direct bytecode and separate source-library checks. The existing Byte
case still exercises the earlier product, including its specific missing
PairExtrema binding diagnostic. The source-only replay supplies the full
relocation matrix. General binary Ceylon imports, registration of external
dependency graphs, the full R4 library and the post-R6 original Float
extrema follow-up remain open.
The staged compiler archive comparison separately accounts for ANTLR 3's
absolute checkout path in `CeylonLexer` and `CeylonParser`. Their exact
grammar-path constants are recorded and normalized for that comparison.
The runtime, application and source-library payloads compare without
normalization.
