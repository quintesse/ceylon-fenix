package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OriginalAndOrTest {
    @Test void identitiesOnBothRoutesAndIntactCallbackBindings() throws Exception {
        var previous = new HashMap<String, Object>();
        var sources = List.of(new SourceUnit("run.ceylon", "app",
                "import ceylon.language {either=or, same=identical} class X(){}Boolean p(X x)=>true;shared void run(){and<X>(p,p);either(p,p);same(X(),X());}"));
        for (boolean prepared : List.of(false,true)) {
            var checked = prepared ? CeylonTypechecker.checkPrepared(sources,
                    PreparedJavaDependencies.prepare(JavaDependencyInputs.empty(),sources)) : CeylonTypechecker.check(sources);
            assertTrue(checked.successful(),checked.diagnostics().toString());
            assertEquals(1,checked.units().size());assertEquals(4,checked.executableLanguageFunctions().size());
            for (var handle : checked.executableLanguageFunctions()) {
                String name=handle.declaration().getName();
                assertNotSame(previous.put(name,handle.declaration()),handle.declaration());
                var tree=checked.units().getFirst().compilationUnit();
                assertSame(tree.getUnit().getLanguageModuleDeclaration(name),handle.declaration());
                tree.visit(new Visitor(){
                    @Override public void visit(Tree.BaseMemberExpression n){
                        if(n.getIdentifier().getText().equals(name.equals("or")?"either":name.equals("identical")?"same":name))assertSame(handle.declaration(),n.getDeclaration());
                        super.visit(n);
                    }
                    @Override public void visit(Tree.ImportMemberOrType n){
                        if(n.getIdentifier().getText().equals(name))assertSame(handle.declaration(),n.getDeclarationModel());
                        super.visit(n);
                    }
                });
                if(name.equals("identical")) {
                    var method = handle.method();
                    var op = assertInstanceOf(Tree.IdenticalOp.class, method.getSpecifierExpression().getExpression().getTerm());
                    assertEquals(20, op.getToken().getLine());
                    int i = 0;
                    for (var term : List.of(op.getLeftTerm(), op.getRightTerm())) {
                        var parameter = method.getParameterLists().getFirst().getParameters().get(i++).getParameterModel();
                        assertTrue(parameter.getType().isExactly(tree.getUnit().getIdentifiableType()));
                        assertSame(parameter.getModel(), ((Tree.BaseMemberExpression)term).getDeclaration());
                    }
                    method.getAnnotationList().visit(new Visitor() {
                        @Override public void visit(Tree.FunctionLiteral n) {
                            assertSame(tree.getUnit().getLanguageModuleDeclaration("identityHash"), n.getDeclaration());
                        }
                    });
                    continue;
                }
                if(name.equals("not"))continue;
                var method=handle.method();
                var op=assertInstanceOf(Tree.BinaryOperatorExpression.class,method.getSpecifierExpression().getExpression().getTerm());
                assertEquals(name.equals("and")?Tree.AndOp.class:Tree.OrOp.class,op.getClass());
                int i=0;
                for(var term:List.of(op.getLeftTerm(),op.getRightTerm())){
                    var call=assertInstanceOf(Tree.InvocationExpression.class,term);
                    assertEquals(19,call.getToken().getLine());
                    var parameter=method.getParameterLists().getFirst().getParameters().get(i++);
                    assertSame(parameter.getParameterModel().getModel(),((Tree.BaseMemberExpression)call.getPrimary()).getDeclaration());
                    var arg=(Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().getFirst();
                    assertSame(method.getParameterLists().getLast().getParameters().getFirst().getParameterModel().getModel(),
                            ((Tree.BaseMemberExpression)arg.getExpression().getTerm()).getDeclaration());
                    assertNotNull(((Tree.ValueParameterDeclaration)parameter).getTypedDeclaration().getAnnotationList().getAnonymousAnnotation());
                }
            }
            assertTrue(new TypecheckResult(checked.units(),checked.diagnostics(),true).executableLanguageFunctions().isEmpty());
        }
    }
    @Test void everyPinFailsClosedIncludingUnusedAndSwappedResources() {
        var loader=getClass().getClassLoader();
        for(var descriptor:VerifiedLanguageFunction.DESCRIPTORS)for(String mode:List.of("missing","doc","body","swapped")){
            assertThrows(BootstrapException.class,()->LanguageBootstrap.load(name->{
                if(!name.equals(descriptor.source()))return loader.getResourceAsStream(name);
                if(mode.equals("missing"))return null;
                String replacement=mode.equals("swapped")?VerifiedLanguageFunction.DESCRIPTORS.get(descriptor.name().equals("and")?2:1).source():name;
                byte[] raw;try(var in=loader.getResourceAsStream(replacement)){raw=in.readAllBytes();}
                String text=new String(raw,StandardCharsets.UTF_8);
                if(mode.equals("doc"))text=text.replace("Returns","returns").replace("Determine","determine");
                if(mode.equals("body"))text=descriptor.name().equals("identical")?text.replace("===","!=="):descriptor.name().equals("not")?text.replace("!p(val)"," p(val)"):descriptor.name().equals("and")?text.replace("&&","||"):text.replace("||","&&");
                return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
            }),descriptor.name()+" "+mode);
        }
    }
}
