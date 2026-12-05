/*
 * Copyright Red Hat Inc. and/or its affiliates and other contributors
 * as indicated by the authors tag. All rights reserved.
 *
 * This copyrighted material is made available to anyone wishing to use,
 * modify, copy, or redistribute it subject to the terms and conditions
 * of the GNU General Public License version 2.
 * 
 * This particular file is subject to the "Classpath" exception as provided in the 
 * LICENSE file that accompanied this code.
 * 
 * This program is distributed in the hope that it will be useful, but WITHOUT A
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License,
 * along with this distribution; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA  02110-1301, USA.
 */

// Fenix: use the Java source syntax tree API in place of forked javac.
// Fenix: Type/QualIdent use fresh positioned names (TreeTools), without javac symbols.
package org.eclipse.ceylon.compiler.java.codegen;

import static org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil.isForBackend;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.util.Iterator;
import java.util.Stack;

import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.java.codegen.recovery.HasErrorException;
import org.eclipse.ceylon.compiler.java.loader.SourceDeclarationVisitor;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.ClassOrInterface;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.CompilationUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.Declaration;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.ModuleDescriptor;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.PackageDescriptor;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.Statement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.NestingKind;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.fenix.javatree.Flags;
import org.eclipse.ceylon.fenix.javatree.JCTree;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCAnnotation;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCBlock;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCCompilationUnit;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCExpression;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCImport;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCMethodDecl;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCModifiers;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCNewClass;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCStatement;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCTypeParameter;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCVariableDecl;
import org.eclipse.ceylon.fenix.javatree.Context;
import org.eclipse.ceylon.fenix.javatree.List;
import org.eclipse.ceylon.fenix.javatree.ListBuffer;
import org.eclipse.ceylon.fenix.javatree.Name;
import org.eclipse.ceylon.fenix.javatree.Position.LineMap;
import org.eclipse.ceylon.model.loader.NamingBase.Suffix;
import org.eclipse.ceylon.model.loader.model.OutputElement;
import org.eclipse.ceylon.model.typechecker.model.FunctionOrValue;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Setter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/**
 * Main transformer that delegates all transforming of ceylon to java to auxiliary classes.
 */
public class CeylonTransformer extends AbstractTransformer {
    private LineMap map;
    private JavaFileObject fileObject;
    public int disableAnnotations = 0;
    static final int DISABLE_MODEL_ANNOS = 1<<0;
    static final int DISABLE_USER_ANNOS = 1<<1;
    CeylonVisitor visitor;
    
    public static CeylonTransformer getInstance(Context context) {
        CeylonTransformer trans = context.get(CeylonTransformer.class);
        if (trans == null) {
            trans = new CeylonTransformer(context);
            context.put(CeylonTransformer.class, trans);
        }
        return trans;
    }

    public CeylonTransformer(Context context) {
        super(context);
    }



    @Override
    public void setMap(LineMap map) {
        this.map = map;
    }

    @Override
    protected LineMap getMap() {
        return map;
    }

    public void setFileObject(JavaFileObject fileObject) {
        this.fileObject = fileObject;
    }
    
    public JavaFileObject getFileObject() {
        return fileObject;
    }

    /**
     * In this pass we only make an empty placeholder which we'll fill in the
     * EnterCeylon phase later on
     */
    public JCCompilationUnit makeJCCompilationUnitPlaceholder(Tree.CompilationUnit t, JavaFileObject file, String pkgName) {
        JCExpression pkg = pkgName != null ? getPackage(pkgName) : null;
        at(t);
        
        List<JCTree> defs = makeDefs(t);
        
        JCCompilationUnit topLev = new CeylonCompilationUnit(List.<JCTree.JCAnnotation>nil(), pkg, defs, file, t);

        topLev.lineMap = getMap();
        topLev.sourcefile = file;
        // Fenix: CeylonCompilationUnit carries the source language identity.

        return topLev;
    }

