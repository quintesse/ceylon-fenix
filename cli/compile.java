import org.eclipse.ceylon.fenix.cli.CompileCommand;
class compile {
    public static void main(String[] args) {
        System.exit(CompileCommand.run(args, System.out, System.err));
    }
}
