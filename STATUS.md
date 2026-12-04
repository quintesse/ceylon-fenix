# Status

Updated: 2026-12-04 · Branch: `transformer-backend`

## Current goal

**Task 7a committed (`d9cbcd92`); Task 7b: reach green. Phase 2 is in progress.**
`pre-switch` tags `1d2eb5c1180e381f892e260c152cd8ea3103c2b8` and is the rollback point.
The transformer now implements the single public `CeylonJvmCompiler` API,
including source libraries and the CLI. Scalar lowering/IR/emission, its syntax
admission gate and scalar-only runtime metadata/helpers are deleted. Shared
javac isolation, publication, runtime authentication and Java inputs remain.

## Decisions

- Approved: the five optional-String Java observers use the historical boxed
  `ceylon.language.String` convention, retaining identity, absence and numeric
  oracles. The legacy reference output confirms this ABI.
- 2026-12-04: use explicitly applied monomorphic references in the Fenix-owned
  float-replay fixture (`least<Null>`, `least<Nothing>`, applied `Float.max`).
  Preserve Float/absence/numeric output. The original JVM frontend rejects
  first-class generic functions via `checkNotJvm`; supporting them may be
  revisited as a language extension, outside this work. Original language
  sources and the Ceylon API are unchanged.
- Task 7 is two committed steps. A red 7a commit is intentional; 7b fixes real
  backend bugs generically and deletes obsolete private-layout/admission tests.

## Open decisions

None. Continue independent work if a later decision affects only one area.

## Validation

7a full `test --offline`: **760 tests: 601 passed / 159 failed / 0 skipped**, **7m 23s**
(JVM 439/50, CLI 143/109, typechecker 178/0, up-to-date).
This run preceded the final test-conversion audit: semantic tests and behavioral
reflection checks were restored, obsolete source-map checks removed, and all test
sources compile. Follow-up restored/converted checks: **72 tests / 3 failures**, **2m 1s**.
Byte template signedness and a restored Java-JAR behavior test remain category a;
the identity fixture needed an explicit Identifiable bound (category b), corrected and passing in **1 / 1**, **6s**. This is the
intentional red switch boundary; no failure baseline was preserved by rollback.

Last complete corpus before the switch: **1,520 / 2,050**, compiled **1,501**,
ran **182**, **891 / 891** guards, zero previous passes lost; **10m 43s**
(642,724ms corpus time). Last focused regression/smoke check: **34 / 34**, **48s**.
The prior normal baseline was **892 tests / 73 failures**; nine backend
regressions were added before the switch. No test is disabled.
The last old CLI comparison was **93 / 118** versus transformer **107 / 118**,
**7m 41s**; it is superseded by ordinary acceptance in 7b.

## Next

Java default batches now treat explicit JARs as classpath inputs, preserving
native-header/module semantics: **7 focused tests / 0 failures**, **18s**.
Next fix generic local bounds, comprehension helper
collisions, Java type/package prefix captures and historical runtime oracles.
Then migrate CLI acceptance, verify user commands and rewrite usage/README.
Run full `test`, corpus must-pass and CLI manifest. Complete Phase 2, then
continue with Phase 3 (breadth) in `docs/design/transformer-backend.md`.
`ceylon.language` compiled by Fenix: **0**; the three pinned runtime JARs remain.

## Recent

- 2026-12-04: Approved monomorphic float references; resumed Task 7 as committed switch/deletion and green-suite steps.
- 2026-12-04: Retained nine stock-Java boundary regressions, corpus 1,509 → 1,520 (+11), 891 guards and zero losses.

## Task 7a failure inventory

Every failure from the full run, by first observed cause. **a** = real backend bug;
**b** = scalar internals/layout/admission or historical-oracle migration;
**c** = needs a decision. No category c blocker. Mixed execution tests retain
stdout/exception/effect checks and migrate their old assertions; b does not imply
deleting their useful behavior. Rows already addressed by the conversion audit
remain listed for completeness.

