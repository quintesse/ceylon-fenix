# M236.22 checked Iterable distinct, group and tabulate

[Contract](../../specs/r4-checked-iterable-distinct-group-tabulate.md)

## Implementation and decisions

The predecessor is `1ba0b6d1d4d6e1dd9410ce4c07f49c93abfcf481` and its
source-built registered archive has 630 authenticated payloads and 533
classes. The build retains all three operations, nine native instance
forwarders and three static String delegates in this tranche.

The checked table and Summary lowerers share array construction and
access, expression binding, loops and original comparison operations.
Distinct's generated cursor owns its source iterator, bucket store and
count. The original cursor local functions and ElementEntry methods lower
from their checked statements, including the resize threshold and the
nullable path through its equality chain. Group keeps a separate
ElementEntry constructor callback, passes it to actual virtual summarize,
and converts groups lazily through the original mapped Map. Tabulate
retains a non-null partial value and applies the caller's collecting
function again for previous null results. Its identity adapter calls the
checked identity declaration on the coalesced stream.

The first isolated runtime execution exposed that the selected native
Array refused reified ElementEntry bucket storage. A heterogeneous Tuple
group independently showed that a definite scalar union also needed a
reference-storage choice in the native Array classifier. The builder now
uses actual typed reference arrays for the bucket and mixed scalar
shapes, while the previous scalar descriptor paths keep their storage.
The compiled ordinary and library paths read groups through the public
nonempty Sequence. Their checked group sequence carrier avoids asking the
application compiler to emit its private sequence helper family.

The map's private lookup uses the real existing virtual getOrDefault
and a package-private singleton for missing values. The type test uses
physical identity and reified subtype checking. The independent
same-owner control constructs actual Singleton<Character> and
Singleton<Integer> instances through the selected original factory.
Unrelated final boxed Singleton arguments can be ruled out even when a
scalar lacks a declaration in the closed registered model. The positive
applied key goes through the installed descriptor-to-semantic graph.


## 2026-11-29 round one validation

The two focused CLI controls passed in 1m54s, with 83.717 seconds for the
registered linkage case and 26.574 for the selected linkage peer. The
linked registered witness covers colliding keys across resize, equal but
distinct actual values, repeated null, a fresh cursor after mutation,
tabulate's present-null retry and throwing callback, and the mapped
view's ordered and lazy group conversion. It also exercises all native
forwarders and the ordinary and independently compiled Ceylon callers.
An earlier focused run caught compound assignment in the separate test
fixture. The maintained fixture uses the already supported checked
assignment form. Both runs are archived in `build/m236-22`.

The 1,222 inputs at `1ba0b6d1d4d6e1dd9410ce4c07f49c93abfcf481`
have freeze SHA-256
`e4a29ab15aecc6c325f22e59a1923a27cfaee5f844c02b1e552b9bdfb5a89e67`.
The frozen offline clean check ran 28 tasks, finished with CLI last,
and passed all 694 predecessor test IDs in 699.6742418 seconds under the
approved batch timing override. CLI passed 99, JVM passed 421 and the
typechecker passed 174. None failed, errored or skipped.

The wrapper moved -4.0227398 seconds from M236.21. Registered linkage
moved 102.691 to 103.190 seconds and selected linkage moved 29.086 to
28.688. The other 97 CLI cases moved 550.785 to 545.213 summed JUnit
seconds. The immediate comparison opened no growth flags. The M229
wrapper difference is +130.4824599 seconds. Its inherited registered and
selected linkage screens are +70.097 and +14.867 seconds. Its unchanged
JVM inventory and collision controls are +5.917 and +6.927 seconds.
The run log, exact hashes, XML and screen are in
`build/m236-22/completion`.


## Independent round one findings and repairs

The independent strict runs accepted the original ordinary grouped nullable
first and index defaults, stored distinct and the native String and nullable
Character group controls. They exposed two applied key gaps. The closed
metamodel excluded Singleton<Integer> as an exact application and had no
nominal Entry owner. Consequently a genuine Entry key or a same-erasure
wrong Entry key could throw before the original mapped lookup. The source
library validator also refused the checked default expression surrounding
a grouped Sequence's first and indexed items. The stored heterogeneous
fixed Tuple constructor was real, but its checked distinct selection missed
the existing native pair carrier.

