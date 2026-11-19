# Investigation of immutable indexing and eager selection

## 2026-11-19 M49 baseline

Fenix was clean at `e1d67a9183ddc5760a211cd385eb5f88ac7078ba`.
The staged CLI under `cli/build/parser/lib/*` was available from the M49
validation on Windows with Temurin 25.0.4.1+1-LTS. These were individual
CLI checks and a control execution. M49's [399-test completion](development-feedback.md#2026-11-19-m49-offline-completion)
remains the latest full-suite measurement.

The original revision is `060c4faecbcf0f334565832354683b4bb1d31e2c`.
`git hash-object` on the bundled files matched the corresponding
`git -C ../ceylon-eclipse rev-parse HEAD:language/src/ceylon/language/<file>`
blobs for List (`4aca2da73ac902f20afcd843cdde9e33f9686015`), Iterable
(`c7384fb54533d990e18bf797639e3d51556f03b2`) and Empty
(`98cfe862ecc3d7dd084c5abc61e033c28dd821e0`). The sibling was read for
source comparison. All CLI commands used local staged JARs.

The checks and compilations below used the staged CLI from the Fenix root.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java $source
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out $app --entry run $source
~~~

The compiled controls ran through the generated Java entry point.

~~~powershell
java -cp "$app/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

| Probe | Observed behavior |
| --- | --- |
| `Integer? indexed(Integer[] seq, Integer index) => seq[index]`, called on `{3,4}.sequence()` at index 1 | Source check exited 0. Compilation exited 1 at 1:51 with `Unsupported JVM scalar syntax: IndexExpression`. Changing only the body to `seq.getFromFirst(index)` compiled; execution printed `4`. Files under `build/post-m49-coordinator/`. |
| `Integer[] xs = {1,2}.sequence(); print(xs[4294967296] else 42);` inside `run` | The checker exited 3. Its cause chain ended in `NumberFormatException` from `Integer.parseInt` in `ExpressionVisitor.refineTypeForTupleElement`. Substituting `#1`, `$1` and `-9223372036854775808` each produced exit 3 and the same exception class. |
| `{Integer+} xs = {1,3,2}; Integer[] saved = xs.select(keep);` with a Boolean predicate printing its argument and accepting `n>1` | Source check exited 0. Compilation exited 1 at 11:23 with `Unsupported JVM scalar expression: QualifiedMemberExpression`. |
| Same fixture using `xs.filter(keep).sequence()` | Source check exited 0; compilation exited 1 at 11:23 with `Iterable defaults on nonempty receivers are unsupported`. Changing only the annotation to `{Integer*}` then compiled and ran. It printed `1\n3\n2\nsaved\n2\n3\n2\n2\n3\n2\n`: three predicate calls before return, then size and elements on each replay. |
| `Integer[] xs = {1,3,2}.sequence()` followed by `xs[1...]`, `xs[...1]`, `xs[2..0]` and `xs[1:1]`, each passed to an Integer[] consumer | Source check exited 0. Compilation exited 1 with an IndexExpression diagnostic for each line. This demonstrates syntax acceptance; native slice edge behavior in the proposal is from source inspection. |
| Pass `Array<Integer>({1,2})` to a `{Integer*}` parameter and read size | Compilation exited 1 at the call, reporting unsupported Array-to-Iterable carrier consumption. The M47 private Array has no general Iterable dispatch surface. |
| Both complete runnable examples in the [proposal](../../specs/jvm-indexed-selection-batch.md) | Each source check exited 0. Their specified JVM outputs are future acceptance targets. |

The latter probe files are in `build/post-m49-eager-planning/`.
The proposed route adds an observable sequence read first, then uses it in
an original eager algorithm. The working possibly-empty composition isolates
the new requirements for dispatch, demand and element-nullability forwarding.
