# Javac surface used by compiler-java

Reference: `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/*.java` at
`060c4faecbcf0f334565832354683b4bb1d31e2c` (79 top-level Java files). Counts below are lexical
occurrences excluding comments; imports count import statements. The build never reads the reference checkout.
The Fenix-owned syntax API is implemented independently in `org.eclipse.ceylon.fenix.javatree`.

## Factories

46 direct `make().X(...)` factories; `Import` and `Continue` also occur through `at(node)`.
Every factory below exists. All source-producing factories have javac compile/run coverage; `LetExpr` and `Erroneous` are tested for explicit printer rejection. Imported visitor-only nodes
also have factories and compile/run coverage (`Skip`, `Assert`, `Parens`, `Synchronized`).

| API | Uses | Shim / printer coverage |
| --- | ---: | --- |
| `Annotation` | 22 | Matching syntax factory and Java source |
| `AnonymousClassDef` | 7 | Matching syntax factory and Java source |
| `Apply` | 194 | Matching syntax factory and Java source |
| `Assign` | 126 | Matching syntax factory and Java source |
| `Assignop` | 2 | Matching syntax factory and Java source |
| `Binary` | 130 | Matching syntax factory and Java source |
| `Block` | 73 | Matching syntax factory and Java source |
| `Break` | 7 | Matching syntax factory and Java source |
| `Case` | 11 | Matching syntax factory and Java source |
| `Catch` | 5 | Matching syntax factory and Java source |
| `ClassDef` | 2 | Matching syntax factory and Java source |
| `Conditional` | 27 | Matching syntax factory and Java source |
| `DoLoop` | 4 | Matching syntax factory and Java source |
| `Erroneous` | 5 | Both overloads; printer fails clearly |
| `Exec` | 107 | Matching syntax factory and Java source |
| `ForLoop` | 2 | Matching syntax factory and Java source |
| `ForeachLoop` | 2 | Matching syntax factory and Java source |
| `Ident` | 28 | Matching syntax factory and Java source |
| `If` | 46 | Matching syntax factory and Java source |
| `Indexed` | 11 | Matching syntax factory and Java source |
| `Labelled` | 10 | Matching syntax factory and Java source |
| `LetExpr` | 28 | All five overloads; statement hoisting/private helpers in LetExprLowering; raw printer rejects |
| `Literal` | 196 | Object and TypeTag overloads; escapes, limits, NaN/infinity |
| `MethodDef` | 7 | With and without receiver parameter |
| `Modifiers` | 69 | With and without annotations |
| `NewArray` | 45 | Matching syntax factory and Java source |
| `NewClass` | 33 | Matching syntax factory and Java source |
| `QualIdent` | 47 | Expression / qualified Name; qualified names replace `.tsym` |
| `Return` | 81 | Matching syntax factory and Java source |
| `Select` | 9 | Matching syntax factory and Java source |
| `Switch` | 5 | Matching syntax factory and Java source |
| `Throw` | 16 | Matching syntax factory and Java source |
| `TopLevel` | 1 | Matching syntax factory and Java source |
| `Try` | 1 | With and without resources |
| `Type` | 149 | Syntax expression identity; semantic queries use checked Ceylon models |
| `TypeApply` | 22 | Matching syntax factory and Java source |
| `TypeArray` | 31 | Matching syntax factory and Java source |
| `TypeBoundKind` | 7 | Matching syntax factory and Java source |
| `TypeCast` | 94 | Matching syntax factory and Java source |
| `TypeIdent` | 20 | Matching syntax factory and Java source |
| `TypeParameter` | 3 | With and without annotations |
| `TypeTest` | 11 | Matching syntax factory and Java source |
| `Unary` | 28 | Matching syntax factory and Java source |
| `VarDef` | 45 | Matching syntax factory and Java source |
| `WhileLoop` | 3 | Matching syntax factory and Java source |
| `Wildcard` | 7 | Matching syntax factory and Java source |
| `Import` (via `at`) | 1 | Matching syntax factory and Java source |
| `Continue` (via `at`) | 1 | Matching syntax factory and Java source |

