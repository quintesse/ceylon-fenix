package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** JVM projection of the checked Number and Exponentiable hierarchy. */
final class NumberRuntimeProduct {
    static final Set<String> NAMES = Set.of("Multiplicable", "Numeric", "Number", "Exponentiable");
    static final List<VerifiedNumericUnit.Resource> SOURCES = VerifiedNumericUnit.RESOURCES.stream()
            .filter(resource -> NAMES.contains(resource.name())).toList();
    static final String BINDINGS = "number-protocol-bindings.tsv";
    static final String OMISSIONS = """
            Multiplicable, Numeric, Number and Exponentiable annotations and documentation	Checked metadata is omitted from the Java projections
            Other numeric protocols and native owners	Integral, Scalable and primitive exponent boxing remain outside this projection
            """;

    private NumberRuntimeProduct() {}

    static boolean selects(String source) {
        return SOURCES.stream().anyMatch(resource -> resource.source().equals(source));
    }

    static String emit(List<VerifiedNumericUnit> protocols, Map<String, String> generated) {
        var bindings = new StringBuilder("source\tselection\towner\tmember\tdescriptor\n");
        for (var protocol : protocols) {
            var model = protocol.declaration();
            if (!NAMES.contains(model.getName())) continue;
            boolean number = model.getName().equals("Number");
            var source = new StringBuilder(header(model)).append(" {\n");
            for (var node : protocol.metadataOwners().subList(1, protocol.metadataOwners().size())) {
                var member = (TypedDeclaration) node.getDeclarationModel();
                var function = member instanceof Function method ? method : null;
                var inputs = function == null ? List.<org.eclipse.ceylon.model.typechecker.model.Parameter>of()
                        : function.getFirstParameterList().getParameters();
                if (!number)
                    source.append("    ").append(signature(member, inputs.stream().map(p -> p.getName()).toList())).append(";\n");
                var descriptor = inputs.stream().map(input -> descriptor(input.getType())).collect(Collectors.joining("", "(", ")"))
                        + descriptor(member.getType());
                binding(bindings, model, member, member.isFormal() ? "formal" : "checked default", "", descriptor);
                if (member.isDefault()) binding(bindings, model, member, "checked default body", "$impl", descriptor);
            }
            if (!number) generated.put("ceylon/language/" + model.getName() + ".java", source.append("}\n").toString());
        }
        return bindings.toString();
    }

    private static void binding(StringBuilder target, Interface owner, TypedDeclaration member,
            String selection, String suffix, String descriptor) {
        target.append("language/src/ceylon/language/").append(owner.getName()).append(".ceylon\t")
                .append(selection).append("\tceylon.language.").append(owner.getName()).append(suffix).append('\t')
                .append(LinkedNumericProtocols.javaName(member)).append('\t').append(descriptor).append('\n');
    }

    static String header(Interface model) {
        return "package ceylon.language;\npublic interface " + model.getName() + parameters(model)
                + (model.getSatisfiedTypes().isEmpty() ? "" : model.getSatisfiedTypes().stream()
                        .map(NumberRuntimeProduct::application).collect(Collectors.joining(", ", " extends ", "")));
    }

    static String parameters(Interface model) {
        return model.getTypeParameters().stream()
                .map(parameter -> parameter.getName() + " extends java.lang.Object & " + application(parameter.getSatisfiedTypes().getFirst()))
                .collect(Collectors.joining(", ", "<", ">"));
    }

    private static String application(Type type) {
        return SourceLibrarySymbols.applied(type.getDeclaration().getName(),
                type.getTypeArgumentList().stream().map(argument -> argument.getDeclaration().getName()).toList());
    }

    static String signature(TypedDeclaration member, List<String> names) {
        return signature(member, names, false);
    }

    static String signature(TypedDeclaration member, List<String> names, boolean annotateDefaults) {
        var inputs = new java.util.ArrayList<String>();
        if (member instanceof Function method) {
            var parameters = method.getFirstParameterList().getParameters();
            for (int i = 0; i < parameters.size(); i++) {
                var parameter = parameters.get(i);
                var metadata = annotateDefaults && parameter.isDefaulted()
                        ? "@org.eclipse.ceylon.compiler.java.metadata.Defaulted " : "";
                inputs.add(metadata + carrier(parameter.getType()) + " " + names.get(i));
            }
        }
        return carrier(member.getType()) + " " + LinkedNumericProtocols.javaName(member) + "(" + String.join(", ", inputs) + ")";
    }

    private static String carrier(Type type) {
        if (type.getDeclaration() instanceof TypeParameter parameter) return parameter.getName();
        return switch (descriptor(type)) {
            case "Z" -> "boolean";
            case "J" -> "long";
            case "Lceylon/language/Comparison;" -> "Comparison";
            default -> throw new IllegalStateException("Unexpected pinned Number carrier: " + type.asString());
        };
    }

    static String descriptor(Type type) {
        var unit = type.getDeclaration().getUnit();
        if (type.getDeclaration() instanceof TypeParameter) return "Ljava/lang/Object;";
        if (type.isExactly(unit.getBooleanType())) return "Z";
        if (type.isExactly(unit.getIntegerType())) return "J";
        if (type.getDeclaration() == unit.getLanguageModuleDeclaration("Comparison")) return "Lceylon/language/Comparison;";
        throw new IllegalStateException("Unexpected pinned Number type: " + type.asString());
    }
}
