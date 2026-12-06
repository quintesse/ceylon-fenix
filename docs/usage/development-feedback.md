# Development validation

Run from `ceylon-fenix` with JDK 25 and provisioned dependencies.

Focused feedback while editing:

~~~powershell
.\gradlew.bat :jvm:test --tests '*SomeTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest' --offline --console=plain
~~~

Full suite before merging:

~~~powershell
.\gradlew.bat test --offline --console=plain
~~~

Add `--rerun` to force tests to execute again, and `clean` after build or
generator changes. Reports are in each module's `build/reports/tests/test/`.

The legacy corpus runner reports per-folder pass counts; record them in
[STATUS.md](../../STATUS.md). There is no timing budget. Note in STATUS.md if
the full suite exceeds about 10 minutes.

The build produces all three runtime JARs from sources. Consumers (`test`,
`:jvm:corpus`, `:cli:cliPrograms`, `:jvm:languageSuite`, `:jvm:sdkModules`)
automatically build/stage them under `jvm/build/runtime/lib`. Run those suites
sequentially for the final switch validation. Force the final SDK rebuild with
`:jvm:sdkModules --rerun --offline`; earlier corpus/CLI runs also need SDK inputs.

The language suite reports blocked metamodel/JVM groups separately and enforces
previously passing groups. The SDK task builds seven selected modules, not the
SDK's own tests; tests needing runtime module registration remain blocked.
Optional comparison only: `:jvm:languageSuite -PlanguageSuite.baseline=<language.jar>`
adds a baseline run; `-PlanguageSuite.baselineSupport=<directory>` selects its
common/model JARs too. Without that property both language variants use the
built support JARs. `-PlanguageComparison.jar=<jar>` remains available for
explicit corpus/CLI/SDK comparisons. No comparison changes default runtime inputs.
