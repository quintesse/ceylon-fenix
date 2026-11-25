package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

record LinkedNumericProtocols(boolean additive, boolean binary) {
    static final LinkedNumericProtocols NONE = new LinkedNumericProtocols(false, false);

    static LinkedNumericProtocols from(LanguageRuntime runtime) {
        return runtime == null ? NONE : new LinkedNumericProtocols(runtime.hasAdditiveProtocols(), runtime.hasBinaryProtocol());
    }

    String binaryName(Declaration model) {
        if (model == null || !additive && !binary) return null;
        var unit = model.getUnit();
        if (binary && model == unit.getLanguageModuleDeclaration("Binary")) return LanguageRuntime.BINARY;
        return additive ? AdditiveRuntimeProduct.binaryName(model, unit) : null;
    }

    String memberOwner(Declaration member) {
        return member.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Interface protocol
                ? binaryName(protocol) : null;
    }

    boolean ownsSource(String source) {
        return additive && AdditiveRuntimeProduct.selects(source) || binary && BinaryRuntimeProduct.SOURCE.source().equals(source);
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
