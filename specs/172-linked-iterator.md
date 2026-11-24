# M172 linked nullable Iterator

Starting from `d858d27b11bb25a31b357ef17d6926d749fb828b`, the
[approved R4 batch](r4-closure-program.md#m172-shared-iterator-finished-and-boxed-nullable-elements)
adds the shared `Iterator<out Element>` formal to the M171 runtime. The
builder reads the byte-pinned original declaration and checks the exact
covariant parameter and formal `Element|Finished next()`. The new
`--iterator` product publishes `ceylon.language.Iterator<Element>` with
`next()Ljava/lang/Object;`, the existing Finished class and singleton,
and the value-equal Integer carrier. It retains the M171 owners and
leaves the previous runtime products available with their pinned payloads.

The entryless source library compiler accepts `--language-runtime <jar>`.
Each `Iterator<Integer?>` edge must resolve to the checked protocol with
the exact applied type. The Java signature uses `Iterator<ceylon.language.Integer>`.
The descriptor erases the element union to Object and the source declaration
map retains `Integer?`, `Integer?|Finished`, and the formal refinement
owner. The producer declares the exact union result. Its private Integer
state records pulls and tracks exhaustible positions. The consumer pulls
once per guard, tests the shared Finished sentinel, then tests null and
unboxes the library Integer. The supplied runtime is verified before
emission and snapshotted for javac. Each library publishes its own
classes and declaration records.

Independently compile the Ceylon producer and consumer, then compile a
Java observer against the resulting two JARs and relocated runtime. Its
trace is `42`, `null`, `finished`, `finished`, with four total pulls.
It also passes an immediately exhausted Ceylon implementation and a
Java implementation with a signed Integer to the Ceylon consumer.
The observer verifies canonical sentinel reference identity and equal
hashes for equal, independently allocated Integer boxes. The Ceylon
consumer compares Integer values recovered from those same shared boxes,
including an unequal case. The class inventory and bytecode give the
actual defining owners and the consumer's interface call.

The boxed Integer equality uses the original same-type value comparison and
signed hash fold. Existing scalar Integer and Float helpers keep their
strict mixed comparison bounds at ±2^53. The Iterator ABI exposes Integer
boxes, with boxed Float and boxed mixed equality deferred. The generic Java
signature supports javac callers. The erased union, Ceylon variance,
nullability and constructor/type descriptors remain unreified in this
projection. Runtime narrowing here observes the singleton and Integer
carrier. Iterable, Singleton, Callable, general artifact-to-artifact Ceylon
lookup, and broader metadata support remain later R4 work.

A String actual fails Ceylon checking. A narrower Integer actual is outside
the shared ABI and receives a source diagnostic. A missing runtime capability,
substituted interface class, duplicate owner, or existing output receives a
diagnostic before publication. The reviewed R4 inventory accounts for the
remaining product omissions.