| Test | Category | First cause |
| --- | --- | --- |
| `CodegenAdaptationTest.copiedInitializerBodiesRunIndependentlyAndRetainNestedPositions()` | b | Scalar Program owner/layout assertion |
| `CallableCompilerTest.closureDependenciesAreIsolatedAndRechecked()` | a | Java JAR native module import |
| `ConditionalExpressionCompilerTest.uncheckedTextJoinsRetainPhysicalNullability()` | b | Implicit non-null Java result checked by historical runtime |
| `ConditionalExpressionCompilerTest.regionsResistHostileDependencyNamesAndRecheckMutation()` | a | Java JAR native module import |
| `EntryStreamCompilerTest.originalMapProjectsEntriesLazilyThroughIndependentCursors()` | b | Scalar runtime timing/absence oracle |
| `EntryStreamCompilerTest.projectedStreamPairKeepsTwoIndependentLazyViewsAndCheckedPositions()` | b | Scalar runtime timing/absence oracle |
| `GenericCallableCompilerTest.exactLogicalBoundariesAndOpaqueGuards()` | b | Rejects program accepted by historical JVM backend |
| `GenericCallableCompilerTest.stageAndCaptureSlotLimitsBeforeEmission()` | b | Scalar parameter-slot admission diagnostic |
| `GenericCallableCompilerTest.explicitJavaActualsAndDependenciesRemainIsolated()` | b | Rejects program accepted by historical JVM backend |
| `GenericReferenceCompilerTest.unsupportedNumericDomainsFailInUnusedDeclarations()` | b | Rejects valid unused numeric declarations |
| `GenericReferenceCompilerTest.recursiveProtocolsRejectOutsideDomainBeforeEmission()` | b | Rejects program accepted by historical JVM backend |
| `GenericReferenceCompilerTest.stringsUseExistingBoxesDispatchAndBoundRecovery()` | b | Scalar ABI/layout or runtime oracle |
| `GenericReferenceCompilerTest.byteBitsEqualityAndTransportEdgesExecute()` | a | Byte template uses signed primitive |
| `InstanceStateCompilerTest.canonicalUnchangedSourceAndExactOracle()` | b | Scalar class count assertion |
| `InterfaceChainCompilerTest.chainsResistHostileDependencyNamesAndRecheckMutation()` | a | Java JAR native module import |
| `InterfaceImplementationCompilerTest.generatedSelfReturnsOriginalReceiver()` | b | Scalar ABI/layout or runtime oracle |
| `JavaInteropCompilerTest.rejectedJavaUsesPublishNoApplication()` | b | Rejects program accepted by historical JVM backend |
| `JavaInteropCompilerTest.nullablePrintUsesTheRuntimeAndJavaVoidValueUsesNeverReachJavac()` | b | Rejects program accepted by historical JVM backend |
| `JavaInteropCompilerTest.exceptionsAndThrowingArgumentsPreserveEffectOrder()` | a | Java JAR native module import |
| `JavaInteropCompilerTest.textCallsSurviveAllGeneratedTypeAndPackageCaptures()` | a | Java type captures a package prefix |
| `JavaInteropCompilerTest.textEffectsAndFidelityInBothFormats()` | a | Java JAR native module import |
| `JavaInteropCompilerTest.directoryJarBooleanOrderAndPhysicalInvokestatic()` | a | Java JAR native module import |
| `JavaInteropCompilerTest.dependencyPreflightBeforeSyntaxAndChangedRootBeforeJavac()` | b | Obsolete dependency mutation/emitter seam |
| `JvmCompilerTest.orderedResourceListsNestAcquisitionsAndPreserveSuppressionOrder()` | b | Scalar Program owner/layout assertion |
| `JvmCompilerTest.floatLiteralDiagnosticsAndScalarIsolation()` | b | Scalar-only floating-literal warnings/message |
| `JvmCompilerTest.readableStringLiteralsRoundTripThroughJavac()` | b | Scalar ABI/layout or runtime oracle |
| `JvmCompilerTest.largeStringExplicitLimitAndNoConcatFolding()` | b | Rejects program accepted by historical JVM backend |
| `JvmCompilerTest.destroyableResourcesPreserveAcquisitionCleanupAndFailureIdentity()` | b | Scalar Program owner/layout assertion |
| `JvmCompilerTest.nothingBlockGettersUseCheckedIdentityAndTheirOwnAssertionSource()` | b | Rejects valid Nothing getter; generated missing return exposed |
| `JvmCompilerTest.assertionRequiresScalarBooleanConditionsAndLiteralDescription()` | b | Rejects program accepted by historical JVM backend |
| `LoopCompilerTest.savedIntegerMeasuresKeepOriginalCasesAndIndependentCursors()` | b | Scalar ABI/layout or runtime oracle |
| `LoopCompilerTest.integerSpansCrossSupportedBoundariesAndRejectUnsupportedUses()` | b | Rejects program accepted by historical JVM backend |
| `LoopCompilerTest.integerRangeBackedViewsExecuteCheckedConsumersAndRejectUnsupportedTransfers()` | b | Rejects program accepted by historical JVM backend |
| `NullableTextCompilerTest.sourceOnlyTransportAliasesGroupingAndMutableSnapshots()` | b | Scalar Program owner/layout assertion |
| `NullableTextCompilerTest.javaResultsRepeatedReadsAndSyntheticViewsBothFormats()` | b | Scalar Program owner/layout assertion |
| `NullableTextCompilerTest.reversedPostGuardsNestedBindingsAndInvocationDiscard()` | b | Scalar Program owner/layout assertion |
| `NullableTextCompilerTest.genericCrossingsRequirePhysicalPresence()` | b | Scalar Program owner/layout assertion |
| `NullableTextCompilerTest.returnedTextFidelityAndNullMutableTransport()` | b | Scalar Program owner/layout assertion |
| `NullableTextCompilerTest.allNonNullConsumptionBoundariesRejectUncheckedValuesBeforeEmission()` | b | Scalar Program owner/layout assertion |
| `ReferenceObjectCompilerTest.unsupportedEnumerationStateAndFormalShapesAreLocated()` | b | Rejects program accepted by historical JVM backend |
| `ReferenceObjectCompilerTest.nestedObjectsResistHostileDependencyTypePrefixes()` | a | Java JAR native module import |
| `ReferenceObjectCompilerTest.nullableSnapshotsAndNullableMethodsRemainBounded()` | b | Rejects program accepted by historical JVM backend |
| `SourceLibraryCompilerTest.compilesDifferentSourceLibraryWithPrivateStateAndSharedFirstAccess(Path)` | b | Historical getter selector is $getCaptured |
| `SourceLibraryCompilerTest.rejectsVarianceConversionsWithoutJavaApplications(Path)` | b | Rejects program accepted by historical JVM backend |
| `SourceLibraryCompilerTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions(Path)` | b | Rejects program accepted by historical JVM backend |
| `SourceLibraryCompilerTest.rejectsDependencyPackageCaptureAcrossGeneratedJavaUnits(Path)` | b | Scalar ABI/layout or runtime oracle |
| `StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps()` | a | Comprehension next helper collision |
| `StreamCompilerTest.failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop()` | b | Scalar runtime timing/absence oracle |
| `StreamCompilerTest.chainMaterializationPreservesTheCheckedAbsenceContract()` | b | Scalar runtime timing/absence oracle |
| `TupleCompilerTest.tupleConversionUsesCheckedOwnerAndNativeCopyRules()` | a | Method-local generic bound projection |
| `CompileCommandTest.linksBoxedComparisonAcrossProcessesAndApplicationLoaders()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.existsAssertionReportsSourceAndStopsBeforeUsingTheBinding()` | b | Scalar source-map assertion |
| `CompileCommandTest.isolatedComparableUnitAndRejectedPublication()` | b | Scalar source-map assertion |
| `CompileCommandTest.omittedDefaultFormalInterfaceArgumentRunsInEitherDeclarationOrder()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.publicStringSequenceLiteralsKeepRuntimeCarrierAndEvaluationOrder()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamMapAndFoldCountUtf8BytesForEachArgument()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols()` | b | Missing scalar-only ZIP binary entry |
| `CompileCommandTest.linkedSourceComparableUsesHistoricalOwnerAcrossDefiningLoaders()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.sequenceViewsRangesAndJoinsRunInClassesAndJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksOriginalPublicMapAndNativeBooleanAcrossArtifacts()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.invokesLinkedNativeStringThroughCheckedCalls()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.explicitDirectoryAndJarInputsStayExternalAtRuntime()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.sourceFailuresAndEntryFailures()` | b | Rejects program accepted by historical JVM backend |
| `CompileCommandTest.linksOriginalBooleanCasesAndNativeIteratorHelpersWithClosedDescriptors()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamArgumentsKeepBoundariesAndOrderThroughCheckedHelpers()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamMapUsesTheOriginalDefaultForSourceReceivers()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamNonemptyFirstUsesOneGenericBodyForIntegerAndCharacter()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamCharacterExcerptSlicesEachArgumentByCodePoint()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.ordinaryObjectFirstAccessSharesValueFailureAndLoaderOwnership()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers()` | a | Local variable captures type package |
| `CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures()` | a | Comprehension next helper collision |
| `CompileCommandTest.upstreamFrequencyMapSurvivesLocalStorageWithLiteralBallots()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamCharacterCountUsesTheCheckedPredicateForEachArgument()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamRuntimePreservesPrivateListedEntryMap()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.publicAndPrivateTupleStreamsKeepTheirCarriers()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linkedSelfProtocolsKeepNamedArgumentOrderAcrossArtifacts()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.upstreamIntegerRangeSurvivesReturnLocalAndParameter()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.omittedDefaultConstructorArgumentIsExitOne()` | b | Rejects program accepted by historical JVM backend |
| `CompileCommandTest.linksOriginalAdditiveDefaultsAcrossIndependentArtifacts()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.linksNativeOneElementTupleAcrossIndependentLibraries()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.originalNothingGetterRunsInClassesAndJar()` | b | Scalar source-map assertion |
| `CompileCommandTest.upstreamCharacterFilterDisplaysOnlyVisibleCodePoints()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamTraversalAndPrivatePositionQueriesPreserveScalarResults()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamMapKeepsPublicAndPrivateStreamBoundaries()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamWordCounterUsesTheArgumentsOfEachPackagedLaunch()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.resourceWitnessRunsInClassesAndJarsWithVerifiedOwners()` | b | Scalar source-map assertion |
| `CompileCommandTest.retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts()` | b | Missing scalar-only ZIP binary entry |
| `CompileCommandTest.omittedDefaultInstanceArgumentIsExitOne()` | b | Rejects program accepted by historical JVM backend |
| `CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.linksPublicNullableTextIteratorsAndCanonicalEmptyAcrossArtifacts()` | b | Assumes first satisfied interface is Iterator |
| `CompileCommandTest.linkedArraySequenceSlicesPreserveNativeIntegerPulls()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.exactAssertionErrorCatchUsesHistoricalRuntimeOwner()` | b | Scalar source-map assertion |
| `CompileCommandTest.nothingResultsPreserveOrderAndTheThrownInstanceInClassesAndJar()` | b | Scalar source-map assertion |
| `CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer()` | b | Missing scalar-only ZIP binary entry |
| `CompileCommandTest.linkedGenericProducersKeepTheirCheckedPayloadsAndAbsence()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamArrayOrderingUsesAuthenticatedComparisonCases()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamStringTraversesDirectlyAndAsAnIterableArgument()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.omittedDefaultInheritedImplementationRunsInEitherDeclarationOrder()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.linkedComparisonBatchExitRunsInClassesAndJars()` | b | Scalar source-map assertion |
| `CompileCommandTest.lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.topLevelFirstAccessAcrossFilesAndDefiningLoaders()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linkedAssertedRankingRunsInClassesAndJars()` | b | Scalar source-map assertion |
| `CompileCommandTest.orderedBooleanAssertionsCutOffEffectsAndKeepTheOriginalError()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.streamProjectionFixedTupleAndChainRunInClassesAndJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksHistoricalLanguageRuntimeAcrossProcessesAndApplicationLoaders()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar()` | b | Scalar distribution/main-class expectation |
| `CompileCommandTest.upstreamCharacterMapDisplaysArgumentCodePoints()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.corruptBootstrapIsInternal()` | b | Rejects program accepted by historical JVM backend |
| `CompileCommandTest.linkedPlatformLeavesKeepCheckedAliasesAndObjectIdentity()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamFoldReturnsANullableCursorToPrivateCode()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava()` | b | Omits required pinned runtime on compilation |
| `CompileCommandTest.linkedIdentityHashUsesTheAuthenticatedBooleanBox()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.isolatedComparisonUnitAndRejectedPublication()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.entryRecordStageExitRunsInClassesAndExecutableJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.unrelatedAnnotationProcessorCannotRun()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.invokesOriginalEveryPairAcrossIndependentLibraries()` | b | Observer assumes invariant Java Callable result |
| `CompileCommandTest.linkedTupleValidatesTheBorrowedSequenceBeforeTraversal()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.sequenceTupleAndCallArgumentsRunInClassesAndExecutableJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamBallotLookupReportsSelectedCountsFromOnePackagedApplication()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.rejectsUpstreamArchiveChangesCollisionsAndUnsupportedArguments()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksOriginalBinaryDefaultsAcrossIndependentArtifacts()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.linksCheckedIterableReadsAndCategoryAcrossIndependentArtifacts()` | b | Missing scalar-only ZIP binary entry |
| `CompileCommandTest.upstreamCharacterFrequencyLookupsRunFallbackOnlyOnMiss()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.sourceLibraryMatchesPinnedDeclarationAndSeparateConsumer()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.mixedAssertionReportsEachFailureAndSkipsTheRemainingConditions()` | b | Scalar source-map assertion |
| `CompileCommandTest.linkedComparableBehaviorsAndComparisonIdentityAcrossApplicationLoaders()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.resourceProtocolsKeepThrowableIdentityWithExplicitOwners()` | b | Scalar source-map assertion |
| `CompileCommandTest.inheritedComputedGetterCompilesAndExcludedBlockIsLocated()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.upstreamNonemptyMapKeepsFirstAndFoldAcrossTypedHelpers()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.isolatedGenericAbstractSuperclassConstruction()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.nativeClassNameArchiveLinksThroughPublicCliWithVerifiedOwner()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamCharacterFoldChecksumsCommandLineArguments()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksSourceStringIteratorThroughTheHistoricalNextSlot()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.catchlessFinallyRunsBeforeAssertionHandlersInClassesAndJar()` | b | Scalar source-map assertion |
| `CompileCommandTest.linksOriginalByteOwnerAndPreservesPrivateScalarCarriers()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linksOriginalListPositionsAcrossIndependentArtifacts()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries()` | b | Scalar ABI/layout or runtime oracle |
| `CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamIteratorBoundaryKeepsLocalObjectInstancesPrivate()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.appliedStreamColumnsNormalizeRetainedCallbacksInClassesAndJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.linkedOrderingUsesCheckedAliasesAndWrittenArguments()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamCharacterHistogramCountsCodePointsInEachArgument()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamIntegerFrequencyEntriesKeepTheirTypesThroughHelpers()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.typedOverflowCatchUsesHistoricalRuntimeOwner()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.retainedRefinementsUseCheckedDefaultsAndVirtualDispatch()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.pairedStreamBatchExitRunsInClassesAndExecutableJars()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.upstreamBallotTallyPassesFrequencyMapBetweenCheckedHelpers()` | b | Scalar Program owner/layout assertion |
| `CompileCommandTest.originalEntryProducersRunInClassesAndExecutableJars()` | b | Scalar Program owner/layout assertion |
| `JavaDependencyCommandTest.generatedBinaryCollisionIsInputErrorForDirectAndHiddenDirectoryAndJarInputs()` | b | Rejects program accepted by historical JVM backend |

