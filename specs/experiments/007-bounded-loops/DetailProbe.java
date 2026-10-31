import java.nio.file.*;
import java.util.*;
import java.math.BigInteger;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;
public class DetailProbe {
 static int assertions;
 static void require(boolean v,String message){assertions++;if(!v)throw new AssertionError(message);}
 // Standalone Java feasibility test: not a Ceylon emitter or runtime implementation.
 static List<Long> proposed(long first,long last,boolean skipEven,int stopAfter){
   var values=new ArrayList<Long>();long cursor=first; boolean more=true; long step=first<=last?1:-1;
   int visits=0;
   loop: for(;more;more=cursor!=last,cursor=more?cursor+step:cursor){
     final long i=cursor; visits++;
     if(visits>stopAfter)break loop;
     if(skipEven && i%2==0)continue loop;
     values.add(i);
   }
   return values;
 }
 static List<Long> oracle(long first,long last,boolean skipEven,int stopAfter){
   var values=new ArrayList<Long>(); var x=BigInteger.valueOf(first);var end=BigInteger.valueOf(last);
   var step=BigInteger.valueOf(first<=last?1:-1);int visits=0;
   while(true){if(++visits>stopAfter)break;long v=x.longValueExact();if(!skipEven||v%2!=0)values.add(v);if(x.equals(end))break;x=x.add(step);}
   return values;
 }
 public static void main(String[] args) throws Exception {
  for(long a=-5;a<=5;a++)for(long b=-5;b<=5;b++)for(boolean skip:List.of(false,true))for(int stop:List.of(0,1,3,20))
    require(proposed(a,b,skip,stop).equals(oracle(a,b,skip,stop)),"loop mismatch");
  for(long[] edge:List.of(new long[]{Long.MAX_VALUE-2,Long.MAX_VALUE},new long[]{Long.MAX_VALUE,Long.MAX_VALUE-2},new long[]{Long.MIN_VALUE,Long.MIN_VALUE+2},new long[]{Long.MIN_VALUE+2,Long.MIN_VALUE},new long[]{Long.MAX_VALUE,Long.MAX_VALUE},new long[]{Long.MIN_VALUE,Long.MIN_VALUE}))
    for(boolean skip:List.of(false,true))require(proposed(edge[0],edge[1],skip,20).equals(oracle(edge[0],edge[1],skip,20)),"edge mismatch");
  System.out.println("STANDALONE LOOP ASSERTIONS="+assertions);
  for(long[] p:List.of(new long[]{Long.MIN_VALUE,0},new long[]{0,Long.MIN_VALUE},new long[]{Long.MIN_VALUE,Long.MAX_VALUE},new long[]{0,Long.MAX_VALUE})){
   boolean forward=true,reverse=true;try{Math.subtractExact(p[1],p[0]);}catch(ArithmeticException e){forward=false;}try{Math.subtractExact(p[0],p[1]);}catch(ArithmeticException e){reverse=false;}
   System.out.println("OFFSET "+Arrays.toString(p)+" end-start-representable="+forward+" start-end-representable="+reverse);
  }
  var cases=new LinkedHashMap<String,String>();
  cases.put("parenthesized","shared void run(){for(i in ((-2)..(+2))){print(i);}}");
  cases.put("explicit_integer","shared void run(){for(Integer i in 1..3){print(i);}}");
  cases.put("broad_iterator","shared void run(){for(Object i in 1..3){print(i);}}");
  cases.put("alias_iterator","import ceylon.language { Whole=Integer } shared void run(){for(Whole i in 1..3){print(i);}}");
  cases.put("immutable_iterator","shared void run(){for(i in 1..3){i=2;}}");
  cases.put("out_of_scope","shared void run(){for(i in 1..3){} print(i);}");
  cases.put("nested","shared void run(){for(i in 1..2){while(true){for(j in 3..1){if(j==2){continue;}if(j==1){break;}print(i*j);}break;}}}");
  cases.put("return_singleton","Integer first(){for(i in 1..1){return i;}} shared void run(){print(first());}");
  cases.put("loop_else","shared void run(){for(i in 1..3){print(i);} else {print(\"done\");}}");
  cases.put("optional_integer_only","Integer? find(){return 1;} shared void run(){if(exists n=find()){print(n);}}");
  cases.put("exists_only","String? line(Integer n){if(n<3){return \"data\";}else{return null;}} shared void run(){variable Integer n=0;while(exists text=line(n)){n=n+1;if(n==2){continue;}print(text);}}");
  for(var pair:cases.entrySet()){
   Files.writeString(Path.of(args[0],pair.getKey()+".ceylon"),pair.getValue());
   var result=CeylonTypechecker.check(List.of(new SourceUnit(pair.getKey()+".ceylon","",pair.getValue())));
   boolean expected=!Set.of("immutable_iterator","out_of_scope").contains(pair.getKey());
   require(result.successful()==expected,pair.getKey()+result.diagnostics());
   System.out.println("CASE "+pair.getKey()+" CHECK="+result.successful()+" "+result.diagnostics());
   if(result.successful())result.units().getFirst().compilationUnit().visit(new Visitor(){
    @Override public void visit(Tree.ValueIterator n){var d=n.getVariable().getDeclarationModel();System.out.println(" ITERATOR node="+n.getVariable().getType().getNodeType()+" type="+d.getType().asString()+" integerIdentity="+(d.getType().getDeclaration()==d.getUnit().getIntegerDeclaration()));super.visit(n);}
    @Override public void visit(Tree.RangeOp n){var t=n.getTypeModel();System.out.println(" RANGE identity="+(t.getDeclaration()==n.getUnit().getRangeDeclaration())+" type="+t.asString()+" lhsNode="+n.getLeftTerm().getNodeType()+" rhsNode="+n.getRightTerm().getNodeType());super.visit(n);}
   }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
  }
  System.out.println("TOTAL ASSERTIONS="+assertions);
 }
}