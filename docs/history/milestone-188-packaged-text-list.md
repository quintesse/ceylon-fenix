# M188 packaged map, native String and original List prefix

## 2026-11-25 Checked ABI and implementation

M188 starts from M187 commit `47b78619bbbae00f84306f941b55b10045254230`.
The checked native String declaration retains `List<Anything>` on
startsWith. The original List body reads the prefix size, calls virtual
shorterThan, then calls everyPair with its two lists and the checked
`Boolean(Element,Anything)` predicate. The original predicate compares
the two present operands with equality and otherwise compares presence.
The declaration and expression probe is in `build/m188/prefix-shape.txt`.

The bounded List JVM interface keeps its existing parent contracts.
Its companion uses method-reference adapters to the public
List.iterator slot. String retains its original equals, hashCode,
contains, shorterThan and startsWith bodies. Its startsWith fast path
calls java.lang.String.startsWith with the value of a boxed String
prefix. The other arm passes the native Character descriptor and the
real List argument to the List companion. The companion checks the size
before either iterator opens and calls the original everyPair. Its
binary predicate descriptor keeps Character in the first position and
Anything in the second for a String receiver.
[Native source selection](../../IMPORTS.md#m188-native-string-prefix-equality-and-membership)

The combined application calls the existing M185 map witness, then
tests the text path with boxed String, canonical Empty and a real
Singleton<Character> as prefixes. It checks native String and Character
membership, a boxed Integer control, boxed equality, omitted padding
and supplementary explicit padding. An ordinary String helper exercises
the existing effectful positional default. The receiver is evaluated
before the default, the default runs before the function body, and
an explicit size bypasses it.

The independent Java observer reuses the M185 map linkage and dispatch
checks. It also executes both String branches, tests the code-point
size guard without opening a too-long prefix cursor, and traces both
List cursor acquisitions and pull order in the original default.
It covers present and null data comparisons, the Anything argument,
boxed owners and descriptors, and canonical Finished. The standalone
application and observer have separate artifacts and launches.
[Combined usage and oracle](../usage/jvm-language-library.md#run-the-packaged-map-and-native-list-prefix-witness)


## 2026-11-25 Focused and clean validation

The focused CLI wrapper passed in 71.587333 seconds. It ran the extended
map packaging case and the existing native String and everyPair cases.
The extended case retained the earlier map artifact, dispatch and refusal
checks. It also invoked the new runtime in a separate source-launcher
process, ran the relocated combined JAR and independent Java observers,
and verified the native slots, List size guard, everyPair call and
binary predicate bridge. Missing, old and substituted runtimes and an
unsupported Tuple prefix left their destinations unpublished.

~~~powershell
.\gradlew.bat :cli:test --tests '*invokesOriginalMapsAcrossIndependentLibraries' --tests '*invokesLinkedNativeStringThroughCheckedCalls' --tests '*invokesOriginalEveryPairAcrossIndependentLibraries' --offline --console=plain --max-workers=4
~~~

The clean offline wrapper passed all 678 fresh tests in 574.5317948
seconds. All M187 test identifiers remain. The before and after
manifests match across 737 inputs at SHA-256
`e409a90c3878fa7516e7663d698838de3742d5e6ffc0eee4fac583614a59af45`.
[Timed validation and coverage](development-feedback.md#2026-11-25-m188-packaged-list-prefix-clean-validation)


## 2026-11-25 Isolated replay

The isolated checkout staged all 15 tasks offline with only the 737
frozen files and no sibling legacy checkout. The runtime JAR is
byte-identical at SHA-256
`33a24a55bbd642ec83759123625675df57e6204d0f5823e0bc39e57b651e9738`.
All 106 indexed entries reconcile with the 107-entry JAR. The M185 and
M187 predecessors also reproduce byte for byte. Compared to M187, the
only binary changes are List and String and the addition of the List
companion and its predicate. The other three differences are the
bindings, omissions and entries records.

Both builds produced identical payloads for all 35 application, six
producer, one consumer and eight observer classes. The application has
disjoint class ownership from both source libraries and the runtime.
The resource inventories match. Exactly six raw resources differ in
the independently compiled libraries, the two source inventories and
four source maps. Each differs only in the checkout prefix of its TSV
source-path field. The replay checks each prefix, compares all remaining
bytes and records both raw SHA-256 values.

The relocated application and observer matched their 46- and 4-line
oracles with `-Xverify:all` and only `java.base`. Jdeps confirmed
`java.base` as the sole module dependency. Disassembly shows the
application linking Iterable.map and the native String slots, native
startsWith linking both the JDK fast path and the List companion, and
the companion linking two public List.iterator adapters, original
everyPair and the fixed-binary predicate bridge. Predecessor, omitted,
missing and substituted-owner runtimes and an unsupported linked
List carrier all failed before publication.

~~~powershell
python build/m188/reproduce.py build/m188/completion/inputs-before.json --output build/m188/replay-final
~~~

Per-entry digests, raw resource differences, owner and bridge disassembly,
negative diagnostics and output logs are in
`build/m188/replay-final/products/`. R4
remains open for the complete JVM product.
[R4 reassessment](r4-gate-audit.md#2026-11-25-reassessment-after-the-combined-packaged-witness)


## 2026-11-25 Independent round 1 and closure

Independent review approved the 737 frozen inputs at SHA-256
`e409a90c3878fa7516e7663d698838de3742d5e6ffc0eee4fac583614a59af45`.
The reviewer verified the clean result of 678 tests in 574.5317948
seconds and the isolated replay, including the six path-bearing metadata
resources. The Ceylon review probe observed receiver evaluation before
the prefix expression, including an Empty prefix and a throwing prefix.
The Java review probe confirmed a virtual size guard, equality called
only on the left operand, propagation of the original exception and
no later cursor pulls after that exception. Probe sources and logs
are in `build/m188/independent-review/`.
[Clean validation](development-feedback.md#2026-11-25-m188-packaged-list-prefix-clean-validation)

M188 is closed within the approved combined packaged witness scope.

## 2026-11-25 Batch reassessment

M186 through M188 are closed after independent review. M186 established
the native String and List traversal slots. M187 linked the original
everyPair with the fixed-binary Callable protocol. M188 exercises both
native String and original List prefix paths with the map, scalar and
default-argument checks in one relocated Ceylon application.

The resulting bounded runtime has 107 entries. R4 still requires the
complete trusted JVM selection and descriptor processing, the full
mixed implementation closure, verified local registration and resource
lookup for the used paths, two-way class and resource reconciliation,
and rerunning the collection and scalar witnesses against the complete
reproduced artifact. The next milestone requires scope approval.
[R4 reassessment](r4-gate-audit.md#2026-11-25-reassessment-after-the-combined-packaged-witness)

## 2026-11-25 Retrospective runtime review

An independent reviewer approved both the full-suite and expanded map-test
findings after the setup recovery. The accepted clean evidence was 524.182 s
for 678 tests. Four focused runs measured a remaining 6.397 s average map
cost over M187 for the new packaged runtime, observer and refusal coverage.
The broader wrapper increase varied across unchanged controls. Both timing
findings are closed. [Evidence and verdicts](development-feedback.md#2026-11-25-independent-review-of-the-m188-runtime-increases)