## Every langtools import

Paths below are relative to `org.eclipse.ceylon.langtools.tools.javac`. Parentheses are import counts.

| API (import count) | Shim coverage / port action |
| --- | --- |
| `code.BoundKind` (2) | EXTENDS / SUPER / UNBOUND |
| `code.Flags` (11) | Historical flag bits; Java modifiers, varargs; internal bits are not printed |
| `code.Scope.ImportScope` (1), `code.Scope.StarImportScope` (1) | Deleted; compilation units retain syntax, source file and line map |
| `code.Symbol.ClassSymbol` (1), `code.Symbol.PackageSymbol` (1), `code.Symbol.TypeSymbol` (1), `code.Type` (1) | No semantic javac model: use named type expressions; No semantic javac model; checked declarations and qualified names |
| `code.Symtab` (2) | All members in the table below are JCExpression type names |
| `code.TypeTag` (5) | Primitive, literal and remaining historical type tags |
| `jvm.ClassWriter` (1), `jvm.Target` (2), `main.Option` (3) | Fork target/options/classwriter plumbing: Deleted in Task 2 |
| `tree.JCTree` (20) | Tree hierarchy, positions, tags and visitor dispatch |
| `tree.JCTree.Factory` (2), `tree.JCTree.LetExpr` (2), `tree.JCTree.Tag` (3), `tree.JCTree.TypeBoundKind` (1) | Factory, Tag, LetExpr, TypeBoundKind mirror the syntax API |
| `tree.JCTree.JCAnnotation` (28), `tree.JCTree.JCArrayAccess` (1), `tree.JCTree.JCArrayTypeTree` (1), `tree.JCTree.JCAssert` (1), `tree.JCTree.JCAssign` (4), `tree.JCTree.JCAssignOp` (1), `tree.JCTree.JCBinary` (4), `tree.JCTree.JCBlock` (8) | Nested JCTree classes, public fields, Visitor, tags; every imported node is represented |
| `tree.JCTree.JCBreak` (1), `tree.JCTree.JCCase` (4), `tree.JCTree.JCCatch` (3), `tree.JCTree.JCClassDecl` (3), `tree.JCTree.JCCompilationUnit` (3), `tree.JCTree.JCConditional` (2), `tree.JCTree.JCContinue` (1), `tree.JCTree.JCDoWhileLoop` (1) | Nested JCTree classes, public fields, Visitor, tags; every imported node is represented |
| `tree.JCTree.JCEnhancedForLoop` (1), `tree.JCTree.JCErroneous` (1), `tree.JCTree.JCExpression` (33), `tree.JCTree.JCExpressionStatement` (4), `tree.JCTree.JCFieldAccess` (5), `tree.JCTree.JCForLoop` (2), `tree.JCTree.JCIdent` (6), `tree.JCTree.JCIf` (3) | Nested JCTree classes, public fields, Visitor, tags; every imported node is represented |
| `tree.JCTree.JCImport` (2), `tree.JCTree.JCInstanceOf` (1), `tree.JCTree.JCLabeledStatement` (1), `tree.JCTree.JCLiteral` (3), `tree.JCTree.JCMethodDecl` (6), `tree.JCTree.JCMethodInvocation` (5), `tree.JCTree.JCModifiers` (2), `tree.JCTree.JCNewArray` (5) | Nested JCTree classes, public fields, Visitor, tags; every imported node is represented |
| `tree.JCTree.JCNewClass` (6), `tree.JCTree.JCParens` (1), `tree.JCTree.JCPrimitiveTypeTree` (3), `tree.JCTree.JCReturn` (4), `tree.JCTree.JCSkip` (1), `tree.JCTree.JCStatement` (14), `tree.JCTree.JCSwitch` (3), `tree.JCTree.JCSynchronized` (1) | Nested JCTree classes, public fields, Visitor, tags; every imported node is represented |
| `tree.JCTree.JCThrow` (6), `tree.JCTree.JCTry` (2), `tree.JCTree.JCTypeApply` (1), `tree.JCTree.JCTypeCast` (1), `tree.JCTree.JCTypeParameter` (6), `tree.JCTree.JCUnary` (3), `tree.JCTree.JCVariableDecl` (13), `tree.JCTree.JCWhileLoop` (1) | Nested JCTree classes, public fields, Visitor, tags; every imported node is represented |
| `tree.JCTree.JCWildcard` (1) | Nested JCTree classes, public fields, Visitor, tags; every imported node is represented |
| `tree.Pretty` (1) | Pretty removed; output-offset instrumentation deferred (D1) |
| `tree.TreeCopier` (1) | InitializerBuilder constructor copies use TreeTools; positions retained |
| `tree.TreeMaker` (3) | All inventoried syntax factories and overloads |
| `util.Context` (7), `util.List` (21), `util.ListBuffer` (24), `util.Name` (10), `util.Names` (3), `util.Position` (3), `util.Position.LineMap` (2) | Cons List, stable ListBuffer snapshots, interned Names, typed Context, positions and LineMap |
| `util.Convert` (1), `util.DiagnosticSource` (1), `util.JCDiagnostic` (1), `util.Log` (2), `util.Options` (4) | Compiler logging/options/numeric conversion: adapt/Deleted in Task 2 |

