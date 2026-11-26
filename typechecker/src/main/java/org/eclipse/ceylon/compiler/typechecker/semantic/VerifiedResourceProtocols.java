package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Invocation-owned checked declarations for the original resource protocols and cause. */
public final class VerifiedResourceProtocols {
    record Pin(String name, int bytes, String sha256) {
        String source() { return LanguageBootstrap.ROOT + "ceylon/language/" + name + ".ceylon"; }
    }

    private static final Pin THROWABLE = new Pin("Throwable", 3031,
            "5cb7b0e702f3d5c752ecf1e7fc867c2abf4426001a13154e640fc51f62f158fe");
    private static final Pin USABLE = new Pin("Usable", 662,
            "5bc6763d7386ba85552fbb1bb69c1bc1f09cb56d887acf2e676c472176280958");
    private static final Pin DESTROYABLE = new Pin("Destroyable", 1576,
            "a46ef8719c3bdc2cd903dc80f3f23f7b719bdfe431ff7c9adb22f6f77a934273");
    private static final Pin OBTAINABLE = new Pin("Obtainable", 2291,
            "90961c4e1396227f643e73b7652e9af6b8b979bc99b9c91e50e62d98d663c889");
    static final List<Pin> PINS = List.of(THROWABLE, USABLE, DESTROYABLE, OBTAINABLE);
    private static final Set<String> SOURCES = Set.of(USABLE.source(), DESTROYABLE.source(), OBTAINABLE.source());

    public record Protocol(CheckedUnit unit, Tree.InterfaceDefinition syntax) {}

    private final org.eclipse.ceylon.model.typechecker.model.Class throwable;
    private final Value cause;
    private final Function destroy;
    private final Function obtain;
    private final Function release;
    private final List<Protocol> protocols;
    private final Set<Declaration> declarations;
    private final Set<Tree.Declaration> metadataOwners;
    private final Set<Node> metadata;

