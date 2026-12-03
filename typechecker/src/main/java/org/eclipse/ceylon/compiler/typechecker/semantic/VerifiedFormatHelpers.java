package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Selected JVM math leaf in the fully checked original formatter unit. */
public record VerifiedFormatHelpers(Tree.CompilationUnit checkedUnit, Function log10,
        Tree.MethodDefinition log10Body, PlatformJavaMembers.Member leaf) {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/formatFloat.ceylon";
    public static final String SHA256 = "8f11efff508372514017dae8246c334f9ab03d0cf8366e19b43daa35238f5002";
    static final PlatformJavaMembers.Request REQUEST = new PlatformJavaMembers.Request(
            new PlatformJavaMembers.Key("java.lang.Math", "log10", "(D)D"), true, false);

    static VerifiedFormatHelpers verify(List<CheckedUnit> units, TrustedPlatformModel platform,
            Map<PlatformJavaMembers.Key, PlatformJavaMembers.Member> members) {
        var syntax = units.stream().filter(unit -> VerifiedLanguageSourceSet.matchesSource(unit, SOURCE)).findFirst().orElseThrow().compilationUnit();
        var unit = syntax.getUnit();
        var header = (Function) syntax.getDeclarations().stream().map(Tree.Declaration::getDeclarationModel)
                .filter(model -> model.isNativeHeader() && model.getName().equals("log10")).findFirst().orElseThrow();
        var selected = (Function) ModelUtil.getNativeDeclaration(header, Backend.Java);
        require(selected != null && ModelUtil.getNativeHeader(selected) == header
                && selected.getNativeBackends().equals(Backend.Java.asSet()) && signature(selected, unit)
                && signature(header, unit), "same private native JVM leaf");
        var implementation = syntax.getDeclarations().stream().filter(site -> site.getDeclarationModel() == selected)
                .map(Tree.MethodDefinition.class::cast).findFirst().orElseThrow();
        var leaf = members.get(REQUEST.key());
        var method = platform.declaration(REQUEST.key());
        require(leaf != null && leaf.key().equals(REQUEST.key()) && leaf.declaringOwner().equals("java.lang.Math")
                && leaf.isStatic() && !leaf.property() && !leaf.field() && leaf.parameterTypes().equals(List.of("D"))
                && leaf.resultType().equals("D") && leaf.thrownTypes().isEmpty() && method != null,
                "measured java.base log10 descriptor");
        var block = implementation.getBlock();
        var imports = block.getImportList().getImports();
        require(imports.size() == 1, "scoped JVM import");
        var imported = imports.getFirst().getImportMemberOrTypeList();
        require(imports.getFirst().getImportPath().getModel() == method.getContainer().getContainer()
                && imported.getImportWildcard() == null && imported.getImportMemberOrTypes().size() == 1
                && imported.getImportMemberOrTypes().getFirst().getDeclarationModel() == method.getContainer()
                && imported.getImportMemberOrTypes().getFirst().getAlias() == null
                && imported.getImportMemberOrTypes().getFirst().getImportMemberOrTypeList() == null,
                "exact scoped Math owner");
        require(block.getDefinitelyReturns() && block.getStatements().size() == 1, "one original return");
        var returned = (Tree.Return) block.getStatements().getFirst();
        var call = (Tree.InvocationExpression) returned.getExpression().getTerm();
        var args = call.getPositionalArgumentList().getPositionalArguments();
        require(call.getPrimary() instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() == method
                && member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && member.getPrimary() instanceof Tree.BaseTypeExpression owner && owner.getDeclaration() == method.getContainer()
                && call.getNamedArgumentList() == null && args.size() == 1
                && args.getFirst() instanceof Tree.ListedArgument arg
                && arg.getExpression().getTerm() instanceof Tree.BaseMemberExpression value
                && value.getDeclaration() == selected.getFirstParameterList().getParameters().getFirst().getModel(),
                "native return forwards the checked input");
        return new VerifiedFormatHelpers(syntax, header, implementation, leaf);
    }

    private static boolean signature(Function function, Unit unit) {
        if (function.isShared() || !function.isToplevel() || !function.getType().isExactly(unit.getFloatType())
                || !function.getTypeParameters().isEmpty() || function.getParameterLists().size() != 1) return false;
        var args = function.getFirstParameterList().getParameters();
        return args.size() == 1 && args.getFirst().getType().isExactly(unit.getFloatType())
                && !args.getFirst().isDefaulted() && !args.getFirst().isSequenced();
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new IllegalStateException("Unexpected checked formatter JVM leaf: " + detail);
    }
}
