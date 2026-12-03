package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Invocation-owned identities for the byte-pinned native scalar boundary. */
public final class VerifiedNativeNumbers {
    public record Pin(String name, int bytes, String sha256) {
        public String source() { return LanguageBootstrap.ROOT+"ceylon/language/"+name+".ceylon"; }
    }
    public static final Pin BYTE = new Pin("Byte",6787,"ad49d4b57f5b025b9bf07167a01a77d1bcf22f40d6582719c61ebf76bad5a66a");
    public static final List<Pin> PINS=List.of(
        new Pin("Integer",17980,"c76d6697c08e19a8844fa13b570808f03e3c82a66529f35b930f5764ba273f4b"),
        new Pin("Float",19320,"827328c6d9e1a4c240e1537587e1527b6ea3989ed333a44dbbcdbbfb2c01b4bc"),
        new Pin("infinity",1299,"50fad09e21e61fe8ceb923865c7b09a91ebb62d857bea5dadd159bb02d7800fa"),
        new Pin("AssertionError",1240,"3ed6dc32ab5abc908bb92263fb7dc7cb3ca9cc211a156ef0e7a13363a623c4d8"),
        new Pin("Exception",1439,"ed4a859dc3e4737cc3ccead06928ca7f385ebbbe2747b5378a27f0fb817c4ad1"),
        new Pin("OverflowException",1086,"3bd2a82009ff4634dfda9d9ccda176bd5610cc45a2164428f085527052c58f17"),
        BYTE);
    private final ClassOrInterface integer, floating;
    private final Value infinity;
    private final CheckedUnit unit;
    private final List<SourceGetter> getters;
    private final Map<Declaration, SourceMethod> methods;
    public record SourceGetter(CheckedUnit unit, Tree.AttributeDeclaration declaration) {}
    public record SourceMethod(CheckedUnit unit, Tree.AnyMethod declaration) {}

    private VerifiedNativeNumbers(ClassOrInterface integer, ClassOrInterface floating, Value infinity,
            CheckedUnit unit, List<SourceGetter> getters, Map<Declaration, SourceMethod> methods) {
        this.integer=integer; this.floating=floating; this.infinity=infinity; this.unit=unit; this.getters=List.copyOf(getters); this.methods=methods;
    }
    public ClassOrInterface bytes() { return (ClassOrInterface)integer.getUnit().getLanguageModuleDeclaration("Byte"); }
    public ClassOrInterface integer() { return integer; }
    public ClassOrInterface floating() { return floating; }
    public Value infinity() { return infinity; }
    public CheckedUnit unit() { return unit; }
    public List<Tree.AttributeDeclaration> predicates() {
        return getters.stream().filter(getter -> getter.unit() == unit).map(SourceGetter::declaration)
                .filter(getter -> getter.getDeclarationModel().getType().isExactly(unit.compilationUnit().getUnit().getBooleanType()))
                .toList();
    }

    public SourceGetter sourceGetter(Declaration member) {
        return getters.stream().filter(getter -> getter.declaration().getDeclarationModel() == member)
                .findFirst().orElse(null);
    }
    public SourceMethod sourceMethod(Declaration member) { return methods.get(member); }

    static VerifiedNativeNumbers verified(List<CheckedUnit> units, Module module) {
        var pkg=module.getPackage("ceylon.language");
        var integer=(ClassOrInterface)pkg.getDirectMember("Integer",null,false);
        var floating=(ClassOrInterface)pkg.getDirectMember("Float",null,false);
        require(integer.isNative() && floating.isNative() && integer.isFinal() && floating.isFinal());
        var bytes=(ClassOrInterface)pkg.getDirectMember("Byte",null,false);
        require(bytes.isNative() && bytes.isFinal());
        var byteUnits=units.stream().filter(x->VerifiedLanguageSourceSet.matchesSource(x, BYTE.source())).toList();
        require(byteUnits.size()==1 && byteUnits.getFirst().compilationUnit().getDeclarations().size()==1
            && byteUnits.getFirst().compilationUnit().getDeclarations().getFirst() instanceof Tree.ClassDefinition b && b.getDeclarationModel()==bytes);
        require(bytes.getSatisfiedTypes().size()==3);
        for(int i=0;i<3;i++) {
            var edge=bytes.getSatisfiedTypes().get(i);
            require(edge.getDeclaration()==pkg.getDirectMember(List.of("Binary","Invertible","Enumerable").get(i),null,false)
                && edge.getVarianceOverrides().isEmpty() && edge.getTypeArgumentList().size()==1 && edge.getTypeArgumentList().getFirst().getDeclaration()==bytes);
        }

        var u=units.stream().filter(x->VerifiedLanguageSourceSet.matchesSource(x, LanguageBootstrap.ROOT + "ceylon/language/Float.ceylon")).findFirst().orElseThrow();
        var integerUnit = units.stream().filter(x -> VerifiedLanguageSourceSet.matchesSource(x, PINS.getFirst().source()))
                .findFirst().orElseThrow();
        var getters = new ArrayList<SourceGetter>();
        var methods = new IdentityHashMap<Declaration, SourceMethod>();
        collectMembers(integerUnit, integer, getters, methods);
        collectMembers(u, floating, getters, methods);
        collectMembers(byteUnits.getFirst(), bytes, getters, methods);
        var infinity=(Value)pkg.getDirectMember("infinity",null,false);
        require(infinity.isNative() && infinity.isShared() && infinity.getType().getDeclaration()==floating);
        return new VerifiedNativeNumbers(integer,floating,infinity,u,getters,methods);
    }

    private static void collectMembers(CheckedUnit unit, ClassOrInterface owner, List<SourceGetter> getters,
            Map<Declaration, SourceMethod> methods) {
        require(unit.compilationUnit().getDeclarations().getFirst() instanceof Tree.ClassDefinition definition
                && definition.getDeclarationModel() == owner);
        var definition = (Tree.ClassDefinition) unit.compilationUnit().getDeclarations().getFirst();
        for (var statement : definition.getClassBody().getStatements()) {
            if (statement instanceof Tree.AnyMethod method) {
                var member = method.getDeclarationModel();
                if (member.isStatic() && member.isShared() && !member.isNative() && !member.isFormal())
                    methods.put(member, new SourceMethod(unit, method));
            } else if (statement instanceof Tree.AttributeDeclaration getter) {
                var member = getter.getDeclarationModel();
                if (member.isShared() && !member.isNative() && !member.isVariable() && !member.isLate()
                        && getter.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression)
                    getters.add(new SourceGetter(unit, getter));
            }
        }
    }
    private static void require(boolean value) { if(!value) throw new IllegalStateException("Pinned numeric declaration mismatch"); }
}
