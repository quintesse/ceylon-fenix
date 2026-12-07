# Original Ceylon sample projects

These are unchanged sources from Eclipse Ceylon 1.3.4; see `IMPORTS.md` in the
Fenix source checkout for provenance. Use JDK 25 and the installed `ceylon`
command. Run each pair from its sample directory:

```text
helloworld:
  ceylon compile com.example.helloworld
  ceylon run com.example.helloworld
  Hello, World!

interop-java:
  ceylon compile com.example.interop
  ceylon run com.example.interop
  Hello, World!
  Hello again, World!

no-module:
  ceylon compile default
  ceylon run default
  Look, Ma! No module!

with-module:
  ceylon compile -p /local/ceylon.collection.jar com.example.withmodule
  ceylon run -p modules:/local/ceylon.collection.jar com.example.withmodule
```

On Windows separate the two paths in the last command with `;`. The last sample
prints 22 alphabetically ordered groups of words from its original Lorem ipsum
text. Its descriptor imports `ceylon.collection/1.3.4-SNAPSHOT`. Build that input
in the Fenix checkout with `:jvm:sdkModules --offline`; the JAR is
`jvm/build/sdk/ceylon.collection/ceylon.collection.jar`. Supply it explicitly;
the command never downloads it. The original comments mentioning Herd are
historical. Obsolete Ant build files and the repository-based plugin sample
are omitted.
