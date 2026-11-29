package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Exact callable and applied variables of the original Iterable accumulators. */
record CheckedAccumulatorSignature(Type element, Type result, Parameter initial, Function callback) {
    static CheckedAccumulatorSignature from(Tree.AnyMethod syntax) {
        var method = syntax.getDeclarationModel();
        var unit = syntax.getUnit();
        var iterable = unit.getIterableDeclaration();
        var element = iterable.getTypeParameters().getFirst().getType();
        boolean maximum = method.getName().equals("max");
        if (method.getContainer() != iterable || !method.isDefault() || method.isNative()
                || method.getParameterLists().size() != 1 || method.getTypeParameters().size() != (maximum ? 0 : 1))
            throw mismatch(syntax);
        var parameters = method.getFirstParameterList().getParameters();
        if (parameters.size() != (maximum ? 1 : 2) || parameters.stream().anyMatch(p -> p.isDefaulted() || p.isSequenced())
                || !(parameters.getLast().getModel() instanceof Function callback) || callback.getParameterLists().size() != 1)
            throw mismatch(syntax);
        var input = maximum ? element : method.getTypeParameters().getFirst().getType();
        var result = maximum ? ((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration)
                unit.getLanguageModuleDeclaration("Comparison")).getType() : input;
        var first = maximum ? null : parameters.getFirst();
        var operands = callback.getFirstParameterList().getParameters();
        if (operands.size() != 2 || !operands.getFirst().getType().isExactly(input) || !operands.getLast().getType().isExactly(element)
                || !callback.getType().isExactly(result) || first != null && !first.getType().isExactly(result))
            throw mismatch(syntax);
        var expected = switch (method.getName()) {
            case "fold" -> result;
            case "scan" -> iterable.appliedType(null, java.util.List.of(result, unit.getNothingType()));
            case "max" -> org.eclipse.ceylon.model.typechecker.model.ModelUtil.unionType(element,
                    iterable.getTypeParameters().getLast().getType(), unit);
            default -> throw mismatch(syntax);
        };
        if (!method.getType().isExactly(expected)) throw mismatch(syntax);
        return new CheckedAccumulatorSignature(element, result, first, callback);
    }

    private static IllegalStateException mismatch(Tree.AnyMethod syntax) {
        return new IllegalStateException("Unexpected checked accumulator signature at " + syntax.getUnit().getFilename()
                + ":" + syntax.getToken().getLine());
    }
}
