package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.ArrayList;
import java.util.List;
import org.antlr.runtime.CommonToken;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.BackendSelection;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedDeclaration;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedPlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** The selected operatingSystem bodies and their checked JVM property dependency. */
public final class VerifiedOperatingSystem {
    public static final String SOURCE = "language/src/ceylon/language/operatingSystem.ceylon";
    public static final String PROCESS = "language/src/ceylon/language/process.ceylon";
    private static final Key LINE_SEPARATOR = new Key("java.lang.System", "lineSeparator", "()Ljava/lang/String;");
    private static final Key GET_PROPERTY = new Key("java.lang.System", "getProperty", "(Ljava/lang/String;)Ljava/lang/String;");

    public record NameCase(List<String> needles, String classification) {}
    public record Name(String key, List<NameCase> cases, String fallback) {}
    public record Version(String key, String fallback) {}
    public record Separator(String key, String assertion) {}
    public record Body(SelectedDeclaration object, List<SelectedDeclaration> getters, SelectedDeclaration property,
                       SelectedPlatformUse lineSeparator, SelectedPlatformUse getProperty,
                       Declaration lowercased, Declaration empty, Declaration contains,
                       Name name, Version version, Separator fileSeparator, Separator pathSeparator, List<String> rendering) {}

    private record PropertyRead(Declaration headerObject, Declaration jvmObject, Function header, Function method) {}

    private VerifiedOperatingSystem() {}

