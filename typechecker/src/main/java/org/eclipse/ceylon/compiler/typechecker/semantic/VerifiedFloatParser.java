package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Selected bodies in the original Float parser unit after JVM semantic checking. */
public record VerifiedFloatParser(PlatformJavaMembers.Member leaf, List<Suffix> suffixes, String assertion,
        Tree.CompilationUnit checkedUnit, Function nativeHeader, Function suffixDeclaration) {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/parseFloat.ceylon";
    public static final String SHA256 = "829036721cd555ee99fbd0025a74869041e277692b4cfa6d2da8914176881c47";
    static final PlatformJavaMembers.Request REQUEST = new PlatformJavaMembers.Request(
            PlatformJavaMembers.PARSE_DOUBLE, true, false, List.of(PlatformJavaMembers.NUMBER_FORMAT_EXCEPTION));

    public record Suffix(int character, long exponent) {}

    public VerifiedFloatParser {
        suffixes = List.copyOf(suffixes);
    }

    static VerifiedFloatParser verify(List<CheckedUnit> units, TrustedPlatformModel platform,
            Map<PlatformJavaMembers.Key, PlatformJavaMembers.Member> members) {
        var root = units.stream().filter(unit -> VerifiedLanguageSourceSet.matchesSource(unit, SOURCE)).findFirst().orElseThrow().compilationUnit();
        var unit = root.getUnit();
        var header = root.getDeclarations().stream().map(Tree.Declaration::getDeclarationModel)
                .filter(model -> model.isNativeHeader() && "nativeParseFloat".equals(model.getName()))
                .findFirst().orElseThrow();
        require(signature((Function) header, unit.getStringType(), unit.getFloatType()) && !header.isShared(),
                "private native header");
        var nativeModel = (Function) ModelUtil.getNativeDeclaration(header, Backend.Java);
        require(nativeModel != null && nativeModel.getNativeBackends().equals(Backend.Java.asSet())
                && ModelUtil.getNativeHeader(nativeModel) == header
                && signature(nativeModel, unit.getStringType(), unit.getFloatType()), "checked JVM implementation");
        var body = root.getDeclarations().stream().filter(site -> site.getDeclarationModel() == nativeModel)
                .map(Tree.MethodDefinition.class::cast).findFirst().orElseThrow().getBlock();
        var leaf = members.get(REQUEST.key());
        var imported = platform.declaration(REQUEST.key());
        require(leaf != null && leaf.key().equals(REQUEST.key()) && leaf.isStatic() && !leaf.field() && !leaf.property()
                && leaf.parameterTypes().equals(List.of("Ljava/lang/String;")) && leaf.resultType().equals("D")
                && leaf.thrownTypes().equals(REQUEST.thrownTypes()) && imported != null, "measured java.base conversion");
        var imports = body.getImportList().getImports();
        require(imports.size() == 1, "one scoped platform import");
        var owner = onlyImport(imports.getFirst().getImportMemberOrTypeList());
        var member = onlyImport(owner.getImportMemberOrTypeList());
        require(owner.getDeclarationModel() == imported.getContainer()
                && imports.getFirst().getImportPath().getModel() == imported.getContainer().getContainer()
                && member.getDeclarationModel() == imported && member.getImportMemberOrTypeList() == null,
                "scoped platform owner and member");
        var call = (Tree.InvocationExpression) returned(body);
        var argument = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst();
        require(call.getPrimary() instanceof Tree.BaseMemberExpression read && read.getDeclaration() == imported
                && call.getNamedArgumentList() == null
                && call.getPositionalArgumentList().getPositionalArguments().size() == 1
                && argument.getExpression().getTerm() instanceof Tree.BaseMemberExpression parameter
                && parameter.getDeclaration() == nativeModel.getFirstParameterList().getParameters().getFirst().getModel(),
                "original String parameter at the platform call");

        var suffix = root.getDeclarations().stream().filter(Tree.MethodDefinition.class::isInstance)
                .map(Tree.MethodDefinition.class::cast)
                .filter(site -> "parseSuffix".equals(site.getDeclarationModel().getName())).findFirst().orElseThrow();
        var suffixModel = suffix.getDeclarationModel();
        require(!suffixModel.isShared() && signature(suffixModel, unit.getCharacterType(), unit.getIntegerType())
                && suffix.getBlock().getStatements().size() == 1, "private suffix signature and body");
        var choice = (Tree.SwitchStatement) suffix.getBlock().getStatements().getFirst();
        require(choice.getSwitchClause().getSwitched().getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == suffixModel.getFirstParameterList().getParameters().getFirst().getModel(),
                "original Character switch selector");
        var arms = new LinkedHashMap<Integer, Long>();
        for (var arm : choice.getSwitchCaseList().getCaseClauses()) {
            var match = (Tree.MatchCase) arm.getCaseItem();
            var expressions = match.getExpressionList().getExpressions();
            require(expressions.size() == 1 && expressions.getFirst().getTerm() instanceof Tree.CharLiteral,
                    "one Character label per arm");
            var label = expressions.getFirst().getTerm().getText().codePointAt(1);
            var result = returned(arm.getBlock());
            long exponent = result instanceof Tree.NegativeOp negation
                    ? -natural(negation.getTerm()) : natural(result);
            require(arms.putIfAbsent(label, exponent) == null, "distinct Character labels");
        }
        var fallback = choice.getSwitchCaseList().getElseClause().getBlock().getStatements();
        require(arms.size() == 10 && fallback.size() == 1 && fallback.getFirst() instanceof Tree.Assertion,
                "ten suffixes and an assertion fallback");
        var assertion = (Tree.Assertion) fallback.getFirst();
        var conditions = assertion.getConditionList().getConditions();
        require(conditions.size() == 1 && conditions.getFirst() instanceof Tree.BooleanCondition condition
                && condition.getExpression().getTerm() instanceof Tree.BaseMemberExpression falsity
                && falsity.getDeclaration() == unit.getFalseValueDeclaration(), "checked assertion condition");
        var message = assertion.getAnnotationList().getAnonymousAnnotation().getStringLiteral().getText();
        return new VerifiedFloatParser(leaf, arms.entrySet().stream().map(arm -> new Suffix(arm.getKey(), arm.getValue())).toList(),
                message, root, (Function) header, suffixModel);
    }

    private static Tree.ImportMemberOrType onlyImport(Tree.ImportMemberOrTypeList list) {
        require(list != null && list.getImportWildcard() == null && list.getImportMemberOrTypes().size() == 1,
                "one explicit import");
        var imported = list.getImportMemberOrTypes().getFirst();
        require(imported.getAlias() == null, "unaliased platform import");
        return imported;
    }

    private static boolean signature(Function function, Type input, Type result) {
        if (!function.isToplevel() || !function.getType().isExactly(result) || !function.getTypeParameters().isEmpty()
                || function.getParameterLists().size() != 1) return false;
        var parameters = function.getFirstParameterList().getParameters();
        return parameters.size() == 1 && !parameters.getFirst().isDefaulted() && !parameters.getFirst().isSequenced()
                && parameters.getFirst().getType().isExactly(input);
    }

    private static Tree.Term returned(Tree.Block block) {
        require(block.getDefinitelyReturns() && block.getStatements().size() == 1
                && block.getStatements().getFirst() instanceof Tree.Return, "one checked return");
        return ((Tree.Return) block.getStatements().getFirst()).getExpression().getTerm();
    }

    private static long natural(Tree.Term term) {
        require(term instanceof Tree.NaturalLiteral, "suffix exponent literal");
        return Long.parseLong(term.getText());
    }

    private static void require(boolean condition, String subject) {
        if (!condition) throw new IllegalStateException("Unexpected checked Float parser: " + subject);
    }
}