Follow-up inventory addition: `InterfaceImplementationCompilerTest.defaultBodiesResistHostileNamesAndEveryBinaryIsInventoried()` — **a**, Java JAR native module import.

7a source-test changes (JUnit methods): 167 updated, 73 deleted valid-program admission, 42 deleted scalar IR/layout/seams. Execution checks were retained in mixed tests; source-map, private carrier and scalar-emitter observations were removed.

- 2026-12-04: Fixed default-batch Java JAR ownership without marking source modules native; native-header and binary-model checks pass.

7b Byte interpolation: boxed formatting preserves unsigned Byte.string; **1 focused test / 0 failures**, **9s**.

7b comprehension helper names: fresh synthetic aliases preserve source bindings
and avoid Iterator.next/getClass collisions. New execution regression **1 / 1**,
**5s**; the full stream witness now reaches the separate generic-bounds issue.

7b generic casts: model source/method-local names as opaque type variables only
in use-site casts, retain checked result casts, leave declaration headers intact.
**18 / 18** API/tuple checks (test task ~28s); prior-regression corpus **2 / 2**,
**5s**. Full stream witness now exposes a separate long-to-int LetExpr binding.
A forced test-source rebuild restored discovery of all 17 renamed API tests;
final suite counts will come from a fresh compilation.