    public static Body verify(UnitResult operatingSystem, UnitResult process) {
        var object = nativeDeclaration(operatingSystem, "operatingSystem");
        var property = nativeDeclaration(process, "propertyValue");
        require(object.declaration() instanceof Tree.ObjectDefinition jvm && object.header() instanceof Tree.ObjectDefinition header
                && jvm.getDeclarationModel().isShared() && header.getDeclarationModel().isShared()
                && object.branch().topLevel() && object.branch().headerLine() == 15, "linked operatingSystem object");
        var selectedObject = (Tree.ObjectDefinition) object.declaration();
        var originalObject = (Tree.ObjectDefinition) object.header();
        var unit = selectedObject.getUnit();
        var string = unit.getStringDeclaration();
        var contains = (Function) string.getDirectMember("contains", null, false);
        var category = unit.getCategoryDeclaration().getDirectMember("contains", null, false);
        require(contains.isNative() && contains.isActual() && contains.isShared()
                && contains.getRefinedDeclaration() == category && contains.getType().isExactly(unit.getBooleanType())
                && required(contains, unit.getObjectType()), "native String membership");
        var lower = (Value) string.getDirectMember("lowercased", null, false);
        var empty = (Value) string.getDirectMember("empty", null, false);
        require(lower.isNative() && lower.isShared() && lower.getType().isExactly(unit.getStringType())
                && empty.isNative() && empty.isShared() && empty.getType().isExactly(unit.getBooleanType()), "native String properties");

        var header = (Tree.MethodDeclaration) property.header();
        var implementation = (Tree.MethodDeclaration) property.declaration();
        var head = header.getDeclarationModel();
        var method = implementation.getDeclarationModel();
        var processObject = unit.getLanguageModuleDeclaration("process");
        var jvmProcessObject = nativeDeclaration(process, "process");
        require(jvmProcessObject.header().getDeclarationModel() == processObject, "linked process object");
        var propertyRead = new PropertyRead(processObject, jvmProcessObject.declaration().getDeclarationModel(), head, method);
        require(processObject instanceof Value value && value.getType().getDeclaration() == head.getContainer()
                && property.branch().headerLine() == 34 && method.isShared() && head.isShared()
                && required(head, unit.getStringType()) && required(method, unit.getStringType())
                && head.getType().isExactly(unit.getOptionalType(unit.getStringType()))
                && method.getType().isExactly(head.getType()), "linked process property signature");
        var key = method.getFirstParameterList().getParameters().getFirst().getModel();
        var guarded = (Tree.IfExpression) specified(implementation);
        var guard = (Tree.QualifiedMemberExpression) condition(guarded.getIfClause().getConditionList());
        require(guard.getMemberOperator() instanceof Tree.MemberOp && guard.getDeclaration() == empty && reads(guard.getPrimary(), key)
                && reads(guarded.getIfClause().getExpression().getTerm(), unit.getNullValueDeclaration()), "empty-key property guard");
        var propertyCall = (Tree.InvocationExpression) guarded.getElseClause().getExpression().getTerm();
        var getProperty = platform(process, propertyCall, GET_PROPERTY, 182, true);
        require(reads(argument(propertyCall), key), "original checked key passed to getProperty");

        var name = sharedGetter(operatingSystem, originalObject, "name");
        var version = jvmGetter(operatingSystem, selectedObject, originalObject, "version");
        var newline = jvmGetter(operatingSystem, selectedObject, originalObject, "newline");
        var file = sharedGetter(operatingSystem, originalObject, "fileSeparator");
        var path = sharedGetter(operatingSystem, originalObject, "pathSeparator");
        var render = sharedGetter(operatingSystem, originalObject, "string");
        var defaultValue = (Tree.DefaultOp) specified((Tree.AttributeDeclaration) version.declaration());
        var versionKey = propertyRead(defaultValue.getLeftTerm(), propertyRead, "os.version");
        var unknown = literal(defaultValue.getRightTerm(), "Unknown");
        var lineCall = (Tree.InvocationExpression) specified((Tree.AttributeDeclaration) newline.declaration());
        var lineSeparator = platform(operatingSystem, lineCall, LINE_SEPARATOR, 84, false);
        require(positional(lineCall).isEmpty(), "zero-argument lineSeparator");

        var template = (Tree.StringTemplate) specified((Tree.AttributeDeclaration) render.declaration());
        var rendering = template.getStringLiterals().stream().map(Tree.StringLiteral::getText).toList();
        require(rendering.equals(List.of("operating system [", " / ", "]")) && template.getExpressions().size() == 2
                && reads(template.getExpressions().getFirst().getTerm(), name.declaration().getDeclarationModel())
                && reads(template.getExpressions().getLast().getTerm(), version.header().getDeclarationModel()),
                "interpolation of current name followed by current version");

        return new Body(object, List.of(name, version, newline, file, path, render), property, lineSeparator, getProperty,
                lower, empty, contains, name((Tree.AttributeGetterDefinition) name.declaration(), propertyRead, lower),
                new Version(versionKey, unknown), separator((Tree.AttributeGetterDefinition) file.declaration(), propertyRead, "file.separator"),
                separator((Tree.AttributeGetterDefinition) path.declaration(), propertyRead, "path.separator"), rendering);
    }

    private static Name name(Tree.AttributeGetterDefinition node, PropertyRead property, Declaration lowercased) {
        var body = node.getBlock().getStatements();
        require(body.size() == 2, "name guard and fallback");
        var outer = (Tree.IfStatement) body.getFirst();
        var present = exists(outer.getIfClause().getConditionList());
        var lower = (Tree.QualifiedMemberExpression) present.getSpecifierExpression().getExpression().getTerm();
        require(outer.getElseClause() == null && lower.getMemberOperator() instanceof Tree.SafeMemberOp
                && lower.getDeclaration() == lowercased
                && present.getDeclarationModel().getType().isExactly(node.getUnit().getStringType()), "nullable name then native lowercase");
        var key = propertyRead(lower.getPrimary(), property, "os.name");

        var checks = new ArrayList<NameCase>();
        var current = (Tree.IfStatement) only(outer.getIfClause().getBlock());
        var needles = List.of(List.of("win"), List.of("mac"), List.of("linux"), List.of("nix", "freebsd", "openbsd", "netbsd", "sunos"));
        var outcomes = List.of("windows", "mac", "linux", "unix");
        for (int i = 0; i < outcomes.size(); i++) {
            var expected = needles.get(i);
            var alternatives = new ArrayList<Tree.Term>();
            alternatives(condition(current.getIfClause().getConditionList()), alternatives);
            require(alternatives.size() == expected.size(), "exact ordered name membership tests");
            var checked = new ArrayList<String>();
            for (int j = 0; j < alternatives.size(); j++) {
                var test = (Tree.InOp) alternatives.get(j);
                require(reads(test.getRightTerm(), present.getDeclarationModel())
                        && test.getLeftTerm().getTypeModel().isExactly(node.getUnit().getStringType()), "String membership on the normalized name");
                checked.add(literal(test.getLeftTerm(), expected.get(j)));
            }
            checks.add(new NameCase(List.copyOf(checked), literal(result(only(current.getIfClause().getBlock())), outcomes.get(i))));
            if (i + 1 < outcomes.size()) current = (Tree.IfStatement) only(current.getElseClause().getBlock());
            else require(current.getElseClause() == null, "end of classification arms");
        }
        return new Name(key, List.copyOf(checks), literal(result(body.getLast()), "other"));
    }

