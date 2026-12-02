package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Emits two test-local checked declarations using the runtime builder's body compiler. */
public final class CheckedPipelineFixture {
    private CheckedPipelineFixture() {}

    public static void emit(Path source, Path destination) throws IOException {
        var name = source.getFileName().toString();
        var checked = CeylonTypechecker.check(List.of(new SourceUnit(name, "", Files.readString(source))));
        assertTrue(checked.successful(), () -> checked.diagnostics().toString());
        var unit = checked.units().stream().filter(input -> input.sourceName().equals(name)).findFirst().orElseThrow();
        var owner = (Tree.InterfaceDefinition) unit.compilationUnit().getDeclarations().getFirst();
        var methods = new StringBuilder();
        var classes = new StringBuilder();
        for (var statement : owner.getInterfaceBody().getStatements()) {
            var method = (Tree.MethodDeclaration) statement;
            var member = method.getDeclarationModel().getName();
            var body = JavaEmitter.emitIterableComprehension(method, "View_" + member, member, false);
            methods.append(body.staticMethod());
            classes.append(body.classes());
        }
        Files.writeString(destination, """
                package ceylon.language;

                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                final class CheckedPipeline {
                """ + methods + "}\n" + classes);
    }
}
