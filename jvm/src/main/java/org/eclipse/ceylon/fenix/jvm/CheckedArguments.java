package org.eclipse.ceylon.fenix.jvm;

import java.util.LinkedHashMap;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;

/** Checked formal bindings in written evaluation order for direct calls. */
final class CheckedArguments {
    private CheckedArguments() {}

    static Tree.Expression single(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression primary)
                || !(primary.getDeclaration() instanceof Function method)) return null;
        var supplied = written(call, method);
        return supplied != null && supplied.size() == 1 ? supplied.firstEntry().getValue() : null;
    }

    static Tree.Expression singleListed(Tree.InvocationExpression call) {
        if (call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null) return null;
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        return arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument listed
                ? listed.getExpression() : null;
    }

    static LinkedHashMap<Parameter, Tree.Expression> written(Tree.InvocationExpression call, Function method) {
        return written(call, method.getFirstParameterList().getParameters());
    }

    static LinkedHashMap<Parameter, Tree.Expression> written(Tree.InvocationExpression call, List<Parameter> formals) {
        var result = new LinkedHashMap<Parameter, Tree.Expression>();
        if (call.getNamedArgumentList() != null) {
            var named = call.getNamedArgumentList();
            if (named.getSequencedArgument() != null) return null;
            for (var arg : named.getNamedArguments()) {
                if (!(arg instanceof Tree.SpecifiedArgument value) || !formals.contains(arg.getParameter())
                        || result.putIfAbsent(arg.getParameter(), value.getSpecifierExpression().getExpression()) != null) return null;
            }
        } else if (call.getPositionalArgumentList() != null) {
            for (var arg : call.getPositionalArgumentList().getPositionalArguments()) {
                if (!(arg instanceof Tree.ListedArgument value) || !formals.contains(arg.getParameter())
                        || result.putIfAbsent(arg.getParameter(), value.getExpression()) != null) return null;
            }
        } else return null;
        return result;
    }
}
