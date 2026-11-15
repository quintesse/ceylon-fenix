package org.eclipse.ceylon.fenix.jvm;

import java.io.File;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class NullableTextCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    JavaInteropCompilerTest helper;
    @BeforeEach void setup() { helper = new JavaInteropCompilerTest(); helper.temp = temp; }
    Path fixture() throws Exception {
        var root = temp.resolve("text dependency");
        helper.javac(root, "demo.Text", """
            package demo;
            public final class Text {
                private static long count;
                public static String next(){return ++count == 1 ? "first" : count == 2 ? "" : null;}
                public static long calls(){return count;}
                public static String absent(){return null;}
                public static String echo(String s){return s;}
                public static void write(String s){System.out.println(s == null ? "ABSENT" : "["+s+"]");}
                public static String fail(){throw new IllegalStateException("TEXT FAILURE");}
                public static String later(){System.out.println("LATER");return "late";}
                public static void pair(String a,String b){System.out.println("PAIR");}
            }
            """);
        return root;
    }
    void run(String source, String expected, Path... dependencies) throws Exception {
        var result = helper.compile(source, dependencies);
        var classes = helper.classes(result);
        var cp = classes + String.join("", Arrays.stream(dependencies).map(p -> File.pathSeparator+p).toList());
        var execution = helper.tool("java", "-cp", cp, result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals(expected, execution.output());
        var java = Files.readString(classes.getParent().resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertFalse(java.contains("requireNonNull"));
        assertFalse(Files.exists(classes.resolve("demo")));
    }
    @Test void sourceOnlyTransportAliasesGroupingAndMutableSnapshots() throws Exception {
        run("""
            import ceylon.language { Text=String, absent=null }
            <Text?> forward(<Text?> text) => text;
            String present(String? text) {
                if (exists text) {} else { return "missing"; }
                return text;
            }
            shared void run() {
                variable String? text="snapshot";
                value optional=forward(text);
                if (exists saved=text) { text=absent; print(saved); }
                if (exists now=text) { print(now); } else { forward(text); print("absent"); }
                print(present(optional)); print(present(null));
                text="loop";
                while (exists line=text) { text=null; print(line); }
                text=forward(null);
            }
            """, "snapshot\nabsent\nsnapshot\nmissing\nloop\n");
    }
    @Test void javaResultsRepeatedReadsAndSyntheticViewsBothFormats() throws Exception {
        var root = fixture();
        for (var dependency : List.of(root, helper.jar(root))) {
            run("""
                import demo { T=Text }
                String? forward(String? text)=>text;
                String? read()=>T.next();
                String afterGuard() {
                    value raw=T.echo("guard"); value copy=raw;
                    if (exists copy) {} else { return "missing"; }
                    return copy;
                }
                shared void run() {
                    while (exists line=read()) { print("line:``line``"); }
                    print(T.calls());
                    value raw=T.absent(); value copy=raw;
                    T.write(copy); T.write(null); forward(copy); T.absent();
                    if (exists raw) { print(raw); } else { T.write(raw); forward(raw); }
                    value optional=forward(copy);
                    if (exists optional) { print(optional); } else { T.write(optional); }
                    if (exists s=T.echo("text")) { print(s+"!"); print(s=="text"); }
                    if (exists s=T.absent()) { print(s); } else { print("none"); }
                    print(afterGuard());
                }
                """, "line:first\nline:\n3\nABSENT\nABSENT\nABSENT\nABSENT\ntext!\ntrue\nnone\nguard\n", dependency);
        }
    }
    @Test void genericCrossingsRequirePhysicalPresenceBothDependencyForms() throws Exception {
        var root=fixture();
        for(var dep:List.of(root,helper.jar(root))) {
            for(var body:List.of("carry<String>(T.absent());", "value raw=T.absent();carry<String>(raw);",
                    "Box<String>(T.absent());", "Box(T.absent());", "value raw=if(true) then T.absent() else \"ok\";Box(raw);",
                    "C<String>().put(T.absent());", "apply<String>((String x)=>x,T.absent());",
                    "hold<String>(T.absent());", "value raw=T.absent();value f=()=>Box<String>(raw);")) {
                String source="import demo {T=Text} T carry<T>(T x)=>x;class Box<T>(shared T item){} "
                    +"class C<T>(){shared void put(T x){}}T apply<T>(T(T) f,T x)=>f(x);T() hold<T>(T x)=>()=>x;"
                    +"shared void run(){"+body+"}";
                rejected(source,dep,true);
            }
            run("""
                import demo {T=Text}
                class Box<T>(shared T item){} T() hold<T>(T x)=>()=>x;
                shared void run(){variable String? raw=T.next();
                    if(exists saved=raw){value f=hold<String>(saved);value box=Box(saved);raw=null;print(f());print(box.item);}
                    if(exists saved=T.absent()){print(Box(saved).item);}else{print("absent");}
                    print(T.calls());}
                ""","first\nfirst\nabsent\n1\n",dep);
        }
    }

    @Test void allNonNullConsumptionBoundariesRejectUncheckedValuesBeforeEmission() throws Exception {
        var root = fixture();
        for (var body : List.of(
                "String s=T.absent();", "variable String s=\"x\"; s=T.absent();",
                "value x=T.absent(); String y=x;", "value x=T.absent(); value y=x; print(y);",
                "nonNull(T.absent());", "print(T.absent());", "print(\"``T.absent()``\");",
                "print(T.absent()+\"x\");", "print(T.absent()==\"x\");",
                "String? x=null; print(x);", "print(null);")) {
            rejected("import demo {T=Text} void nonNull(String s){} shared void run(){"+body+"}", root, true);
        }
        for (var function : List.of("String bad()=>T.absent();", "String bad(){return T.absent();}",
                "String bad(){value s=T.absent();return s;}")) {
            rejected("import demo {T=Text} "+function+" shared void run(){}", root, true);
        }
        helper.assertNoStaging();
    }
    void rejected(String source, Path root, boolean fence) throws Exception {
        var destination = temp.resolve("rejected"+helper.sequence++);
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("nullable.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), destination,
                        root == null ? JavaDependencyInputs.empty() : new JavaDependencyInputs(List.of(root))),
                app -> { throw new AssertionError("Rejected source reached emission: "+source); }, stage -> {});
        assertFalse(result.successful(), source); assertFalse(Files.exists(destination));
        assertNull(result.mainClass()); assertTrue(result.artifacts().isEmpty());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.line()>0 && d.column()>0), result.diagnostics().toString());
        if (fence) assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin()==Diagnostic.Origin.UNSUPPORTED
                && (d.message().contains("nullable storage or exists narrowing") || d.message().contains("Unchecked nullable capture"))), result.diagnostics().toString());
    }
    @Test void neighboringSyntaxAndTypesRemainExcluded() throws Exception {
        for (var body : List.of("Integer? i=1;", "Boolean? b=true;", "Null n=null;", "Nothing n= nothing;",
                "value n=null;", "String|Null s=null;", "String? s=null; if(!exists s){}",
                "String? s=null; if(exists s,true){}", "String? s=null; assert(exists s);",
                "String? s=null; if(is String s){}",
                "String? s=\"x\"; if(exists Object broader=s){print(broader);}",
                "for(i in 1..3){}else{}", "for(Object i in 1..3){}", "if(exists n=null){}")) {
            rejected("shared void run(){"+body+"}", null, false);
        }
        // Shorthand mutation narrowing is a real frontend restriction.
        rejected("shared void run(){variable String? s=\"x\"; if(exists s){print(s);}}", null, false);
    }
    @Test void returnedTextFidelityAndNullMutableTransport() throws Exception {
        var root = fixture();
        run("""
            import demo {T=Text}
            String? forward(String? s)=>s;
            shared void run(){
                variable String? s=null; s=T.echo("a\\\\b\\{#0000}\\t\\r\\n😀é");
                if(exists captured=s){s=null; T.write(captured);}
                s=T.absent(); T.write(s); s=forward("end");
                if(exists last=s){print(last);}
            }
            """, "[a\\b\u0000\t\n😀é]\nABSENT\nend\n", root);
    }
    @Test void javaBodiesOwnNullArgumentsAndAbruptCompletion() throws Exception {
        var root = fixture();
        var result = helper.compile("import demo {T=Text} shared void run(){T.pair(T.fail(),T.later()); print(\"AFTER\");}", root);
        var execution = helper.tool("java", "-cp", helper.classes(result)+File.pathSeparator+root, result.mainClass());
        assertNotEquals(0, execution.exit()); assertTrue(execution.output().contains("IllegalStateException: TEXT FAILURE"));
        assertFalse(execution.output().contains("LATER")); assertFalse(execution.output().contains("PAIR")); assertFalse(execution.output().contains("AFTER"));
        helper.javac(root, "demo.Bomb", "package demo; public final class Bomb {static {if(true)throw new Error(\"TEXT INIT\");} public static String read(){return null;}}");
        var bomb = helper.compile("import demo {Bomb} shared void run(){Bomb.read();}", root);
        var failure = helper.tool("java", "-cp", helper.classes(bomb)+File.pathSeparator+root, bomb.mainClass());
        assertNotEquals(0, failure.exit()); assertTrue(failure.output().contains("TEXT INIT"));
        var support = temp.resolve("runtime support");
        helper.javac(support, "hidden.Support", "package hidden; public final class Support {public static String text(){return \"linked\";}}");
        helper.javac(root, "demo.Linked", "package demo; public final class Linked {public static String read(){return hidden.Support.text();}}", support);
        var linked = helper.compile("import demo {Linked} shared void run(){if(exists s=Linked.read()){print(s);}}", root);
        var missing = helper.tool("java", "-cp", helper.classes(linked)+File.pathSeparator+root, linked.mainClass());
        assertNotEquals(0, missing.exit()); assertTrue(missing.output().contains("NoClassDefFoundError: hidden/Support"));
        var found = helper.tool("java", "-cp", helper.classes(linked)+File.pathSeparator+root+File.pathSeparator+support, linked.mainClass());
        assertEquals(0, found.exit()); assertEquals("linked\n", found.output());
    }
    @Test void reversedPostGuardsNestedBindingsAndInvocationDiscard() throws Exception {
        var root = fixture();
        run("""
            import demo {T=Text}
            void discard()=>T.absent();
            String? absentGuard(){
                value raw=T.absent();
                if(exists raw){return raw;}
                T.write(raw); return raw;
            }
            String? optionalGuard(String? raw){
                if(exists raw){return raw;}
                T.write(raw); return raw;
            }
            shared void run(){
                discard(); T.write(absentGuard()); T.write(optionalGuard(null));
                String? outside="outer";
                if(exists text=outside){
                    if(exists nested=T.echo("inner")){print(nested);}
                    print(text);
                }
                variable value raw=T.absent(); raw=T.echo("mutable");
                if(exists saved=raw){raw=T.absent();print(saved);}
            }
            """, "ABSENT\nABSENT\nABSENT\nABSENT\ninner\nouter\nmutable\n", root);
    }
}
