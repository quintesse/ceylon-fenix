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
        String entry=args[0], pkg=entry.contains(".")?entry.substring(0,entry.lastIndexOf('.')+1):"";
        String name=entry.substring(entry.lastIndexOf('.')+1);
        try { Class.forName(entry+"_").getMethod(name).invoke(null); }
        catch(java.lang.reflect.InvocationTargetException failure) { throw failure.getCause(); }
        finally {
            try { Class.forName(pkg.isEmpty()?"results_":"check.results_").getMethod("results").invoke(null); }
            catch(ReflectiveOperationException ignored) { }
        }
    }
}
