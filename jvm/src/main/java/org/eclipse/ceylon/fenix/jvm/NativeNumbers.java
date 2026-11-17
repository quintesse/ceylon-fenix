package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.security.*;

/** Pinned, packaged JDK-only native excerpts, staged in the same output transaction. */
final class NativeNumbers {
    private static final Map<String,String> PINS=Map.ofEntries(
        Map.entry("ByteValue.java","6a5acc69d12505dc32c846d45bea17054cd2000bc22c0664f4960d8897cb6ab1"),
        Map.entry("Byte.java","2cb4edad611dba438563a8db41340162d2681f1d0f5c72cf79f1fae6ab3ec452"),
        Map.entry("LICENSE","cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30"),
        Map.entry("AssertionError.java","302aa006803eb5e2ed45200e968180c22eb17547b2fbca2b2bb41318227164de"),
        Map.entry("Exception.java","027544646aa2da7cbafc7abe2b9451e42fe46c718823481589118e594f102c4e"),
        Map.entry("Float.java","1c8640ea1792e50a1016a31d0f9ad53163d9a2cca8efb6090a54266d1a9cca52"),
        Map.entry("Integer.java","e843c3c4b10254d7b110b591d33f1ff69ac6624869465b1aab4f0607aaf5d567"),
        Map.entry("NumericValue.java","ec274e981b41a7208c5d495d1764e22fcb1e60f96c48b159b7d03f6e4cfe26b7"),
        Map.entry("OverflowException.java","19df244c9f9456eb1fe3f4515367203a152e3bd98f76ed3c26bdd3746c2b8b0e"));
    static Set<String> inputs() { return PINS.keySet(); }
    static List<Path> stage(Path directory) throws IOException {
        return stage(directory,name->NativeNumbers.class.getResourceAsStream("numeric/"+name));
    }
    static List<Path> stage(Path directory, java.util.function.Function<String,InputStream> resources) throws IOException {
        var files=new ArrayList<Path>();
        for(var pin:PINS.entrySet()) {
            byte[] bytes;
            try(var input=resources.apply(pin.getKey())) {
                if(input==null) throw new IllegalStateException("Missing pinned native input: "+pin.getKey());
                bytes=input.readAllBytes();
            } catch(IOException e) { throw new IllegalStateException("Cannot read pinned native input: "+pin.getKey(),e); }
            try {
                if(!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(pin.getValue()))
                    throw new IllegalStateException("Pinned native input mismatch: "+pin.getKey());
            } catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
            if(pin.getKey().equals("LICENSE")) {
                var notices=Files.createDirectories(directory.getParent().resolve("classes/META-INF"));
                Files.write(notices.resolve("ceylon-language-LICENSE"),bytes);
            } else {
                var file=directory.resolve((Set.of("NumericValue.java","ByteValue.java").contains(pin.getKey())?"org/eclipse/ceylon/fenix/runtime/":"ceylon/language/")+pin.getKey());
                Files.createDirectories(file.getParent()); Files.write(file,bytes); files.add(file);
            }
        }
        return files;
    }
}
