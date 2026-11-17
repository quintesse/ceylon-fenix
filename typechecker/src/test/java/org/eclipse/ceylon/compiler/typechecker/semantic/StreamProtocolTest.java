package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StreamProtocolTest {
    @Test void checkedProtocolOwnersAreFreshIntactAndDetachedResultsCannotGrantTrust() {
        VerifiedStreamUnit previous=null;
        for(int invocation=0;invocation<2;invocation++) {
            var checked=CeylonTypechecker.check(List.of(new SourceUnit("run.ceylon","","shared void run(){}")));
            assertTrue(checked.successful(),checked.diagnostics().toString());
            assertEquals(2,checked.executableStreamUnits().size());
            var iterator=checked.executableStreamUnits().getFirst();var iterable=checked.executableStreamUnits().getLast();
            assertNotSame(previous,iterator);if(previous!=null)assertNotSame(previous.declaration(),iterator.declaration());previous=iterator;
            var unit=checked.units().getFirst().compilationUnit().getUnit();
            assertSame(unit.getLanguageModuleDeclaration("Iterator"),iterator.declaration());
            assertSame(unit.getLanguageModuleDeclaration("Iterable"),iterable.declaration());
            assertEquals(1,iterator.declaration().getTypeParameters().size());assertTrue(iterator.declaration().getTypeParameters().getFirst().isCovariant());
            assertEquals(2,iterable.declaration().getTypeParameters().size());
            assertSame(unit.getLanguageModuleDeclaration("Category"),iterable.declaration().getSatisfiedTypes().getFirst().getDeclaration());
            assertEquals(9,iterable.owners().size());assertTrue(iterable.syntax().getInterfaceBody().getStatements().size()>40);
            var fold=(org.eclipse.ceylon.model.typechecker.model.Function)iterable.declaration().getDirectMember("fold",null,false);
            assertTrue(iterable.owns(fold));assertEquals(1,fold.getTypeParameters().size());
            assertSame(fold.getTypeParameters().getFirst(),fold.getType().getDeclaration());
            var callback=(org.eclipse.ceylon.model.typechecker.model.Function)fold.getFirstParameterList().getParameters().getLast().getModel();
            assertSame(fold.getTypeParameters().getFirst(),callback.getType().getDeclaration());
            assertSame(iterable.declaration().getTypeParameters().getFirst(),callback.getFirstParameterList().getParameters().getLast().getType().getDeclaration());
            assertNotNull(iterable.declaration().getDirectMember("contains",null,false));
            assertFalse(iterable.owns(iterable.declaration().getDirectMember("contains",null,false)));
            for(var owner:iterable.owners()) assertNotNull(owner.getAnnotationList().getAnonymousAnnotation());
            for(var name:List.of("any","every","count")) {
                var original=checked.executableLanguageFunctions().stream().filter(f->f.declaration().getName().equals(name)).findFirst().orElseThrow();
                assertSame(unit.getLanguageModuleDeclaration(name),original.declaration());assertInstanceOf(Tree.MethodDefinition.class,original.method());
            }
            assertTrue(new TypecheckResult(checked.units(),checked.diagnostics(),true,checked.javaBindings()).executableStreamUnits().isEmpty());
        }
    }
    @Test void everyWholeStreamPinRejectsMissingChangedAndSwappedResources() {
        var loader=getClass().getClassLoader();
        for(var pin:VerifiedStreamUnit.RESOURCES) for(var mode:List.of("missing","changed","swapped")) {
            var error=assertThrows(BootstrapException.class,()->LanguageBootstrap.load(name->{
                if(!name.equals(pin.source()))return loader.getResourceAsStream(name);
                if(mode.equals("missing"))return null;
                if(mode.equals("swapped"))return loader.getResourceAsStream(VerifiedStreamUnit.RESOURCES.getFirst().source().equals(name)?VerifiedStreamUnit.RESOURCES.getLast().source():VerifiedStreamUnit.RESOURCES.getFirst().source());
                try(var in=loader.getResourceAsStream(name)){var bytes=in.readAllBytes();bytes[0]^=1;return new ByteArrayInputStream(bytes);}
            }));
            assertTrue(error.getMessage().contains(pin.name()+".ceylon"),error.toString());
        }
    }
}