    private static void alternatives(Tree.Term term, List<Tree.Term> output) {
        if (term instanceof Tree.OrOp or) {
            alternatives(or.getLeftTerm(), output);
            alternatives(or.getRightTerm(), output);
        } else output.add(term);
    }

    private static Separator separator(Tree.AttributeGetterDefinition node, PropertyRead property, String expectedKey) {
        var body = node.getBlock().getStatements();
        require(body.size() == 2, node.getIdentifier().getText() + " assertion and read");
        var assertion = (Tree.Assertion) body.getFirst();
        var result = exists(assertion.getConditionList());
        var condition = assertion.getConditionList().getConditions().getFirst();
        require(assertion.getAnnotationList().getAnonymousAnnotation() == null
                && reads(result(body.getLast()), result.getDeclarationModel()), "return the asserted separator binding");
        var key = propertyRead(result.getSpecifierExpression().getExpression().getTerm(), property, expectedKey);
        var stream = ((CommonToken) condition.getToken()).getInputStream();
        require(stream != null, "verified separator assertion text");
        var text = stream.substring(condition.getStartIndex(), condition.getEndIndex() - 1).replace("\r\n", "\n").replace('\r', '\n');
        return new Separator(key, text);
    }

    private static SelectedDeclaration sharedGetter(UnitResult source, Tree.ObjectDefinition owner, String name) {
        return getter(source, owner, name);
    }

    private static SelectedDeclaration jvmGetter(UnitResult source, Tree.ObjectDefinition owner, Tree.ObjectDefinition header, String name) {
        var getter = nativeDeclaration(source, name);
        require(owner.getClassBody().getStatements().contains(getter.declaration())
                && header.getClassBody().getStatements().contains(getter.header()), "linked JVM " + name);
        verifyGetter(getter.declaration(), name, owner.getUnit());
        verifyGetter(getter.header(), name, owner.getUnit());
        return getter;
    }

    private static SelectedDeclaration getter(UnitResult source, Tree.ObjectDefinition owner, String name) {
        var selected = source.selectedDeclarations().stream().filter(site -> site.branch().name().equals(name)
                && owner.getClassBody().getStatements().contains(site.declaration())).findFirst().orElseThrow();
        verifyGetter(selected.declaration(), name, owner.getUnit());
        return selected;
    }

    private static void verifyGetter(Tree.Declaration node, String name, Unit unit) {
        require(node.getDeclarationModel() instanceof Value value && value.isShared() && value.getName().equals(name)
                && value.getType().isExactly(unit.getStringType()), name + " getter carrier");
    }

    private static SelectedDeclaration nativeDeclaration(UnitResult source, String name) {
        var selected = source.selectedDeclarations().stream().filter(site -> site.branch().name().equals(name)
                && site.branch().declaredBackend() == BackendSelection.JVM).findFirst().orElseThrow();
        require(selected.header() != null && selected.header().getDeclarationModel().isNativeHeader()
                && selected.declaration().getDeclarationModel().isNativeImplementation(), "selected native " + name);
        return selected;
    }

