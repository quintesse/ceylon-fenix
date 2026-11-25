# M180 source-defined Singleton of Integer

## 2026-11-25 Implementation checkpoint

The runtime builder selects the unchanged pinned `Singleton.ceylon` and
emits its generic public JVM owner against the existing Sequence. The
checked constructor capture determines the stored field and the value
read by `first`, `getFromFirst` and the cursor. The pinned `size` and
`rest` yield one and the canonical Empty. The Java rest return uses
`Sequential<Element>` with a confined cast from the checked
`Sequential<Nothing>` value. The JVM List.get default delegates to the
selected `getFromFirst`. The object expression opens a fresh private
cursor with the original Boolean initialization, test, advance and two
returns. BaseIterator retains the supplied nominal Integer descriptor.

The checked Ceylon producer boxes its primitive Integer argument, and
the independent consumer reads the result as a public Sequence and reuses
the actual Iterator owner. The independent Java observer checks identity
of the box captured inside the producer's result and the box supplied
to the public Java constructor. It also interleaves two cursors,
checks defining JARs and descriptors, and verifies that the previous
optional function still chooses Empty and Tuple. The mixed application
routes public Integer construction and private indexed Integer use
through separate typed helpers. It also runs private nullable String
indexed traversal and a private tuple tail.

The first review found that an unused result or unread parameter of
an existing private typed helper could be assigned the public carrier.
The constructor flow now records the checked binding and result
declarations even when it reaches no reads. Both cases execute in
the mixed fixture. A single typed helper keeps one representation
for each parameter and result. A call that mixes their public and
private indexed paths receives a located diagnostic.

The builder rejects missing and changed supplied Singleton sources.
Located diagnostics reject an unsupported closed Singleton application
and a mismatched Ceylon argument. The Java constructor rejects wrong
boxes, descriptors and null at the Integer boundary. The CLI rejects
a runtime missing the descriptor and preserves existing output.
[Approved scope](../../specs/r4-singleton-map-nightly-proposal.md#m180--construct-and-traverse-the-original-singleton-of-integer) ·
[Source provenance](../../IMPORTS.md#m180-source-defined-singleton) ·
[Reproduction commands](../usage/jvm-language-library.md#construct-and-traverse-the-original-singleton)

## 2026-11-25 Focused and clean validation

The existing M178 CLI witness, the 32 paired-stream cases and the new
builder source rejection passed in focused runs. The final Singleton
CLI case passed in 24.970 seconds through wrapper exit.

~~~powershell
.\gradlew.bat :cli:test --tests '*linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The canonical clean invocation passed all **676** fresh tests in
**551.579505 seconds**. The 700-input manifests match SHA-256
`a768eeae27953d145d2cabb84779a8e2594ccff4bcd23955a34582ac88587722`.
Reports and the frozen manifests are under `build/m180/completion/`.
[Full validation](development-feedback.md#2026-11-25-m180-singleton-clean-validation)

## 2026-11-25 Isolated source replay

The isolated checkout contained only the 700 frozen inputs. It had
no sibling legacy checkout or seed artifacts. The offline staging
command executed all 15 tasks in 17 seconds. The working and isolated
compilers produced byte-identical 89-entry runtime JARs at SHA-256
`046c1a8b80d02e7f23df694ec973292a5488b065defec876b2c1711242bbe961`.
The inventory retains all 70 previous runtime classes byte-for-byte,
adds Singleton and its cursor and records the checked selections.
All 88 indexed entry lengths and digests matched. `jdeps --list-deps`
reported only `java.base`.

The isolated compiler rebuilt the separate producer and consumer.
Disassembly confirms the producer's generic return signature and
descriptor-taking constructor call, public Sequence operations and
Iterator.next in the consumer, and List.get delegation. The observer
and mixed application ran against the moved runtime with full JVM
verification and only `java.base`. The mixed bytecode contains one
public Singleton construction, both private indexed owners and the
private Tuple rest call. The previous function's present branch still
calls the Tuple constructor. The runtime inventory, bytecode logs,
outputs and relocated artifacts are under `build/m180/replay/products/`.

## 2026-11-25 Independent round 2 and closure

The reviewer approved frozen manifest
`a768eeae27953d145d2cabb84779a8e2594ccff4bcd23955a34582ac88587722`
with no actionable findings. The reviewer reproduced the unused and
unread binding controls, a private-only typed helper, and the located
rejection when one helper would mix the two representations. A separate
public helper probe observed one evaluation of the captured argument,
then size, first, and repeated cursor exhaustion. The review also
verified the canonical test evidence, the isolated runtime match,
entry inventory and disassembly.

The approved Integer construction and traversal scope is closed.
The next milestone is the optional Integer application, including null
as a yielded element and the optional descriptor retained by the cursor.