    private enum WantedDeclaration {
        Normal, Annotation, AnnotationSequence, InterfaceImpl;
    }
    
    private List<JCTree> makeDefs(CompilationUnit t) {
        final ListBuffer<JCTree> defs = new ListBuffer<JCTree>();
        
        t.visit(new SourceDeclarationVisitor(){
            @Override
            public void loadFromSource(Declaration decl) {
                if(!checkNative(decl))
                    return;
                Stack<Tree.Declaration> ancestors = new Stack<>();
                long flags = decl instanceof Tree.AnyInterface ? Flags.INTERFACE : 0;
                String name = Naming.toplevelClassName("", decl);
                
                defs.add(makeClassDef(decl, flags, name, WantedDeclaration.Normal, defs, ancestors));
                if(decl instanceof Tree.AnyInterface){
                    String implName = Naming.getImplClassName(name);
                    defs.add(makeClassDef(decl, 0, implName, WantedDeclaration.InterfaceImpl, defs, ancestors));
                }
                
                if(Decl.isAnnotationClassNoModel(decl)){
                    String annotationName = Naming.suffixName(Suffix.$annotation$, name);
                    defs.add(makeClassDef(decl, Flags.ANNOTATION | Flags.INTERFACE, annotationName, WantedDeclaration.Annotation, 
                            defs, ancestors));
                    
                    if(Decl.isSequencedAnnotationClassNoModel((Tree.AnyClass)decl)){
                        String annotationsName = Naming.suffixName(Suffix.$annotations$, name);
                        defs.add(makeClassDef(decl, Flags.ANNOTATION | Flags.INTERFACE, 
                                annotationsName, WantedDeclaration.AnnotationSequence, defs, ancestors));
                    }
                }
            }

            private JCTree makeClassDef(Tree.Declaration decl, long flags, String name, WantedDeclaration wantedDeclaration,
                    ListBuffer<JCTree> toplevelDeclarations, Stack<Tree.Declaration> ancestors) {
                if (decl instanceof Tree.AnyInterface == false
                        && TreeUtil.hasAnnotation(decl.getAnnotationList(), "static", null)) {
                    flags |= Flags.STATIC;
                }
                ListBuffer<JCTree.JCTypeParameter> typarams = new ListBuffer<JCTree.JCTypeParameter>();
                if(decl instanceof Tree.ClassOrInterface){
                    Tree.ClassOrInterface classDecl = (ClassOrInterface) decl;
                    if(decl instanceof Tree.AnyInterface){
                        // interfaces are pulled up and catch container type params
                        for(Tree.Declaration ancestor : ancestors){
                            if(ancestor instanceof Tree.ClassOrInterface){
                                addTypeParameters(typarams, (Tree.ClassOrInterface)ancestor);
                            }
                        }
                    }
                    addTypeParameters(typarams, classDecl);
                }

                ancestors.push(decl);
                JCTree ret = make().ClassDef(make().Modifiers(flags | Flags.PUBLIC), names().fromString(name), 
                        typarams.toList(), null, List.<JCExpression>nil(), 
                        makeClassBody(decl, wantedDeclaration, toplevelDeclarations, ancestors));
                ancestors.pop();
                return ret;
            }

            private void addTypeParameters(ListBuffer<JCTypeParameter> typarams, Tree.ClassOrInterface classDecl) {
                if(classDecl.getTypeParameterList() != null){
                    for(Tree.TypeParameterDeclaration typeParamDecl : classDecl.getTypeParameterList().getTypeParameterDeclarations()){
                        // we don't need a valid name, just a name, and making it BOGUS helps us find it later if it turns out
                        // we failed to reset everything properly
                        typarams.add(make().TypeParameter(names().fromString("BOGUS-"+typeParamDecl.getIdentifier().getText()), List.<JCExpression>nil()));
                    }
                }
            }

            private List<JCTree> makeClassBody(Declaration decl, WantedDeclaration wantedDeclaration,
                    ListBuffer<JCTree> toplevelDeclarations, Stack<Tree.Declaration> ancestors) {
                // only do it for Bootstrap where we control the annotations, because it's so dodgy ATM
                if(wantedDeclaration == WantedDeclaration.Annotation){
                    ListBuffer<JCTree> body = new ListBuffer<JCTree>();
                    for(Tree.Parameter param : ((Tree.ClassDefinition)decl).getParameterList().getParameters()){
                        String name;
                        
                        JCExpression type = make().TypeArray(TreeTools.typeName(make(), syms().stringType));
                        if(param instanceof Tree.InitializerParameter)
                            name = ((Tree.InitializerParameter)param).getIdentifier().getText();
                        else if(param instanceof Tree.ParameterDeclaration){
                            Tree.TypedDeclaration typedDeclaration = ((Tree.ParameterDeclaration)param).getTypedDeclaration();
                            name = typedDeclaration.getIdentifier().getText();
                            type = getAnnotationTypeFor(typedDeclaration.getType());
                        }else
                            name = "ERROR";
                        JCMethodDecl method
                            = make().MethodDef(make().Modifiers(Flags.PUBLIC), names().fromString(name), 
                                type,
                                List.<JCTypeParameter>nil(), 
                                List.<JCVariableDecl>nil(),
                                List.<JCExpression>nil(), 
                                null, 
                                null);
                        body.append(method);
                    }
                    return body.toList();
                }
                if(wantedDeclaration == WantedDeclaration.AnnotationSequence){
                    String name = Naming.toplevelClassName("", decl);
                    String annotationName = Naming.suffixName(Suffix.$annotation$, name);
                    JCExpression type = make().TypeArray(make().Ident(names().fromString(annotationName)));
                    JCMethodDecl method
                            = make().MethodDef(make().Modifiers(Flags.PUBLIC), names().fromString("value"), 
                                type,
                                List.<JCTypeParameter>nil(), 
                                List.<JCVariableDecl>nil(),
                                List.<JCExpression>nil(), 
                                null, 
                                null);
                    return List.<JCTree>of(method);
                }
                
                ListBuffer<JCTree> defs = new ListBuffer<>();
                java.util.List<Statement> statements = null;
                if(decl instanceof Tree.ClassDefinition)
                    statements = ((Tree.ClassDefinition) decl).getClassBody().getStatements();
                else if(decl instanceof Tree.InterfaceDefinition){
                    // only walk interface members if we're generating the impl class
                    if(wantedDeclaration == WantedDeclaration.InterfaceImpl)
                        statements = ((Tree.InterfaceDefinition) decl).getInterfaceBody().getStatements();
                }
                if(statements != null){
                    for(Tree.Statement member : statements){
                        if(member instanceof Tree.ClassOrInterface
                                && checkNative((Tree.Declaration) member)){
                            long flags = member instanceof Tree.AnyInterface ? Flags.INTERFACE : 0;
                            String initialName = Naming.toplevelClassName("", (Tree.Declaration) member);
                            String name;
                            if(member instanceof Tree.AnyInterface){
                                // interfaces are pulled to the toplevel
                                StringBuffer strbuf = new StringBuffer();
                                for(Tree.Declaration part : ancestors)
                                    strbuf.append(part.getIdentifier().getText()).append("$");
                                name = strbuf.append(initialName).toString();
                            }else{
                                name = initialName;
                            }

                            JCTree def = makeClassDef((Tree.Declaration) member, flags, name, 
                                    WantedDeclaration.Normal, toplevelDeclarations, ancestors);
                            if(member instanceof Tree.AnyInterface){
                                toplevelDeclarations.add(def);
                                String implName = Naming.getImplClassName(initialName);
                                defs.add(makeClassDef((Tree.Declaration)member, 0, implName, 
                                        WantedDeclaration.InterfaceImpl, defs, ancestors));
                            }else
                                defs.add(def);
                            // FIXME: interfaces impl?
                        }
                    }
                }
                return defs.toList();
            }

            private JCExpression getAnnotationTypeFor(Tree.Type type) {
                if(type instanceof Tree.BaseType){
                    String name = ((Tree.BaseType) type).getIdentifier().getText();
                    if(name.equals("String") || name.equals("Declaration"))
                        return TreeTools.typeName(make(), syms().stringType);
                    if(name.equals("Boolean"))
                        return TreeTools.typeName(make(), syms().booleanType);
                    if(name.equals("Integer"))
                        return TreeTools.typeName(make(), syms().longType);
                    if(name.equals("Float"))
                        return TreeTools.typeName(make(), syms().doubleType);
                    if(name.equals("Byte"))
                        return TreeTools.typeName(make(), syms().byteType);
                    if(name.equals("Character"))
                        return TreeTools.typeName(make(), syms().charType);
                    if(name.equals("Declaration")
                            || name.equals("ClassDeclaration")
                            || name.equals("InterfaceDeclaration")
                            || name.equals("ClassOrInterfaceDeclaration"))
                        return TreeTools.typeName(make(), syms().stringType);
                    // probably an enum value then
                    return make().TypeArray(TreeTools.typeName(make(), syms().stringType));
                }
                if(type instanceof Tree.SequencedType){
                    return make().TypeArray(getAnnotationTypeFor(((Tree.SequencedType) type).getType()));
                }
                if(type instanceof Tree.SequenceType){
                    return make().TypeArray(getAnnotationTypeFor(((Tree.SequenceType) type).getElementType()));
                }
                if(type instanceof Tree.IterableType){
                    return make().TypeArray(getAnnotationTypeFor(((Tree.IterableType) type).getElementType()));
                }
                if(type instanceof Tree.TupleType){
                    // can only be one, must be a SequencedType
                    Tree.Type sequencedType = ((Tree.TupleType) type).getElementTypes().get(0);
                    return getAnnotationTypeFor(sequencedType);
                }
                System.err.println("Unknown Annotation type: "+type);
                return make().TypeArray(TreeTools.typeName(make(), syms().stringType));
            }

            @Override
            public void loadFromSource(ModuleDescriptor that) {
                // don't think we care about these
            }

            @Override
            public void loadFromSource(PackageDescriptor that) {
                // don't think we care about these
            }
        });
        
        return defs.toList();
    }

