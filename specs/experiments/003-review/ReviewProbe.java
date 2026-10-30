import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.jvm.*;

/** Extra review fixtures; executable output is launched with no compiler JARs. */
public class ReviewProbe {
    record Case(String name, String source, String expected) {}
    public static void main(String[] args) throws Exception {
        Path root = Files.createDirectories(Path.of(args[0]));
        var cases = List.of(
            new Case("ordered_arguments", """
                Integer mark(Integer n) { print(n); return n; }
                Integer combine(Integer a, Integer b, Integer c) => a*100+b*10+c;
                shared void run() { print(combine(mark(1),mark(2),mark(3))); }
                """, "1\n2\n3\n123\n"),
            new Case("condition_recheck", """
                Boolean below(Integer n) { print(n); return n<3; }
                shared void run() { variable value n=0; while(below(n)){ n=n+1; } print(n); }
                """, "0\n1\n2\n3\n3\n"),
            new Case("else_if", """
                String select(Integer n) { if(n==0){return "zero";} else if(n==1){return "one";} else {return "more";} }
                shared void run(){ print(select(0)); print(select(1)); print(select(2)); }
                """, "zero\none\nmore\n"),
            new Case("void_discard", "Integer answer()=>42; void discard()=>answer(); shared void run(){discard();print(1);return;}", "1\n"),
            new Case("bool_singletons", "Boolean choose(Boolean b)=>b; shared void run(){value b=true;print(b==false);print(choose(b));}", "false\ntrue\n"),
            new Case("negative_radix", "shared void run(){print(-#ffffffffffffffff);print(-#8000000000000000);print(-$1111);print(-(-(-1)));}", "1\n-9223372036854775808\n-15\n-1\n"),
            new Case("empty_template", "String empty()=>\"\"; shared void run(){print(\"``empty()````empty()``\");print(\"``1````2````3``\");}", "\n123\n"),
            new Case("short_circuit", "Boolean fail(){print(\"BAD\");return false;} shared void run(){print(!(true||fail()));print(false&&fail());}", "false\nfalse\n"),
            new Case("binding_print", "import ceylon.language { output=print } void print(Integer n){output(n+1);} shared void run(){print(5);output(5);}", "6\n5\n"),
            new Case("unsupported_unused", "void unused(){value [a,b]=[1,2];} shared void run(){}", null),
            new Case("unsupported_import", "import ceylon.language {Float} shared void run(){}", null),
            new Case("unknown_name", "shared void run(){missing();}", null)
        );
        int failed=0;
        for(var c:cases) {
            Path out=root.resolve(c.name());
            try {
                var r=CeylonJvmCompiler.compile(List.of(new SourceUnit(c.name()+".ceylon","",c.source())),new JvmCompileOptions(new EntryPoint("","run"),out));
                if(c.expected()==null) {
                    if(r.successful() || Files.exists(out) || !r.artifacts().isEmpty()) throw new AssertionError("Rejected source published output");
                } else {
                    if(!r.successful()) throw new AssertionError(r.diagnostics());
                    Path log=root.resolve(c.name()+".log");
                    var pb=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),"-cp",out.resolve("classes").toString(),r.mainClass()).redirectErrorStream(true).redirectOutput(log.toFile());
                    for(String key:List.of("CLASSPATH","JAVA_TOOL_OPTIONS","_JAVA_OPTIONS","JDK_JAVA_OPTIONS")) pb.environment().remove(key);
                    var p=pb.start();
                    if(!p.waitFor(15,TimeUnit.SECONDS)){p.destroyForcibly();throw new AssertionError("Timed out");}
                    String actual=Files.readString(log).replace("\r\n","\n");
                    if(p.exitValue()!=0 || !actual.equals(c.expected()))throw new AssertionError("Output="+actual);
                }
                System.out.println("PASS "+c.name());
            } catch(Exception|AssertionError e) {failed++;System.out.println("FAIL "+c.name()+": "+e);}
        }
        if(failed!=0)throw new AssertionError(failed+" review probes failed");
    }
}
