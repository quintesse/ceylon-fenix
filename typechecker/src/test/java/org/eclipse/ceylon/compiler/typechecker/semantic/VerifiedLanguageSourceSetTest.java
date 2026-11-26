package org.eclipse.ceylon.compiler.typechecker.semantic;

import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.BackendSelection.*;
import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Disposition.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifiedLanguageSourceSetTest {
    private static final String SOURCE = "language/src/ceylon/language/";
    private static final String JAVA = "language/runtime/ceylon/language/";
    private static final String FIXTURES = "org/eclipse/ceylon/fenix/pinned-language/";

    @Test
    void checksOriginalJvmUnitsAndSelectsNativeBranchesAndCounterparts(@TempDir Path root) throws IOException {
        var applicationDiagnostics = checkApplicationSources();
        stageSources(root);
        var result = VerifiedLanguageSourceSet.check(root);
        var diagnostics = result.units().stream().flatMap(unit -> unit.diagnostics().stream()).toList();
        assertTrue(result.successful(), diagnostics::toString);
        assertTrue(diagnostics.isEmpty(), diagnostics::toString);
        assertEquals(applicationDiagnostics, checkApplicationSources());
        assertEquals(257, result.sourceDigests().size());
        assertEquals(223, result.units().size());
        assertEquals(116, result.units().stream().mapToInt(unit -> unit.platformUses().size()).sum());
        var metadata = result.descriptors();
        assertEquals(7, metadata.sourceDigests().size());
        assertEquals("ceylon.language", metadata.module().name());
        assertEquals("1.3.4-SNAPSHOT", metadata.module().version());
        assertEquals("maven", metadata.module().namespace());
        assertEquals("org.ceylon-lang", metadata.module().group());
        assertEquals(new VerifiedLanguageDescriptors.JvmImport("java.base", "7", "jrt:/java.base",
                        List.of(new VerifiedLanguageDescriptors.Annotation("native", List.of("jvm")))),
                metadata.module().jvmImport());
        assertEquals(Map.of("ceylon.language", true, "ceylon.language.impl", false, "ceylon.language.meta", true,
                        "ceylon.language.meta.declaration", true, "ceylon.language.meta.model", true,
                        "ceylon.language.serialization", true),
                metadata.packages().stream().collect(Collectors.toMap(
                        VerifiedLanguageDescriptors.Package::name, VerifiedLanguageDescriptors.Package::shared)));

        var units = result.units().stream().collect(Collectors.toMap(unit -> unit.unit().sourceName(), unit -> unit));
        var language = units.get(SOURCE + "operatingSystem.ceylon").unit().compilationUnit()
                .getUnit().getPackage().getModule();
        assertEquals("org.ceylon-lang", language.getGroupId());
        assertEquals(1, language.getImports().size());
        var javaBase = language.getImports().getFirst();
        assertEquals("java.base", javaBase.getModule().getNameAsString());
        assertEquals("7", javaBase.getModule().getVersion());
        assertEquals(Backend.Java.asSet(), javaBase.getNativeBackends());
        assertTrue(result.units().stream().allMatch(unit ->
                unit.unit().compilationUnit().getUnit().getSupportedBackends().equals(Backend.Java.asSet())));
        checkPackageVisibility(language);

        checkPlatformUse(units.get(SOURCE + "identityHash.ceylon"),
                new Key("java.lang.System", "identityHashCode", "(Ljava/lang/Object;)I"), 22, false, List.of());
        checkPlatformUse(units.get(SOURCE + "infinity.ceylon"),
                new Key("java.lang.Double", "POSITIVE_INFINITY", "D"), 29, true, List.of());
        checkSelectedLeaf(units.get(SOURCE + "identityHash.ceylon"), 14, 17, 22);
        checkSelectedLeaf(units.get(SOURCE + "infinity.ceylon"), 22, 24, 29);
        assertEquals(2, result.units().stream().filter(unit -> unit.selectedLeaf() != null).count());
        checkPlatformUse(units.get(SOURCE + "operatingSystem.ceylon"),
                new Key("java.lang.System", "lineSeparator", "()Ljava/lang/String;"), 84, false, List.of());
        checkPlatformUse(units.get(SOURCE + "parseFloat.ceylon"),
                new Key("java.lang.Double", "parseDouble", "(Ljava/lang/String;)D"), 224, false,
                List.of("java.lang.NumberFormatException"));
        checkPlatformUse(units.get(SOURCE + "formatFloat.ceylon"),
                new Key("java.lang.Math", "log10", "(D)D"), 258, false, List.of());
        var contextual = units.get(SOURCE + "Contextual.ceylon");
        var nativeMap = units.get(SOURCE + "serialization/NativeMap.ceylon");
        var deque = units.get(SOURCE + "serialization/NativeDeque.ceylon");
        checkGenericBindings(contextual, nativeMap, deque);
        checkGenericRejections(language);
        checkCompleteBindings(units);
        checkConversions(language);

        var declarations = result.units().stream().flatMap(unit -> unit.declarations().stream()).toList();
        assertEquals(Map.of(COMMON, 313L, HEADER, 44L, JVM, 19L, OTHER, 19L),
                declarations.stream().filter(Branch::topLevel)
                        .collect(Collectors.groupingBy(Branch::declaredBackend, Collectors.counting())));
        assertTrue(declarations.stream().anyMatch(branch -> !branch.topLevel()
                && branch.declaredBackend() == COMMON && branch.effectiveBackend() == OTHER));
        assertTrue(declarations.stream().filter(branch -> branch.effectiveBackend() == OTHER)
                .allMatch(branch -> branch.disposition() == EXCLUDED));
        var os = units.get(SOURCE + "operatingSystem.ceylon");
        assertEquals(CEYLON, branch(os, "name", HEADER).disposition());
        assertEquals(CEYLON, branchAt(os, "string", 69).disposition());
        assertEquals(CONTRACT, branch(os, "version", HEADER).disposition());
        assertEquals(branch(os, "version", HEADER).line(), branch(os, "version", JVM).headerLine());
        assertEquals(CEYLON, branch(os, "newline", JVM).disposition());
        assertEquals(branch(os, "newline", HEADER).line(), branch(os, "newline", JVM).headerLine());
        assertEquals(EXCLUDED, branch(os, "newline", OTHER).disposition());
        var tokens = units.get(SOURCE + "StringTokens.ceylon");
        checkReplacement(tokens, "str", 14, 155);
        checkReplacement(tokens, "separator", 15, 156);
        checkReplacement(tokens, "discardSeparators", 16, 157);
        checkReplacement(tokens, "groupSeparators", 17, 158);
        checkReplacement(tokens, "limit", 18, 159);
        checkReplacement(contextual, "Element", 54, 69);
        checkReplacement(contextual, "newValue", 61, 88);
        checkReplacement(nativeMap, "Key", 17, 28);
        checkReplacement(nativeMap, "Element", 17, 28);
        var privateMember = branch(nativeMap, "m", JVM);
        assertEquals(0, privateMember.headerLine());
        assertEquals(CEYLON, privateMember.disposition());
        var builderSetter = units.get(SOURCE + "StringBuilder.ceylon").declarations().stream()
                .filter(branch -> branch.line() == 263).findFirst().orElseThrow();
        assertEquals(JVM, builderSetter.declaredBackend());
        assertEquals(CEYLON, builderSetter.disposition());
        assertEquals(0, builderSetter.headerLine());
        var args = units.get(SOURCE + "vmArguments.ceylon");
        assertEquals(List.of(JAVA + "vmArguments_.java"), args.javaCounterparts());
        assertEquals(CONTRACT, branch(args, "vmArguments", JVM).disposition());
        assertEquals(List.of(JAVA + "Boolean.java", JAVA + "true_.java", JAVA + "false_.java"),
                units.get(SOURCE + "Boolean.ceylon").javaCounterparts());
        assertEquals(List.of(JAVA + "Tuple.java", JAVA + "arrayToTuple_.java"),
                units.get(SOURCE + "Tuple.ceylon").javaCounterparts());
        assertEquals(24, result.units().stream().filter(unit -> !unit.javaCounterparts().isEmpty()).count());
        assertEquals(27, result.units().stream().flatMap(unit -> unit.javaCounterparts().stream()).distinct().count());
    }

    @Test
    void rejectsMissingCounterpartsAndCorruptOriginalsBeforeAnalysis() {
        var java = JAVA + "vmArguments_.java";
        var missing = assertThrows(IOException.class, () ->
                VerifiedLanguageSourceSet.check(path -> path.equals(java) ? null : fixture(path)));
        assertEquals("Cannot read pinned language source: " + java, missing.getMessage());
        for (var changed : List.of(JAVA + "Boolean.java", SOURCE + "module.ceylon", SOURCE + "identityHash.ceylon")) {
            var corrupt = assertThrows(IOException.class, () -> VerifiedLanguageSourceSet.check(path ->
                    path.equals(changed) ? new ByteArrayInputStream(new byte[0]) : fixture(path)));
            assertEquals("Pinned language source mismatch: " + changed, corrupt.getMessage());
        }
    }

    @Test
    void keepsTrustedPackageAndStaticJavaSelectionOutOfOrdinarySourceBatches() {
        var reserved = assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(
                new SourceUnit("imposter.ceylon", "ceylon.language", "shared value infinity = 1.0;"))));
        assertEquals("Reserved bootstrap package: ceylon.language", reserved.getMessage());
        var ordinary = CeylonTypechecker.check(List.of(
                new SourceUnit("application.ceylon", "application", """
                        import java.lang { System }
                        import java.util { HashMap }
                        shared String newline() => System.lineSeparator();
                        value map => HashMap<Integer,String>();
                        """)));
        assertFalse(ordinary.successful());
        assertTrue(ordinary.diagnostics().stream().anyMatch(d -> d.line() == 1 && d.message().contains("java.lang")));
        assertTrue(ordinary.diagnostics().stream().anyMatch(d -> d.line() == 2 && d.message().contains("java.util")));
    }

    private static void checkGenericBindings(UnitResult contextual, UnitResult map, UnitResult deque) {
        for (var unit : List.of(contextual, map, deque)) assertTrue(unit.successful(), unit.diagnostics()::toString);
        assertEquals(7, contextual.platformUses().size());
        assertEquals(13, map.platformUses().size());
        assertEquals(5, deque.platformUses().size());
        var contextualElement = jvmOwnerType(contextual).getTypeParameters().getFirst();
        var mapParameters = jvmOwnerType(map).getTypeParameters();
        var mapKey = mapParameters.getFirst();
        var mapElement = mapParameters.getLast();
        checkConstructor(contextual, 75, "java.lang.ThreadLocal", "ThreadLocal<Element>()");
        checkConstructor(map, 34, "java.util.HashMap", "HashMap<Key,Element>()");
        checkConstructor(deque, 25, "java.util.ArrayDeque", "ArrayDeque<Anything>()");
        assertSame(contextualElement, callableResult(contextual, 78, "get").getDeclaration());
        assertSame(mapElement, callableResult(map, 41, "get").getDeclaration());
        assertSame(mapElement, callableResult(map, 56, "iterator").getTypeArgumentList().getFirst().getDeclaration());
        assertSame(mapElement, callableResult(map, 61, "next").getDeclaration());
        assertSame(mapKey, callableResult(map, 76, "iterator").getTypeArgumentList().getFirst().getDeclaration());
        assertSame(mapKey, callableResult(map, 81, "next").getDeclaration());
        var inherited = deque.platformUses().stream().filter(use -> use.line() == 36).findFirst().orElseThrow();
        assertEquals(new Key("java.util.Deque", "isEmpty", "()Z"), inherited.member().key());
        assertEquals("java.util.Collection", inherited.member().declaringOwner());
        assertTrue(inherited.member().property());
        assertEquals("Boolean", javaType(deque, 36, "empty").asString());
    }

    private static TypeDeclaration jvmOwnerType(UnitResult unit) {
        return unit.unit().compilationUnit().getDeclarations().stream()
                .map(Tree.Declaration::getDeclarationModel)
                .filter(model -> model.getNativeBackends().equals(Backend.Java.asSet()))
                .map(TypeDeclaration.class::cast).findFirst().orElseThrow();
    }

    private static void checkConstructor(UnitResult unit, int line, String owner, String signature) {
        var use = unit.platformUses().stream().filter(binding -> binding.line() == line).findFirst().orElseThrow();
        assertEquals(new Key(owner, "<init>", "()V"), use.member().key());
        assertEquals(owner, use.member().declaringOwner());
        assertFalse(use.member().isStatic());
        assertEquals(signature, javaType(unit, line, owner.substring(owner.lastIndexOf('.') + 1)).asString());
    }

    private static Type callableResult(UnitResult unit, int line, String member) {
        var model = unit.unit().compilationUnit().getUnit();
        return model.getCallableReturnType(javaType(unit, line, member));
    }

    private static Type javaType(UnitResult unit, int line, String member) {
        return javaExpression(unit, line, member).getTypeModel();
    }

    private static Tree.MemberOrTypeExpression javaExpression(UnitResult unit, int line, String member) {
        var expressions = new ArrayList<Tree.MemberOrTypeExpression>();
        SemanticPipeline.visit(unit.unit().compilationUnit(), new Visitor() {
            @Override public void visit(Tree.MemberOrTypeExpression node) {
                var declaration = node.getDeclaration();
                if (declaration != null && declaration.isJava() && member.equals(declaration.getName())
                        && node.getToken().getLine() == line)
                    expressions.add(node);
                super.visit(node);
            }
        });
        assertEquals(1, expressions.size());
        return expressions.getFirst();
    }

    private static void checkCompleteBindings(Map<String, UnitResult> units) {
        var builder = units.get(SOURCE + "StringBuilder.ceylon");
        assertEquals(48, builder.platformUses().size());
        checkBinding(builder, 305, new Key("java.lang.StringBuilder", "insert", "(ILjava/lang/String;)Ljava/lang/StringBuilder;"),
                "java.lang.StringBuilder");
        checkBinding(builder, 317, new Key("java.lang.StringBuilder", "insert", "(I[C)Ljava/lang/StringBuilder;"),
                "java.lang.StringBuilder");
        checkBinding(builder, 553, new Key("java.lang.StringBuilder", "substring", "(I)Ljava/lang/String;"),
                "java.lang.AbstractStringBuilder");
        checkBinding(builder, 526, new Key("java.lang.StringBuilder", "substring", "(II)Ljava/lang/String;"),
                "java.lang.AbstractStringBuilder");

        var tokens = units.get(SOURCE + "StringTokens.ceylon");
        assertEquals(8, tokens.platformUses().size());
        checkBinding(tokens, 166, new Key("java.lang.String", "<init>", "(Ljava/lang/String;)V"), "java.lang.String");
        assertEquals("java.lang::String", callableResult(tokens, 166, "String").getDeclaration().getQualifiedNameString());
        assertSame(tokens.unit().compilationUnit().getUnit().getStringType().getDeclaration(),
                callableResult(tokens, 197, "substring").getDeclaration());

        var process = units.get(SOURCE + "process.ceylon");
        assertEquals(15, process.platformUses().size());
        assertTrue(checkBinding(process, 148, new Key("java.lang.System", "out", "Ljava/io/PrintStream;"),
                "java.lang.System").field());
        assertTrue(checkBinding(process, 151, new Key("java.lang.System", "err", "Ljava/io/PrintStream;"),
                "java.lang.System").field());
        assertTrue(checkBinding(process, 158, new Key("java.lang.System", "in", "Ljava/io/InputStream;"),
                "java.lang.System").field());
        checkBinding(process, 158, new Key("java.io.InputStreamReader", "<init>", "(Ljava/io/InputStream;)V"),
                "java.io.InputStreamReader");
        checkBinding(process, 158, new Key("java.io.BufferedReader", "<init>", "(Ljava/io/Reader;)V"),
                "java.io.BufferedReader");
        var readLine = checkBinding(process, 162, new Key("java.io.BufferedReader", "readLine", "()Ljava/lang/String;"),
                "java.io.BufferedReader");
        assertEquals(List.of("java.io.IOException"), readLine.thrownTypes());
        assertTrue(((TypedDeclaration) javaExpression(process, 162, "readLine").getDeclaration()).hasUncheckedNullType());
        assertTrue(((TypedDeclaration) javaExpression(process, 182, "getProperty").getDeclaration()).hasUncheckedNullType());
        assertTrue(((TypedDeclaration) javaExpression(process, 186, "getenv").getDeclaration()).hasUncheckedNullType());

        var runtime = units.get(SOURCE + "runtime.ceylon");
        assertEquals(7, runtime.platformUses().size());
        assertTrue(checkBinding(runtime, 135, new Key("java.lang.Long", "MIN_VALUE", "J"), "java.lang.Long").field());
        checkBinding(runtime, 145, new Key("java.lang.Math", "ulp", "(D)D"), "java.lang.Math");

        var system = units.get(SOURCE + "system.ceylon");
        assertEquals(8, system.platformUses().size());
        checkBinding(system, 65, new Key("java.util.TimeZone", "getOffset", "(J)I"), "java.util.TimeZone");
        checkBinding(system, 68, new Key("java.util.Locale", "toLanguageTag", "()Ljava/lang/String;"), "java.util.Locale");
        checkBinding(system, 71, new Key("java.nio.charset.Charset", "defaultCharset", "()Ljava/nio/charset/Charset;"),
                "java.nio.charset.Charset");
    }

    private static org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member checkBinding(UnitResult unit, int line,
                                                                                           Key key, String declaringOwner) {
        var use = unit.platformUses().stream().filter(binding -> binding.line() == line && binding.member().key().equals(key))
                .findFirst().orElseThrow();
        assertEquals(declaringOwner, use.member().declaringOwner());
        assertEquals("jrt:/java.base/" + key.owner().replace('.', '/') + ".class", use.classLocation());
        return use.member();
    }

    private static void checkConversions(Module language) {
        var diagnostics = analyzeProbe(LanguageBootstrap.newPackage(language, "conversions"), "conversions.ceylon", """
                import java.lang { JString=String, System { input=\\iin }, JStringBuilder=StringBuilder, JCharacter=Character }
                import java.io { BufferedReader, InputStreamReader, IOException }
                native("jvm") void proof() {
                    value text = JString("abc");
                    String part = text.substring(0, 1);
                    Integer code = text.codePointAt(0);
                    value builder = JStringBuilder();
                    builder.insert(0, "abc");
                    builder.insert(0, JCharacter.toChars(code));
                    value reader = InputStreamReader(input);
                    value buffered = BufferedReader(reader);
                    try { if (exists line = buffered.readLine()) { String narrow = line; } }
                    catch (IOException ex) { throw Exception("I/O", ex); }
                    value wrongRead = BufferedReader(input);
                    value wrongStream = InputStreamReader(reader);
                    value wrongCopy = JString(reader);
                    value wrongArgument = text.codePointAt("x");
                }
                """, true);
        assertEquals(List.of(14, 15, 16, 17), diagnostics.stream().map(Diagnostic::line).toList(), diagnostics::toString);
        assertTrue(diagnostics.get(0).message().contains("Reader"));
        assertTrue(diagnostics.get(1).message().contains("InputStream"));
        assertTrue(diagnostics.get(2).message().contains("String"));
        assertTrue(diagnostics.get(3).message().contains("Integer"));
    }

    private static List<Diagnostic> checkApplicationSources() {
        var ordinary = CeylonTypechecker.check(List.of(
                new SourceUnit("plain.ceylon", "application", "shared String text() => \"ok\";"),
                new SourceUnit("platform.ceylon", "application", """
                        import java.io { BufferedReader }
                        import java.lang { JString=String }
                        shared JString copy(String text) => JString(text);
                        """)));
        assertTrue(ordinary.analysisCompleted());
        assertTrue(ordinary.diagnostics().stream().noneMatch(d -> d.sourceName().equals("plain.ceylon")));
        assertTrue(ordinary.diagnostics().stream().anyMatch(d -> d.line() == 1 && d.message().contains("java.io")));
        assertTrue(ordinary.diagnostics().stream().anyMatch(d -> d.line() == 2 && d.message().contains("java.lang")));
        return ordinary.diagnostics();
    }

    private static void checkGenericRejections(Module language) {
        var diagnostics = analyzeProbe(LanguageBootstrap.newPackage(language, "probe"), "generics.ceylon", """
                import java.lang { ThreadLocal }
                import java.util { HashMap, ArrayDeque, Deque, JIterator=Iterator }
                native("jvm") void proof() {
                    value map = HashMap<Integer,String>();
                    JIterator<Integer> keys = map.keySet().iterator();
                    JIterator<String> items = map.values().iterator();
                    Deque<String> concrete = ArrayDeque<String>();
                    value local = ThreadLocal<String>();
                    local.set("ok");
                    JIterator<Integer> wrongItems = map.values().iterator();
                    JIterator<String> wrongKeys = map.keySet().iterator();
                    Deque<Integer> wrongDeque = ArrayDeque<String>();
                    local.set(1);
                    value wrongConstructor = ArrayDeque<String>(1);
                    value abstractConstructor = Deque<String>();
                }
                """, true);
        assertEquals(List.of(10, 11, 12, 13, 14, 15), diagnostics.stream().map(Diagnostic::line).toList(),
                diagnostics::toString);
        assertTrue(diagnostics.get(0).message().contains("Iterator<String>"));
        assertTrue(diagnostics.get(1).message().contains("Iterator<Integer>"));
        assertTrue(diagnostics.get(2).message().contains("ArrayDeque<String>"));
        assertTrue(diagnostics.get(3).message().contains("String"));
    }

    private static void checkPlatformUse(UnitResult unit, Key key, int line, boolean field, List<String> thrown) {
        assertTrue(unit.successful(), unit.diagnostics()::toString);
        assertEquals(1, unit.platformUses().size(), unit.platformUses()::toString);
        var use = unit.platformUses().getFirst();
        assertEquals(line, use.line());
        assertEquals("jrt:/java.base/" + key.owner().replace('.', '/') + ".class", use.classLocation());
        assertEquals(key, use.member().key());
        assertEquals(key.owner(), use.member().declaringOwner());
        assertTrue(use.member().isStatic());
        assertEquals(field, use.member().field());
        assertEquals(thrown, use.member().thrownTypes());
    }

    private static Branch branch(UnitResult unit, String name, VerifiedLanguageSourceSet.BackendSelection backend) {
        return unit.declarations().stream().filter(branch -> name.equals(branch.name())
                && branch.declaredBackend() == backend).findFirst().orElseThrow();
    }

    private static Branch branchAt(UnitResult unit, String name, int line) {
        return unit.declarations().stream().filter(branch -> name.equals(branch.name()) && branch.line() == line)
                .findFirst().orElseThrow();
    }

    private static void checkReplacement(UnitResult unit, String name, int headerLine, int jvmLine) {
        var header = branchAt(unit, name, headerLine);
        assertEquals(HEADER, header.effectiveBackend());
        assertEquals(CONTRACT, header.disposition(), header::toString);
        var jvm = branchAt(unit, name, jvmLine);
        assertEquals(JVM, jvm.effectiveBackend());
        assertEquals(CEYLON, jvm.disposition(), jvm::toString);
    }

    private static void checkPackageVisibility(Module language) {
        var external = new Module();
        external.setName(List.of("example"));
        external.setLanguageModule(language);
        external.addImport(new ModuleImport(null, language, false, false));
        var errors = analyzeProbe(LanguageBootstrap.newPackage(external, "example"), "visibility.ceylon", """
                import ceylon.language.impl { BaseIterator }
                import ceylon.language.serialization { Element }
                void run() {}
                """, false);
        assertEquals(1, errors.size(), errors::toString);
        assertEquals(402, errors.getFirst().code());
        assertEquals(1, errors.getFirst().line());
        assertEquals(8, errors.getFirst().column());
        assertTrue(errors.getFirst().message().contains("ceylon.language.impl"));
    }

    private static List<Diagnostic> analyzeProbe(org.eclipse.ceylon.model.typechecker.model.Package pkg,
                                                 String path, String source, boolean jvm) {
        var parsed = CeylonParserFacade.parse(path, source);
        assertTrue(parsed.successful(), parsed.diagnostics()::toString);
        var unit = new CheckedUnit(path, pkg.getNameAsString(), parsed.compilationUnit());
        LanguageBootstrap.bind(unit, pkg);
        if (jvm) unit.compilationUnit().getUnit().setSupportedBackends(Backend.Java.asSet());
        var previous = TypeCache.setEnabled(false);
        var diagnostics = new SemanticDiagnostics();
        try {
            SemanticPipeline.declarations(List.of(unit));
            SemanticPipeline.remaining(List.of(unit));
            diagnostics.collect(List.of(unit));
        } finally {
            TypeCache.setEnabled(previous);
            Type.resetDepth(0);
        }
        return diagnostics.sorted().stream().filter(d -> d.severity() == Diagnostic.Severity.ERROR).toList();
    }

    private static void checkSelectedLeaf(UnitResult unit, int headerLine, int implementationLine, int useLine) {
        var selected = unit.selectedLeaf();
        assertNotNull(selected);
        var body = selected.body();
        var sites = unit.unit().compilationUnit().getDeclarations();
        assertTrue(sites.stream().anyMatch(site -> site == body.header()));
        assertTrue(sites.stream().anyMatch(site -> site == body.implementation()));
        assertTrue(unit.declarations().stream().anyMatch(branch -> branch == selected.branch()));
        assertTrue(unit.platformUses().stream().anyMatch(use -> use == selected.platformUse()));
        assertEquals(JVM, selected.branch().effectiveBackend());
        assertEquals(CEYLON, selected.branch().disposition());
        assertEquals(headerLine, selected.branch().headerLine());
        assertEquals(implementationLine, selected.branch().line());
        assertEquals(useLine, selected.platformUse().line());
        assertSame(body.platform(), selected.platformUse().member().key());
        var block = switch (body.implementation()) {
            case Tree.MethodDefinition method -> method.getBlock();
            case Tree.AttributeGetterDefinition getter -> getter.getBlock();
            default -> throw new AssertionError(body.implementation().getNodeType());
        };
        assertSame(body.result(), block.getStatements().getFirst());
        var imported = block.getImportList().getImports().getFirst().getImportMemberOrTypeList()
                .getImportMemberOrTypes().getFirst();
        assertSame(imported.getDeclarationModel(), body.member().getDeclaration().getContainer());
        var term = body.result().getExpression().getTerm();
        if (term instanceof Tree.InvocationExpression call) {
            assertSame(body.member(), call.getPrimary());
            var argument = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst();
            assertSame(body.argument(), argument.getExpression().getTerm());
        } else {
            assertSame(body.member(), term);
            assertNull(body.argument());
        }
    }

    private static void stageSources(Path root) throws IOException {
        try (var manifest = Objects.requireNonNull(resource("org/eclipse/ceylon/fenix/pinned-language-sources.tsv"))) {
            for (var row : new String(manifest.readAllBytes(), StandardCharsets.UTF_8).lines().skip(1).toList()) {
                var name = row.substring(0, row.indexOf('\t'));
                var output = root.resolve(name);
                Files.createDirectories(output.getParent());
                try (var input = Objects.requireNonNull(fixture(name), name)) {
                    Files.copy(input, output);
                }
            }
        }
    }

    private static InputStream fixture(String name) {
        if (name.startsWith(VerifiedLanguageSourceSet.SOURCE_ROOT)) {
            var source = resource(LanguageBootstrap.ROOT + name.substring(VerifiedLanguageSourceSet.SOURCE_ROOT.length()));
            if (source != null) return source;
        }
        return resource(FIXTURES + name);
    }

    private static InputStream resource(String name) {
        return VerifiedLanguageSourceSetTest.class.getClassLoader().getResourceAsStream(name);
    }
}
