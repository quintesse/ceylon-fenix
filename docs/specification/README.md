# Ceylon language specification

The original Ceylon 1.3 specification lives in `en/master.xml` and nine XML
chapters under `en/modules`. These ten files are unchanged from Eclipse Ceylon
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. Their SHA-256 digests are
recorded in `upstream-sha256.json` as import evidence, not an editing restriction.
See [NOTICE](NOTICE), the original [Apache-2.0 license](../../licenses/typechecker-LICENSE)
and [IMPORTS](../../IMPORTS.md). Original author attribution remains in the book.

## Build and read

From the repository root, with JDK 25 selected:

```bash
./gradlew specification checkSpecification
```

On Windows use `gradlew.bat`. Open `build/specification/index.html` in a browser.
The output includes the full book, navigation, examples, grammar productions,
tables, cross-references, local CSS, `LICENSE` and `NOTICE`. It can be relocated
as a directory and read without a web server or network connection. Browser
print/save-as-PDF is available through the print stylesheet; automated PDF,
EPUB and Texinfo tasks are not provided.

The first build resolves pinned `org.docbook:docbook-xslTNG:2.8.5` and its
transitive dependencies from Maven Central. Subsequent builds work with
`./gradlew specification checkSpecification --offline`. The tools are isolated
from compiler/runtime classpaths and command distributions. This task does not
compile the compiler or language runtime and never reads the legacy checkout.

## Publication and maintenance

DocBook xslTNG converts the original DocBook 4 vocabulary to modern HTML5.
The [Gradle task](../../gradle/specification.gradle) uses the dependency's local
catalog for its stylesheets. Our `catalog.xml` redirects the original obsolete
DTD identifier to `entities.dtd`, containing only the `mdash` character entity
used by these sources. The chapter and operator entities remain in `master.xml`.
This is nonvalidating XML publication, not full DocBook schema validation.

`specification.xsl` adds a historical-source notice and selects local Fenix CSS;
no old publishing assets, JavaScript highlighter, external fonts or native
publishing tools are required. XML and transformation failures fail the build.
`checkSpecification` checks chapter presence, unique anchors, internal links,
examples, local resources and notices. Normal compiler builds do not run it.

Edit `en/master.xml` or `en/modules/*.xml` to maintain the specification. Keep
existing attribution and license notices and record adaptations in
[IMPORTS](../../IMPORTS.md). This historical specification is reference material;
[STATUS](../../STATUS.md) and [Legacy to Fenix](../legacy-to-fenix.md) describe
current implementation coverage and deliberate platform differences.
