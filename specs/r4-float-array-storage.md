# R4 M214 native Float Array storage group

Publish the first runnable group from the pinned native Array source.
Use its original owner, storage fields, classification, Iterable/List/Array
copy constructors, size initializer, factories, indexed access, cursor
and List rest forwarding. The closed descriptor scope covers Ceylon
Float, Java Float and Java Double. Reuse the existing descriptor, metadata,
List, Iterable, Iterator, BaseIterator, canonical Finished, and runtime
array-size owners. Preserve the original named-constructor metadata.

Build the group from local pinned or generated sources with an empty
sourcepath and module path. Reconcile required JVM classes and descriptors
and verify the published runtime and owning loader. Exercise double and
float storage, exact boxes, copy and alias behavior, List and Iterable
read order, live rest, captured bounds, canonical exhaustion, plain
negative-zero storage and the original ofSize negative-zero outcome.
Check refusal of unsupported descriptors and altered artifacts.

Preserve prior runtime products and the unchanged Ceylon Array API.
The linked Ceylon Array constructors, mutation, primitive conversion and
native aggregate calls follow in later milestones. The remaining Array
parents, methods, representations and metadata stay in the coverage
record. Run the focused case, fresh clean suite and matched growth review.
