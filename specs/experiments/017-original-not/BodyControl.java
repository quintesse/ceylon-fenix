package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Counterfactual only: join units and omit metadata on disposable checked ASTs. */
public final class BodyControl {
    public static void main(String[] args) throws Exception {
        var user = new SourceUnit("app/run.ceylon", "app", Files.readString(Path.of(args[0])));
        var names = List.of(args).subList(2, args.length);
        var result = CeylonJvmCompiler.compile(List.of(user),
                new JvmCompileOptions(new EntryPoint("app", "run"), Path.of(args[1])),
                new JavaEmitter()::emit, stage -> {}, inputs -> {
                    var snapshot = BootstrapProbe.inspect(inputs.getFirst(), names);
                    var joined = new ArrayList<>(snapshot.user().units());
                    for (var unit : snapshot.selected()) {
                        var method = (Tree.MethodDeclaration) unit.compilationUnit().getDeclarations().getFirst();
                        var body = method.getSpecifierExpression();
                        // The checked model retains its original annotations. Suppress only their
                        // lowering-time syntax in this control. Never change the expression tree.
                        var modifiers = new Tree.AnnotationList(null);
                        for (var a : method.getAnnotationList().getAnnotations()) {
                            var target = ((Tree.BaseMemberExpression) a.getPrimary()).getDeclaration();
                            if (target == method.getUnit().getLanguageModuleDeclaration("shared")) modifiers.addAnnotation(a);
                        }
                        method.setAnnotationList(modifiers);
                        for (var list : method.getParameterLists()) for (var param : list.getParameters()) {
                            var typed = ((Tree.ValueParameterDeclaration) param).getTypedDeclaration();
                            typed.setAnnotationList(new Tree.AnnotationList(null));
                        }
                        if (method.getSpecifierExpression() != body) throw new AssertionError("body replaced");
                        joined.add(unit);
                    }
                    return new TypecheckResult(joined, snapshot.user().diagnostics(), true, snapshot.user().javaBindings());
                });
        if (!result.successful()) throw new AssertionError(result.diagnostics());
    }
}
