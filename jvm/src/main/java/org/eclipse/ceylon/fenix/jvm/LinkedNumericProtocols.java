package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

record LinkedNumericProtocols(boolean additive, boolean binary, boolean number, boolean floating, boolean checkedExport, boolean integer) {
    LinkedNumericProtocols(boolean additive, boolean binary, boolean number, boolean floating) {
        this(additive, binary, number, floating, false, false);
    }

    LinkedNumericProtocols(boolean additive, boolean binary, boolean number, boolean floating, boolean checkedExport) {
        this(additive, binary, number, floating, checkedExport, false);
    }
    static final LinkedNumericProtocols NONE = new LinkedNumericProtocols(false, false, false, false);

    static LinkedNumericProtocols from(LanguageRuntime runtime) {
        return runtime == null ? NONE : new LinkedNumericProtocols(runtime.hasAdditiveProtocols(), runtime.hasBinaryProtocol(),
                runtime.hasNumberProtocols(), runtime.hasFloatProtocols(), false, runtime.hasCompleteInteger());
    }

    String binaryName(Declaration model) {
        if (model == null || !additive && !binary && !number) return null;
        var unit = model.getUnit();
        if (integer && List.of("Ordinal", "Enumerable", "Integral").contains(model.getName())
                && model == unit.getLanguageModuleDeclaration(model.getName()))
            return "ceylon.language." + model.getName();
        if (checkedExport && List.of("Ordinal", "Enumerable", "Integral", "Scalable").contains(model.getName())
                && model == unit.getLanguageModuleDeclaration(model.getName()))
            return "ceylon.language." + model.getName();
        if (binary && model == unit.getLanguageModuleDeclaration("Binary")) return LanguageRuntime.BINARY;
        if (number && NumberRuntimeProduct.NAMES.contains(model.getName())
                && model == unit.getLanguageModuleDeclaration(model.getName()))
            return "ceylon.language." + model.getName();
        return additive ? AdditiveRuntimeProduct.binaryName(model, unit) : null;
    }

    boolean floatApplication(Type input) {
        if (!floating) return false;
        var type = input.resolveAliases();
        var declaration = type.getDeclaration();
        return floatProtocolOwner(declaration) && type.getVarianceOverrides().isEmpty()
                && type.isExactly(declaration.getUnit().getFloatType().getSupertype(declaration));
    }

    boolean integerApplication(Type input) {
        if (!integer) return false;
        var type = input.resolveAliases();
        var owner = type.getDeclaration();
        return integerProtocolOwner(owner) && type.getVarianceOverrides().isEmpty()
                && type.isExactly(owner.getUnit().getIntegerType().getSupertype(owner));
    }

    boolean integerProtocolOwner(Declaration owner) {
        if (!integer || owner == null) return false;
        var unit = owner.getUnit();
        return List.of("Integral", "Binary", "Exponentiable", "Enumerable", "Ordinal", "Number").contains(owner.getName())
                && owner == unit.getLanguageModuleDeclaration(owner.getName());
    }

    boolean floatProtocolOwner(Declaration declaration) {
        if (!floating || declaration == null) return false;
        var unit = declaration.getUnit();
        return declaration == unit.getLanguageModuleDeclaration("Number")
                || declaration == unit.getLanguageModuleDeclaration("Exponentiable");
    }

    String memberOwner(Declaration member) {
        if (!(member.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Interface protocol))
            return null;
        if (number && protocol == member.getUnit().getLanguageModuleDeclaration("Comparable"))
            return LanguageRuntime.COMPARABLE;
        return binaryName(protocol);
    }

    boolean ownsSource(String source) {
        return additive && AdditiveRuntimeProduct.selects(source)
                || binary && BinaryRuntimeProduct.SOURCE.source().equals(source)
                || number && NumberRuntimeProduct.selects(source)
                || integer && VerifiedNumericUnit.RESOURCES.stream()
                        .filter(resource -> List.of("Ordinal", "Enumerable", "Integral").contains(resource.name()))
                        .anyMatch(resource -> resource.source().equals(source));
    }

    static String javaName(TypedDeclaration member) {
        return member instanceof Function ? member.getName() : SourceLibrarySymbols.getter(member.getName());
    }

    static boolean erasedResultIsLong(Declaration member) {
        return member instanceof TypedDeclaration typed && typed.getType().isExactly(member.getUnit().getIntegerType());
    }

    static List<String> erasedParameters(Declaration member) {
        if (!(member instanceof Function function)) return List.of();
        return function.getFirstParameterList().getParameters().stream().map(parameter -> {
            var type = parameter.getType();
            if (type.isExactly(member.getUnit().getIntegerType())) return "long";
            if (type.isExactly(member.getUnit().getBooleanType())) return "boolean";
            return "java.lang.Object";
        }).toList();
    }
}
