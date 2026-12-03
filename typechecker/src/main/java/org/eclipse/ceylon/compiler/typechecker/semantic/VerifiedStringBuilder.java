package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.fenix.interop.PlatformStringBuilder;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;

/** Checked native StringBuilder and its actual inherited collection bodies. */
public record VerifiedStringBuilder(Tree.ClassDefinition implementation, Tree.MethodDefinition contains,
        Tree.MethodDefinition containsAny, Map<PlatformStringBuilder, Declaration> declarations,
        Map<PlatformStringBuilder, PlatformJavaMembers.Member> platform) {
    private static final String PACKAGE = LanguageBootstrap.ROOT + "ceylon/language/";
    public static final String SOURCE = PACKAGE + "StringBuilder.ceylon";
    public static final Map<String, String> PINS = Map.of(
            SOURCE, "0e15400d878777fb578f890230efa30e7aeb0bbcea897b88eef5a3f2e957d7f6",
            PACKAGE + "formatFloat.ceylon", "8f11efff508372514017dae8246c334f9ab03d0cf8366e19b43daa35238f5002",
            PACKAGE + "Collection.ceylon", "e5d0cb0933099814a9f805935f7a200df3c77724b2b8e44086b9759d634c976a",
            PACKAGE + "Category.ceylon", "8d1795598b62bf331783648ae89a826656f51def8d6ea756707ed3bea6514878");

    public VerifiedStringBuilder {
        declarations = Map.copyOf(declarations);
        platform = Map.copyOf(platform);
    }

    static VerifiedStringBuilder verify(List<CheckedUnit> units, TrustedPlatformModel model,
            Map<PlatformJavaMembers.Key, PlatformJavaMembers.Member> measured) {
        var syntax = source(units, "StringBuilder");
        var unit = syntax.getUnit();
        var header = unit.getLanguageModuleDeclaration("StringBuilder");
        var jvm = ModelUtil.getNativeDeclaration(header, Backend.Java);
        var definition = syntax.getDeclarations().stream().filter(site -> site.getDeclarationModel() == jvm)
                .map(Tree.ClassDefinition.class::cast).findFirst().orElseThrow();
        var owner = definition.getDeclarationModel();
        require(header.isNativeHeader() && header.isShared() && owner.isFinal()
                && owner.getNativeBackends().equals(Backend.Java.asSet()) && ModelUtil.getNativeHeader(owner) == header,
                "original native JVM builder owner");
        var contains = method(source(units, "Collection"), owner.getMember("contains", null, false));
        var any = method(source(units, "Category"), owner.getMember("containsAny", null, false));
        require(contains.getDeclarationModel().getRefinedDeclaration().getContainer() == any.getDeclarationModel().getContainer(),
                "actual Collection membership refines Category");

        var declarations = new EnumMap<PlatformStringBuilder, Declaration>(PlatformStringBuilder.class);
        var facts = new EnumMap<PlatformStringBuilder, PlatformJavaMembers.Member>(PlatformStringBuilder.class);
        for (var selection : PlatformStringBuilder.values()) {
            var fact = measured.get(selection.key());
            var declaration = model.declaration(selection.key());
            require(fact != null && declaration != null && fact.key().equals(selection.key())
                    && fact.isStatic() == selection.request().isStatic() && !fact.property() && !fact.field()
                    && fact.thrownTypes().isEmpty(), "measured member " + selection);
            facts.put(selection, fact);
            declarations.put(selection, declaration);
        }

        verifyCheckedJvmUses(definition, declarations);

        var formatter = source(units, "formatFloat");
        var reached = new HashSet<Declaration>();
        formatter.visit(new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                if (member.getPrimary().getTypeModel() != null
                        && member.getPrimary().getTypeModel().getDeclaration().equals(header))
                    reached.add(canonical(member.getDeclaration()));
                super.visit(member);
            }
        });
        require(reached.equals(Set.of(
                canonical(owner.getMember("append", null, false)), canonical(owner.getMember("appendCharacter", null, false)),
                any.getDeclarationModel(), canonical(owner.getMember("string", null, false)))), "formatter-reached builder members " + reached);
        return new VerifiedStringBuilder(definition, contains, any, declarations, facts);
    }

    private static void verifyCheckedJvmUses(Tree.ClassDefinition owner, Map<PlatformStringBuilder, Declaration> declarations) {
        var selectors = new IdentityHashMap<Declaration, PlatformStringBuilder>();
        declarations.forEach((slot, declaration) -> selectors.put(declaration, slot));
        var expected = EnumSet.complementOf(EnumSet.of(PlatformStringBuilder.TEXT));
        var seen = EnumSet.noneOf(PlatformStringBuilder.class);
        var catches = new HashSet<Declaration>();
        owner.visit(new Visitor() {
            @Override public void visit(Tree.InvocationExpression invocation) {
                if (invocation.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member) {
                    var selected = selectors.get(member.getDeclaration());
                    if (selected != null) seen.add(selected);
                }
                super.visit(invocation);
            }

            @Override public void visit(Tree.CatchClause handler) {
                catches.add(handler.getCatchVariable().getVariable().getType().getTypeModel().getDeclaration());
                super.visit(handler);
            }
        });
        require(seen.equals(expected) && catches.size() == 1, "all explicit JVM calls and the common catch type");
        var indexException = catches.iterator().next();
        require(indexException.isJava() && indexException.getQualifiedNameString().equals("java.lang::IndexOutOfBoundsException")
                && indexException.getUnit().getPackage().getModule().getNameAsString().equals("java.base"),
                "authenticated JVM IndexOutOfBoundsException catch");
    }

    private static Declaration canonical(Declaration declaration) {
        if (!declaration.isNativeImplementation()) return declaration;
        return ModelUtil.getNativeHeader(declaration);
    }

    private static Tree.CompilationUnit source(List<CheckedUnit> units, String name) {
        return units.stream().filter(unit -> VerifiedLanguageSourceSet.matchesSource(unit, PACKAGE + name + ".ceylon"))
                .findFirst().orElseThrow().compilationUnit();
    }

    private static Tree.MethodDefinition method(Tree.CompilationUnit source, Declaration model) {
        var declaration = (Tree.InterfaceDefinition) source.getDeclarations().getFirst();
        return declaration.getInterfaceBody().getStatements().stream().filter(Tree.MethodDefinition.class::isInstance)
                .map(Tree.MethodDefinition.class::cast).filter(member -> member.getDeclarationModel() == model)
                .findFirst().orElseThrow();
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new IllegalStateException("Unexpected checked StringBuilder: " + detail);
    }
}