    private static SelectedPlatformUse platform(UnitResult source, Tree.InvocationExpression call, Key expected,
                                                int line, boolean nullable) {
        var expression = (Tree.QualifiedMemberExpression) call.getPrimary();
        var selected = source.selectedPlatformUses().stream().filter(use -> use.expression() == expression)
                .findFirst().orElseThrow();
        var use = selected.use();
        require(use.line() == line && use.member().key().equals(expected) && use.member().isStatic()
                && !use.member().field() && !use.member().property() && use.member().declaringOwner().equals(expected.owner())
                && use.classLocation().equals("jrt:/java.base/java/lang/System.class")
                && expression.getStaticMethodReference() && expression.getMemberOperator() instanceof Tree.MemberOp
                && expression.getDeclaration() instanceof Function function && function.hasUncheckedNullType() == nullable
                && call.getTypeModel().isExactly(call.getUnit().getStringType()), "verified platform call " + expected.name());
        return selected;
    }

    private static String propertyRead(Tree.Term term, PropertyRead property, String key) {
        var call = (Tree.InvocationExpression) term;
        var member = (Tree.QualifiedMemberExpression) call.getPrimary();
        require((member.getDeclaration() == property.header() || member.getDeclaration() == property.method())
                && (reads(member.getPrimary(), property.headerObject()) || reads(member.getPrimary(), property.jvmObject()))
                && member.getMemberOperator() instanceof Tree.MemberOp && call.getTypeModel().isExactly(property.header().getType()),
                "checked process.propertyValue");
        return literal(argument(call), key);
    }

    private static boolean required(Function method, org.eclipse.ceylon.model.typechecker.model.Type input) {
        if (method.getParameterLists().size() != 1 || !method.getTypeParameters().isEmpty()) return false;
        var parameters = method.getFirstParameterList().getParameters();
        return parameters.size() == 1 && !parameters.getFirst().isDefaulted() && !parameters.getFirst().isSequenced()
                && parameters.getFirst().getType().isExactly(input);
    }

    private static Tree.Variable exists(Tree.ConditionList list) {
        require(list.getConditions().size() == 1 && list.getConditions().getFirst() instanceof Tree.ExistsCondition present
                && !present.getNot() && present.getVariable() instanceof Tree.Variable, "single positive exists binding");
        return (Tree.Variable) ((Tree.ExistsCondition) list.getConditions().getFirst()).getVariable();
    }

    private static Tree.Term condition(Tree.ConditionList list) {
        require(list.getConditions().size() == 1, "one Boolean condition");
        return ((Tree.BooleanCondition) list.getConditions().getFirst()).getExpression().getTerm();
    }

    private static List<Tree.PositionalArgument> positional(Tree.InvocationExpression call) {
        require(call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null, "checked positional call");
        return call.getPositionalArgumentList().getPositionalArguments();
    }

    private static Tree.Term argument(Tree.InvocationExpression call) {
        var arguments = positional(call);
        require(arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument, "one listed argument");
        return ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
    }

    private static Tree.Term specified(Tree.MethodDeclaration node) { return node.getSpecifierExpression().getExpression().getTerm(); }
    private static Tree.Term specified(Tree.AttributeDeclaration node) {
        return node.getSpecifierOrInitializerExpression().getExpression().getTerm();
    }

    private static String literal(Tree.Term node, String expected) {
        require(node instanceof Tree.StringLiteral literal && literal.getText().equals(expected), "checked literal " + expected);
        return node.getText();
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression member && member.getDeclaration() == declaration;
    }

    private static Tree.Statement only(Tree.Block block) {
        require(block.getStatements().size() == 1, "single selected statement");
        return block.getStatements().getFirst();
    }

    private static Tree.Term result(Tree.Statement statement) { return ((Tree.Return) statement).getExpression().getTerm(); }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new IllegalStateException("Unexpected checked operatingSystem projection: " + detail);
    }
}
