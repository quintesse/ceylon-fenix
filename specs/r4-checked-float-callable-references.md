# M218d checked Float callable references

Baseline M218c commit `c055ec2a0ced11a97d2b38cffe04dfd7b07f1be4`.
An application linked to the verified complete Float owner can invoke the
checked Float constructor as a fixed unary value, including an import alias
and a transparent source class alias with one directly forwarded Float
parameter. The source class alias also supports direct construction. Ordinary
nongeneric source constructor and unbound reference controls use the same
checked closure mechanism.

Supported static Float values are `smallest`, `largest`, `parse`, `sum` and
`product`, including checked nested imports. Explicit closed `min<Null>`,
`max<Null>`, `min<Nothing>` and `max<Nothing>` retain their exact static result
and use the existing verified descriptor and native traversal. Applying these
stream callables follows verified public input bindings and preserves physical
Array or List dispatch and deferred listed suppliers.

Fixed required instance methods capture a bound Float receiver once. Unbound
methods acquire the given receiver and return a bound callable. Unbound
properties read the verified member once per invocation. The transparent
source alias can qualify those unbound methods and properties. `equals(Object)`
uses the existing runtime Object transport and the actual Float instance slot.
Selection follows original checked declaration, qualifier, substituted type
and argument identities. The maintained ordinary and registered applications
preserve the 256-line predecessor prefix and observe receiver and argument
effects, original exceptions and actual runtime owners.

The existing source-library callable ABI stays in force independently. Fixed
Float stream callable values can be invoked directly or through immutable
application locals with the same checked signature. Application helper
parameters and results carrying these stream callables, ranged formatter
defaults, escaping polymorphic callables, open Absent forwarding and general
source aliases remain outside this checkpoint.
