package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

record LinkedNumericProtocols(boolean additive, boolean binary, boolean number, boolean floating, boolean checkedExport) {
    LinkedNumericProtocols(boolean additive, boolean binary, boolean number, boolean floating) {
        this(additive, binary, number, floating, false);
    }
    static final LinkedNumericProtocols NONE = new LinkedNumericProtocols(false, false, false, false);

    static LinkedNumericProtocols from(LanguageRuntime runtime) {
        return runtime == null ? NONE : new LinkedNumericProtocols(runtime.hasAdditiveProtocols(), runtime.hasBinaryProtocol(),
                runtime.hasNumberProtocols(), runtime.hasFloatProtocols());
    }

    String binaryName(Declaration model) {
        if (model == null || !additive && !binary && !number) return null;
        var unit = model.getUnit();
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
                || number && NumberRuntimeProduct.selects(source);
    }

    static String javaName(TypedDeclaration member) {
        return member instanceof Function ? member.getName() : SourceLibrarySymbols.getter(member.getName());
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
