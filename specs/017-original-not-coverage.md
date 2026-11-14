# M17 production acceptance coverage

Run from the project root after staging, with JDK 25:

```powershell
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME
```

The default is the complete M17 gate. `--smoke` and `--preflight` are explicitly
incomplete incremental feedback. No historical planning probe is replaced or
rewritten. Commands, elapsed times, stdout/stderr and expected/observed exits go
to a unique `build/acceptance-original-not/` directory. It also records compiler,
fixture and generated artifact hashes. `summary.json` exists only on complete
success. Tests use copied compiler JARs, explicit user files/dependencies, an
empty home and cleared ambient Java options. They do not supply a sibling source
checkout, Ceylon distribution, user repository or network resolver. This is
classpath/argv and source inspection, not an OS filesystem/network access trace.

| Spec 017 §5 boundary | Production assertions |
| --- | --- |
| Raw origin | Repository and copied JAR entry match 716 bytes and the pin. Disposable compiler JARs with changed doc bytes, a still-parseable changed body, or missing resource fail as bootstrap/internal errors (CLI 3), even with a same-path resource in an explicit dependency. Ordinary source failures retain CLI 1 and input failures CLI 2. `OriginalNotTest` additionally injects resources directly at the loader. |
| Checked identity | `ProductionProof` observes the actual compiler checker result, compares the call target, language package member and AST declaration by identity, then checks original `NotOp`, callback/argument identities, line 17 and intact method/parameter metadata after lowering. Repeated public compiles have distinct identities and one user unit. Prepared dependencies retain the handle; `OriginalNotTest` covers implicit and aliased identities through both routes. Public result constructors have no trusted handle. |
| Selection | Canonical implicit, alias, inferred applications, explicit-import-only and no-use controls. Two reference actuals share exactly one mapped original callback site. Genuine `and`, `or`, unrelated bootstrap calls and generic function values stay rejected, including unused/untaken declarations. |
| Impersonation | Reserved package and subpackage fail through API and CLI. Homonym and mixed genuine/user applications execute their own distinct bodies, including an aliased user method. The API forges exactly the resource display path in an ordinary package and verifies escaped user provenance alongside genuine library provenance. A full byte-identical user file retains ordinary documentation rejection. User docs, `tagged`, `since`, parameter docs and modifiers keep ordinary gates. Explicit directory/JAR resources cannot substitute compiler bytes. |
| Runtime behavior | Exact six-line canonical oracle from CLI classes and executable JAR, repeated API class launches, java.base-only dependency closure. `identity-count` checks deferred callback execution, one factory evaluation per stage, repeated use, independent captures and two actual types. Touching the received instance and observing captured instance state proves reference identity; bytecode passes the supplied Object directly. |
| Source attribution | Actual generated Java, inventory and `javap -p -c -l` connect caller/factory/closure/callback/negation. A local Java throwing helper produces the expected trace prefix and no following output; the stack stage frame's Java line maps to original `not.ceylon:17:13`. Canonical generated-line anchors include user `run.ceylon:14`. No numeric helper name is assumed. |
| Domain and diagnostics | Scalar Integer/Boolean/String/String?, nullable source reference and projected callback negatives independently typecheck, then fail located backend admission. Wrong arity, callback input/result, stage argument and result type retain frontend diagnostics. The matrix checks source, line, column, origin and no missing-entry distraction. |
| Whole batch | Every negative is combined with a valid genuine-use entry and tested through fail-fast API hooks in six filename/package/list/declaration-layout variants. CLI negatives include good entries and reverse argv. Four successful CLI physical layouts change filename, package and declaration order with the correct entry. |
| Artifacts | Every canonical generated binary (Program, user class, signatures and closures) is tested against directory and JAR binary collisions. Existing outputs retain hashes. Whole-batch negatives have empty artifact lists and no emission/publication/output. Ordinary JUnit and the required JVM/Java-interop infrastructure gates retain processor isolation, generated-type tracking, javac classpath and atomic publication assertions. |
| Preservation | One already imported original file, one original body, zero source/native adaptations. Raw source and generated inventories are hashed. Compiler resources are needed at compile time; application classes/JAR run with the JDK alone. All other library bodies remain outside M17 execution. Apache-2.0 source header, root LICENSE and the applicable component licenses/ANTLR notice remain in place; compiler JARs carry `META-INF/licenses/`. |

The final candidate also requires the fresh full ordinary JUnit/clean offline
build, complete M16 production gate and predecessor/infrastructure gates from
the development feedback guide. These are sequential, separate gates, not claims
made by the M17 runner. Dated results and paths belong in the M17 history.
