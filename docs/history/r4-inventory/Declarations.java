import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import com.sun.source.tree.ClassTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil;

/** Investigation only. Index source declarations without attribution or code generation. */
class Declarations {
    public static void main(String[] args) throws Exception {
        var javaSources = new ArrayList<JavaFileObject>();
        try (var snapshot = new ZipFile(Path.of(args[0]).toFile())) {
            for (var entry : snapshot.stream().toList()) {
                var path = entry.getName();
                var source = new String(snapshot.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
                if (path.endsWith(".ceylon")) {
                    var parsed = CeylonParserFacade.parse(path, source);
                    if (!parsed.successful()) throw new IllegalStateException(path + " " + parsed.diagnostics());
                    for (var decl : parsed.compilationUnit().getDeclarations()) {
                        var backend = TreeUtil.getNativeBackend(decl.getAnnotationList(), null);
                        var id = decl.getIdentifier();
                        System.out.println(path + "\t" + id.getToken().getLine() + "\t" + decl.getNodeType()
                                + "\t" + id.getText() + "\t" + backend);
                    }
                } else {
                    javaSources.add(new SimpleJavaFileObject(URI.create("mem:///" + path), JavaFileObject.Kind.SOURCE) {
                        @Override public CharSequence getCharContent(boolean ignoreEncodingErrors) { return source; }
                    });
                }
            }
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var fm = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(null, fm, diagnostics, List.of("-proc:none"), null, javaSources);
            var positions = Trees.instance(task).getSourcePositions();
            for (var unit : task.parse()) {
                var file = unit.getSourceFile().toUri().getPath().substring(1);
                new TreeScanner<Void,String>() {
                    @Override public Void visitClass(ClassTree node, String enclosing) {
                        var offset = positions.getStartPosition(unit, node);
                        var line = unit.getLineMap().getLineNumber(offset);
                        var name = node.getSimpleName().toString();
                        var owner = enclosing + "." + (name.isEmpty() ? "<anonymous@" + line + ">" : name);
                        System.out.println(file + "\t" + line + "\t" + node.getKind() + "\t" + owner + "\tJava");
                        return super.visitClass(node, owner);
                    }
                }.scan(unit, unit.getPackageName().toString());
            }
            for (var diag : diagnostics.getDiagnostics()) {
                if (diag.getKind() == Diagnostic.Kind.ERROR) throw new IllegalStateException(diag.toString());
            }
        }
    }
}
