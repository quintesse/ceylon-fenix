# CLI acceptance manifest

Run `.\gradlew.bat :cli:cliPrograms --offline` from the repository root.
The task compiles and executes the maintained programs through the product CLI
command and its single compiler API. Each program gets a fresh worker JVM.
Failures make the task fail; reports and first causes are written to
`cli/build/cli-programs/{summary.md,results.tsv}`.

The normal CLI tests share these source batches and stdout oracles. Repeated IDs
supply additional argument/output checks for the same compilation. Application
programs run from both classes and executable JARs, with explicit runtime and
Java dependencies. Public source-library checks compile ordered libraries and a
separate Java observer. Compiler models and outputs are isolated per invocation.

Columns are ID, source files, source root, entry, arguments, expected stdout,
output comparison, prerequisites and the associated normal test location. Paths
are relative to staged `programs/` resources, including shared JVM fixtures.
`-` omits `--source-root`; `java:Observer` selects a Java library observer.
Arguments use `|` separators; `\e`, `\n`, `\t` and `\\` encode empty text,
newline, tab and backslash. An `@file1,file2` oracle concatenates output files.
Output checks are exact, sorted lines, or sorted first three lines followed by
an exact tail (`head3`).

Prerequisites are ordered `lib@root@files` or `java@files` jobs separated by
semicolons. Java jobs use the source-built runtime and preceding artifacts. Arguments
can refer to `$runtime`, `$common`, `$model` or `$artifact0`, etc. Numeric interop fixtures
copy their own prerequisites into application output for defining-loader checks;
other dependencies stay external. Executable manifests use explicit local
Class-Path URIs and package every generated class.

`acceptance-cases/` holds inline programs extracted from the associated tests.
The suite checks output, runtime identity and public ABI behavior. Semantic and
input diagnostics, distribution isolation, annotation-processor isolation and
negative runtime checks remain in the ordinary test suite.

For a focused run, use for example
`-PcliPrograms.selection=float-java-interop,library-base-iterators` (quote the whole
property argument in PowerShell).
