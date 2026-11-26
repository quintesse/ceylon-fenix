# M207 linked Float parse result

A source library compiled against the verified Float parse-result runtime
can expose the exact checked `Float|ParseException` result and take the
same union as an input. A separately compiled Ceylon library narrows each
arm with a checked type test and reads the narrowed value or message.
The JVM applies the Object descriptor to the union. Its alternatives
are the runtime Float box and the runtime ParseException instance.
Forwarding the checked union preserves the reference of either arm.

Construct ParseException through the verified projection of its pinned
Ceylon constructor and inherited Exception message behavior. Keep the
original ParseException.ceylon declaration byte-identical. Verify the
existing constructor and message descriptors, the two public Float box
operations, and the nominal descriptor factory against the same runtime
owners. Direct source-library signatures may also expose the checked
ParseException class. The descriptor factory confirms nominal class
identity. General heterogeneous union reification is separate.

Verify the ordinary and registered class origins, signed-zero payload
and Unicode message across separate producer and consumer compilation.
Check that the emitted tests and casts name the runtime classes. Refuse
null and lookalike types before publication. Refuse missing, modified
or substituted runtime payloads. Preserve the verified predecessor
products and extend the existing Float witness family by reusing its
producer, consumer, observer and packaged launch setup.

This milestone establishes the result carrier and checked constructor.
Parsing text and the Float.parse entry point belong to M209. Run the
canonical clean offline validation and runtime growth comparison
against M206 and the matched batch baseline.
[Approved scope](r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
