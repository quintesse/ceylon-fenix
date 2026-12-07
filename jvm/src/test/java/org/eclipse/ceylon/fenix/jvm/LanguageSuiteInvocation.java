package org.eclipse.ceylon.fenix.jvm;

/** Runs copied tests with only the selected runtime, its support JARs and fixtures. */
public final class LanguageSuiteInvocation {
    public static void main(String[] args) throws Throwable {
        if (args[0].equals("junit")) {
            var core = Class.forName("org.junit.runner.JUnitCore");
            var classes = new Class<?>[args.length-1];
            for (int i=1;i<args.length;i++) classes[i-1]=Class.forName(args[i]);
            var result = core.getMethod("runClasses",Class[].class).invoke(null,(Object)classes);
            var type=result.getClass();
            System.out.println("FENIX_JUNIT tests="+type.getMethod("getRunCount").invoke(result)
                    +" failures="+type.getMethod("getFailureCount").invoke(result)+" ignored="+type.getMethod("getIgnoreCount").invoke(result));
            for (Object failure:(java.util.List<?>)type.getMethod("getFailures").invoke(result)) {
                var f=failure.getClass();
                System.out.println("FENIX_FAILURE "+f.getMethod("getDescription").invoke(failure)+": "+f.getMethod("getException").invoke(failure));
            }
            return;
        }
        if (Boolean.getBoolean("fenix.suite.pinned")) registerPinnedModules();
        String entry=args[0], pkg=entry.contains(".")?entry.substring(0,entry.lastIndexOf('.')+1):"";
        String name=entry.substring(entry.lastIndexOf('.')+1);
        try { Class.forName(entry+"_").getMethod(name).invoke(null); }
        catch(java.lang.reflect.InvocationTargetException failure) { throw failure.getCause(); }
        finally {
            try { Class.forName(pkg.isEmpty()?"results_":"check.results_").getMethod("results").invoke(null); }
            catch(ReflectiveOperationException ignored) { }
        }
    }
    private static void registerPinnedModules() throws Exception {
        var artifact=Class.forName("org.eclipse.ceylon.model.cmr.ArtifactResult");
        var metamodel=Class.forName("org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel");
        var load=metamodel.getMethod("loadModule",String.class,String.class,artifact,ClassLoader.class);
        var modules=new java.util.LinkedHashMap<String,java.io.File>();
        modules.put("org.eclipse.ceylon.common/1.3.4-SNAPSHOT",new java.io.File(Class.forName("org.eclipse.ceylon.common.Backend").getProtectionDomain().getCodeSource().getLocation().toURI()));
        modules.put("org.eclipse.ceylon.model/1.3.4-SNAPSHOT",new java.io.File(Class.forName("org.eclipse.ceylon.model.typechecker.model.Type").getProtectionDomain().getCodeSource().getLocation().toURI()));
        modules.put("ceylon.language/1.3.4-SNAPSHOT",new java.io.File(System.getProperty("fenix.suite.language")));
        String group=System.getProperty("fenix.suite.group");var application=new java.io.File(System.getProperty("fenix.suite.application"));
        if(!group.equals("default")&&!group.equals("javaa"))modules.put("check/0.1",application);
        if(group.equals("metamodel")){modules.put("modules.imported/1",application);modules.put("modules.required/1",application);}
        if(group.equals("javaa")) {
            modules.put("org.apache.camel:camel-core/2.9.4",new java.io.File(Class.forName("org.apache.camel.CamelContext").getProtectionDomain().getCodeSource().getLocation().toURI()));
            modules.put("org.slf4j.api/1.6.1",new java.io.File(Class.forName("org.slf4j.Logger").getProtectionDomain().getCodeSource().getLocation().toURI()));
        }
        modules.put(group.equals("default")?"default/unversioned":group+"/"+(group.equals("javaa")?"1":"0.1"),application);
        for(var entry:modules.entrySet()) {
            var pair=entry.getKey().split("/");
            Object value=java.lang.reflect.Proxy.newProxyInstance(artifact.getClassLoader(),new Class<?>[]{artifact},(proxy,method,args)->switch(method.getName()) {
                case "name" -> pair[0];case "version" -> pair[1];case "artifact" -> entry.getValue();
                case "dependencies","getExclusions" -> java.util.List.of();case "optional","exported" -> false;
                case "type","moduleScope","visibilityType" -> method.getReturnType().getEnumConstants()[0];
                case "repositoryDisplayString","toString" -> "explicit local language-suite input "+entry.getKey();
                case "hashCode" -> System.identityHashCode(proxy);case "equals" -> proxy==args[0];default -> null;
            });
            load.invoke(null,pair[0],pair[1],value,LanguageSuiteInvocation.class.getClassLoader());
        }
    }
}