Round two authenticates the final covariant Key parameter lists of Singleton
and Entry from the original checked models. The mapped view compares the
actual applied descriptors recursively within that scope. Exact and
covariant argument matches reach lookup and mapping, while a same-erasure
wrong application returns absence before either call. Other supported
nominal forms can continue using the existing semantic model. The separate
front end admits nullable defaults and the exact checked Integer
accumulation for grouped sequence traversal. First uses the actual physical
Sequence getFirst slot. The Iterable selection now follows existing
heterogeneous fixed Tuple values, including through an immutable local.


## 2026-11-29 round two validation

Three focused tests passed in 1m55s. The CLI registered and selected
linkage cases took 82.957 and 27.336 seconds. The JVM descriptor refusals
took 0.156 seconds. The directed ordinary, separate and typed Java probes
passed strict JAR and expanded-directory registration. They include exact
Singleton and Entry applications, wrong applications of the same JVM
owner, and covariance into an optional Entry item. The separate nullable
group witness exercises virtual first, indexed reads, defaults and cursor
traversal. Ordinary and separate callers both traverse a stored
heterogeneous fixed Tuple.

The 1,222 inputs at `1ba0b6d1d4d6e1dd9410ce4c07f49c93abfcf481`
have freeze SHA-256
`e494cf280635826751605289e80bbfefbcdf8edadbb15de340591036a97ced91`.
The clean offline wrapper passed all 694 of the same test IDs in
693.5903291 seconds under the batch timing override. All 28 tasks ran and
CLI finished last. The CLI, JVM and typechecker totals were 99, 421 and
174. None failed, errored or skipped.

The wrapper moved -10.1066525 seconds from M236.21 and -6.0839127 from
round one. Registered linkage was 102.367 seconds, against 102.691 in
M236.21 and 103.190 in round one. Selected linkage was 28.689 seconds,
against 29.086 and 28.688. The other 97 CLI cases moved 550.785 to
541.212 summed JUnit seconds. The immediate screen found no growth flags.
The cumulative M229 wrapper difference is +124.3985472 seconds. The
registered and selected linkage screens are +69.274 and +14.868, and
the JVM inventory and collision screens are +5.676 and +7.116.
Exact freeze and XML are in `build/m236-22/round-2/completion`.


## Independent round two findings and repairs

The independent round-two replays passed the exact round-one cases in both
layouts. They found three adjacent limits. A wrong Singleton<Character>
against Singleton<Integer?> reached closed-model conversion for the Null
arm. An Entry with actual Type<Nothing> against Type<Anything> reached a
closed-model Type owner that the selected model does not publish. A
separate Ceylon library could default an immediate nullable group read,
but could not store the optional first or indexed item in an immutable
local and then default it.

Round three compares canonical Null after resolving union alternatives
and checks Type's original covariant Target alongside the already checked
Singleton and Entry declarations. Genuine exact, narrower and wrong
applications use the actual reified descriptors. The original descriptor
arity check still refuses a raw Entry. The separate Ceylon validator
follows checked grouped sequence reads through immutable initialized
aliases, and the maintained witness consumes both the first and indexed
item through those aliases. The closed metamodel's owner inventory stays
within its existing scope.


## Round three validation and independent review

Exact freeze `7b9295b266d81d009014a7891b03046ed373338155da2a480f0b0074cf241908`
contained 1,222 inputs. Three focused cases passed and the clean suite passed
all 694 IDs in 697.7556465 seconds under the batch timing override. The
registered case took 103.327 seconds and the selected case 28.445 seconds.
There were no immediate growth flags. Independent strict probes passed the
round-two nullable, nested Type, and immutable grouped alias repros.

The independent reviewer found a separate direct Type-key path. A genuine
typeLiteral result implements Type<Target> and may reify its physical
Nothing, Class or Interface implementation. Comparing only that physical
descriptor to Type<Anything> bypassed original lookup for an otherwise
accepted source-library key.

Round four projects the canonical Nothing singleton and supported native
Class and Interface models onto the checked Type target slot. For the native
applied values, the projection calls the same semantic model accessor and
checked target conversion used by the registered metamodel, then checks the
implementation's reified target. The regenerated archive verifies both
provider calls. Unrecognized JVM implementations cannot reach lookup or the
mapper. Nested Type assignments continue to compare their checked applied
descriptors, and the registered declaration inventory stays unchanged.


## 2026-11-29 round four validation

