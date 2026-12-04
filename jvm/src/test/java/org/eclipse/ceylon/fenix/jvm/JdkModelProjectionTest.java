package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.java.loader.JdkModelProjection;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JdkModelProjectionTest {
    private Modules modules() {
        var modules = new Modules();
        var checked = org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker.check(java.util.List.of(
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("run.ceylon", "projectiontest", "shared void run() {}")));
        assertTrue(checked.successful(), () -> checked.diagnostics().toString());
        var application = checked.units().getFirst().compilationUnit().getUnit().getPackage().getModule();
        var language = application.getLanguageModule();
        modules.setDefaultModule(application);
        modules.setLanguageModule(language);
        return modules;
    }

    @Test void projectsKindsAndRegistersPackagesOnDemand() throws Exception {
        var modules = modules();
        try (var projection = new JdkModelProjection(modules)) {
            var iterable = projection.declaration("java.lang.Iterable");
            assertInstanceOf(Interface.class, iterable);
            assertTrue(iterable.isJava());
            assertEquals(1, iterable.getTypeParameters().size());
            assertFalse(iterable.getTypeParameters().getFirst().isReified());
            assertSame(iterable, projection.module().getPackage("java.lang").getDirectMember("Iterable", null, false));
            assertInstanceOf(Interface.class, projection.declaration("java.io.Serializable"));
            assertTrue(modules.getListOfModules().contains(projection.module()));
            assertTrue(modules.getDefaultModule().getImports().stream().anyMatch(i -> i.getModule() == projection.module()));
        }
    }

    @Test void projectsArbitraryGenericSupertypesRecursiveBoundsAndNestedTypes() throws Exception {
        try (var projection = new JdkModelProjection(modules())) {
            var list = projection.declaration("java.util.ArrayList");
            assertInstanceOf(org.eclipse.ceylon.model.typechecker.model.Class.class, list);
            assertEquals("AbstractList", list.getExtendedType().getDeclaration().getName());
            assertSame(list.getTypeParameters().getFirst(), list.getExtendedType().getTypeArgumentList().getFirst().getDeclaration());
            assertTrue(list.getSatisfiedTypes().stream().anyMatch(t -> t.getDeclaration().getName().equals("List")));
            var enumeration = projection.declaration("java.lang.Enum");
            var bound = enumeration.getTypeParameters().getFirst().getSatisfiedTypes().getFirst();
            assertSame(enumeration, bound.getDeclaration());
            assertSame(enumeration.getTypeParameters().getFirst(), bound.getTypeArgumentList().getFirst().getDeclaration());
            var entry = projection.declaration("java.util.Map.Entry");
            assertInstanceOf(Interface.class, entry);
            assertSame(projection.declaration("java.util.Map"), entry.getContainer());
            assertEquals(2, entry.getTypeParameters().size());
            var klass = projection.declaration("java.lang.Class");
            assertEquals(1, klass.getTypeParameters().size());
            assertTrue(klass.getSatisfiedTypes().stream().anyMatch(t -> t.getDeclaration().getName().equals("OfField")));
        }
    }

    @Test void javaMemberRequestsFailExplicitly() throws Exception {
        try (var projection = new JdkModelProjection(modules())) {
            var string = projection.declaration("java.lang.String");
            var error = assertThrows(UnsupportedOperationException.class, () -> string.getMember("length", null, false));
            assertTrue(error.getMessage().startsWith("Fenix: D2 "));
            assertTrue(assertThrows(UnsupportedOperationException.class, string::getMembers).getMessage().startsWith("Fenix: D2 "));
        }
    }
}
