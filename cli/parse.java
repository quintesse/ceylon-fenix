import org.eclipse.ceylon.fenix.cli.ParseCommand;

class parse {
    public static void main(String[] args) {
        System.exit(ParseCommand.run(args, System.out, System.err));
    }
}