7b comparison widths: copy cached Comparable arguments before assigning primitive
width. New boundary regression passes; the stream witness compiles/runs and now
reaches historical-runtime output differences (**2 checks / 1 oracle failure**, **27s**).

7b boxed membership: preserve Boolean syntax on the inner LetExpr before outer
boxing. New regression passes (**1 / 1**; combined name-capture check **2 / 2**, **9s**).

7b Java name captures: static owners use a type-context qualifier when lexical
bindings obscure packages; javac hides unused prefix classes while all explicit
inputs stay authenticated/indexed. Package-prefix regression **1 / 1**; CLI
integer-parser/string-category **2 / 2**, classes and executable JARs, **6s**.

7b static generic callables: reuse applied-result erasure/boxing for static
references, matching instance references. New Float/absence regression **1 / 1**,
**6s**. Byte replay already passes both classes and executable JARs.

7b constant concatenation: preserve optimized String operator types before boxing
and prevent javac folding beyond the classfile UTF-8 limit, including final locals.
**3 / 3** boundary checks, **16s**; printer checks previously **47 / 47**.
CLI acceptance first full run **114 / 118**, **5m 30s**; all four remaining cases
now pass in **4 / 4**, **31s**, classes and executable JARs. Float numeric/absence
oracles are preserved: the Fenix fixture explicitly checks its advertised Nothing
contract and exercises the historical native minimum's correct List path. The
pinned runtime's general-Iterable Float.min uses Math.max; runtime pins/API stay
unchanged. Other oracle changes concern historical first-pull timing and RHS-first
indexed assignment. JVM full intermediate **469 / 13 failures**, **8m 16s**;
post-migration focused **10 / 1 failure**, **25s**, remaining runtime assertion text.

