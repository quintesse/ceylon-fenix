package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Checked Ceylon declarations used by the bounded nominal runtime product. */
public record VerifiedNominalRuntime(Tree.ClassDefinition failure, Tree.ClassDefinition baseIterator,
        Tree.MethodDeclaration parser, Tree.SwitchExpression cases, Tree.MethodDeclaration optionalParser) {
    public enum Source {
        BOOLEAN("Boolean.ceylon", 1425, "6c563f8f649501ce4e093bc6beb4d08c2cbc8c002df21e01bdcc3c086b0d4d7c"),
        FAILURE("ParseException.ceylon", 719, "2d9bd921e2041f865d1b7da510ac10e0ac7f1a8128d43d0a5ec83b1982a385bf"),
        PARSERS("parseBoolean.ceylon", 1115, "407d7b1ebe374b02500fe9374e1d2214ce2651a3dcbc02ae2341ba2e61cfdb6b"),
        BASES("impl/bases.ceylon", 1499, "48b7c07da3e9c706d9973374fcd4c29174de15b806d5c1f6e27c1402f86f360d");

        private final String file;
        final int bytes;
        private final String digest;

        Source(String file, int bytes, String digest) {
            this.file = file;
            this.bytes = bytes;
            this.digest = digest;
        }
        String relative() { return "ceylon/language/" + file; }
        public String path() { return LanguageBootstrap.ROOT + relative(); }
        public String upstream() { return "language/src/" + relative(); }
        public String digest() { return digest; }
    }

    private static final Map<String, Source> BY_PATH = Arrays.stream(Source.values())
            .collect(Collectors.toUnmodifiableMap(Source::path, Function.identity()));

    static Source source(String name) { return BY_PATH.get(name); }

    public static boolean selects(String name) {
        return BY_PATH.containsKey(name);
    }

    static VerifiedNominalRuntime verify(List<CheckedUnit> units) {
        var failure = declaration(units, Source.FAILURE, "ParseException", Tree.ClassDefinition.class);
        var model = failure.getDeclarationModel();
        var unit = failure.getUnit();
        var parameters = model.getParameterList().getParameters();
        var constructor = failure.getExtendedType().getInvocationExpression();
        var argument = (Tree.ListedArgument) constructor.getPositionalArgumentList().getPositionalArguments().getFirst();
        require(model.isShared() && model == unit.getLanguageModuleDeclaration("ParseException")
                && model.getExtendedType().getDeclaration() == unit.getLanguageModuleDeclaration("Exception")
                && parameters.size() == 1 && parameters.getFirst().getType().isExactly(unit.getStringType())
                && failure.getClassBody().getStatements().isEmpty()
                && argument.getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == parameters.getFirst().getModel(), "ParseException delegation");

        var base = declaration(units, Source.BASES, "BaseIterator", Tree.ClassDefinition.class);
        var iterator = base.getDeclarationModel();
        require(iterator.isShared() && iterator.isAbstract()
                && iterator.getTypeParameters().size() == 1 && iterator.getParameterList().getParameters().isEmpty()
                && iterator.getExtendedType().getDeclaration() == unit.getObjectDeclaration()
                && iterator.getSatisfiedTypes().size() == 1 && base.getClassBody().getStatements().isEmpty(),
                "BaseIterator declaration");
        var satisfied = iterator.getSatisfiedTypes().getFirst();
        require(satisfied.getDeclaration() == unit.getLanguageModuleDeclaration("Iterator")
                && satisfied.getTypeArgumentList().getFirst().getDeclaration() == iterator.getTypeParameters().getFirst(),
                "BaseIterator element");

        var parser = declaration(units, Source.PARSERS, "parseBooleanInternal", Tree.MethodDeclaration.class);
        var optional = declaration(units, Source.PARSERS, "parseBoolean", Tree.MethodDeclaration.class);
        var cases = (Tree.SwitchExpression) parser.getSpecifierExpression().getExpression().getTerm();
        var selector = (Tree.BaseMemberExpression) cases.getSwitchClause().getSwitched().getExpression().getTerm();
        require(selector.getDeclaration() == parser.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel(),
                "parseBooleanInternal selector");
        for (var arm : cases.getSwitchCaseList().getCaseClauses()) {
            var match = (Tree.MatchCase) arm.getCaseItem();
            var read = (Tree.BaseMemberExpression) arm.getExpression().getTerm();
            require(match.getExpressionList().getExpressions().size() == 1
                    && match.getExpressionList().getExpressions().getFirst().getTerm() instanceof Tree.StringLiteral
                    && (read.getDeclaration() == unit.getTrueValueDeclaration() || read.getDeclaration() == unit.getFalseValueDeclaration()),
                    "parseBooleanInternal case");
        }
        var otherwise = (Tree.InvocationExpression) cases.getSwitchCaseList().getElseClause().getExpression().getTerm();
        require(otherwise.getPrimary() instanceof Tree.BaseTypeExpression type && type.getDeclaration() == model,
                "parseBooleanInternal failure");

        var selected = (Tree.IfExpression) optional.getSpecifierExpression().getExpression().getTerm();
        var conditions = selected.getIfClause().getConditionList().getConditions();
        var exists = (Tree.ExistsCondition) conditions.getFirst();
        var test = (Tree.IsCondition) conditions.getLast();
        var existsBinding = (Tree.Variable) exists.getVariable();
        var testBinding = test.getVariable();
        var checkedInput = existsBinding.getSpecifierExpression().getExpression().getTerm();
        var call = (Tree.InvocationExpression) testBinding.getSpecifierExpression().getExpression().getTerm();
        var forwarded = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst();
        require(conditions.size() == 2 && !exists.getNot() && !test.getNot()
                && checkedInput instanceof Tree.BaseMemberExpression input
                && input.getDeclaration() == optional.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel()
                && test.getType().getTypeModel().isExactly(unit.getBooleanType())
                && call.getPrimary() instanceof Tree.BaseMemberExpression name && name.getDeclaration() == parser.getDeclarationModel()
                && forwarded.getExpression().getTerm() instanceof Tree.BaseMemberExpression narrowed
                && narrowed.getDeclaration() == existsBinding.getDeclarationModel()
                && selected.getIfClause().getExpression().getTerm() instanceof Tree.BaseMemberExpression result
                && result.getDeclaration() == testBinding.getDeclarationModel()
                && selected.getElseClause().getExpression().getTerm() instanceof Tree.BaseMemberExpression absent
                && absent.getDeclaration() == unit.getNullValueDeclaration(),
                "parseBoolean nullable projection");

        var bool = declaration(units, Source.BOOLEAN, "Boolean", Tree.ClassDefinition.class).getDeclarationModel();
        require(bool == unit.getBooleanDeclaration() && bool.isNativeHeader() && bool.getCaseTypes().size() == 2
                && bool.getCaseTypes().stream().allMatch(c -> c.getDeclaration() == unit.getTrueValueDeclaration().getType().getDeclaration()
                        || c.getDeclaration() == unit.getFalseValueDeclaration().getType().getDeclaration()),
                "Boolean case owners");
        return new VerifiedNominalRuntime(failure, base, parser, cases, optional);
    }

    private static <T extends Tree.Declaration> T declaration(List<CheckedUnit> units, Source source, String name, Class<T> kind) {
        return units.stream().filter(u -> u.sourceName().equals(source.path())).findFirst().orElseThrow()
                .compilationUnit().getDeclarations().stream().filter(kind::isInstance).map(kind::cast)
                .filter(d -> name.equals(d.getDeclarationModel().getName())).findFirst().orElseThrow();
    }

    private static void require(boolean condition, String description) {
        if (!condition) throw new IllegalStateException("Pinned nominal runtime declaration mismatch: " + description);
    }
}
