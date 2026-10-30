import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.common.Backends;
import org.eclipse.ceylon.compiler.typechecker.analyzer.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;

public class Probe {
 static final List<Tree.CompilationUnit> roots=new ArrayList<>();
 static Module lang=new Module();
 static Map<String,Package> packages=new TreeMap<>();
 static Visitor checked(Visitor v) { return v.setExceptionHandler((e,n)->{throw new IllegalStateException(n.getUnit().getFilename()+":"+n.getLocation()+" "+n.getNodeType(),e);}); }
 static Tree.CompilationUnit add(String name,String text,Package pkg) {
  var parsed=CeylonParserFacade.parse(name,text);
  if(!parsed.successful())throw new IllegalStateException("Parse "+name+" "+parsed.diagnostics());
  Unit u=new Unit();u.setFilename(Path.of(name).getFileName().toString());u.setFullPath(name);u.setRelativePath(name);u.setPackage(pkg);u.setSupportedBackends(Backends.ANY);pkg.addUnit(u);
  var tree=parsed.compilationUnit();tree.setUnit(u);roots.add(tree);return tree;
 }
 static Package pkg(Module m,String name) {
  var p=new Package();p.setName(name.isEmpty()?List.of():List.of(name.split("\\.")));p.setModule(m);p.setShared(true);m.getPackages().add(p);return p;
 }
 static long report(String stage,List<Tree.CompilationUnit> units) {
  List<String> errors=new ArrayList<>();
  for(var r:units)r.visit(checked(new Visitor(){public void visitAny(Node n){for(var e:n.getErrors())if(!e.isWarning())errors.add(n.getUnit().getFilename()+":"+n.getLocation()+" "+e.getMessage());super.visitAny(n);}}));
  System.out.println(stage+" errors="+errors.size());errors.stream().limit(8).forEach(System.out::println);return errors.size();
 }
 static void phase(String name,List<Tree.CompilationUnit> units,java.util.function.Function<Tree.CompilationUnit,Visitor> f) {
  for(var r:units) r.visit(checked(f.apply(r)));
  report(name,units);
 }
 static void analyze(List<Tree.CompilationUnit> batch, String label) {
  phase(label+" validation",batch,r->new Validator());
  phase(label+" literals",batch,r->new LiteralVisitor());
  phase(label+" declarations",batch,r->new DeclarationVisitor(r.getUnit()) {protected boolean shouldIgnoreOverload(Declaration a,Declaration b){return false;} protected boolean isAllowedToChangeModel(Declaration d){return true;}});
  phase(label+" locals",batch,r->new LocalDeclarationVisitor());
  for(var r:batch) {r.visit(checked(new ImportVisitor(null)));r.visit(checked(new DefaultTypeArgVisitor()));r.visit(checked(new SupertypeVisitor(false)));r.visit(checked(new TypeVisitor(null)));}
  report(label+" types",batch);
  for(var r:batch) {Type.resetDepth(0);r.visit(checked(new AliasVisitor()));r.visit(checked(new SupertypeVisitor(true)));r.visit(checked(new InheritanceVisitor()));r.visit(checked(new RefinementVisitor()));}
  report(label+" refinement",batch);
  for(var r:batch) {Type.resetDepth(-100);r.visit(checked(new ExpressionVisitor(null)));r.visit(checked(new VisibilityVisitor()));r.visit(checked(new AnnotationVisitor()));r.visit(checked(new TypeArgumentVisitor()));}
  report(label+" expressions",batch);
  for(var r:batch) {r.visit(checked(new TypeHierarchyVisitor()));r.visit(checked(new ControlFlowVisitor()));for(var d:r.getUnit().getDeclarations())if(d.getName()!=null||d instanceof Constructor){r.visit(checked(new SpecificationVisitor(d)));if(d instanceof TypeDeclaration td)r.visit(checked(new SelfReferenceVisitor(td)));}}
  report(label+" flow",batch);
 }
 public static void main(String[] args)throws Exception {
  TypeCache.setEnabled(false);
  lang.setName(List.of("ceylon","language"));lang.setVersion("1.3.4-SNAPSHOT");lang.setLanguageModule(lang);lang.setAvailable(true);
  Path source=Path.of(Objects.requireNonNull(System.getProperty("probe.languageSource"), "Explicit language source root required"));
  try(var walk=Files.walk(source)){
   for(var p:walk.filter(p->p.toString().endsWith(".ceylon")).sorted(Comparator.comparing(p->source.relativize(p).toString().replace('\\','/'))).toList()){
    if(p.getFileName().toString().equals("module.ceylon")||p.getFileName().toString().equals("package.ceylon"))continue;
    String packageName=source.relativize(p.getParent()).toString().replace('\\','.').replace('/','.');
    if(Arrays.stream(System.getProperty("probe.exclude", "__none__").split(",")).anyMatch(n->packageName.equals("ceylon.language."+n)||packageName.startsWith("ceylon.language."+n+".")))continue;
    add(p.toString(),Files.readString(p),packages.computeIfAbsent(packageName,n->pkg(lang,n)));
   }
  }
  System.out.println("Language files="+roots.size());
  var language=List.copyOf(roots);
  analyze(language,"bootstrap");
  if(report("bootstrap final",language)>0)throw new IllegalStateException("Bootstrap errors");
  var app=new Module();app.setName(List.of("default"));app.setVersion("unversioned");app.setLanguageModule(lang);app.setAvailable(true);app.addImport(new ModuleImport(null,lang,false,false));
  var appPkg=pkg(app,"");
  add("good.ceylon","shared Integer twice(Integer x) => x + x; shared String greet(String name) => \"Hello \\{name}\"; shared void run() { Integer n = twice(2); print(greet(\"Ada\")); }",appPkg);
  add("bad.ceylon","shared void bad() { Integer n = \"wrong\"; missing(); }",appPkg);
   add("use.ceylon","import helper { answer } shared Integer result() => answer(); shared Integer? maybe(Boolean flag) => flag then 1 else null; shared String describe(Integer? n) { if (exists n) { return n.string; } return \"none\"; } shared [Integer,String] pair() => [1,\"one\"]; shared class Box<T>(shared T item) {} shared Box<String> box() => Box(\"s\");",appPkg);
   add("answer.ceylon","shared Integer answer() => 42;",pkg(app,"helper"));
   add("flow.ceylon","shared Integer absentReturn(Boolean flag) { if (flag) { return 1; } } shared void unassigned() { Integer n; print(n); }",appPkg);
   var userBatch=roots.subList(language.size(),roots.size());
   if(Boolean.getBoolean("probe.reverse"))Collections.reverse(userBatch);
   analyze(userBatch,"app");
   for(var r:roots.subList(language.size(),roots.size())) {
    long expected=Set.of("bad.ceylon","flow.ceylon").contains(r.getUnit().getFilename())?2:0;
    if(report("final "+r.getUnit().getFilename(),List.of(r))!=expected)throw new AssertionError("Unexpected diagnostic count: "+r.getUnit().getFilename());
   }
   var checkUnit=appsUnit(appPkg);
   if(!checkUnit.getIntegerType().isSubtypeOf(checkUnit.getObjectType()))throw new AssertionError("Integer/Object inheritance");
   if(checkUnit.getStringType().isSubtypeOf(checkUnit.getIntegerType()))throw new AssertionError("String/Integer distinctness");
   if(!checkUnit.getNothingType().isSubtypeOf(checkUnit.getStringType()))throw new AssertionError("Nothing bottom type");
   System.out.println("PROBE PASS: validated bootstrap, typed source batch, negative diagnostics, builtin subtype checks");
 }
 static Unit appsUnit(Package p) {return p.getUnits().iterator().next();}
}
