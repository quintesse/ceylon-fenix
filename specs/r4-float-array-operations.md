# R4 M215 public Float Array operations

Link the checked original Array<Float> constructor and ofSize, indexed
read, getFromFirst and mutation to the verified native Array owner.
Support exact Float Array signatures in independent Ceylon libraries,
with identity-preserving widening to List<Float> and Iterable<Float,Null>.
Retain the original native Float copy and initialization semantics and
the original setter body. Preserve private array paths for earlier
products and other supported element types.

Exercise original constructor and call bindings, evaluation order and
single evaluation, signed zero, null reads beyond bounds, Ceylon
assertion failures, assigned-value results and shared array identity.
Use a typed Java observer to check primitive arrays, wrapping and aliasing,
the loaded owner and descriptor, including the separate Java Float and
Double representations. Keep native Array ancestors, other element
types, general Java type adaptation and Array aggregates outside this
group. Preserve predecessors and verify modified-product admission,
ordinary and registered execution, and fresh offline completion.
