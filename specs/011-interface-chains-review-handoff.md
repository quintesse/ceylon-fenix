# M11 independent review handoff

Review the uncommitted M11 implementation against accepted [spec 011](011-interface-chains.md),
[implementor instructions](011-interface-chains-implementation-handoff.md) and
[implementation evidence](../docs/history/milestone-11-interface-chains.md#113-implementation-and-validation-2026-11-01).
Follow AGENTS.md and read PLAN.md first. M1–M10 remain closed at baseline
`8b7315b`; M11 is open. Do not commit or close the milestone.

The starting worktree already contained the accepted M11 planning documents,
history additions and investigation fixtures. Preserve them and all implementation
changes. The original `run.py`, ChainProbe.java, ChainPrototype.java, exact four
candidate files and 25-line oracle remain historical/contract inputs. Only
`production.py` and ProductionAdmission.java are new production acceptance tools.

## Review the implementation

- ScalarLowering registers invocation-owned source types, members and ancestry
  before lowering uses. Inspect root-slot versus source-body identities, nearest
  inherited implementation behavior, exact signatures through intermediate actuals,
  modifier aliases and legal frontend refinement diagnostics.
- Interface parents must be single, non-generic source interfaces. Multiple class
  satisfaction must have disjoint explicit ancestor sets, including empty
  ancestors. Traversal must terminate; no implicit Object/runtime conversions,
  covariance, nullable adaptation or graph widening may reach emission.
- Transitive transport includes mutable reference locals and assignment, explicitly
  required by spec 011. This supersedes M8's immutable-reference-local gate; it
  adds no mutable object state, nullable references or runtime conversion.
- JavaEmitter emits ordinary interface extends and existing defaults; no copied
  bodies, helpers, bridges, receiver wrappers or permanent library ABI. Check
  virtual dispatch from root bodies, lexical this, source maps and physical output.
- CeylonJvmCompiler and its publication/dependency pipeline are unchanged. Audit
  whole-batch rejection, every nested binary collision, dependency rechecks,
  hostile names, isolated javac inputs and nonreplacing publication coverage.

## Review the evidence

Use the exact commands, results, test/command counts and evidence paths in the
M11 history. Re-run the new production runner and appropriate tests independently:

```powershell
$m11Jdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
$env:JAVA_HOME = $m11Jdk
.\gradlew.bat :jvm:test :cli:test :cli:prepareCompiler --offline --console=plain
python specs/experiments/011-interface-chains/production.py --jdk $m11Jdk
git -c core.whitespace=cr-at-eol diff --check
```

The production matrix records parser acceptance, original syntax gating and a
separately invoked semantic check distinctly; a direct semantic result after a
syntax rejection does not mean the compiler reached that pass. API rejection
hooks require no emission/publication; syntax rejection additionally forbids the
semantic checker seam. CLI failures require exit 1, located errors, empty stdout
and no destination or staging residue. Inspect stable frontend codes and exact
map coordinates, not only filename presence.

Check the full spec §5 coverage against the new tests/runner and retained M1–M10
regressions. M8/M9/M10 simple-chain negatives are replaced with real positive
execution controls; diamonds and neighboring exclusions remain. Audit those
replacements rather than quoting old command counts. Actual declaration/member
and same-package renamed-source permutations supplement operand reversal.

Coverage entry points for spec §5:

| Coverage | Implementation evidence to audit |
| --- | --- |
| Graph, signatures and transport | InterfaceChainCompilerTest; production `formal-deep`, `empty`, `depth-actuals`, `long-chain` and `file-order-*` |
| Slot/body identity and dispatch | Focused root/nearest-model/IR assertions; unchanged canonical four-file oracle; generated reflection identity control |
| Effects and abrupt completion | `changing-effects`, `throw-*`, `skipped`; exact stdout/exception assertions with explicit final Java utility |
| Exclusions and semantic diagnostics | Production negative/semantic matrices; parser/syntax/direct-semantic records and stable 350/500/600/9000 code assertions; retained M8–M10 neighboring fixtures |
| Maps and physical output | Six explicit coordinate/predicate assertions, javap over every nested type, no bridge/synthetic flags, class/JAR inventory and java.base jdeps |
| Infrastructure | Every chain binary collision in directory/JAR inputs, hostile dependency names, mutation recheck and publication race tests; existing scalar/interop isolation and publication regression suites |

Report actionable findings with source locations and reproduction evidence.
Append independent review evidence to the M11 history and update PLAN status
only to match observed results. Source/input/hash isolation is not OS-enforced
filesystem or network denial. Zero newly demonstrated complete unchanged original
library implementation closures; no library source/API adaptation or new runtime
input. Milestone closure and commit require later explicit user authorization.