    /**
     * This runs after _some_ typechecking has been done
     */
    @SuppressWarnings("unchecked")
    public ListBuffer<JCTree> transformAfterTypeChecking(Tree.CompilationUnit t) {
        disableAnnotations = 0;
        // make sure each unit has its own sequence of unique IDs
        naming.resetUniqueIds();
        
        GetterSetterPairingVisitor gspv = new GetterSetterPairingVisitor();
        t.visit(gspv);
        
        ToplevelAttributesDefinitionBuilder builder = new ToplevelAttributesDefinitionBuilder(this);
        LabelVisitor lv = new LabelVisitor();
        CeylonVisitor visitor = new CeylonVisitor(this, builder, lv, gspv);
        t.visit(lv);
        t.visit(visitor);
        
        
        ListBuffer<JCTree> result = new ListBuffer<JCTree>();
        result.appendList((ListBuffer<JCTree>) visitor.getResult());
        result.appendList(builder.build());
        
        return result;
    }

    // Make a name from a list of strings, using only the first component.
    Name makeName(Iterable<String> components) {
        Iterator<String> iterator = components.iterator();
        String s = iterator.next();
        assert (!iterator.hasNext());
        return names().fromString(s);
    }

    String toFlatName(Iterable<String> components) {
        StringBuffer buf = new StringBuffer();
        Iterator<String> iterator;

        for (iterator = components.iterator(); iterator.hasNext();) {
            buf.append(iterator.next());
            if (iterator.hasNext())
                buf.append('.');
        }

        return buf.toString();
    }

