import org.eclipse.ceylon.fenix.cli.TypecheckCommand;

class typecheck {
    public static void main(String[] args) {
        System.exit(TypecheckCommand.run(args, System.out, System.err));
    }
}
