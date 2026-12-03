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
