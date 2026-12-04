# CLI execution manifest

Run `:cli:cliPrograms --offline` to compare the existing execution checks through
both backends without changing the product CLI. Results and first causes are
written to `cli/build/cli-programs/{summary.md,results.tsv}`.

`manifest.tsv` records independently compiled programs from `CompileCommandTest`.
Repeated IDs are additional argument/output checks for the same program. A test
which compiles several independent programs contributes several IDs. The source
batch, entry, arguments and existing output oracle are identical for both
backends. Positive execution portions remain included when their original test
also checks rejection or generated layouts. Compile-only checks, rejection and
diagnostic checks, private-layout-only probes, and Java-only runtime observers
which compile no Ceylon input are excluded.

Public library checks with a separate Java consumer are included as `java:`
entries. The transformer currently has no library-publication API; those entries
report that missing capability instead of accidentally exercising the old
`CompileCommand --library` path as the new backend. Application replay fixtures
retain the existing library prerequisites on both paths.

Columns are ID, source files, source root, entry, arguments, expected stdout,
comparison, prerequisites, and original check location. Paths are relative to the
staged `programs/` resources, including the shared JVM fixtures. `-` means the
original invocation omitted `--source-root`. Arguments use `|` separators;
`\e`, `\n`, `\t` and `\\` encode empty text, newline, tab and backslash. An
`@file1,file2` oracle concatenates existing output files. Comparisons preserve
the original check: exact output, sorted lines, or sorted first three lines
followed by an exact tail (`head3`).

Prerequisites are ordered `lib@root@files` or `java@files` jobs separated by
semicolons. Java jobs use the pinned runtime and preceding artifacts. Consumer
arguments may refer to `$runtime`, `$common`, `$model` or `$artifact0`, etc.
Replay dependencies are copied into the application classes as in the original
checks; other Java dependencies stay external at runtime.

`comparison-cases/` contains the exact inline source literals and source
assemblies extracted from the original Java checks. Their manifest origin points
back to the maintained check. No corpus expectations or classifications are
changed by this separate comparison.
