# M38 — bounded heterogeneous unions and original Iterable.reduce

Approved for implementation, validation and independent review on 2026-11-18.
Baseline is closed M37 at `77986f1171daff4e9e07b374fa19280e46ac0af5`.

**Closed 2026-11-19 after independent round-4 verification and user
authorization.** [Independent approval](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-19-independent-verification-of-canonical-timing) ·
[Milestone closure](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-19-milestone-closure)

## Public acceptance example

~~~ceylon
class Numbers(Integer count) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() => Cursor(count);
}
class Cursor(Integer count) satisfies Iterator<Integer> {
    variable Integer i=0;
    shared actual Integer|Finished next() {
        i++;
        if (i<=count) { return i; }
        return finished;
    }
}
String join(String|Integer partial,Integer next) {
    print("step");
    if (is Integer partial) {return partial.string+next.string;}
    else {return partial+next.string;}
}
void show(String|Integer|Null result) {
    if (is Integer result) {print(result);}
    else if (is String result) {print(result);}
    else {print("empty");}
}
shared void run() {
    show(Numbers(0).reduce<String>(join));
    show(Numbers(1).reduce<String>(join));
    value use=Numbers(3).reduce<String>;
    show(use(join));
}
~~~

The class-directory and executable JAR entry points must run under `java.base`,
exit 0, and emit `empty\n1\nstep\nstep\n123\n` with empty stderr.

## Execution contract

- Admit normalized closed unions of up to two distinct, runtime-distinguishable
  non-null M37 types plus optional Null in ordinary function parameters and
  results, locals and callbacks. Preserve the checker's normalized identity,
  including same-type collapse and exact signatures across erased boundaries.
  Support positive and negated single exact-case type guards, with the checked
  branch narrowing and complement. Preserve reference identity and primitive
  values. Evaluate the tested expression once.
- Execute the unchanged checked original `Iterable.reduce<Result>` on exact
  Null-absent M37 streams. Element and Result each remain in the M37 domain.
  Support direct and retained exact closed method values and alpha-renamed
  exact source refinements with virtual dispatch. Select by original declaration
  identity and verify the iterator, pull, callback and owner-Absent assertion
  in the original checked body. The open accumulator remains opaque to that
  body.
- Acquire one iterator and seed with the first real payload, including null.
  On empty return null. On a singleton return its payload and invoke no
  callback. Combine successive payloads in order and propagate failures
  before further pulls. Check the genuine Finished singleton before payload
  recovery. Preserve ordinary receiver and argument evaluation order.
- Exercise homogeneous collapse, null seed, changing accumulator case,
  retained and virtual calls, source-reference identity, numeric case
  discrimination, signed zero, single evaluation and abrupt completion.
  Ill-typed callbacks retain frontend diagnostics. Unsupported types or tests
  in otherwise checked code produce a located backend diagnostic, exit 1
  and no publication, including when found in unused bodies.
- Three distinct non-null cases, heterogeneous stream element applications,
  nonempty stream contracts, general open union admission and general reified
  tests are outside scope. Preserve bundled sources, public library API and
  native code. Expected source credit is 56 original bodies, including 18
  Iterable defaults, across 27 complete files and five intact selected-body files.

## Implementation and validation

Extend the checked-body verifier and StreamProtocolTest, then follow the type
through ScalarLowering, ScalarIr, ExpressionRegions and JavaEmitter. Reuse
private primitive carriers where appropriate. Prove same-name isolation,
selective original-body emission and located failures. Extend StreamCompilerTest
and the shared streams fixture used by CompileCommandTest for class-directory
and executable JAR validation. Update source accounting, usage, plan and
dated validation evidence.

On the baseline the public example typechecks and fails JVM compilation with
located unsupported-union diagnostics and no output. Run focused checks during
edits and the appropriate timed, fresh offline suite on the frozen candidate.
Record the candidate identity, environment, commands, totals, elapsed time and
packaged results for independent review.
[Development validation](../docs/usage/development-feedback.md).