All three focused checks passed. The registered and selected CLI cases took
83.315 and 27.096 seconds, and the descriptor refusal took 0.161 seconds.
Both directed strict layouts executed the original and mapped direct Type
reads from separately compiled Ceylon and the corresponding ordinary
consumer. Actual native Character and Iterator applications and the
canonical Nothing key exercise the checked projection. The erased proxy
never reaches lookup, mapping or its own methods. The repaired nested Type,
nullable key, grouped alias and heterogeneous Tuple controls also pass.

The clean wrapper passed all 694 of the same test IDs in 696.6741368
seconds under the batch timing override. It executed all 28 tasks and
CLI finished last. CLI passed 99, JVM passed 421 and the typechecker passed
174. The 1,222 frozen inputs match SHA-256
`12e03cb7a0d91d6b79ce80d6bf8888a371aae9d6d614c6f4b94e48b4b03b2c44`
at `1ba0b6d1d4d6e1dd9410ce4c07f49c93abfcf481`.

The wrapper moved -7.0228448 seconds against M236.21 and -1.0815097
against round three. Registered linkage was 102.529 seconds against
102.691 in M236.21 and 103.327 in round three. Selected linkage moved
from 29.086 to 28.550 seconds, and the other 97 CLI cases moved from
550.785 to 543.233 summed JUnit seconds. The immediate screen opened
no growth flag. The cumulative M229 wrapper difference is +127.4823549
seconds. The inherited registered and selected screens are +69.436 and
+14.729 seconds. Inventory and collision controls are +6.123 and +6.600
seconds. Complete timing, XML and input evidence are in
`build/m236-22/round-4/completion`.

Two isolated builds compiled 283 sources each from separate exports. Both
produced archive SHA-256
`8670d506ec5d6b5af9fc6e931d1d689a2f0c529dede1ae0def2e624a3feba85c` with
641 authenticated payloads and 543 classes. The source allocation inventories
matched each other and the first-missing reports matched the predecessor.
All 485 byte-identical predecessor classes and all 48 changed predecessor
classes retained their public and protected ABI. The checked allocation
record includes 27 verified Iterable companion provider and invoke paths.
The 70-row table ledger traces the checked declarations, callbacks, reads,
invocations, refined members, and native/static forwarders to the sources
and bytecode used by the product.

The strict replay passed 50 launches and confirmed 47 expected refusals
across 97 strict commands, with 192 commands overall. It exercised relocated
ordinary and separately compiled Ceylon and typed JVM consumers, authenticated
predecessor profiles, registration failures, and independent source and
bytecode checks. The replay script initially applied a class-digest check to
the projected `Metamodel.java` source-digest field. The recorded field audit
matched both staged source inventories and verified the raw-source pin and
class digest separately. The corrected comparison resumed using the two
already authenticated archives. The initial command trace and the corrected
replay are retained under `build/m236-22/round-4/repro`.

Three interleaved pairs against the archived M236.21 compiler, fixtures and
runtime covered 23 matched phases. The sum of phase medians moved from
56.4796921 to 56.6243034 seconds (+0.1446113). The current separate and
typed phases included the new witnesses. The explicit source build moved
-0.1185743 seconds, the selected source build +0.1002192, and the combined
expanded-directory launch +0.0960108. Separate Ceylon compilation moved
-0.0622557, the typed observer build +0.0443589, and the two typed loaders
+0.0246905. Raw and aggregated measurements are in
`build/m236-22/round-4/matched phases`.


## 2026-11-29 closure

Independent round four approved the 1,222 inputs at
`1ba0b6d1d4d6e1dd9410ce4c07f49c93abfcf481` with manifest SHA-256
`12e03cb7a0d91d6b79ce80d6bf8888a371aae9d6d614c6f4b94e48b4b03b2c44`.
The working tree and index matched the approved inputs before closure.
The reviewer confirmed that canonical Nothing and the actual registered
Character class and Iterator interface models use the checked Type target
for direct lookup in both strict layouts. Wider and narrower targets,
unknown JVM implementations, nested applied keys, stored nullable group
reads, and the predecessor private fold were independently exercised.
The existing declaration inventory and the unapplied model boundary retain
their previous scope.

All 694 tests passed in 696.6741368 seconds under the batch timing override.
Both source builds reproduced 641 authenticated payloads and 543 classes.
The 192-command verification record includes 97 strict commands. The
matched phase sum moved +0.1446113 seconds. M236.23 takes up checked
partition, sort and materialization. M239, M240 and R4.2 remain open.
