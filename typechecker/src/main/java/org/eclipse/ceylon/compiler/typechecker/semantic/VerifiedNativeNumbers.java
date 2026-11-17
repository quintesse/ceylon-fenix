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
    public static final List<Pin> PINS=List.of(
        new Pin("Integer",17980,"c76d6697c08e19a8844fa13b570808f03e3c82a66529f35b930f5764ba273f4b"),
        new Pin("Float",19320,"827328c6d9e1a4c240e1537587e1527b6ea3989ed333a44dbbcdbbfb2c01b4bc"),
        new Pin("infinity",1299,"50fad09e21e61fe8ceb923865c7b09a91ebb62d857bea5dadd159bb02d7800fa"),
        new Pin("AssertionError",1240,"3ed6dc32ab5abc908bb92263fb7dc7cb3ca9cc211a156ef0e7a13363a623c4d8"),
        new Pin("Exception",1439,"ed4a859dc3e4737cc3ccead06928ca7f385ebbbe2747b5378a27f0fb817c4ad1"),
        new Pin("OverflowException",1086,"3bd2a82009ff4634dfda9d9ccda176bd5610cc45a2164428f085527052c58f17"),
        new Pin("Byte",6787,"ad49d4b57f5b025b9bf07167a01a77d1bcf22f40d6582719c61ebf76bad5a66a"));
    private final ClassOrInterface integer, floating;
    private final Value infinity;
    private final CheckedUnit unit;
    private final List<Tree.AttributeDeclaration> predicates;
    private VerifiedNativeNumbers(ClassOrInterface integer, ClassOrInterface floating, Value infinity,
            CheckedUnit unit, List<Tree.AttributeDeclaration> predicates) {
        this.integer=integer; this.floating=floating; this.infinity=infinity; this.unit=unit; this.predicates=List.copyOf(predicates);
    }
    public ClassOrInterface bytes() { return (ClassOrInterface)integer.getUnit().getLanguageModuleDeclaration("Byte"); }
    public ClassOrInterface integer() { return integer; }
    public ClassOrInterface floating() { return floating; }
    public Value infinity() { return infinity; }
    public CheckedUnit unit() { return unit; }
    public List<Tree.AttributeDeclaration> predicates() { return predicates; }
    static VerifiedNativeNumbers verified(List<CheckedUnit> units, Module module) {
        var pkg=module.getPackage("ceylon.language");
        var integer=(ClassOrInterface)pkg.getDirectMember("Integer",null,false);
        var floating=(ClassOrInterface)pkg.getDirectMember("Float",null,false);
        require(integer.isNative() && floating.isNative() && integer.isFinal() && floating.isFinal());
        var bytes=(ClassOrInterface)pkg.getDirectMember("Byte",null,false);
        require(bytes.isNative() && bytes.isFinal());
        var byteUnits=units.stream().filter(x->x.sourceName().equals(PINS.stream().filter(p->p.name().equals("Byte")).findFirst().orElseThrow().source())).toList();
        require(byteUnits.size()==1 && byteUnits.getFirst().compilationUnit().getDeclarations().size()==1
            && byteUnits.getFirst().compilationUnit().getDeclarations().getFirst() instanceof Tree.ClassDefinition b && b.getDeclarationModel()==bytes);
        require(bytes.getSatisfiedTypes().size()==3);
        for(int i=0;i<3;i++) {
            var edge=bytes.getSatisfiedTypes().get(i);
            require(edge.getDeclaration()==pkg.getDirectMember(List.of("Binary","Invertible","Enumerable").get(i),null,false)
                && edge.getVarianceOverrides().isEmpty() && edge.getTypeArgumentList().size()==1 && edge.getTypeArgumentList().getFirst().getDeclaration()==bytes);
        }

        var u=units.stream().filter(x->x.sourceName().equals(PINS.stream().filter(p->p.name().equals("Float")).findFirst().orElseThrow().source())).findFirst().orElseThrow();
        var declaration=(Tree.ClassDefinition)u.compilationUnit().getDeclarations().getFirst();
        require(declaration.getDeclarationModel()==floating);
        var predicates=new ArrayList<Tree.AttributeDeclaration>();
        for(var name:List.of("undefined","infinite","finite")) {
            var member=(Value)floating.getDirectMember(name,null,false);
            require(member.isShared() && !member.isNative() && !member.isVariable()
                && member.getType().getDeclaration()==pkg.getDirectMember("Boolean",null,false));
            var syntax=declaration.getClassBody().getStatements().stream()
                .filter(x->x instanceof Tree.AttributeDeclaration a && a.getDeclarationModel()==member)
                .map(x->(Tree.AttributeDeclaration)x).findFirst().orElseThrow();
            require(syntax.getSpecifierOrInitializerExpression()!=null);
            predicates.add(syntax);
        }
        var infinity=(Value)pkg.getDirectMember("infinity",null,false);
        require(infinity.isNative() && infinity.isShared() && infinity.getType().getDeclaration()==floating);
        return new VerifiedNativeNumbers(integer,floating,infinity,u,predicates);
    }
    private static void require(boolean value) { if(!value) throw new IllegalStateException("Pinned numeric declaration mismatch"); }
}