## Every `syms().member`

All 144 members (308 uses) are type-expression fields. Names are taken from the pinned
legacy Symtab, including metadata/serialization names. Primitives use TypeIdent, references use
qualified Select/Ident trees. Each member below carries its individual use count.

| API (use count) | Shim coverage |
| --- | --- |
| `annotationType` (2), `autoCloseableType` (2), `booleanObjectType` (1), `booleanType` (11), `byteType` (6), `ceylonAbstractCallableType` (4), `ceylonAbstractIterableType` (2), `ceylonAbstractIteratorType` (2) | Named Java type expression |
| `ceylonAbstractTypeConstructorType` (2), `ceylonArrayIterableType` (1), `ceylonArrayType` (1), `ceylonAssertionErrorType` (2), `ceylonAtAliasType` (1), `ceylonAtAnnotationInstantiationTreeType` (1), `ceylonAtAnnotationInstantiationType` (1), `ceylonAtAnnotationType` (1) | Named Java type expression |
| `ceylonAtAnnotationsType` (1), `ceylonAtAttributeType` (2), `ceylonAtBooleanExprsType` (1), `ceylonAtBooleanValueType` (1), `ceylonAtCaseTypes` (1), `ceylonAtCeylonType` (1), `ceylonAtCharacterExprsType` (1), `ceylonAtCharacterValueType` (1) | Named Java type expression |
| `ceylonAtClassType` (1), `ceylonAtCompileTimeErrorType` (1), `ceylonAtConstructorName` (1), `ceylonAtContainerType` (1), `ceylonAtDeclarationExprsType` (1), `ceylonAtDeclarationReferenceType` (1), `ceylonAtDeclarationValueType` (1), `ceylonAtDefaultedType` (1) | Named Java type expression |
| `ceylonAtDynamicType` (1), `ceylonAtEnumeratedType` (1), `ceylonAtEnumerationReferenceType` (1), `ceylonAtFinalType` (1), `ceylonAtFloatExprsType` (1), `ceylonAtFloatValueType` (1), `ceylonAtFunctionalParameterType` (1), `ceylonAtIgnore` (1) | Named Java type expression |
| `ceylonAtImportType` (1), `ceylonAtIntegerExprsType` (1), `ceylonAtIntegerValueType` (1), `ceylonAtJpa` (1), `ceylonAtLocalContainerType` (1), `ceylonAtLocalDeclarationType` (1), `ceylonAtLocalDeclarationsType` (1), `ceylonAtMemberType` (2) | Named Java type expression |
| `ceylonAtMembersType` (1), `ceylonAtMethodType` (1), `ceylonAtModuleType` (1), `ceylonAtNameType` (1), `ceylonAtNamedArgumentType` (1), `ceylonAtNoInitCheckType` (1), `ceylonAtNonNullType` (1), `ceylonAtNullableType` (1) | Named Java type expression |
| `ceylonAtObjectExprsType` (1), `ceylonAtObjectType` (1), `ceylonAtObjectValueType` (1), `ceylonAtPackageType` (1), `ceylonAtParameterValueType` (1), `ceylonAtSatisfiedTypes` (1), `ceylonAtSequencedType` (1), `ceylonAtSetterType` (1) | Named Java type expression |
| `ceylonAtStringExprsType` (1), `ceylonAtStringValueType` (1), `ceylonAtTransientType` (1), `ceylonAtTypeAliasType` (1), `ceylonAtTypeInfoType` (1), `ceylonAtTypeParameter` (1), `ceylonAtTypeParameters` (1), `ceylonBooleanType` (1) | Named Java type expression |
| `ceylonByteType` (1), `ceylonCharacterType` (7), `ceylonConstantIterableType` (1), `ceylonEnumeratedTypeErrorType` (1), `ceylonExceptionType` (2), `ceylonFinishedType` (2), `ceylonFloatType` (1), `ceylonGetterBooleanType` (1) | Named Java type expression |
| `ceylonGetterByteType` (1), `ceylonGetterCharType` (1), `ceylonGetterDoubleType` (1), `ceylonGetterFloatType` (1), `ceylonGetterIntType` (2), `ceylonGetterLongType` (1), `ceylonGetterType` (1), `ceylonInitializationErrorType` (2) | Named Java type expression |
| `ceylonIntegerType` (4), `ceylonMemberImplType` (1), `ceylonMemberType` (3), `ceylonMetamodelType` (1), `ceylonOuterImplType` (1), `ceylonOuterType` (1), `ceylonReachableReferenceType` (6), `ceylonReifiedTypeType` (1) | Named Java type expression |
| `ceylonSerializableType` (1), `ceylonSerializationProxyType` (1), `ceylonSerializationType` (2), `ceylonStringType` (1), `ceylonTupleType` (5), `ceylonTypeDescriptorType` (5), `ceylonUninitializedLateValueType` (1), `ceylonUninitializedMethodErrorType` (1) | Named Java type expression |
| `ceylonUninvokableErrorType` (1), `ceylonUnresolvedCompilationErrorType` (1), `ceylonUtilType` (2), `ceylonVariableBoxBooleanType` (1), `ceylonVariableBoxByteType` (1), `ceylonVariableBoxDoubleType` (1), `ceylonVariableBoxIntType` (1), `ceylonVariableBoxLongType` (1) | Named Java type expression |
| `ceylonVariableBoxType` (1), `ceylonVarianceType` (3), `charType` (5), `characterObjectType` (1), `classType` (2), `deprecatedType` (1), `doubleObjectType` (1), `doubleType` (2) | Named Java type expression |
| `elementTypeType` (1), `errorType` (1), `exceptionType` (1), `floatType` (1), `intType` (23), `iterableType` (2), `listType` (2), `longObjectType` (1) | Named Java type expression |
| `longType` (10), `mapType` (2), `methodHandlesType` (2), `objectType` (43), `overrideType` (1), `repeatableType` (1), `retentionPolicyType` (1), `retentionType` (1) | Named Java type expression |
| `serializableType` (4), `setType` (2), `shortType` (3), `stringType` (14), `systemType` (1), `targetType` (1), `throwableType` (5), `voidType` (1) | Named Java type expression |