    // FIXME: port handleOverloadedToplevelClasses when I figure out what it
    // does

    private JCExpression getPackage(String fullname) {
        return makeQuotedQualIdentFromString(fullname);
    }

    public JCImport transform(Tree.ImportPath that) {
        String[] names = new String[that.getIdentifiers().size()];
        int i = 0;
        for (Tree.Identifier component : that.getIdentifiers()) {
            names[i++] = component.getText();
        }
        return at(that).Import(makeQuotedQualIdent(null, names), false);
    }
    
    public List<JCTree> transform(Tree.AnyAttribute decl) {
        return transformAttribute(decl, null);
    }

    public List<JCTree> transform(Tree.AttributeSetterDefinition decl) {
        return transformAttribute(decl, null);
    }
    
    public List<JCTree> transformAttribute(Tree.TypedDeclaration decl, Tree.AttributeSetterDefinition setterDecl) {
        at(decl);
        TypedDeclaration declarationModel = decl.getDeclarationModel(); 
        final String attrName = declarationModel.getName();
        final String attrClassName = Naming.getAttrClassName(declarationModel, 0);
        final Tree.SpecifierOrInitializerExpression expression;
        final Tree.Block block;
        if (decl instanceof Tree.AttributeDeclaration) {
            Tree.AttributeDeclaration adecl = (Tree.AttributeDeclaration)decl;
            expression = adecl.getSpecifierOrInitializerExpression();
            block = null;
        } else if (decl instanceof Tree.AttributeGetterDefinition) {
            expression = null;
            Tree.AttributeGetterDefinition gdef = (Tree.AttributeGetterDefinition)decl;
            block = gdef.getBlock();
        } else if (decl instanceof Tree.AttributeSetterDefinition) {
            Tree.AttributeSetterDefinition sdef = (Tree.AttributeSetterDefinition)decl;
            block = sdef.getBlock();
            expression = sdef.getSpecifierExpression();
            if (Decl.isLocal(decl.getDeclarationModel())) {
                declarationModel = ((Tree.AttributeSetterDefinition)decl).getDeclarationModel().getParameter().getModel();
            }
        } else {
            throw new RuntimeException();
        }
        return transformAttribute(declarationModel, attrName, attrClassName,
                decl, block, expression, decl, setterDecl);
    }

