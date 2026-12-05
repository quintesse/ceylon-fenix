package org.eclipse.ceylon.fenix.jvm;

import com.sun.jdi.Bootstrap;
import com.sun.jdi.LongValue;
import com.sun.jdi.event.BreakpointEvent;
import com.sun.jdi.event.ClassPrepareEvent;
import com.sun.jdi.event.VMDeathEvent;
import com.sun.jdi.event.VMDisconnectEvent;
import java.lang.classfile.*;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.javatree.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.eclipse.ceylon.fenix.javatree.Flags.*;
import static org.eclipse.ceylon.fenix.javatree.List.nil;
import static org.eclipse.ceylon.fenix.javatree.List.of;

class CeylonDebugInfoTest {
    @TempDir Path temp;

    @Test void nativeClassesRetainTheirJavaDebugLocations() throws Exception {
        var source = temp.resolve("Native.java");
        Files.writeString(source, """
                package mixed;
                public class Native {
                    public static Runnable action() { return new Runnable() { public void run() {} }; }
                }
                """);
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-g", "-d", temp.toString(), source.toString()));
        for (String name : List.of("Native", "Native$1")) {
            byte[] bytes = Files.readAllBytes(temp.resolve("mixed/" + name + ".class"));
            assertArrayEquals(bytes, CeylonDebugInfo.rewrite(bytes, Map.of(), Set.of("mixed/Native.java")));
            assertThrows(IllegalStateException.class, () -> CeylonDebugInfo.rewrite(bytes, Map.of()));
        }
    }