## Utility and semantic uses

| API | Uses | Coverage / Task 2 adaptation |
| --- | ---: | --- |
| `Symbol` | 3 | Import qualifier tokens; TypeSymbol (4), ClassSymbol (2), PackageSymbol (2); `.tsym` (58); named syntax plus Ceylon-model lookups replace symbols |
| `Type` | 17 | Javac Type: 16 fully qualified references plus Naming import; model Type is a separate API |
| `Flags` | 196 | `ABSTRACT` (3), `ANNOTATION` (4), `FINAL` (51), `INTERFACE` (8), `NATIVE` (6), `PARAMETER` (1), `PRIVATE` (31), `PROTECTED` (4), `PUBLIC` (22), `STATIC` (18), `STRICTFP` (10), `SYNCHRONIZED` (5), `TRANSIENT` (7), `VARARGS` (7), `VOLATILE` (5), `toString` (3); historical bit values; printer handles declaration modifiers/varargs |
| `TypeTag` | 34 | `BOOLEAN` (8), `BOT` (2), `BYTE` (2), `CHAR` (4), `DOUBLE` (2), `FLOAT` (2), `INT` (4), `LONG` (2), `SHORT` (2), `VOID` (1); literal/primitive tags |
| `Name` | 62 | Interned CharSequence/element Name; Names.fromString and constructor/this/super/empty names |
| `Names` | 11 | Context-local intern table |
| `List` | 1685 | nil/of/from, head/tail, iteration, append/prepend/reverse and java.util.List reads |
| `ListBuffer` | 516 | Append/prepend, appendList, snapshot toList, queue and iteration |
| `Position` | 17 | NOPOS/FIRSTPOS, makeLineMap, LineMap lookup with CRLF and optional tab expansion |
| `Context` | 24 | Typed Key and Class service registration |