    private VerifiedResourceProtocols(org.eclipse.ceylon.model.typechecker.model.Class throwable, Value cause, Function destroy,
            Function obtain, Function release, List<Protocol> protocols, Set<Tree.Declaration> metadataOwners, Set<Node> metadata) {
        this.throwable = throwable;
        this.cause = cause;
        this.destroy = destroy;
        this.obtain = obtain;
        this.release = release;
        this.protocols = List.copyOf(protocols);
        this.metadataOwners = Set.copyOf(metadataOwners);
        this.metadata = Set.copyOf(metadata);
        var checked = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var protocol : protocols) checked.add(protocol.syntax().getDeclarationModel());
        declarations = checked;
    }

    static VerifiedResourceProtocols verified(List<CheckedUnit> units, Module module) {
        return verified(units, module, Pin::source);
    }

    /** Reuses the verified protocol contract on the checked export's own trees and models. */
    public static VerifiedResourceProtocols from(VerifiedLanguageSourceSet.Result selection) {
        if (!selection.successful()) throw new IllegalArgumentException("Unsuccessful language source selection");
        var units = selection.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit).toList();
        var module = units.getFirst().compilationUnit().getUnit().getPackage().getModule();
        return verified(units, module, pin -> VerifiedLanguageSourceSet.SOURCE_ROOT + "ceylon/language/" + pin.name() + ".ceylon");
    }

    private static VerifiedResourceProtocols verified(List<CheckedUnit> units, Module module,
                                                       java.util.function.Function<Pin, String> source) {
        var pkg = module.getPackage("ceylon.language");
        var throwableUnit = unit(units, source.apply(THROWABLE));
        require(declaration(throwableUnit) instanceof Tree.ClassDefinition);
        var throwable = ((Tree.ClassDefinition) declaration(throwableUnit)).getDeclarationModel();
        var checking = throwableUnit.compilationUnit().getUnit();
        require(throwable == pkg.getDirectMember(THROWABLE.name(), null, false)
                && throwable.isShared() && throwable.isAbstract() && throwable.getTypeParameters().isEmpty());
        var optional = checking.getOptionalType(throwable.getType());
        var cause = throwable.getDirectMember("cause", null, false);
        require(cause instanceof Value value && value.isShared() && !value.isVariable()
                && value.getType().isExactly(optional));

        var usable = protocol(units, module, USABLE, source.apply(USABLE));
        var destroyable = protocol(units, module, DESTROYABLE, source.apply(DESTROYABLE));
        var obtainable = protocol(units, module, OBTAINABLE, source.apply(OBTAINABLE));
        var base = usable.syntax().getDeclarationModel();
        var destroy = destroyable.syntax().getDeclarationModel();
        var obtain = obtainable.syntax().getDeclarationModel();
        require(usable.syntax().getInterfaceBody().getStatements().isEmpty() && base.getSatisfiedTypes().isEmpty());
        require(base.getCaseTypes().size() == 2
                && base.getCaseTypes().stream().anyMatch(t -> t.isExactly(destroy.getType()))
                && base.getCaseTypes().stream().anyMatch(t -> t.isExactly(obtain.getType())));
        require(parent(destroyable, base.getType()) && parent(obtainable, base.getType()));
        require(destroyable.syntax().getInterfaceBody().getStatements().size() == 1
                && obtainable.syntax().getInterfaceBody().getStatements().size() == 2);
        var destroySlot = slot(destroyable, 0, "destroy", List.of(optional));
        var obtainSlot = slot(obtainable, 0, "obtain", List.of());
        var releaseSlot = slot(obtainable, 1, "release", List.of(optional));

        var protocols = List.of(usable, destroyable, obtainable);
        var owners = Collections.newSetFromMap(new IdentityHashMap<Tree.Declaration, Boolean>());
        var metadata = Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());
        for (var protocol : protocols) protocol.syntax().visit(new Visitor() {
            @Override public void visit(Tree.AnnotationList list) {
                list.visit(new Visitor() {
                    @Override public void visitAny(Node node) { metadata.add(node); super.visitAny(node); }
                });
            }
            @Override public void visit(Tree.Declaration declaration) {
                owners.add(declaration);
                super.visit(declaration);
            }
        });
        return new VerifiedResourceProtocols(throwable, (Value) cause, destroySlot, obtainSlot, releaseSlot, protocols, owners, metadata);
    }

    private static CheckedUnit unit(List<CheckedUnit> units, String source) {
        var selected = units.stream().filter(u -> u.sourceName().equals(source)).toList();
        require(selected.size() == 1);
        return selected.getFirst();
    }

    private static Tree.Declaration declaration(CheckedUnit unit) {
        var declarations = unit.compilationUnit().getDeclarations();
        require(declarations.size() == 1);
        return declarations.getFirst();
    }

    private static Protocol protocol(List<CheckedUnit> units, Module module, Pin pin, String source) {
        var unit = unit(units, source);
        require(declaration(unit) instanceof Tree.InterfaceDefinition);
        var syntax = (Tree.InterfaceDefinition) declaration(unit);
        var model = syntax.getDeclarationModel();
        require(model == module.getPackage("ceylon.language").getDirectMember(pin.name(), null, false)
                && model.isShared() && model.getTypeParameters().isEmpty());
        return new Protocol(unit, syntax);
    }

    private static boolean parent(Protocol protocol, Type expected) {
        var parents = protocol.syntax().getDeclarationModel().getSatisfiedTypes();
        return parents.size() == 1 && parents.getFirst().isExactly(expected);
    }

    private static Function slot(Protocol protocol, int index, String name, List<Type> parameters) {
        var statement = protocol.syntax().getInterfaceBody().getStatements().get(index);
        var model = protocol.syntax().getDeclarationModel();
        require(statement instanceof Tree.MethodDeclaration method && method.getSpecifierExpression() == null
                && method.getDeclarationModel() == model.getDirectMember(name, null, false));
        Function slot = ((Tree.MethodDeclaration) statement).getDeclarationModel();
        require(slot.isShared() && slot.isFormal() && slot.isDeclaredVoid()
                && slot.getTypeParameters().isEmpty() && slot.getParameterLists().size() == 1);
        var inputs = slot.getFirstParameterList().getParameters();
        require(inputs.size() == parameters.size());
        for (int i = 0; i < inputs.size(); i++) {
            var input = inputs.get(i);
            require(!input.isDefaulted() && !input.isSequenced() && input.getType().isExactly(parameters.get(i)));
        }
        return slot;
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected pinned resource protocol model");
    }

    public org.eclipse.ceylon.model.typechecker.model.Class throwable() { return throwable; }
    public Value cause() { return cause; }
    public Function destroy() { return destroy; }
    public Function obtain() { return obtain; }
    public Function release() { return release; }
    public List<Protocol> protocols() { return protocols; }
    public boolean owns(Declaration declaration) { return declarations.contains(declaration); }
    public boolean ownsMetadata(Tree.Declaration declaration) { return metadataOwners.contains(declaration); }
    public Set<Node> metadata() { return metadata; }
    public static boolean protocolSource(String source) { return SOURCES.contains(source); }
}
