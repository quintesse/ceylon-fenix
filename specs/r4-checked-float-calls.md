# M218b checked Float calls and Object equality

Baseline is M218a commit `10b0771328a91f2e70a2d77ef8b63a8a26e90065`.
This checkpoint uses the verified complete Float runtime to compile direct
ordinary and specified named calls to the checked Float constructor, instance
methods and static functions. Nested explicit imports resolve the actual Float
static declarations by model identity. Their existing ABI and result carriers
apply. The formatter keeps its existing default evaluation. Written arguments
evaluate once in source order, after the receiver where present, before a call
arranges values into formal order.

The checked Float.equals(Object) slot accepts nonnumeric Ceylon values, including
independently compiled source objects. An explicit non-null Ceylon Object
signature transports admitted references and genuine runtime boxes for scalar
values. Source libraries can carry that value in an initialized immutable
Object local. The Float receiver uses its verified equals(Object) method. Existing
mixed numeric equality behavior remains symmetric at the pinned precision
boundaries. The maintained witness checks abrupt ordering, name shadowing, and
front-end rejection of null.

The 173 prior observations and M218a runtime bytes remain the baseline. Source class-alias declarations, general
callable references including defaulted arities, application-local Float stream
producers, and generic reified Absent forwarding remain separate M218 work.
M219 follows their completion.


## Clean test worker admission

In a joint clean check, JVM test compilation runs after the CLI staging
and test class preparation tasks when those tasks are already scheduled.
This ordering gives the CLI test worker an opportunity to start before
all JVM test forks request workers. Standalone JVM tests keep their
own task graph. The global four-worker limit, per-task fork limits,
JUnit thread settings, test discovery and completion command remain
as specified in the development guide.