    public List<JCTree> transformAttribute(
            TypedDeclaration declarationModel,
            String attrName, String attrClassName,
            final Tree.Declaration annotated,
            final Tree.Block block,
            final Tree.SpecifierOrInitializerExpression expression, 
            final Tree.TypedDeclaration decl,
            final Tree.AttributeSetterDefinition setterDecl) {
        
        // For everything else generate a getter/setter method
        ClassDefinitionBuilder classBuilder = ClassDefinitionBuilder
                .klass(this, attrClassName, null, false);
        
        
        final HasErrorException expressionError;
        if (expression != null) {
            expressionError = errors().getFirstExpressionErrorAndMarkBrokenness(expression.getExpression());
        } else {
            expressionError = null;
        }
        
        BoxingStrategy boxingStrategy = null;
        final JCExpression initialValue;
        if (expressionError != null) {
            initialValue = make().Erroneous();
        } else {
            if (Decl.isNonTransientValue(declarationModel)
                    && !(expression instanceof Tree.LazySpecifierExpression)) {
                if (expression != null) {
                    boxingStrategy = useJavaBox(declarationModel, declarationModel.getType()) 
                            && javaBoxExpression(expression.getExpression().getTypeModel(), declarationModel.getType()) ? 
                                    BoxingStrategy.JAVA : 
                                    CodegenUtil.getBoxingStrategy(declarationModel);
                    initialValue = expressionGen().transform(
                            expression, 
                            boxingStrategy,
                            declarationModel.getType());
                } else {
                    Parameter p = CodegenUtil.findParamForDecl(attrName, declarationModel);
                    if (p != null) {
                        boxingStrategy = CodegenUtil.getBoxingStrategy(p.getModel());
                        initialValue = naming.makeName(p.getModel(), Naming.NA_MEMBER | Naming.NA_ALIASED);
                    } else {
                        initialValue = null;
                    }
                }
            } else {
                initialValue = null;
            }
        }
        boolean memoized = declarationModel.isLate() && expression != null;
        AttributeDefinitionBuilder builder = AttributeDefinitionBuilder
                .wrapped(this, attrName, declarationModel, declarationModel.isToplevel(), 
                        memoized ? initialValue : null);
        builder.is(Flags.PUBLIC, declarationModel.isShared());
        if (isJavaStrictfp(declarationModel)) {
            builder.is(Flags.STRICTFP, true);
        }
        if (isJavaSynchronized(declarationModel)) {
            builder.is(Flags.SYNCHRONIZED, true);
        }
        if (isJavaNative(declarationModel)) {
            builder.is(Flags.NATIVE, true);
            builder.isJavaNative(true);
        }
        
        // For captured local variable Values, use a VariableBox
        if (Decl.isBoxedVariable(declarationModel)) {
            classBuilder.restoreClassBuilder();
            if (expressionError != null) {
                return List.<JCTree>of(this.makeThrowUnresolvedCompilationError(expressionError));
            } else {
                return List.<JCTree>of(makeVariableBoxDecl(
                        initialValue, declarationModel));
            }
        }
        
        // For late-bound getters we only generate a declaration
        if (block == null && expression == null && !declarationModel.isToplevel()) {
            JCExpression typeExpr = makeJavaType(getGetterInterfaceType(declarationModel));
            JCTree.JCVariableDecl var = makeVar(attrClassName, typeExpr, null);
            classBuilder.restoreClassBuilder();
            return List.<JCTree>of(var);
        }
        
        // Set the local declarations annotation
        List<JCAnnotation> scopeAnnotations = null;
        if(decl != null){
            scopeAnnotations = declarationModel.isToplevel() && setterDecl != null ? 
                            makeAtLocalDeclarations(decl, setterDecl) : 
                            makeAtLocalDeclarations(decl);
        }else if(block != null){
            scopeAnnotations = makeAtLocalDeclarations(block);
        }
        if (scopeAnnotations!=null) builder.classAnnotations(scopeAnnotations);

        // Remember the setter class if we generate a getter
        if(Decl.isGetter(declarationModel)
                && declarationModel.isVariable()
                && Decl.isLocal(declarationModel)){
            // we must have a setter class
            Setter setter = ((Value)declarationModel).getSetter();
            if(setter != null){
                String setterClassName = Naming.getAttrClassName(setter, 0);
                JCExpression setterClassNameExpr = naming.makeUnquotedIdent(setterClassName);
                builder.setterClass(makeSelect(setterClassNameExpr, "class"));
            }
        }
        
        if (declarationModel instanceof Setter
                || (declarationModel instanceof FunctionOrValue 
                    && ((FunctionOrValue)declarationModel).isParameter())) {
            // For local setters
            JCBlock setterBlock = makeSetterBlock(declarationModel, block, expression);
            builder.setterBlock(setterBlock);
            builder.skipGetter();
            if(Decl.isLocal(decl.getDeclarationModel())){
                // we need to find back the Setter model for local setters, because 
                // in transformAttribute(Tree.TypedDeclaration decl, Tree.AttributeSetterDefinition setterDecl)
                // we turn the declaration model from the Setter to its single parameter
                Setter setter = (Setter) declarationModel.getContainer();
                String getterClassName = Naming.getAttrClassName(setter.getGetter(), 0);
                JCExpression getterClassNameExpr = naming.makeUnquotedIdent(getterClassName);
                builder.isSetter(makeSelect(getterClassNameExpr, "class"));
            }
        } else {
            if (Decl.isValue(declarationModel)) {
                // For local and toplevel value attributes
                if (!declarationModel.isVariable() && !declarationModel.isLate()) {
                    builder.immutable();
                }
            } else {
                // For local and toplevel getters
                boolean prevSyntheticClassBody = Decl.isLocal(declarationModel) ? 
                        expressionGen().withinSyntheticClassBody(true) : 
                        expressionGen().isWithinSyntheticClassBody();
                JCBlock getterBlock = makeGetterBlock(declarationModel, block, expression);
                prevSyntheticClassBody = expressionGen().withinSyntheticClassBody(prevSyntheticClassBody);
                builder.getterBlock(getterBlock);
                
                if (Decl.isLocal(declarationModel)) {
                    // For local getters
                    builder.immutable();
                } else {
                    // For toplevel getters
                    if (setterDecl != null) {
                        JCBlock setterBlock = makeSetterBlock(setterDecl.getDeclarationModel(),
                                setterDecl.getBlock(), setterDecl.getSpecifierExpression());
                        builder.setterBlock(setterBlock);
                        //builder.userAnnotationsSetter(expressionGen().transformAnnotations(true, OutputElement.METHOD, setterDecl));
                        builder.userAnnotationsSetter(expressionGen().transformAnnotations(OutputElement.SETTER, setterDecl));
                    } else {
                        builder.immutable();
                    }
                }
            }
        }
        
        if (annotated != null) {
            builder.userAnnotations(expressionGen().transformAnnotations(OutputElement.GETTER, annotated));
            builder.fieldAnnotations(expressionGen().transformAnnotations(OutputElement.FIELD, annotated));
        }
        
        if (Decl.isLocal(declarationModel)) {
            if (expressionError != null) {
                classBuilder.restoreClassBuilder();
                return List.<JCTree>of(this.makeThrowUnresolvedCompilationError(expressionError));
            }
            builder.classAnnotations(makeAtLocalDeclaration(declarationModel.getQualifier(), false));
            if(initialValue != null)
                builder.valueConstructor();
            JCExpression typeExpr;
            if (declarationModel instanceof Setter 
                    || (declarationModel instanceof FunctionOrValue
                        && ((FunctionOrValue)declarationModel).isParameter())) {
                typeExpr = makeQuotedIdent(attrClassName);
            } else {
                typeExpr = makeJavaType(getGetterInterfaceType(declarationModel));
            }
            
            return builder.buildWithWrapperClass(classBuilder).append(makeLocalIdentityInstance(
                    typeExpr,
                    attrClassName, 
                    attrClassName, 
                    declarationModel.isShared(), 
                    initialValue));
        } else {
            if (expressionError != null) {
                builder.initialValueError(expressionError);
            } else if(!memoized && initialValue != null) {
                builder.initialValue(initialValue, boxingStrategy);
            }
            builder.is(Flags.STATIC, true);
            return builder.buildWithWrapperClass(classBuilder);
        }
    }
    