    @ParameterizedTest(name = "debug metadata from library JAR: {0}")
    @ValueSource(booleans = {false, true})
    void ceylonLocalsAndOnlyPlumbingAreVisibleAsExpected(boolean library) throws Exception {
        Path output = compile(library);
        var models = new ArrayList<ClassModel>();
        if (library) {
            try (var jar = new JarFile(output.toFile())) {
                for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList())
                    try (var input = jar.getInputStream(entry)) { models.add(ClassFile.of().parse(input.readAllBytes())); }
            }
        } else {
            try (var files = Files.walk(output.resolve("classes"))) {
                for (var file : files.filter(p -> p.toString().endsWith(".class")).toList())
                    models.add(ClassFile.of().parse(Files.readAllBytes(file)));
            }
        }
        assertLocals(method(models, "debug/calculate_", "calculate"), Set.of("input", "offset", "result"));
        assertLocals(method(models, "debug/Worker", "apply"), Set.of("this", "factor", "scaled"));
        var helperKinds = new HashSet<String>();
        for (var model : models) {
            assertEquals("Debug.ceylon", model.findAttribute(Attributes.sourceFile()).orElseThrow().sourceFile().stringValue());
            for (var method : model.methods()) {
                String name = method.methodName().stringValue();
                boolean helper = name.startsWith("$fenix$let$") || name.startsWith("$fenix$rethrow$");
                // Layout is inspected specifically to guard the debugger's helper
                // classification; ordinary declarations and ABI entry points stay visible.
                assertEquals(helper, method.flags().has(AccessFlag.SYNTHETIC), model.thisClass().asInternalName() + "." + name);
                if (helper) {
                    assertTrue(method.flags().has(AccessFlag.PRIVATE), name);
                    helperKinds.add(name.startsWith("$fenix$let$") ? "let" : "rethrow");
                    System.out.println("ACC_SYNTHETIC: " + model.thisClass().asInternalName() + "." + name);
                }
            }
        }
        assertEquals(Set.of("let", "rethrow"), helperKinds);
        try (var loader = RuntimeTestInputs.loader(library ? output : output.resolve("classes"))) {
            assertEquals(12L, loader.loadClass("debug.calculate_").getMethod("calculate", long.class).invoke(null, 5L));
            var worker = loader.loadClass("debug.Worker");
            assertEquals(10L, worker.getMethod("apply", long.class).invoke(worker.getConstructor().newInstance(), 7L));
        }
    }

    @Test
    void jdiStopsAtCeylonLineAndReadsLocalsByName() throws Exception {
        Path output = compile(false);
        var connector = Bootstrap.virtualMachineManager().defaultConnector();
        var arguments = connector.defaultArguments();
        arguments.get("main").setValue("debug.run_");
        arguments.get("options").setValue("-cp \"" + RuntimeTestInputs.classPath(output.resolve("classes").toString()) + "\"");
        var vm = connector.launch(arguments);
        var process = vm.process();
        try {
            var prepare = vm.eventRequestManager().createClassPrepareRequest();
            prepare.addClassFilter("debug.calculate_");
            prepare.enable();
            vm.resume();
            boolean stopped = false;
            boolean exited = false;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            while (!exited && System.nanoTime() < deadline) {
                var events = vm.eventQueue().remove(1000);
                if (events == null) continue;
                for (var event : events) {
                    if (event instanceof ClassPrepareEvent loaded) {
                        var locations = loaded.referenceType().locationsOfLine(4);
                        assertFalse(locations.isEmpty(), "No breakpoint location for Debug.ceylon:4");
                        vm.eventRequestManager().createBreakpointRequest(locations.getFirst()).enable();
                    } else if (event instanceof BreakpointEvent breakpoint) {
                        assertFalse(stopped, "Unexpected second breakpoint");
                        assertEquals("Debug.ceylon", breakpoint.location().sourceName());
                        assertEquals(4, breakpoint.location().lineNumber());
                        assertFalse(breakpoint.location().method().isSynthetic());
                        var frame = breakpoint.thread().frame(0);
                        for (var expected : Map.of("input", 5L, "offset", 6L, "result", 12L).entrySet()) {
                            var variable = frame.visibleVariableByName(expected.getKey());
                            assertNotNull(variable, expected.getKey());
                            assertEquals(expected.getValue().longValue(), ((LongValue) frame.getValue(variable)).value());
                        }
                        System.out.println("JDI Debug.ceylon:4: input=5, offset=6, result=12");
                        stopped = true;
                    } else if (event instanceof VMDeathEvent || event instanceof VMDisconnectEvent) exited = true;
                }
                if (!exited) events.resume();
            }
            assertTrue(stopped, "Debugger did not reach the Ceylon breakpoint");
            assertTrue(exited, "Debuggee did not exit");
            assertTrue(process.waitFor(10, TimeUnit.SECONDS));
            assertEquals(0, process.exitValue(), () -> process.errorReader().lines().reduce("", (a, b) -> a + b));
            assertEquals("12\n10\n6\n", new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n"));
        } finally {
            if (process.isAlive()) {
                try { vm.exit(1); } finally { process.destroyForcibly(); }
            }
        }
    }

    @Test
    void helperTagDoesNotLeakToSameNamedMethodInNestedOwner() throws Exception {
        var make = new TreeMaker();
        var names = new Names();
        var helperName = names.fromString("$fenix$let$0");
        var helper = make.MethodDef(make.Modifiers(PRIVATE
                        | STATIC | SYNTHETIC),
                helperName, make.TypeIdent(TypeTag.INT),
                nil(), nil(),
                nil(), make.Block(0,
                        of(make.Return(make.Literal(7)))), null);
        var ordinary = TreeCopier.copy(helper);
        ordinary.mods.flags &= ~SYNTHETIC;
        var nested = make.ClassDef(make.Modifiers(STATIC), names.fromString("Nested"),
                nil(), null, nil(),
                of(ordinary));
        var owner = make.ClassDef(make.Modifiers(0), names.fromString("Sidecar"),
                nil(), null, nil(),
                of(helper, nested));
        var printed = new JavaPrinter().print(owner,
                Position.makeLineMap(new char[0], 0, false));
        Path java = temp.resolve("Sidecar.java");
        Files.writeString(java, printed.source());
        Path classes = Files.createDirectory(temp.resolve("classes"));
        var diagnostics = new javax.tools.DiagnosticCollector<javax.tools.JavaFileObject>();
        assertTrue(IsolatedJavac.compile(List.of(java), classes, List.of(), diagnostics, new java.io.StringWriter(), manager -> manager),
                diagnostics.getDiagnostics()::toString);
        CeylonDebugInfo.rewrite(classes, Map.of("Sidecar.java",
                new CeylonDebugInfo.Source("Sidecar.ceylon", printed.lines(), printed.syntheticMethods())));
        for (String binary : List.of("Sidecar", "Sidecar$Nested")) {
            var model = ClassFile.of().parse(Files.readAllBytes(classes.resolve(binary + ".class")));
            var method = model.methods().stream().filter(m -> m.methodName().equalsString(helperName.toString())).findFirst().orElseThrow();
            assertEquals(binary.equals("Sidecar"), method.flags().has(AccessFlag.SYNTHETIC), binary);
        }
    }

    private Path compile(boolean library) throws Exception {
        String text;
        try (var input = getClass().getResourceAsStream("/debug-info/Debug.ceylon")) {
            text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        var sources = List.of(new SourceUnit("src/debug/Debug.ceylon", "debug", text));
        Path output = temp.resolve(library ? "library.jar" : "application");
        var result = library
                ? CeylonJvmCompiler.compileLibrary(sources, RuntimeTestInputs.libraryOptions(output))
                : CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(new EntryPoint("debug", "run"), output));
        assertTrue(result.successful(), result.diagnostics()::toString);
        return output;
    }

    private static MethodModel method(List<ClassModel> models, String owner, String name) {
        return models.stream().filter(model -> model.thisClass().asInternalName().equals(owner))
                .flatMap(model -> model.methods().stream()).filter(method -> method.methodName().equalsString(name)).findFirst().orElseThrow();
    }

    private static void assertLocals(MethodModel method, Set<String> expected) {
        var locals = method.code().orElseThrow().findAttribute(Attributes.localVariableTable()).orElseThrow().localVariables();
        var names = new TreeSet<String>();
        for (var local : locals) {
            if (local.length() > 0) names.add(local.name().stringValue());
        }
        assertTrue(names.containsAll(expected), names::toString);
        System.out.println("LocalVariableTable " + method.methodName().stringValue() + ": " + names);
    }
}
