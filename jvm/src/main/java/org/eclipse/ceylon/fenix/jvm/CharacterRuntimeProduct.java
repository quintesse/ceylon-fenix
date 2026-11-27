package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.ParameterizedType;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedCharacterRuntime;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Mixed Java/Ceylon projections needed by the unchanged native Character. */
final class CharacterRuntimeProduct {
    static final String BINDINGS = "character-bindings.tsv";
    static final String OMISSIONS = """
            Ordinal and Enumerable annotations and documentation\tChecked declaration metadata is omitted from the Java projections
            FinalAnnotation class and constructor shells\tThe native owner requires only its Java annotation interface
            Native Util.java methods beyond toInt and makeUnimplementedMixinAccessException\tThe other methods require larger runtime and compiler inputs
            Character ranges and general collection transport\tThe Character witness uses the shared Iterator protocol; ranges, String and full collections remain open
            """;
    private CharacterRuntimeProduct() {}

    static String emit(VerifiedCharacterRuntime checked, Map<String, String> generated) {
        return emit(checked, generated, false);
    }

    static String emit(VerifiedCharacterRuntime checked, Map<String, String> generated, boolean metadata) {
        return emit(checked, generated, metadata, null);
    }

    static String emit(VerifiedCharacterRuntime checked, Map<String, String> generated, boolean metadata,
            CheckedRuntimeAllocation allocation) {
        var ordinal = checked.ordinal().getDeclarationModel();
        var enumerable = checked.enumerable().getDeclarationModel();
        var other = enumerable.getTypeParameters().getFirst().getName();
        var use = "<" + other + ">";
        var ordinalSource = new StringBuilder(header(ordinal, metadata)).append(" {\n");
        for (var statement : checked.ordinal().getInterfaceBody().getStatements()) {
            var member = ((Tree.AttributeDeclaration) statement).getDeclarationModel();
            require(member.isFormal(), member.getName());
            ordinalSource.append("    ").append(signature(member, ordinal)).append(";\n");
        }
        generated.put(allocation == null ? "ceylon/language/Ordinal.java" : allocation.source(ordinal),
                ordinalSource.append("}\n").toString());
        var enumerableSource = new StringBuilder(header(enumerable, metadata))
                .append(" extends ").append(ordinal.getName()).append(use).append(" {\n")
                .append("""
                            default Enumerable$impl<%s> $ceylon$language$Enumerable$impl() {
                                return new Enumerable$impl<>(this);
                            }
                        """.formatted(other));
        var companion = new StringBuilder("""
                package ceylon.language;
                public final class Enumerable$impl%s {
                    private final Enumerable%s owner;
                    public Enumerable$impl(Enumerable%s owner) { this.owner = owner; }
                """.formatted(parameters(enumerable), use, use));
        for (var statement : checked.enumerable().getInterfaceBody().getStatements()) {
            var member = (TypedDeclaration) ((Tree.Declaration) statement).getDeclarationModel();
            var signature = signature(member, enumerable);
            if (member.isFormal()) enumerableSource.append("    ").append(signature).append(";\n");
            else {
                require(member.isDefault(), member.getName());
                var arguments = member instanceof Function method
                        ? method.getFirstParameterList().getParameters().getFirst().getName() : "";
                enumerableSource.append("    default ").append(signature)
                        .append(" { return $ceylon$language$Enumerable$impl().").append(javaName(member))
                        .append("(").append(arguments).append("); }\n");
                var body = switch (statement) {
                    case Tree.AttributeDeclaration attribute -> projection(attribute.getSpecifierOrInitializerExpression()
                            .getExpression().getTerm(), member, allocation);
                    case Tree.MethodDeclaration method -> projection(method.getSpecifierExpression().getExpression().getTerm(), member, allocation);
                    default -> throw new IllegalStateException("Unexpected pinned Enumerable body " + member.getName());
                };
                companion.append("    public ").append(signature).append(" { return ").append(body).append("; }\n");
            }
        }
        generated.put(allocation == null ? "ceylon/language/Enumerable.java" : allocation.source(enumerable),
                enumerableSource.append("}\n").toString());
        generated.put(allocation == null ? "ceylon/language/Enumerable$impl.java" : allocation.companionSource(enumerable),
                companion.append("}\n").toString());
        return """
                source\tselection\towner\tmember\tdescriptor
                language/src/ceylon/language/Comparable.ceylon\tself application with Object erasure\tceylon.language.Comparable\tcompare\t(Ljava/lang/Object;)Lceylon/language/Comparison;
                language/src/ceylon/language/Comparable.ceylon\tchecked default bodies\tceylon.language.Comparable$impl\tlargerThan,smallerThan,notSmallerThan,notLargerThan\t(Ljava/lang/Object;)Z
                language/src/ceylon/language/Ordinal.ceylon\tformal getters\tceylon.language.Ordinal\tgetSuccessor,getPredecessor\t()Ljava/lang/Object;
                language/src/ceylon/language/Enumerable.ceylon\tformal neighbour\tceylon.language.Enumerable\tneighbour\t(J)Ljava/lang/Object;
                language/src/ceylon/language/Enumerable.ceylon\tformal offset\tceylon.language.Enumerable\toffset\t(Ljava/lang/Object;)J
                language/src/ceylon/language/Enumerable.ceylon\tchecked default getters\tceylon.language.Enumerable$impl\tgetSuccessor,getPredecessor\t()Ljava/lang/Object;
                language/src/ceylon/language/Enumerable.ceylon\tchecked default sign\tceylon.language.Enumerable$impl\toffsetSign\t(Ljava/lang/Object;)J
                language/src/ceylon/language/annotations.ceylon\tchecked final annotation constraints\tceylon.language.FinalAnnotation$annotation$\t-\t-
                language/runtime/ceylon/language/Character.java\tunchanged native source\tceylon.language.Character\tinstance\t(I)Lceylon/language/Character;
                language/runtime/ceylon/language/Character.java\tunchanged native source\tceylon.language.Character\tintValue\t()I
                language/runtime/ceylon/language/Character.java\tclosed descriptor\tceylon.language.Character\t$getType$\t()Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
                language/runtime/org/eclipse/ceylon/compiler/java/Util.java\textracted original implementation\torg.eclipse.ceylon.compiler.java.Util\ttoInt\t(J)I
                language/runtime/org/eclipse/ceylon/compiler/java/Util.java\textracted original implementation\torg.eclipse.ceylon.compiler.java.Util\tmakeUnimplementedMixinAccessException\t()Ljava/lang/RuntimeException;
                """;
    }