    public JCExpression transformAttributeGetter(
            TypedDeclaration declarationModel,
            final JCExpression expression) {
        
        final String attrName = declarationModel.getName();
        final String attrClassName = Naming.getAttrClassName(declarationModel, 0);
        
        JCBlock getterBlock = makeGetterBlock(expression);
        
        // For everything else generate a getter/setter method
        AttributeDefinitionBuilder builder = AttributeDefinitionBuilder
            .indirect(this, attrName, declarationModel, declarationModel.isToplevel())
            .getterBlock(getterBlock)
            .immutable();
        
        ClassDefinitionBuilder classBuilder = ClassDefinitionBuilder
                .klass(this, attrClassName, null, false);
        
        List<JCTree> attr =  builder.buildWithWrapperClass(classBuilder);
        JCNewClass newExpr = makeNewClass(attrClassName, false, null);
        JCExpression result = makeLetExpr(naming.temp(), List.<JCStatement>of((JCStatement)attr.get(0)), newExpr);
        // Fenix: the local wrapper class cannot appear in an extracted helper signature.
        ((org.eclipse.ceylon.fenix.javatree.JCTree.LetExpr) result)
                .withResultType(makeJavaType(getGetterInterfaceType(declarationModel)));
        return result;
    }
    
    /** Creates a module class in the package, with the Module annotation required by the runtime. */
    public List<JCTree> transformModuleDescriptor(Tree.ModuleDescriptor module) {
        at(null);
        
        ClassDefinitionBuilder builder = ClassDefinitionBuilder
                .klass(this, Naming.MODULE_DESCRIPTOR_CLASS_NAME, null, false);
        builder.modifiers(Flags.FINAL)
                .annotations(makeAtModule(module));
        builder.getInitBuilder().modifiers(Flags.PRIVATE);
        builder.annotations(expressionGen().transformAnnotations(OutputElement.TYPE, module));
        for (Tree.ImportModule imported : module.getImportModuleList().getImportModules()) {
            if (!isForBackend(imported.getAnnotationList(), Backend.Java, imported.getUnit())) {
                continue;
            }
            String quotedName;
            if (imported.getName() != null) {
                quotedName = imported.getName().replace('.', '$');
            } else {
                throw new BugException(imported, "unhandled module import");
            }
            // Fenix: JVM import-carrier names may contain ':' or '-'. Keep the
            // output plain Java by omitting those carriers, including annotated
            // imports (their metamodel annotations are a documented limitation).
            if (!javax.lang.model.SourceVersion.isIdentifier(quotedName)
                    || javax.lang.model.SourceVersion.isKeyword(quotedName)) {
                continue;
            }
            List<JCAnnotation> importAnnotations = expressionGen().transformAnnotations(OutputElement.FIELD, imported);
            JCModifiers mods = make().Modifiers(Flags.PUBLIC | Flags.STATIC | Flags.FINAL, importAnnotations);
            Name fieldName = names().fromString(quotedName);
            builder.defs(List.<JCTree>of(make().VarDef(mods, fieldName, TreeTools.typeName(make(), syms().stringType), makeNull())));
        }
        return builder.build();
    }