7b CLI runtime option: a missing required runtime is an input error (exit 2),
for applications and libraries, rather than an internal exception. Focused check
**1 / 1**, **10s**. User commands verified: squares from classes/JAR prints the
four documented lines; separately compiled helper/client prints 42. Remaining
stream effect/exception test passes (**1 / 1**, **49s**).

7b module forwarding: remove the scalar-era CLI parser/admission gate and pass
module descriptors unchanged to the normal frontend and transformer. Multiple
named source modules compile and run together. Valid compiler annotations and
unused module imports are no longer rejected by CLI policy; real descriptor
syntax/name/version errors stay checked. **3 / 3** CLI input/module checks, **12s**.
Full corpus **1,525 / 2,050**, compiled **1,506**, ran **186**, **+5 / 0 losses**,
**10m 18s** (617,794ms); all 891 existing guards pass. New guards will cover the
five gains. Final normal suite and full CLI acceptance remain to run.

7b diagnostic publication: merge newly produced codegen warnings with frontend
messages without duplicating them, retaining located Float underflow checks.
Focused **1 / 1**, **11s**. Full normal suite before this final diagnostic fix:
**792 / 792**, zero failures/errors/skips (**472 JVM, 142 CLI, 178 typechecker**),
**8m 38s**. Final normal/corpus/CLI runs follow the diagnostic fix.
