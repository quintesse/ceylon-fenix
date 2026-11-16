# M21 planning probes

Historical baseline: closed M20, `7571332`, JDK 25 on Windows. This is a focused
investigation, not a maintained test gate or implementation acceptance suite.
Run from the Fenix root:

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/021-finished/investigate.py --inspect-sources
~~~

The runner writes fresh inputs, command arrays, streams, status, timings and model
observations into a unique ignored `build/m21-plan-*` directory. It does not edit
compiler or library sources. Omit `--inspect-sources` to avoid the optional
read-only sibling Git/blob/checkout comparison entirely. Diagnostic runs use the
local staged Fenix compiler; the optional source pass compares pinned original,
checkout, bundled resource and staged JAR bytes for the twelve manifest files.
`source-manifest.json` records the actual 2026-11-16 comparisons.

Inspect.java is a disposable read-only reader in the existing semantic package
solely to access package-private LanguageBootstrap. It is compiled to ignored
build output, never included in a distribution, and introduces no production
adapter or supported API. Its final section also checks the declared targets of
direct, inferred and base-typed Finished string reads.

The initial run preceded the reader's final caller section. That section was
then compiled/executed separately, as recorded with exact commands in the
[milestone history](../../../docs/history/milestone-21-finished-singleton.md).
The history also preserves the two supplemental typecheck-only inputs and the
distinction between source inspection, baseline diagnostics, actual supplied-code
execution and proposed original execution. No prototype implementation is present.