    public List<JCTree> transformPackageDescriptor(Tree.PackageDescriptor pack) {
        at(null);
        ClassDefinitionBuilder builder = ClassDefinitionBuilder
                .klass(this, Naming.PACKAGE_DESCRIPTOR_CLASS_NAME, null, false)
                .modifiers(Flags.FINAL)
                .annotations(makeAtPackage(pack.getUnit().getPackage()));
        builder.getInitBuilder().modifiers(Flags.PRIVATE);
        builder.annotations(expressionGen().transformAnnotations(OutputElement.TYPE, pack));
        return builder.build();
    }
    
    public List<JCCompilationUnit> transformPackageInfo(CeylonCompilationUnit ccu) {
        // Fenix: Package annotations are ordinary Java source; no Enter/FileManager proxy is needed.
        ListBuffer<JCCompilationUnit> packageInfos = new ListBuffer<>();
        for (Tree.PackageDescriptor pack : ccu.ceylonTree.getPackageDescriptors()) {
            List<JCAnnotation> annotations = expressionGen().transformAnnotations(OutputElement.PACKAGE, pack);
            if (annotations.isEmpty()) continue;
            JCCompilationUnit info = at(pack).TopLevel(annotations,
                    naming.makeQuotedFQIdent(pack.getScope().getQualifiedNameString()), List.nil());
            info.sourcefile = ccu.sourcefile;
            info.lineMap = ccu.lineMap;
            packageInfos.add(info);
        }
        return packageInfos.toList();
    }

    @Override
    public EeVisitor getEeVisitor() {
        return eeVisitor;
    }
}
