# M39 — listed stream literals and original Iterable.defaultNullElements

Approved for implementation, validation and independent review on 2026-11-19.
Baseline is closed M38 at `5b7a91edcd1aacd810717dafe7c45dad15baee5a`.

**Closed 2026-11-19 after independent round-4 approval and user authorization.**
[Independent approval](../docs/history/milestone-39-listed-stream-defaults.md#2026-11-19-independent-review-round-4) ·
[Milestone closure](../docs/history/milestone-39-listed-stream-defaults.md#2026-11-19-milestone-closure)

## Public acceptance

~~~ceylon
shared void run() {
    {Integer?*} input = {1, null, 3};
    {Integer|String*} output = input.defaultNullElements("missing");
    for (item in output) {
        if (is Integer item) { print(item); }
        else { print(item); }
    }
}
~~~

Class-directory and executable JAR runs under `java.base` exit 0 with empty
stderr and stdout `1\nmissing\n3\n`. A retained-method example also traverses
twice and prints `replacement\nmade\n1\nmissing\n3\n1\nmissing\n3\n`.

## Execution contract

- Positional brace literals work in exact `{E*}` stream contexts. Preserve the
  checker's inferred nonempty type and the element order. Creating the stream or
  acquiring an iterator evaluates no element. Each pull evaluates the next
  expression once, and a fresh traversal evaluates its own elements. Preserve
  lexical bindings, null payloads, exhaustion and abrupt completion.
- Admit exact `Iterable<E,Null>` and `Iterator<E>` with up to two normalized,
  runtime-distinguishable non-null cases from the M38 domain and optional Null.
  Preserve same-type collapse, exact signature checks and source-reference
  identity. Reuse the private JVM carriers and distinguish Finished before
  recovering payloads. Existing selected stream operations participate when
  their required closed transports fit this bound.
- Select and verify the unchanged checked `defaultNullElements` body by
  declaration identity. Lower its `map((elem) => elem else defaultValue)` call
  with virtual dispatch. Evaluate receiver and fallback once in source order.
  The inherited `map` chooses each payload lazily. Direct calls and retained
  closed method values honor exact source refinements of replacement. An
  inherited replacement also honors an exact source refinement of `map`.
- Preserve the frontend Object-bound diagnostic for a null fallback. Checked
  applications requiring three non-null cases, including through reduction,
  report a located backend diagnostic, exit 1 and publish no output.
- Spread and tuple literals, general nonempty stream operations, wider unions,
  general open generic dispatch and nested generators remain outside scope.
  Keep original source and API intact. Expected source credit is 57 original
  bodies including 19 Iterable defaults.

## Implementation and validation

Verify the selected body and its resolved bindings in `VerifiedStreamUnit`.
Extend stream transport and lowering across `ScalarLowering`, `ScalarIr`,
`ExpressionRegions` and `JavaEmitter` as needed. Exercise declaration identity,
virtual map dispatch, lazy pulls, null and Finished, failure and rejection in
the existing typechecker, JVM and CLI stream test families. Run the focused
cases, then one timed fresh offline completion suite on frozen inputs. Record
the candidate identity, test totals, elapsed time and both packaging results.
[Development validation](../docs/usage/development-feedback.md) ·
[Milestone record](../docs/history/milestone-39-listed-stream-defaults.md)
