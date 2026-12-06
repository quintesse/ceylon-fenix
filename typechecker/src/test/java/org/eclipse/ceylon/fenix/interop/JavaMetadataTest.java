package org.eclipse.ceylon.fenix.interop;

import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class JavaMetadataTest {
    @TempDir(factory = JavaInputsTest.WorkspaceTemp.class) Path temp;
    void reject(Path root, String expected) {
        var error = assertThrows(DependencyInputException.class,
                () -> PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(root)), List.of()));
        assertTrue(error.getMessage().contains(expected), error.toString());
    }
    @Test void rawMetadataIsIndexedWithoutLoadingAnnotationClasses() throws Exception {
        int index = 0;
        for (var namespace : List.of("org.eclipse.ceylon.compiler.java.metadata", "com.redhat.ceylon.compiler.java.metadata")) {
            for (var retention : List.of("RUNTIME", "CLASS")) {
                var annotations = temp.resolve("annotations" + index);
                JavaInputsTest.compile(annotations, namespace + ".TypeInfo", "package " + namespace + "; import java.lang.annotation.*; @Retention(RetentionPolicy." + retention + ") @Target({ElementType.TYPE,ElementType.METHOD,ElementType.FIELD,ElementType.PARAMETER,ElementType.TYPE_USE,ElementType.PACKAGE}) public @interface TypeInfo {} ");
                for (var body : List.of("@MARK public final class Owner {}", "public final class Owner { @MARK private long field; }",
                        "public final class Owner { @MARK public static long value(){return 1;} }",
                        "public final class Owner { public static long value(@MARK long n){return n;} }",
                        "public final class Owner { private java.util.List<@MARK String> field; }",
                        "public final class Owner { private void helper(){ @MARK String text=\"\"; } }")) {
                    var root = temp.resolve("metadata" + index++);
                    JavaInputsTest.compile(root, "demo.Owner", "package demo; " + body.replace("MARK", namespace + ".TypeInfo"), annotations);
                    assertTrue(PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(root)), List.of())
                            .entries.containsKey("demo.Owner"));
                }
                var root = temp.resolve("package" + index++); Files.createDirectories(root);
                var descriptor = java.lang.classfile.ClassFile.of().build(java.lang.constant.ClassDesc.of("demo.package-info"), b -> b.with(
                        java.lang.classfile.attribute.RuntimeInvisibleAnnotationsAttribute.of(java.lang.classfile.Annotation.of(java.lang.constant.ClassDesc.of(namespace + ".TypeInfo")))));
                Files.createDirectories(root.resolve("demo")); Files.write(root.resolve("demo/package-info.class"), descriptor);
                assertTrue(PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(root)), List.of())
                        .entries.containsKey("demo.package-info"));
            }
        }
    }
    @Test void malformedVersionNameModuleAndVersionedLayouts() throws Exception {
        var root = temp.resolve("classes"); JavaInputsTest.compile(root, "demo.Owner", "package demo; public final class Owner {}");
        var file = root.resolve("demo/Owner.class"); var original = Files.readAllBytes(file);
        for (int[] version : List.of(new int[]{69,65535}, new int[]{70,0}, new int[]{44,0}, new int[]{69,1})) {
            var bytes = original.clone(); bytes[4]=(byte)(version[1]>>>8); bytes[5]=(byte)version[1]; bytes[6]=(byte)(version[0]>>>8); bytes[7]=(byte)version[0];
            Files.write(file, bytes); reject(root, "version");
        }
        Files.write(file, Arrays.copyOf(original, 11)); reject(root, "classfile");
        Files.write(file, original); Files.move(file, root.resolve("demo/Wrong.class")); reject(root, "mismatch");
        Files.move(root.resolve("demo/Wrong.class"), file);
        Files.write(root.resolve("module-info.class"), original); reject(root, "Invalid module descriptor"); Files.delete(root.resolve("module-info.class"));
        var jar = temp.resolve("versioned.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("META-INF/versions/9/demo/Owner.class")); out.write(original); out.closeEntry();
        }
        reject(jar, "Multi-release");
        var sourceOnly = root.resolve("demo/SourceOnly.java"); Files.writeString(sourceOnly, "package demo; public class SourceOnly{}");
        var prepared = PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(root)), List.of());
        assertFalse(prepared.entries.containsKey("demo.SourceOnly")); assertFalse(Files.exists(root.resolve("demo/SourceOnly.class")));
    }
    @Test void artifactMetadataChangesAreDetectedBeforeCompilation() throws Exception {
        var root = temp.resolve("artifact");
        JavaInputsTest.compile(root, "demo.Owner", "package demo; public class Owner {}");
        var pom = root.resolve("META-INF/maven/example/demo/pom.properties");
        Files.createDirectories(pom.getParent());
        Files.writeString(pom, "groupId=example\nartifactId=demo\nversion=1\n");
        var prepared = PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(root)), List.of());
        Files.writeString(pom, "groupId=example\nartifactId=demo\nversion=2\n");
        var error = assertThrows(DependencyInputException.class, prepared::recheck);
        assertTrue(error.getMessage().contains("changed"), error.toString());
    }
    @Test void duplicateArtifactIdentitiesAreLocatedAtTheirExplicitInputs() throws Exception {
        var roots = new ArrayList<Path>();
        for (String name : List.of("One", "Two")) {
            var root = temp.resolve(name);
            JavaInputsTest.compile(root, "demo." + name, "package demo; public class " + name + " {}");
            var pom = root.resolve("META-INF/maven/example/demo/pom.properties");
            Files.createDirectories(pom.getParent());
            Files.writeString(pom, "groupId=example\nartifactId=demo\nversion=1\n");
            roots.add(root);
        }
        var error = assertThrows(DependencyInputException.class,
                () -> PreparedJavaDependencies.prepare(new JavaDependencyInputs(roots), List.of()));
        assertTrue(error.getMessage().contains("Ambiguous explicit artifact identity example:demo/1"), error.toString());
    }
    @Test void malformedClassMethodAndFieldSignaturesAreInputErrors() throws Exception {
        var root=Files.createDirectories(temp.resolve("signatures/demo"));
        for(int location=0;location<3;location++) {
            int current=location;
            var bytes=java.lang.classfile.ClassFile.of().build(java.lang.constant.ClassDesc.of("demo.Owner"),b->{
                b.withFlags(0x11);
                var signature=java.lang.classfile.attribute.SignatureAttribute.of(b.constantPool().utf8Entry("?"));
                if(current==0)b.with(signature);
                if(current==1)b.withField("field",java.lang.constant.ConstantDescs.CD_long,f->f.withFlags(2).with(signature));
                if(current==2)b.withMethod("answer",java.lang.constant.MethodTypeDesc.of(java.lang.constant.ConstantDescs.CD_long),9,
                        m->m.with(signature).withCode(c->c.lconst_1().lreturn()));
            });
            Files.write(root.resolve("Owner.class"),bytes);
            reject(root.getParent(),"Invalid classfile");
        }
    }
}
