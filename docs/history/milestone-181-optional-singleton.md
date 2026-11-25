# M181 optional Singleton and its retained element descriptor

## 2026-11-25 Implementation checkpoint

The new runtime product checks the unchanged Null and Singleton
sources. It uses the original Null owner with one language value,
carried by JVM null, and admits the two-alternative Integer|Null
descriptor. The descriptor retains exact nominal owners and arguments,
preserves defining class-loader identity, and compares alternative
orders equally. The factory validates additions without changing the
previous nominal factory's arity contract.

The compiler selects the descriptor from each checked constructor
application. Both null and present optional payloads retain it on the
Singleton and its BaseIterator cursor. The original cursor returns its
captured value once and advances to Finished. The compiler and source
library declaration map distinguish definite and optional applications
while the Java signatures can use the same boxed Integer carrier.
Widening a definite Singleton, Sequence or Iterator keeps the original
reference and descriptor.

The independent Ceylon producer and consumer and Java observer verify
box identity, null data, interleaved independent cursors and the
previous `emptyOrSingleton` result. The mixed application adds a
single-evaluation optional construction, private nullable cursor,
private indexed Singleton and private tuple controls. Cases reject
incorrect closed source applications, incompatible boxes and descriptor
inputs, an absent Null artifact owner, and defective supplied build
inputs. General union forms, subtype queries, metamodel conversion
and full serializable classes remain open.
[Approved scope](../../specs/r4-singleton-map-nightly-proposal.md#m181--retain-optional-element-identity-through-singleton-and-its-cursor) ·
[Source provenance](../../IMPORTS.md#m181-optional-singleton-and-null-descriptor) ·
[Reproduction commands](../usage/jvm-language-library.md#construct-and-traverse-a-singleton-of-optional-integer)

## 2026-11-25 Focused and clean validation

The focused run passed the new optional Singleton and source rejection
cases and the prior definite Singleton case in 35.396 seconds through
wrapper exit.

~~~powershell
.\gradlew.bat :cli:test --tests '*retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts' --tests '*linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences' :jvm:test --tests '*rejectsAbsentNullSourceAndChangedOptionalDescriptorBeforePublication' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The canonical clean invocation passed all **678** fresh tests in
**562.9731517 seconds**. The 706-input manifests match SHA-256
`0492b0f1d125c76c674d47c3019bb14e4315179519edfbbf57cf32136854ef40`.
Logs, reports and manifests are in `build/m181/completion/`.
[Full validation](development-feedback.md#2026-11-25-m181-optional-singleton-clean-validation)

## 2026-11-25 Isolated source replay

The isolated checkout contained only the 706 frozen inputs. It had
no sibling legacy checkout or seed artifacts. Offline staging executed
all 15 tasks in 17 seconds. The working and isolated compilers produced
byte-identical 91-entry optional runtime JARs at SHA-256
`744a93b361a9c21871bbe810a0e4c71f3019da147e9699e9c81237c29fbff3ee`.
The inventory adds the checked Null class and its binding record. It
changes TypeDescriptor and Singleton, and changes the cursor's source
line information. The cursor disassembly with instructions was identical.
The other 69 predecessor classes were unchanged. All 90 indexed entries
matched their recorded lengths and hashes. `jdeps --list-deps` reported
only `java.base`.

The isolated compiler rebuilt the M180 product byte-for-byte. Its
attempt to compile the optional producer against that product exited 1
with a located diagnostic and no JAR. The optional product compiled
the producer and consumer independently. Disassembly and the declaration
records show the two optional descriptor construction sites, the
definite widening and the public cursor dispatch. The previous
`emptyOrSingleton` owner still calls Tuple. The observer and mixed
application ran against the relocated artifacts with full JVM
verification and only `java.base`. Logs, disassembly, inventory,
declaration records and staged artifacts are in `build/m181/replay/products/`.

## 2026-11-25 Independent round 1 and closure

The reviewer approved frozen manifest
`0492b0f1d125c76c674d47c3019bb14e4315179519edfbbf57cf32136854ef40`
and verified the isolated runtime digest and inventory. Independent
probes confirmed a direct optional Singleton relay, traversal through
the empty tail, and null bounds. The existing standalone typed helper
boundary remains limited for a `Sequential<Integer?>` return and
a public `Iterator<Integer?>` argument. Equivalent source-library
signatures execute in the separate producer and consumer witness.

M181 is closed. The next milestone is M182's captured fixed-unary
Callable through the native erased invocation slot.
