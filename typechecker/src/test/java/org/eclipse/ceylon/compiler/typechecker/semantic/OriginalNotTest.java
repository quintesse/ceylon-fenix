package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OriginalNotTest {
    @Test void checkedIdentityIsInvocationLocalOnBothRoutes() throws Exception {
        VerifiedLanguageFunction previous = null;
        for (boolean prepared : List.of(false, true)) for (String prefix : List.of("", "import ceylon.language {invert=not} ")) {
            String name = prefix.isEmpty() ? "not" : "invert";
            var sources = List.of(new SourceUnit("run.ceylon", "app", prefix +
                    "class Sample(){} Boolean yes(Sample x)=>true;shared void run(){value f="+name+"<Sample>(yes);}"));
            var checked = prepared ? CeylonTypechecker.checkPrepared(sources,
                    PreparedJavaDependencies.prepare(JavaDependencyInputs.empty(), sources)) : CeylonTypechecker.check(sources);
            assertTrue(checked.successful(), checked.diagnostics().toString());
            assertEquals(1, checked.units().size());
            var handle = checked.executableLanguageFunction();
            assertNotNull(handle); assertNotSame(previous, handle);
            if (previous != null) assertNotSame(previous.declaration(), handle.declaration());
            previous = handle;
            assertSame(handle.declaration(), checked.units().getFirst().compilationUnit().getUnit().getLanguageModuleDeclaration("not"));
            int[] matches = {0};
            checked.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.BaseMemberExpression n) {
                    if (n.getIdentifier().getText().equals(name)) { assertSame(handle.declaration(), n.getDeclaration()); matches[0]++; }
                    super.visit(n);
                }
            });
            assertEquals(1, matches[0]);
            var method = (Tree.MethodDeclaration)handle.method();
            var negation = assertInstanceOf(Tree.NotOp.class, method.getSpecifierExpression().getExpression().getTerm());
            var call = assertInstanceOf(Tree.InvocationExpression.class, negation.getTerm());
            assertSame(method.getParameterLists().getFirst().getParameters().getFirst().getParameterModel().getModel(),
                    ((Tree.BaseMemberExpression)call.getPrimary()).getDeclaration());
            var arg = (Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().getFirst();
            assertSame(method.getParameterLists().getLast().getParameters().getFirst().getParameterModel().getModel(),
                    ((Tree.BaseMemberExpression)arg.getExpression().getTerm()).getDeclaration());
            assertNotNull(method.getAnnotationList().getAnonymousAnnotation());
            assertEquals(3, method.getAnnotationList().getAnnotations().size());
            assertNull(new TypecheckResult(checked.units(),checked.diagnostics(),true,checked.javaBindings()).executableLanguageFunction());
        }
    }
    @Test void consumedBytesFailClosedEvenForParseableChanges() {
        var loader = getClass().getClassLoader();
        for (String mode : List.of("missing", "doc", "body")) {
            var e = assertThrows(BootstrapException.class, () -> LanguageBootstrap.load(name -> {
                if (!name.equals(VerifiedLanguageFunction.SOURCE)) return loader.getResourceAsStream(name);
                if (mode.equals("missing")) return null;
                byte[] bytes;
                try (var in = loader.getResourceAsStream(name)) { bytes = in.readAllBytes(); }
                String text = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
                text = mode.equals("doc") ? text.replace("Returns", "returns") : text.replace("!p(val)", " p(val)");
                return new ByteArrayInputStream(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }));
            assertTrue(e.getMessage().contains("Cannot initialize bundled language"));
        }
    }
}
