# R4 M209 Float parser

M209 compiles the original checked `parseFloatInternal` state machine from the pinned, unchanged `parseFloat.ceylon`. The same implementation serves the existing checked `Float.parse(String)` and the original `parseFloat(String?)`. The public JVM slots use an exact `Object` result for Float|ParseException and a nullable runtime Float reference for Float?. The public nullable wrapper forwards the successful box and skips the internal parser on null input.

The selected private parser recognizes the checked eleven same-owner nullary states and preserves their identity across the nine ordered switch arms, grouped cases and terminal-state membership test. The bounded JVM projection derives operations, conditions, literals and call targets from the checked tree. It preserves native code-point iteration, precise character and end-of-input diagnostics, the signed-zero and range behavior of the JDK leaf, and the original JVM exception handling.

Acceptance uses independent Ceylon calls, defining runtime owner and descriptor inspection, positive and negative parser cases, both result arms, and the existing witness launches. It reconciles predecessor and successor entries, tests a tampered product, and applies the fresh suite and matched runtime growth review.
