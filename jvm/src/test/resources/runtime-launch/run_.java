package runtimeprobe;

// Hand-written legacy-style output, without the .src printer's leading dots.
public final class run_ {
    private run_() {}

    public static void run() {
        ceylon.language.print_.print(ceylon.language.String.instance("Hello, world!"));
        if (!ceylon.language.process_.get_().getArguments().getEmpty()) {
            ceylon.language.print_.print(ceylon.language.process_.get_().getArguments().getFirst());
        }
    }

    public static void main(java.lang.String[] args) {
        org.eclipse.ceylon.compiler.java.Util.storeArgs(args);
        runtimeprobe.run_.run();
    }
}
