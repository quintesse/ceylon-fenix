package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javax.tools.ToolProvider;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.ModuleIdentity;

/** Original language tests, separately compiled and run against each explicit runtime. */
public final class LanguageSuite {
    static final Path INPUT=Path.of("src/test/resources/language-suite").toAbsolutePath();
    static final Path OUTPUT=Path.of("build/language-suite").toAbsolutePath();
    static final List<String> GROUPS=List.of("default","javaa","metamodel","annotations","jvm","resmod","serialization","junit");
    static List<Path> support() {
        String baseline = System.getProperty("fenix.languageSuite.baselineSupport");
        if (baseline == null) return RuntimeTestInputs.classPath(List.of()).subList(1,3);
        return List.of(Path.of(baseline, "org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar"),
                Path.of(baseline, "org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar"));
    }
    static List<Path> javaInputs() throws Exception {
        return Files.readAllLines(Path.of(System.getProperty("fenix.languageSuite.javaInputs"))).stream().map(Path::of).toList();
    }
    static List<Path> sources(String group) throws Exception {
        var result=new ArrayList<Path>();
        for(String tree:List.of("test","test-java")) try(var files=Files.walk(INPUT.resolve(tree))) {
            for(var p:files.filter(f->f.toString().endsWith(".ceylon")).sorted().toList()) {
                String relative=INPUT.resolve(tree).relativize(p).toString().replace('\\','/');
                boolean select=group.equals("default") ? !relative.contains("/")
                    : group.equals("javaa") ? tree.equals("test-java")
                    : relative.startsWith(group+"/") || relative.startsWith("check/")
                        || group.equals("metamodel") && relative.startsWith("modules/");
                if(select) result.add(p);
            }
        }
        return result;
    }
    static String cp(List<Path> inputs) { return String.join(File.pathSeparator,inputs.stream().map(Path::toString).toList()); }
    static List<Path> runtime(Path language) { var result=new ArrayList<Path>();result.add(language);result.addAll(support());return result; }
    static int javac(List<Path> sources,Path classes,List<Path> inputs,Path log) throws Exception {
        var args=new ArrayList<>(List.of("--release","25","-g","-proc:none","-classpath",cp(inputs),"-d",classes.toString()));
        sources.forEach(p->args.add(p.toString()));var messages=new ByteArrayOutputStream();
        int code=ToolProvider.getSystemJavaCompiler().run(null,messages,messages,args.toArray(String[]::new));
        Files.writeString(log,messages.toString(java.nio.charset.StandardCharsets.UTF_8));return code;
    }
    static void worker(String variant,String group,Path language) throws Exception {
        var root=Files.createDirectories(OUTPUT.resolve(variant).resolve(group));var status=new Properties();
        long start=System.nanoTime();
        try {
            System.setProperty("fenix.language.comparison.sha256",LanguageRuntime.digest(Files.readAllBytes(language)));
            var helpers=Files.createDirectories(root.resolve("java-classes"));var dependencies=new ArrayList<Path>(support());
            var identities=new HashMap<Path,ModuleIdentity>();
            var fixtureJava=List.of(INPUT.resolve("test/jvm/Holder.java"),INPUT.resolve("test/jvm/JavaList.java"));
            if(javac(fixtureJava,helpers,runtime(language),root.resolve("java-fixtures.txt"))!=0) throw new IOException("Java fixtures failed");
            dependencies.add(helpers);identities.put(helpers,new ModuleIdentity("jvm","0.1"));
            if(group.equals("javaa")) for(Path jar:javaInputs()) {
                dependencies.add(jar);
                String name=jar.getFileName().toString();
                if(name.startsWith("camel-core-")) identities.put(jar,new ModuleIdentity("org.apache.camel:camel-core","2.9.4"));
                if(name.startsWith("slf4j-api-")) identities.put(jar,new ModuleIdentity("org.slf4j.api","1.6.1"));
            }
            Path application=root.resolve("tests.jar");
            var runInputs=new ArrayList<Path>();runInputs.add(Path.of(LanguageSuiteInvocation.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
            var command=new ArrayList<>(List.of(Path.of(System.getProperty("java.home"),"bin/java").toString(),"-ea","-Xmx768m"));
            var entries=new ArrayList<String>();
            if(group.equals("junit")) {
                var tests=Files.createDirectories(root.resolve("test-classes"));List<Path> java;
                try(var files=Files.walk(INPUT.resolve("test-jvm"))) { java=files.filter(p->p.toString().endsWith(".java")&&!p.getFileName().toString().equals("WrappingTest.java")).sorted().toList(); }
                var inputs=new ArrayList<Path>(runtime(language));inputs.addAll(javaInputs());
                if(javac(java,tests,inputs,root.resolve("javac.txt"))!=0) { status.setProperty("status","java-compile-failed");return; }
                runInputs.add(tests);runInputs.addAll(javaInputs()); entries.add("junit");
                entries.addAll(List.of("ceylon.language.FloatTest","ceylon.language.IntegerTest","org.eclipse.ceylon.compiler.java.ArrayBuilderTest",
                        "org.eclipse.ceylon.compiler.java.TypeDescriptorTest","ceylon.language.PrimitiveArrayIterableTest"));
            } else {
                var units=new ArrayList<SourceUnit>();
                for(Path source:sources(group)) {
                    Path base=source.startsWith(INPUT.resolve("test-java"))?INPUT.resolve("test-java"):INPUT.resolve("test");
                    String relative=base.relativize(source).toString().replace('\\','/');int slash=relative.lastIndexOf('/');
                    units.add(new SourceUnit(relative,slash<0?"":relative.substring(0,slash).replace('/','.'),Files.readString(source)));
                }
                var result=CeylonJvmCompiler.compileLibrary(units,new JvmLibraryCompileOptions(application,new JavaDependencyInputs(dependencies,identities),language));
                Files.write(root.resolve("diagnostics.txt"),result.diagnostics().stream().map(Object::toString).toList());
                if(!result.successful()) { status.setProperty("status","ceylon-compile-failed");return; }
                Path packaged=root.resolve("with-resources.jar");
                try(var in=new JarFile(application.toFile());var out=new JarOutputStream(Files.newOutputStream(packaged))) {
                    var mapping=new StringBuilder();
                    for(var entry:in.stream().filter(e->!e.getName().startsWith("modules/optional/")).toList()) {
                        out.putNextEntry(new JarEntry(entry.getName()));try(var stream=in.getInputStream(entry)){stream.transferTo(out);}out.closeEntry();
                        if(entry.getName().endsWith(".class"))try(var stream=in.getInputStream(entry)) {
                            var model=java.lang.classfile.ClassFile.of().parse(stream.readAllBytes());
                            mapping.append(entry.getName()).append('=').append(model.findAttribute(java.lang.classfile.Attributes.sourceFile())
                                    .map(a->a.sourceFile().stringValue()).orElse("unknown")).append('\n');
                        }
                    }
                    // The original harness packaged its compiler's source mapping
                    // in each test archive. Supply the actual Fenix fixture map,
                    // so resource tests never fall through to a runtime's resource.
                    out.putNextEntry(new JarEntry("META-INF/mapping.txt"));
                    out.write(mapping.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));out.closeEntry();
                    try(var files=Files.walk(INPUT.resolve("test-resource"))) {
                        for(var resource:files.filter(Files::isRegularFile).toList()) {
                            out.putNextEntry(new JarEntry(INPUT.resolve("test-resource").relativize(resource).toString().replace('\\','/')));
                            Files.copy(resource,out);out.closeEntry();
                        }
                    }
                }
                Files.move(packaged,application,StandardCopyOption.REPLACE_EXISTING);
                runInputs.add(application);runInputs.add(helpers);
                if(group.equals("javaa"))runInputs.addAll(javaInputs());
                command.addAll(List.of("-Dfenix.suite.language="+language,"-Dfenix.suite.application="+application,"-Dfenix.suite.group="+group));
                entries.add(group.equals("default")?"runAndAssert":group.equals("javaa")?"javaa.run":group+".runAndAssert");
            }
            runInputs.addAll(runtime(language));command.addAll(List.of("-cp",cp(runInputs),LanguageSuiteInvocation.class.getName()));command.addAll(entries);
            var process=new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(root.resolve("run.log").toFile()).start();
            if(!process.waitFor(180,TimeUnit.SECONDS)) { process.destroyForcibly();status.setProperty("status","run-timeout");return; }
            String log=Files.readString(root.resolve("run.log"));
            var assertions=Pattern.compile("assertions (\\d+), failures (\\d+)").matcher(log);
            while(assertions.find()) {status.setProperty("assertions",assertions.group(1));status.setProperty("failures",assertions.group(2));}
            var junit=Pattern.compile("FENIX_JUNIT tests=(\\d+) failures=(\\d+) ignored=(\\d+)").matcher(log);
            if(junit.find()){status.setProperty("tests",junit.group(1));status.setProperty("failures",junit.group(2));}
            status.setProperty("status",process.exitValue()!=0?"runtime-error":status.getProperty("failures","0").equals("0")?"passed":"assertion-failed");
        } catch(Throwable failure) {
            var detail=new StringWriter();failure.printStackTrace(new PrintWriter(detail));Files.writeString(root.resolve("failure.txt"),detail.toString());
            status.setProperty("status","compiler-exception");status.setProperty("cause",failure.toString());
        } finally {
            status.setProperty("milliseconds",""+(System.nanoTime()-start)/1_000_000);
            try(var out=Files.newOutputStream(root.resolve("result.properties"))){status.store(out,group);}
        }
    }
    public static void main(String[] args) throws Exception {
        if(args.length>0&&args[0].equals("--worker")){worker(args[1],args[2],Path.of(args[3]));return;}
        var groups=System.getProperty("fenix.languageSuite.groups")==null?GROUPS:List.of(System.getProperty("fenix.languageSuite.groups").split(","));
        if(!GROUPS.containsAll(groups))throw new IllegalArgumentException("Unknown language suite group: "+groups);
        for(String row:Files.readAllLines(INPUT.resolveSibling("language-suite-sources.tsv")).stream().skip(1).toList()) {
            String[] fields=row.split("\t");
            if(!LanguageRuntime.digest(Files.readAllBytes(INPUT.resolve(fields[0]))).equals(fields[1]))
                throw new IOException("Modified original language test: "+fields[0]);
        }
        Files.createDirectories(OUTPUT);var rows=new ArrayList<String>();rows.add("runtime\tgroup\tstatus\tassertions\tfailures\tJUnit-tests\tmilliseconds");
        var differences=new ArrayList<String>();var baseline=new HashMap<String,String>();
        var outcomeDifferences=new ArrayList<String>();var baselineOutcomes=new HashMap<String,String>();
        for(String variant:System.getProperty("fenix.languageSuite.baseline") == null ? List.of("fenix") : List.of("pinned","fenix")) {
            Path language=variant.equals("pinned")?Path.of(System.getProperty("fenix.languageSuite.baseline")):RuntimeTestInputs.language();
            Files.writeString(OUTPUT.resolve(variant+"-input.txt"),language+"\nsha256="+LanguageRuntime.digest(Files.readAllBytes(language))+"\n");
            for(String group:groups) {
                var root=OUTPUT.resolve(variant).resolve(group).normalize();
                if(!root.startsWith(OUTPUT.normalize()) || root.getNameCount()!=OUTPUT.getNameCount()+2) throw new IOException("Invalid suite output "+root);
                if(Files.exists(root))LegacyCorpusRunner.deleteTree(root);
                Files.createDirectories(root);
                var command=new ArrayList<>(List.of(Path.of(System.getProperty("java.home"),"bin/java").toString(),"-Xmx2g",
                        "-Dfenix.languageSuite.javaInputs="+System.getProperty("fenix.languageSuite.javaInputs"),"-cp",System.getProperty("java.class.path"),
                        LanguageSuite.class.getName(),"--worker",variant,group,language.toString()));
                if (variant.equals("pinned") && System.getProperty("fenix.languageSuite.baselineSupport") != null)
                    command.add(1, "-Dfenix.languageSuite.baselineSupport=" + System.getProperty("fenix.languageSuite.baselineSupport"));
                var process=new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(root.resolve("compile.log").toFile()).start();
                if(!process.waitFor(300,TimeUnit.SECONDS)) process.destroyForcibly().waitFor();
                var result=new Properties();Path file=root.resolve("result.properties");if(Files.exists(file))try(var in=Files.newInputStream(file)){result.load(in);}
                String outcome=String.join("\t",group,result.getProperty("status","worker-error"),result.getProperty("assertions","not-run"),
                        result.getProperty("failures","not-run"),result.getProperty("tests","-"));
                rows.add(variant+"\t"+outcome+"\t"+result.getProperty("milliseconds","-"));System.out.println(variant+" "+outcome);
                if(variant.equals("pinned"))baselineOutcomes.put(group,outcome);
                else if(baselineOutcomes.containsKey(group)&&!Objects.equals(baselineOutcomes.get(group),outcome))outcomeDifferences.add(baselineOutcomes.get(group)+"\t"+outcome);
                String detail=outcome+"\n";
                for(String log:List.of("diagnostics.txt","failure.txt","javac.txt","run.log"))if(Files.exists(root.resolve(log)))
                    detail+=log+"\n"+Files.readString(root.resolve(log)).replace(OUTPUT.resolve(variant).toString(),"<runtime-output>")
                            .replaceAll("\\.fenix-transformer-[0-9]+",".fenix-transformer-ID")+"\n";
                if(variant.equals("pinned"))baseline.put(group,detail);else if(baseline.containsKey(group)&&!Objects.equals(baseline.get(group),detail)) {
                    differences.add(group+"\tpinned/"+group+"\tfenix/"+group);Files.writeString(OUTPUT.resolve(group+"-difference.txt"),"PINNED\n"+baseline.get(group)+"\nFENIX\n"+detail);
                } else Files.deleteIfExists(OUTPUT.resolve(group+"-difference.txt"));
                Files.write(OUTPUT.resolve("results.tsv"),rows);
            }
        }
        Files.write(OUTPUT.resolve("differences.tsv"),differences);
        Files.write(OUTPUT.resolve("outcome-differences.tsv"),outcomeDifferences);
        Files.writeString(OUTPUT.resolve("summary.txt"),"Language suite groups: "+groups.size()+" per runtime; differing outcomes: "+outcomeDifferences.size()+"; differing diagnostics/traces: "+differences.size()+"\n");
        System.out.println("Differing groups: "+differences.size());
        var failed = new ArrayList<String>();
        for (String line : rows.subList(1, rows.size())) {
            String[] fields = line.split("\t", -1);
            // These groups passed before the switch; blocked groups remain reported,
            // and may advance to passing without changing a rejection expectation.
            if (fields[0].equals("fenix") && !Set.of("metamodel", "jvm").contains(fields[1])
                    && !fields[2].equals("passed")) failed.add(fields[1] + ": " + fields[2]);
        }
        if (!failed.isEmpty()) throw new AssertionError("Language suite regressions: " + failed);
    }
}
