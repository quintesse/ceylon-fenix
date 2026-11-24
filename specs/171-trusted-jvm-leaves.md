# M171 trusted JVM leaves

The [approved R4 batch](r4-closure-program.md#m171-trusted-jvm-leaves-in-a-linked-runtime)
starts at Fenix `c39a473be843d998e00d465a6668869b2ad251e5`. The new
`LanguageLibraryBuilder --jvm-leaves` product extends the verified boxed
ordering product with two classes. It consumes the already bundled, unchanged
`identityHash.ceylon` and `infinity.ceylon` at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Checked Ceylon declaration | Selected JVM body | Shared binding |
| --- | --- | --- |
| `Integer identityHash(Identifiable)` | `System.identityHashCode(identifiable)` with a public static `(Ljava/lang/Object;)I` symbol in `java.base` | `ceylon.language.identityHash_.identityHash(Ljava/lang/Object;)J` |
| `Float infinity` | `Double.positiveInfinity` bound to public static final `Double.POSITIVE_INFINITY:D` in `java.base` | `ceylon.language.infinity_.get_()D` |

The builder pins the whole files before checking. Its trusted bootstrap sets
the JVM backend on those two units and attaches only the required Java owner
and member models. A JDK 25 `JavacTask` with empty application inputs reads the
public platform symbols. The ordinary semantic phases resolve the actual block
imports, owner and member references and typecheck the bodies. The projection
requires the language module's checked native header, that header's JVM
implementation, the checked body return, the scoped import and the resolved
member declaration. Same-named JS implementations cannot supply JVM output.
This bounded model does not attempt general Java inheritance, nullability,
ordinary source platform imports or native-body lowering. Ordinary application
checking retains its existing rejection of user native declarations.

The runtime emitter widens Java `int` to Ceylon `Integer` with `i2l`, preserving
the sign and reference identity. The getter emits the actual Java field name;
javac can inline that constant inside the getter. Binding and source-map
records account for both projections. Independent compiler-side pins verify
every runtime entry at publication and when taking a local input snapshot.

Compile Ceylon applications with `--language-runtime <jvm-leaves.jar>` and
include the runtime on the launch classpath. Direct positional `identityHash`
on an admitted source instance or proven `Identifiable` parameter and reads
of the checked `infinity` value call the shared runtime. An explicit import
alias can resolve a native overload in the neutral application model. The
linker recognizes it by the same checked header identity. Existing products
and embedded scalar programs still use their previously supported infinity
literal path. A call to the original `identityHash` requires the new runtime.

The witness passes the same Ceylon `Tag` reference twice and checks
`infinity > 1.0`. A separately compiled Java observer uses the same Ceylon
instance on the emitted Ceylon function, the runtime function and the JDK
identity hash. It checks the raw infinity bits and actual runtime JAR origins.
Classfile and source maps establish both shared call sites and the signed
widening. Failures exercise missing or wrong semantic inputs, an altered
source, untrusted native admission, missing runtime capability and a spoofed
runtime whose reported manifest matches its substituted class. Rejection
precedes artifact publication.

The [R4 target inventory](../docs/history/r4-inventory.md) remains the full
target reconciliation. Apply the two source and owner additions in the
[M171 record](../docs/history/milestone-171-trusted-jvm-leaves.md) to the ordering
baseline. Iterator, broader collection and metamodel lowering, module/package
descriptors and other unbuilt target paths remain open.
