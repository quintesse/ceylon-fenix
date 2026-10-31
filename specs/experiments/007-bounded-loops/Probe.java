import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.jvm.*;
import org.eclipse.ceylon.model.typechecker.model.*;
public class Probe {
 public static void main(String[] args) throws Exception {
 var cases=new LinkedHashMap<String,String>();
 cases.put("loop_control", "shared void run() { variable Integer n=0; while (n<4) { n=n+1; if (n==2) { continue; } if (n==4) { break; } print(n); } print(\"done\"); }");
 cases.put("exists_continue", "String? line(Integer n) => n<4 then \"data\" else null; shared void run() { variable Integer n=0; while (exists text=line(n)) { n=n+1; if (n==2) { continue; } if (n==3) { break; } print(text); } }");
 cases.put("guard_continue", "void consume(String? text) { while (true) { if (exists text) {} else { continue; } print(text); break; } } shared void run() { consume(\"ok\"); }");
 cases.put("guard_break", "void consume(String? text) { while (true) { if (exists text) {} else { break; } print(text); break; } } shared void run() { consume(\"ok\"); }");
 cases.put("range", "shared void run() { for (i in 3..1) { print(i); } }");
 cases.put("range_extreme", "shared void run() { for (i in -9223372036854775808..9223372036854775807) { print(i); break; } }");
 cases.put("float", "shared void run() { Float price=1.5; print(price*2.0); }");
 cases.put("optional_integer", "Integer? find(Boolean yes) => yes then 1 else null; shared void run() { if (exists n=find(true)) { print(n); } }");
 cases.put("multi_condition", "void consume(String? text) { if (exists text, text!=\"\") { print(text); } } shared void run() { consume(\"ok\"); }");
 cases.put("negated_exists", "void consume(String? text) { if (!exists text) { return; } print(text); } shared void run() { consume(\"ok\"); }");
 cases.put("text_default", "String fallback(String? text) => text else \"missing\"; shared void run() { print(fallback(null)); }");
 cases.put("string_member", "shared void run() { print(\"hello\".size); }");
 cases.put("tuple_iteration", "shared void run() { for (text in [\"a\",\"b\"]) { print(text); } }");
 cases.put("break_outside", "shared void run() { break; }");
 cases.put("continue_outside", "shared void run() { continue; }");
 cases.put("unreachable", "shared void run() { while (true) { break; print(1); } }");
 cases.put("missing_return", "Integer find() { while (true) { break; } } shared void run() { print(find()); }");
 var ids=new IdentityHashMap<Declaration,Integer>();
 for(var pair:cases.entrySet()) {
   var inputs=List.of(new SourceUnit(pair.getKey()+".ceylon","",pair.getValue()));
   Files.writeString(Path.of(args[0],pair.getKey()+".ceylon"),pair.getValue());
   var r=CeylonTypechecker.check(inputs);
   System.out.println("CASE "+pair.getKey()+" CHECK="+r.successful()+" "+r.diagnostics());
   r.units().getFirst().compilationUnit().visit(new Visitor(){
    String id(Declaration d){return d==null?"null":"#"+ids.computeIfAbsent(d,k->ids.size());}
    @Override public void visit(Tree.Variable n){ var d=n.getDeclarationModel(); if(d!=null) System.out.println(" VARIABLE "+n.getClass().getSimpleName()+" "+d.getName()+" "+id(d)+" original="+id(d.getOriginalDeclaration())+" type="+d.getType().asString()+" unchecked="+d.hasUncheckedNullType()); super.visit(n);}
    @Override public void visit(Tree.BaseMemberExpression n){if(n.getDeclaration() instanceof Value d && d.getName().equals("text")) System.out.println(" READ text "+id(d)+" type="+n.getTypeModel().asString());super.visit(n);}
    @Override public void visit(Tree.RangeOp n){System.out.println(" RANGE type="+n.getTypeModel().asString()+" left="+n.getLeftTerm().getTypeModel().asString());super.visit(n);}
    @Override public void visit(Tree.Block n){System.out.println(" BLOCK returns="+n.getDefinitelyReturns()+" transfers="+n.getDefinitelyBreaksOrContinues());super.visit(n);}
   }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
   var c=CeylonJvmCompiler.compile(inputs,new JvmCompileOptions(new EntryPoint("","run"),Path.of(args[0],pair.getKey()+"-app")));
   System.out.println(" COMPILE="+c.successful()+" "+c.diagnostics());
 }
 }
}