Task 2 semantic adaptations (no javac Symbol/Type/Scope emulation):
- `AbstractTransformer.makeIdent/makeJavaType`, `Naming.makeIdent`, annotation helpers and `.tsym` selections use fresh qualified syntax via `TreeTools.typeName`, at the current maker position.
- `javacCeylonTypeToProducedType`, `javacJavaTypeToProducedType`, `javacJavaTypeDeclaration` query checked Ceylon model packages/declarations via `CeylonModelLoader`; missing models fail explicitly (D2).
- ExpressionTransformer/StatementTransformer local `ceylonType`/`javaType` values are `JCExpression` names; TransformedType uses primitive syntax tags, not attributed symbols.
- CeylonCompilationUnit has no javac package/import scopes. TreeValidator traverses syntax; InitializerBuilder copies syntax and every `pos` with TreeTools.
- ClassWriter/FileObject fork wrappers, Target branches, javac options and repository/archive support are deleted. AssertionBuilder reads standard JavaFileObject text; CeylonLog retains source/position diagnostics.
- The 13 `recovery/` files compile (only Errors needs a Context import change). Task 2 adds the omitted direct `syms.ceylonLazyIterableType`: **145** named fields total; its qualified name is tested.
- The empty root qualifier prints without a leading dot. Apply/NewClass keep the approved shim's null argument-list normalization. Task 4 wires the separate TransformerJvmCompiler and lowers LetExpr by conservative hoisting/private helpers; raw printer rejection remains intact.

## Deferred

- **D1 — JavaPositionsRetriever:** mapping printed Java offsets/lines back to Ceylon needs printer instrumentation; retrieval/output APIs throw `UnsupportedOperationException("Fenix: Java output position mapping needs printer instrumentation")`. Source-tree `pos`, line maps and source-node collection remain intact.
- **D2 — unavailable checked models:** Task 4 resolves java.base type headers generically on demand through stock javac Elements/Types (JdkModelProjection); no per-type adapters. Java member requests throw `UnsupportedOperationException("Fenix: D2 ...")`. Full JDK/dependency members, non-java.base models, serialization, compiler-runtime `Getter*` models and repeatable annotation containers remain deferred; supplied checked declarations resolve directly. Phase 3 will port the full model loader.
- **D3 — unqualified generic calls:** CallBuilder, default-argument delegates and generic setters use TreeTools.apply, which throws `UnsupportedOperationException("Fenix: unqualified generic invocation needs a model-derived receiver")` for bare explicit-type method calls. Qualified calls and this/super constructor calls retain their syntax; model-derived receiver selection remains to be ported.
- **D4 — LetExpr helper limits:** helper extraction rejects writes to enclosing local bindings and result types unavailable from syntax/enclosing expected type, with `UnsupportedOperationException("Fenix: D4 LetExpr ...")`. Hoisting supports local updates when evaluation order allows. Broader normalization/type propagation awaits corpus evidence.
