package org.eclipse.ceylon.fenix.jvm;

import java.util.*;
import javax.tools.ToolProvider;
import com.sun.source.tree.*;
import com.sun.source.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** Counts the existing rejection fixtures, without interpreting Java string escapes itself. */
public class GateProbe {
    public static void main(String[] args) throws Exception {
        var compiler=ToolProvider.getSystemJavaCompiler();
        var sources=new ArrayList<String>();
        try(var fm=compiler.getStandardFileManager(null,null,null)) {
            var task=(JavacTask)compiler.getTask(null,fm,null,List.of("-proc:none"),null,fm.getJavaFileObjects(args[0]));
            for(var tree:task.parse()) tree.accept(new TreeScanner<Void,Void>() {
                @Override public Void visitMethod(MethodTree t,Void unused) {
                    return t.getName().contentEquals("allExcludedFamiliesFailEvenUnused") ? super.visitMethod(t,unused) : null;
                }
                @Override public Void visitVariable(VariableTree t,Void unused) {
                    if(t.getName().contentEquals("cases")) {
                        var list=(MethodInvocationTree)t.getInitializer();
                        for(var a:list.getArguments()) sources.add((String)((LiteralTree)a).getValue());
                    }
                    return null;
                }
            },null);
        }
        int rejected=0; long start=System.nanoTime();
        for(var text:sources) {
            var diagnostics=ScalarLowering.originalSyntax(List.of(new SourceUnit("test.ceylon","",text+"\nshared void run() {}")));
            if(!diagnostics.isEmpty()) rejected++;
        }
        System.out.printf(Locale.ROOT,"fixtures=%d rejected_by_original_syntax=%d remaining=%d gate_total_ms=%.1f%n",
                sources.size(),rejected,sources.size()-rejected,(System.nanoTime()-start)/1e6);
    }
}
