package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Java interface projection of the checked additive protocols. */
final class AdditiveRuntimeProduct {
    static final List<VerifiedNumericUnit.Resource> SOURCES = VerifiedNumericUnit.RESOURCES.stream()
            .filter(resource -> Set.of("Summable", "Invertible").contains(resource.name())).toList();
    static final String BINDINGS = "additive-protocol-bindings.tsv";
    static final String RECORD = """
            source	selection	owner	member	descriptor
            language/src/ceylon/language/Summable.ceylon	formal	ceylon.language.Summable	plus	(Ljava/lang/Object;)Ljava/lang/Object;
            language/src/ceylon/language/Invertible.ceylon	formal	ceylon.language.Invertible	getNegated	()Ljava/lang/Object;
            language/src/ceylon/language/Invertible.ceylon	checked default	ceylon.language.Invertible	minus	(Ljava/lang/Object;)Ljava/lang/Object;
            language/src/ceylon/language/Invertible.ceylon	checked default body	ceylon.language.Invertible$impl	minus	(Ljava/lang/Object;)Ljava/lang/Object;
            """;
    static final String OMISSIONS = """
            Summable and Invertible annotations and documentation	Checked metadata is omitted from the Java projections
            Other numeric protocol linkage	This product selects application of Summable and Invertible to closed source-library witnesses
            """;

    private AdditiveRuntimeProduct() {}

    static boolean selects(String source) {
        return SOURCES.stream().anyMatch(resource -> resource.source().equals(source));
    }

    static String binaryName(Declaration model, Unit unit) {
        if (model == unit.getLanguageModuleDeclaration("Summable")) return LanguageRuntime.SUMMABLE;
        if (model == unit.getLanguageModuleDeclaration("Invertible")) return LanguageRuntime.INVERTIBLE;
        return null;
    }

    static void emit(List<VerifiedNumericUnit> checked, Map<String, String> generated) {
        var sum = protocol(checked, "Summable");
        var inverse = protocol(checked, "Invertible");
        var plus = member(sum, "plus");
        var negated = member(inverse, "negated");
        var minus = (Tree.MethodDeclaration) inverse.metadataOwners().stream()
                .filter(owner -> owner.getDeclarationModel() == member(inverse, "minus")).findFirst().orElseThrow();
        var body = (Tree.SumOp) minus.getSpecifierExpression().getExpression().getTerm();
        var operand = (Tree.BaseMemberExpression) ((Tree.NegativeOp) body.getRightTerm()).getTerm();
        var parameter = operand.getDeclaration().getName();
        var model = inverse.declaration();
        var other = model.getTypeParameters().getFirst().getName();
        var applied = model.getName() + "<" + other + ">";
        var companion = model.getName() + "$impl";
        var appliedCompanion = companion + "<" + other + ">";
        var accessor = "$ceylon$language$" + companion;
        var owner = (Interface) model.getSatisfiedTypes().getFirst().getDeclaration();
        generated.put("ceylon/language/Summable.java", """
                package ceylon.language;
                public interface %s%s {
                    %s;
                }
                """.formatted(sum.declaration().getName(), parameters(sum.declaration()), signature(plus)));
        generated.put("ceylon/language/Invertible.java", """
                package ceylon.language;
                public interface %s%s extends %s<%s> {
                    %s;
                    default %s %s() { return new %s<>(this); }
                    default %s { return %s().%s(%s); }
                }
                """.formatted(model.getName(), parameters(model), owner.getName(), other, signature(negated),
                appliedCompanion, accessor, companion, signature(minus.getDeclarationModel()), accessor,
                minus.getDeclarationModel().getName(), parameter));
        generated.put("ceylon/language/Invertible$impl.java", """
                package ceylon.language;
                public final class %s%s {
                    private final %s owner;
                    public %s(%s owner) { this.owner = owner; }
                    public %s { return owner.%s(((%s)%s).%s()); }
                }
                """.formatted(companion, parameters(model), applied, companion, applied,
                signature(minus.getDeclarationModel()), plus.getName(), applied, parameter, javaName(negated)));
    }

    private static VerifiedNumericUnit protocol(List<VerifiedNumericUnit> checked, String name) {
        return checked.stream().filter(protocol -> protocol.declaration().getName().equals(name)).findFirst().orElseThrow();
    }

    private static TypedDeclaration member(VerifiedNumericUnit protocol, String name) {
        return (TypedDeclaration) protocol.declaration().getDirectMember(name, null, false);
    }

    static String javaName(TypedDeclaration member) {
        return member instanceof Function ? member.getName() : SourceLibrarySymbols.getter(member.getName());
    }

    private static String signature(TypedDeclaration member) {
        var input = member instanceof Function function ? function.getFirstParameterList().getParameters().getFirst() : null;
        return member.getType().getDeclaration().getName() + " " + javaName(member) + "("
                + (input == null ? "" : input.getType().getDeclaration().getName() + " " + input.getName()) + ")";
    }

    private static String parameters(Interface model) {
        var other = model.getTypeParameters().getFirst().getName();
        return "<" + other + " extends java.lang.Object & " + model.getName() + "<" + other + ">>";
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var summable = loader.loadClass(LanguageRuntime.SUMMABLE);
        var invertible = loader.loadClass(LanguageRuntime.INVERTIBLE);
        var companion = loader.loadClass(LanguageRuntime.INVERTIBLE + "$impl");
        var plus = summable.getDeclaredMethod("plus", Object.class);
        var negated = invertible.getDeclaredMethod("getNegated");
        var minus = invertible.getDeclaredMethod("minus", Object.class);
        if (!summable.isInterface() || !invertible.isInterface() || !summable.isAssignableFrom(invertible)
                || !Modifier.isAbstract(plus.getModifiers()) || plus.getReturnType() != Object.class
                || !Modifier.isAbstract(negated.getModifiers()) || negated.getReturnType() != Object.class
                || !minus.isDefault() || minus.getReturnType() != Object.class
                || companion.getMethod("minus", Object.class).getReturnType() != Object.class
                || invertible.getMethod("$ceylon$language$Invertible$impl").getReturnType() != companion)
            throw new IllegalStateException("Incompatible additive protocol descriptors");
        companion.getConstructor(invertible);
    }
}