    private static String header(Interface model, boolean metadata) {
        return "package ceylon.language;\n" + (metadata ? CheckedEmissionRuntimeProduct.checkedTypeMetadata(model) : "")
                + "public interface " + model.getName() + parameters(model);
    }

    private static String parameters(Interface model) {
        var name = model.getTypeParameters().getFirst().getName();
        return "<" + name + " extends java.lang.Object & " + model.getName() + "<" + name + ">>";
    }

    private static String javaName(TypedDeclaration member) {
        return member instanceof Function ? member.getName() : SourceLibrarySymbols.getter(member.getName());
    }

    private static String signature(TypedDeclaration member, Interface owner) {
        var arguments = member instanceof Function method
                ? method.getFirstParameterList().getParameters().stream()
                    .map(parameter -> carrier(parameter.getModel(), owner) + " " + parameter.getName()).toList()
                : List.<String>of();
        return carrier(member, owner) + " " + javaName(member) + "(" + String.join(", ", arguments) + ")";
    }

    private static String carrier(TypedDeclaration declaration, Interface owner) {
        var type = declaration.getType();
        var other = owner.getTypeParameters().getFirst();
        if (type.getDeclaration() == other) return other.getName();
        require(type.isExactly(owner.getUnit().getIntegerType()), declaration.getName());
        return "long";
    }

    private static String projection(Tree.Term term, TypedDeclaration member, CheckedRuntimeAllocation allocation) {
        return switch (term) {
            case Tree.InvocationExpression call -> {
                var target = (Tree.BaseMemberExpression) call.getPrimary();
                var function = (Function) target.getDeclaration();
                require(function.isFormal() && function.getContainer() == member.getContainer(), member.getName());
                var argument = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst();
                var binding = allocation == null ? function.getName() : allocation.dispatch(call, function, target.getTarget());
                yield "owner." + binding + "(" + projection(argument.getExpression().getTerm(), member, allocation) + ")";
            }
            case Tree.QualifiedMemberExpression read -> {
                require(read.getDeclaration() == read.getUnit().getIntegerDeclaration().getDirectMember("sign", null, false),
                        member.getName());
                var symbol = "Integer.getSign";
                if (allocation != null) {
                    var slot = allocation.integerSign(read);
                    symbol = slot.owner().substring(slot.owner().lastIndexOf('.') + 1) + "." + slot.member();
                }
                yield symbol + "(" + projection(read.getPrimary(), member, allocation) + ")";
            }
            case Tree.BaseMemberExpression read -> {
                var parameter = ((Function) member).getFirstParameterList().getParameters().getFirst();
                require(read.getDeclaration() == parameter.getModel(), member.getName());
                yield parameter.getName();
            }
            case Tree.NaturalLiteral literal -> Long.parseLong(literal.getText()) + "L";
            case Tree.NegativeOp negative -> "-" + projection(negative.getTerm(), member, allocation);
            default -> throw new IllegalStateException("Unexpected pinned Enumerable expression " + member.getName());
        };
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var character = loader.loadClass(LanguageRuntime.CHARACTER);
        var comparable = loader.loadClass(LanguageRuntime.COMPARABLE);
        var ordinal = loader.loadClass(LanguageRuntime.ORDINAL);
        var enumerable = loader.loadClass(LanguageRuntime.ENUMERABLE);
        var applications = Arrays.stream(character.getGenericInterfaces()).filter(ParameterizedType.class::isInstance)
                .map(ParameterizedType.class::cast).toList();
        for (var protocol : List.of(comparable, enumerable)) {
            require(applications.stream().anyMatch(type -> type.getRawType() == protocol
                    && Arrays.equals(type.getActualTypeArguments(), new java.lang.reflect.Type[] {character})),
                    "Character " + protocol.getName() + " application");
        }
        require(ordinal.isAssignableFrom(enumerable), "Enumerable Ordinal parent");
        var lookup = MethodHandles.publicLookup();
        var comparison = loader.loadClass(LanguageRuntime.COMPARISON);
        lookup.findStatic(character, "instance", MethodType.methodType(character, int.class));
        lookup.findVirtual(character, "intValue", MethodType.methodType(int.class));
        lookup.findVirtual(character, "compare", MethodType.methodType(comparison, character));
        lookup.findVirtual(character, "offset", MethodType.methodType(long.class, character));
        lookup.findVirtual(character, "neighbour", MethodType.methodType(character, long.class));
        require(character.getMethod("compare", Object.class).isBridge() && character.getMethod("offset", Object.class).isBridge()
                && Arrays.stream(character.getMethods()).anyMatch(method -> method.getName().equals("neighbour")
                        && method.getReturnType() == Object.class && method.isBridge()), "Character erased bridges");
    }

    private static void require(boolean condition, String location) {
        if (!condition) throw new IllegalStateException("Unexpected Character protocol binding: " + location);
    }
}
