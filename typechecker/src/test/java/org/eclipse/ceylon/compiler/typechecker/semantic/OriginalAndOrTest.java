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
                "import ceylon.language {either=or, chain=comparing, same=identical, End=Finished, stop=finished, Order=Comparison, Ordering=Comparable, less=smaller, sameOrder=equal, more=larger} "
                + "Comparison order(Comparison c)=>c.reversed; class X(){} Boolean p(X x)=>true; End end()=>stop;"
                + "shared void run(){and<X>(p,p);either(p,p);same(X(),X());chain<X>()(X(),X());"
                + "findPair({\"x\"},{1},(String label,Integer item)=>true);unzipPairs({[\"x\",1]});}"));
        for (boolean prepared : List.of(false,true)) {
            var checked = prepared ? CeylonTypechecker.checkPrepared(sources,
                    PreparedJavaDependencies.prepare(JavaDependencyInputs.empty(),sources)) : CeylonTypechecker.check(sources);
            assertTrue(checked.successful(),checked.diagnostics().toString());
            assertEquals(1,checked.units().size());assertEquals(27,checked.executableLanguageFunctions().size());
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
                if (name.equals("zipPairs") || name.equals("zipEntries")) {
                    var zip = handle.zip();
                    assertNotNull(zip);
                    var map = checked.executableLanguageFunctions().stream()
                            .filter(other -> other.pairedMap() != null).findFirst().orElseThrow();
                    assertSame(map.declaration(), ((Tree.BaseMemberExpression) zip.map().getPrimary()).getDeclaration());
                    assertEquals(name.equals("zipEntries"), zip.entries());
                    if (zip.entries()) {
                        var constructor = assertInstanceOf(Tree.BaseTypeExpression.class, zip.callback());
                        assertSame(tree.getUnit().getEntryDeclaration(), constructor.getDeclaration());
                    } else {
                        var lambda = assertInstanceOf(Tree.FunctionArgument.class, zip.callback());
                        assertInstanceOf(Tree.Tuple.class, lambda.getExpression().getTerm());
                    }
                    continue;
                }
                if (name.equals("unzipEntries") || name.equals("unzipPairs")) {
                    var unzip = handle.unzip();
                    assertNotNull(unzip);
                    assertEquals(name.equals("unzipEntries"), unzip.entries());
                    var projections = unzip.result().getSequencedArgument().getPositionalArguments();
                    for (int i = 0; i < projections.size(); i++) {
                        var call = (Tree.InvocationExpression) ((Tree.ListedArgument) projections.get(i)).getExpression().getTerm();
                        var map = (Tree.QualifiedMemberExpression) call.getPrimary();
                        assertSame(tree.getUnit().getIterableDeclaration().getDirectMember("map", null, false), map.getDeclaration());
                        var callback = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst();
                        if (unzip.entries()) {
                            var member = assertInstanceOf(Tree.QualifiedMemberExpression.class, callback.getExpression().getTerm());
                            assertSame(tree.getUnit().getEntryDeclaration().getDirectMember(i == 0 ? "key" : "item", null, false),
                                    member.getDeclaration());
                        } else {
                            var lambda = assertInstanceOf(Tree.FunctionArgument.class, callback.getExpression().getTerm());
                            var parameter = lambda.getParameterLists().getFirst().getParameters().getFirst().getParameterModel();
                            var index = assertInstanceOf(Tree.IndexExpression.class, lambda.getExpression().getTerm());
                            assertSame(parameter.getModel(), assertInstanceOf(Tree.BaseMemberExpression.class, index.getPrimary()).getDeclaration());
                            var key = assertInstanceOf(Tree.Element.class, index.getElementOrRange());
                            assertEquals(Integer.toString(i), assertInstanceOf(Tree.NaturalLiteral.class, key.getExpression().getTerm()).getText());
                        }
                    }
                    continue;
                }
                if (name.equals("mapPairs")) {
                    var map = handle.pairedMap();
                    assertNotNull(map);
                    var conditions = ((Tree.IfStatement) map.next().getBlock().getStatements().getFirst())
                            .getIfClause().getConditionList().getConditions();
                    assertEquals(List.of(45, 46), map.openings().stream().map(open -> open.getToken().getLine()).toList());
                    assertEquals(2, conditions.size());
                    assertSame(tree.getUnit().getIteratorDeclaration().getDirectMember("next", null, false),
                            map.next().getDeclarationModel().getRefinedDeclaration());
                    continue;
                }
                if (VerifiedLanguageFunction.pairedStreamName(name)) {
                    var body = assertInstanceOf(Tree.MethodDefinition.class, handle.method()).getBlock();
                    var loop = assertInstanceOf(Tree.WhileStatement.class, body.getStatements().get(name.equals("foldPairs") ? 3 : 2));
                    var conditions = loop.getWhileClause().getConditionList().getConditions();
                    assertEquals(switch (name) {
                        case "anyPair" -> 148;
                        case "everyPair" -> 117;
                        case "eachPair" -> 202;
                        case "foldPairs" -> 182;
                        case "findPair" -> 85;
                        default -> throw new AssertionError(name);
                    }, loop.getToken().getLine());
                    assertEquals(2, conditions.size());
                    for (var condition : conditions)
                        assertTrue(assertInstanceOf(Tree.IsCondition.class, condition).getNot());
                    var callback = assertInstanceOf(org.eclipse.ceylon.model.typechecker.model.Function.class,
                            handle.declaration().getFirstParameterList().getParameters().getLast().getModel());
                    assertEquals(name.equals("eachPair"), handle.declaration().isDeclaredVoid());
                    assertEquals(name.equals("eachPair"), callback.isDeclaredVoid());
                    if (name.equals("findPair")) {
                        var branch = assertInstanceOf(Tree.IfStatement.class,
                                loop.getWhileClause().getBlock().getStatements().getFirst()).getIfClause();
                        var condition = assertInstanceOf(Tree.BooleanCondition.class, branch.getConditionList().getConditions().getFirst());
                        var call = assertInstanceOf(Tree.InvocationExpression.class, condition.getExpression().getTerm());
                        assertSame(callback, assertInstanceOf(Tree.BaseMemberExpression.class, call.getPrimary()).getDeclaration());
                        var matched = assertInstanceOf(Tree.Return.class, branch.getBlock().getStatements().getFirst());
                        var tuple = assertInstanceOf(Tree.Tuple.class, matched.getExpression().getTerm());
                        for (int i = 0; i < conditions.size(); i++) {
                            var local = (Tree.Variable) ((Tree.IsCondition) conditions.get(i)).getVariable();
                            var operand = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().get(i);
                            var position = (Tree.ListedArgument) tuple.getSequencedArgument().getPositionalArguments().get(i);
                            assertSame(local.getDeclarationModel(), ((Tree.BaseMemberExpression) operand.getExpression().getTerm()).getDeclaration());
                            assertSame(local.getDeclarationModel(), ((Tree.BaseMemberExpression) position.getExpression().getTerm()).getDeclaration());
                        }
                        var exhausted = assertInstanceOf(Tree.Return.class, body.getStatements().getLast());
                        assertSame(tree.getUnit().getNullValueDeclaration(),
                                assertInstanceOf(Tree.BaseMemberExpression.class, exhausted.getExpression().getTerm()).getDeclaration());
                    }
                    if (name.equals("foldPairs")) {
                        var types = handle.declaration().getTypeParameters();
                        assertEquals(List.of("Result", "First", "Second"), types.stream().map(t -> t.getName()).toList());
                        assertSame(types.getFirst(), callback.getType().getDeclaration());
                        assertEquals(types, callback.getFirstParameterList().getParameters().stream()
                                .map(parameter -> parameter.getType().getDeclaration()).toList());
                    }
                    var sibling = checked.executableLanguageFunctions().stream().filter(other ->
                            VerifiedLanguageFunction.pairedStreamName(other.declaration().getName()) && other != handle)
                            .findFirst().orElseThrow();
                    assertSame(handle.unit(), sibling.unit());
                    continue;
                }
                if(VerifiedLanguageFunction.streamName(name)) {
                    var block=assertInstanceOf(Tree.MethodDefinition.class,handle.method());
                    assertEquals(1,block.getParameterLists().size());
                    assertTrue(block.getBlock().getStatements().stream().anyMatch(s->s instanceof Tree.ForStatement));
                    continue;
                }
                if(name.equals("comparing")) {
                    var method=assertInstanceOf(Tree.MethodDefinition.class,handle.method());
                    var loop=assertInstanceOf(Tree.ForStatement.class,method.getBlock().getStatements().getFirst());
                    assertEquals(37,loop.getToken().getLine()); assertNotNull(loop.getElseClause());
                    assertTrue(handle.declaration().getTypeParameters().getFirst().isContravariant());
                    continue;
                }
                if(name.equals("identical")) {
                    var method = (Tree.MethodDeclaration)handle.method();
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
                if(name.equals("identity")) {
                    assertEquals(2,handle.unit().compilationUnit().getDeclarations().size());
                    var method=(Tree.MethodDeclaration)handle.method();
                    var read=assertInstanceOf(Tree.BaseMemberExpression.class,method.getSpecifierExpression().getExpression().getTerm());
                    assertEquals(13,read.getToken().getLine());
                    assertSame(method.getParameterLists().getFirst().getParameters().getFirst().getParameterModel().getModel(),read.getDeclaration());
                    continue;
                }
                if(VerifiedLanguageFunction.projectedName(name)) {
                    var sibling=checked.executableLanguageFunctions().stream().filter(h->h.declaration().getName().equals(name.equals("byIncreasing")?"increasing":"decreasing")).findFirst().orElseThrow();
                    assertSame(sibling.unit(),handle.unit());assertNotSame(sibling.method(),handle.method());
                    var method=(Tree.MethodDeclaration)handle.method();var op=assertInstanceOf(Tree.CompareOp.class,method.getSpecifierExpression().getExpression().getTerm());
                    assertEquals(27,op.getToken().getLine());
                    var callback=method.getParameterLists().getFirst().getParameters().getFirst().getParameterModel().getModel();
                    int index=name.equals("byIncreasing")?0:1;
                    for(var term:List.of(op.getLeftTerm(),op.getRightTerm())) {
                        var call=assertInstanceOf(Tree.InvocationExpression.class,term);
                        assertSame(callback,((Tree.BaseMemberExpression)call.getPrimary()).getDeclaration());
                        var arg=(Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().getFirst();
                        assertSame(method.getParameterLists().getLast().getParameters().get(index).getParameterModel().getModel(),((Tree.BaseMemberExpression)arg.getExpression().getTerm()).getDeclaration());
                        index=1-index;
                    }
                    continue;
                }
                if (VerifiedLanguageFunction.naturalOrderName(name)) {
                    var f=handle.declaration(); var t=f.getTypeParameters().getFirst();
                    assertSame(tree.getUnit().getLanguageModuleDeclaration("Comparable"),t.getSatisfiedTypes().getFirst().getDeclaration());
                    assertSame(t,t.getSatisfiedTypes().getFirst().getTypeArgumentList().getFirst().getDeclaration());
                    assertEquals(name.equals("increasing")||name.equals("decreasing")?4:1,handle.unit().compilationUnit().getDeclarations().size());
                    continue;
                }
                if(VerifiedLanguageFunction.arithmeticName(name)) {
                    var method=(Tree.MethodDeclaration)handle.method();
                    var op=assertInstanceOf(Tree.BinaryOperatorExpression.class,method.getSpecifierExpression().getExpression().getTerm());
                    assertEquals(name.equals("plus")?Tree.SumOp.class:Tree.ProductOp.class,op.getClass());
                    assertEquals(17,op.getToken().getLine());
                    int i=0;for(var term:List.of(op.getLeftTerm(),op.getRightTerm()))
                        assertSame(method.getParameterLists().getFirst().getParameters().get(i++).getParameterModel().getModel(),((Tree.BaseMemberExpression)term).getDeclaration());
                    continue;
                }
                if(name.equals("not"))continue;
                var method=(Tree.MethodDeclaration)handle.method();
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
            var finished = checked.executableFinishedUnit();
            assertNotNull(finished);
            assertNotSame(previous.put("Finished", finished.baseDeclaration()), finished.baseDeclaration());
            assertNotSame(previous.put("finished", finished.valueDeclaration()), finished.valueDeclaration());
            assertNotSame(previous.put("finished class", finished.singleton().getAnonymousClass()), finished.singleton().getAnonymousClass());
            assertSame(finished.baseDeclaration(), finished.singleton().getAnonymousClass().getExtendedType().getDeclaration());
            assertSame(finished.singleton().getAnonymousClass(), finished.valueDeclaration().getType().getDeclaration());
            var sourceUnit = checked.units().getFirst().compilationUnit();
            sourceUnit.getImportList().visit(new Visitor() {
                @Override public void visit(Tree.ImportMemberOrType n) {
                    switch (n.getIdentifier().getText()) {
                        case "Finished" -> assertSame(finished.baseDeclaration(), n.getDeclarationModel());
                        case "finished" -> assertSame(finished.valueDeclaration(), n.getDeclarationModel());
                    }
                }
            });
            assertEquals(2, finished.iteratorTargets().size());
            for (var target : finished.iteratorTargets())
                assertSame(sourceUnit.getUnit().getLanguageModuleDeclaration("Iterator"), target.getDeclaration());
            var comparison = checked.executableComparisonUnit();
            assertNotNull(comparison);
            assertNotSame(previous.put("Comparison", comparison.base().getDeclarationModel()), comparison.base().getDeclarationModel());
            assertEquals(3, comparison.cases().size());
            for (var c : comparison.cases()) {
                assertTrue(comparison.owns(c.getDeclarationModel()));
                assertTrue(comparison.owns(c.getAnonymousClass()));
                assertSame(comparison.base().getDeclarationModel(), c.getAnonymousClass().getExtendedType().getDeclaration());
                assertNotSame(previous.put(c.getDeclarationModel().getName(), c.getDeclarationModel()), c.getDeclarationModel());
            }
            sourceUnit.getImportList().visit(new Visitor() {
                @Override public void visit(Tree.ImportMemberOrType n) {
                    if (List.of("Comparison", "smaller", "equal", "larger").contains(n.getIdentifier().getText()))
                        assertTrue(comparison.owns(n.getDeclarationModel()));
                }
            });
            var detached = new TypecheckResult(checked.units(), checked.diagnostics(), true, checked.javaBindings());
            assertTrue(detached.executableLanguageFunctions().isEmpty());
            var comparable = checked.executableComparableUnit();
            assertNotNull(comparable);
            var comparableModel = comparable.metadataOwners().getFirst().getDeclarationModel();
            assertNotSame(previous.put("Comparable", comparableModel), comparableModel);
            assertSame(sourceUnit.getUnit().getLanguageModuleDeclaration("Comparable"), comparableModel);
            assertEquals(6, comparable.metadataOwners().size());
            assertTrue(comparable.owns(comparableModel));
            assertNull(detached.executableNativeNumbers());
            var nativeNumbers=checked.executableNativeNumbers();assertNotNull(nativeNumbers);
            assertSame(sourceUnit.getUnit().getIntegerDeclaration(),nativeNumbers.integer());
            assertSame(sourceUnit.getUnit().getFloatDeclaration(),nativeNumbers.floating());
            assertNotSame(previous.put("nativeFloat",nativeNumbers.floating()),nativeNumbers.floating());
            assertEquals(List.of("undefined","infinite","finite"),nativeNumbers.predicates().stream().map(p->p.getDeclarationModel().getName()).toList());
            assertTrue(nativeNumbers.predicates().stream().allMatch(p->p.getDeclarationModel().getContainer()==nativeNumbers.floating()));
            assertTrue(detached.executableNumericUnits().isEmpty());
            assertEquals(11,checked.executableNumericUnits().size());
            for(var numeric:checked.executableNumericUnits()) {
                var model=numeric.declaration();
                assertNotSame(previous.put(model.getName(),model),model);
                assertSame(sourceUnit.getUnit().getLanguageModuleDeclaration(model.getName()),model);
                assertTrue(numeric.owns(model));
                assertSame(model,((org.eclipse.ceylon.model.typechecker.model.TypeParameter)model.getSelfType().getDeclaration()).getSelfTypedDeclaration());
                if(model.getName().equals("Number")) {
                    assertEquals(11,numeric.metadataOwners().size());
                    var t=model.getTypeParameters().getFirst();
                    assertSame(t,model.getCaseTypes().getFirst().getDeclaration());
                    assertEquals(List.of("Numeric","Comparable"),model.getSatisfiedTypes().stream().map(x->x.getDeclaration().getName()).toList());
                    assertTrue(model.getSatisfiedTypes().stream().allMatch(x->x.getTypeArgumentList().getFirst().getDeclaration()==t));
                    var compare=(Tree.MethodDeclaration)numeric.metadataOwners().getLast();
                    assertSame(((org.eclipse.ceylon.model.typechecker.model.Interface)comparableModel).getDirectMember("compare",null,false),compare.getDeclarationModel().getRefinedDeclaration());
                    var let=assertInstanceOf(Tree.LetExpression.class,compare.getSpecifierExpression().getExpression().getTerm());
                    var variable=(Tree.Variable)let.getLetClause().getVariables().getFirst();
                    assertInstanceOf(Tree.DifferenceOp.class,variable.getSpecifierExpression().getExpression().getTerm());
                    assertEquals(110,let.getToken().getLine());
                }
                if(model.getName().equals("Invertible")) {
                    var method=(Tree.MethodDeclaration)numeric.metadataOwners().getLast();
                    var sum=assertInstanceOf(Tree.SumOp.class,method.getSpecifierExpression().getExpression().getTerm());
                    assertEquals(43,sum.getToken().getLine()); assertInstanceOf(Tree.This.class,sum.getLeftTerm());
                    var negative=assertInstanceOf(Tree.NegativeOp.class,sum.getRightTerm());
                    assertSame(method.getParameterLists().getFirst().getParameters().getFirst().getParameterModel().getModel(),((Tree.BaseMemberExpression)negative.getTerm()).getDeclaration());
                }
            }
            assertNull(detached.executableComparableUnit());
            assertNull(detached.executableFinishedUnit()); assertNull(detached.executableComparisonUnit());
        }
    }
    @Test void wholeUnitPinsRejectMissingChangedOrSwappedParserBytes() {
        var loader = getClass().getClassLoader();
        for (var source : java.util.stream.Stream.concat(java.util.stream.Stream.of(VerifiedFinishedUnit.SOURCE, VerifiedComparisonUnit.SOURCE, VerifiedComparableUnit.SOURCE),java.util.stream.Stream.concat(VerifiedNumericUnit.RESOURCES.stream().map(VerifiedNumericUnit.Resource::source),VerifiedNativeNumbers.PINS.stream().map(VerifiedNativeNumbers.Pin::source))).toList())
        for (String mode : List.of("missing", "changed", "swapped")) {
            var error = assertThrows(BootstrapException.class, () -> LanguageBootstrap.load(name -> {
                if (!name.equals(source)) return loader.getResourceAsStream(name);
                if (mode.equals("missing")) return null;
                if (mode.equals("swapped")) return loader.getResourceAsStream(VerifiedLanguageFunction.SOURCE);
                try (var in = loader.getResourceAsStream(name)) {
                    byte[] bytes = in.readAllBytes(); bytes[0] = (byte)'!';
                    return new ByteArrayInputStream(bytes);
                }
            }), mode);
            assertTrue(error.getMessage().contains(source.substring(source.lastIndexOf('/')+1)), error.toString());
        }
    }

    @Test void everyPinFailsClosedIncludingUnusedAndSwappedResources() {
        var loader=getClass().getClassLoader();
        for(var descriptor:VerifiedLanguageFunction.RESOURCES)for(String mode:List.of("missing","doc","body","swapped","sibling","item")){
            assertThrows(BootstrapException.class,()->LanguageBootstrap.load(name->{
                if(!name.equals(descriptor.source()))return loader.getResourceAsStream(name);
                if(mode.equals("missing"))return null;
                String replacement=mode.equals("swapped")?VerifiedLanguageFunction.DESCRIPTORS.get(descriptor.file().equals("and")?2:1).source():name;
                byte[] raw;try(var in=loader.getResourceAsStream(replacement)){raw=in.readAllBytes();}
                String text=new String(raw,StandardCharsets.UTF_8);
                if(mode.equals("doc"))text=text.replace("Returns","returns").replace("Determine","determine").replace("A comparator", "a comparator").replace("Given two", "given two").replace("The identity", "the identity").replace("A single comparator", "a single comparator").replace("Add the given", "add the given").replace("Multiply the given", "multiply the given").replace("Determines", "determines").replace("Counts", "counts").replace("A count", "a count");
                if(mode.equals("sibling"))text=descriptor.file().startsWith("by")?text.replace("=> x.key <=> y.key", "=> y.key <=> y.key").replace("=> y.key <=> x.key", "=> x.key <=> x.key"):descriptor.file().equals("functions")?text.replace("noop", "noOp"):text+" ";
                if(mode.equals("item"))text=descriptor.file().startsWith("by")?text.replace("=> x.item <=> y.item", "=> y.item <=> y.item").replace("=> y.item <=> x.item", "=> x.item <=> x.item"):text+" ";
                if(mode.equals("body"))text=descriptor.file().equals("identical")?text.replace("===","!=="):descriptor.file().equals("not")?text.replace("!p(val)"," p(val)"):descriptor.file().equals("and")?text.replace("&&","||"):(VerifiedLanguageFunction.naturalOrderName(descriptor.file()) || descriptor.file().startsWith("by"))?text.replace("<=>",">=<").replace("!=","=="):descriptor.file().equals("functions")?text.replace("=> argument", "=> identity(argument)"):descriptor.file().equals("comparing")?text.replace("!=", "=="):descriptor.file().equals("plus")?text.replace("x+y","y+x"):descriptor.file().equals("times")?text.replace("x*y","y*x"):VerifiedLanguageFunction.streamName(descriptor.file()) || descriptor.file().equals("pairs")?text.replace("return true", "return false").replace("count++", "count--"):descriptor.file().equals("zip")?text.replace("[first,second]", "[second,first]"):text.replace("||","&&");
                if (descriptor.file().equals("unzip")) {
                    if (mode.equals("doc")) text = text.replace("Given a stream of entries", "given a stream of entries");
                    if (mode.equals("body")) text = text.replace("Entry<Key,Item>.key", "Entry<Key,Item>.item");
                    if (mode.equals("item")) text = new String(raw, StandardCharsets.UTF_8).replace("=> pair[1]", "=> pair[0]");
                }
                if (descriptor.file().equals("pairs") && mode.equals("item"))
                    text = new String(raw, StandardCharsets.UTF_8).replace("return [first,second]", "return [second,first]");
                if(!mode.equals("swapped")) assertFalse(Arrays.equals(raw,text.getBytes(StandardCharsets.UTF_8)),descriptor.file()+" "+mode+" mutation must change bytes");
                return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
            }),descriptor.file()+" "+mode);
        }
    }
}
