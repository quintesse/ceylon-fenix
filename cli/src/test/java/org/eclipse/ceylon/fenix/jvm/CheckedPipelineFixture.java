package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the checked body compiler on application and pinned library declarations. */
public final class CheckedPipelineFixture {
    private CheckedPipelineFixture() {}

    public static void emit(Path source, Path destination) throws IOException {
        var name = source.getFileName().toString();
        var checked = CeylonTypechecker.check(List.of(new SourceUnit(name, "", Files.readString(source))));
        assertTrue(checked.successful(), () -> checked.diagnostics().toString());
        var unit = checked.units().stream().filter(input -> input.sourceName().equals(name)).findFirst().orElseThrow();
        var owner = (Tree.InterfaceDefinition) unit.compilationUnit().getDeclarations().getFirst();
        var methods = owner.getInterfaceBody().getStatements().stream().map(Tree.MethodDeclaration.class::cast).toList();
        writeBody("CheckedPipeline", methods, destination);
    }

    public static void emitOriginalMap(Path destination) throws IOException {
        var checked = VerifiedLanguageSlice.checkWithIterableMapRuntime(
                CheckedPipelineFixture.class.getClassLoader()::getResourceAsStream);
        var owner = checked.iterable();
        var map = owner.declaration().getDirectMember("map", null, false);
        var body = owner.owners().stream().filter(member -> member.getDeclarationModel() == map)
                .map(Tree.MethodDeclaration.class::cast).findFirst().orElseThrow();
        writeBody("CheckedOriginalMap", List.of(body), destination);
    }

    private static void writeBody(String owner, List<Tree.MethodDeclaration> declarations, Path destination)
            throws IOException {
        var methods = new StringBuilder();
        var classes = new StringBuilder();
        for (var method : declarations) {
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

                final class %s {
                """.formatted(owner) + methods + "}\n" + classes);
    }
}
