/*
 * Copyright Red Hat Inc. and/or its affiliates and other contributors
 * as indicated by the authors tag. All rights reserved.
 *
 * This copyrighted material is made available to anyone wishing to use,
 * modify, copy, or redistribute it subject to the terms and conditions
 * of the GNU General Public License version 2.
 * 
 * This particular file is subject to the "Classpath" exception as provided in the 
 * LICENSE file that accompanied this code.
 * 
 * This program is distributed in the hope that it will be useful, but WITHOUT A
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License,
 * along with this distribution; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA  02110-1301, USA.
 */

package org.eclipse.ceylon.compiler.java.tools;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.xml.stream.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.common.ModuleUtil;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.util.JdkModules;

/** Fenix: legacy MavenPomUtil adapted to deterministic in-memory JAR entries. */
public final class MavenPomUtil {
    private MavenPomUtil() {}

    public static String[] coordinates(Module module) {
        String[] result = ModuleUtil.getMavenCoordinates(module.getNameAsString());
        if (module.getGroupId() != null) {
            result[0] = module.getGroupId();
            // Preserve legacy publishing coordinates for group-only declarations.
            result[1] = module.getArtifactId() != null ? module.getArtifactId() : module.getNameAsString();
        }
        result[2] = module.getClassifier();
        return result;
    }

    public static Map<String, byte[]> entries(Module module) throws IOException {
        String[] coordinates = coordinates(module);
        for (String component : new String[]{coordinates[0], coordinates[1]})
            if (component == null || component.isEmpty() || component.equals(".") || component.equals("..")
                    || component.indexOf('/') >= 0 || component.indexOf('\\') >= 0 || component.indexOf(':') >= 0)
                throw new IOException("Maven coordinates must be single path components: " + Arrays.toString(coordinates));
        String path = "META-INF/maven/" + coordinates[0] + "/" + coordinates[1] + "/";
        var bytes = new ByteArrayOutputStream();
        try {
            var out = XMLOutputFactory.newInstance().createXMLStreamWriter(bytes, "UTF-8");
            out.writeStartDocument("UTF-8", "1.0");
            out.writeStartElement("project"); out.writeDefaultNamespace("http://maven.apache.org/POM/4.0.0");
            element(out, "modelVersion", "4.0.0");
            element(out, "groupId", coordinates[0]); element(out, "artifactId", coordinates[1]);
            element(out, "version", module.getVersion()); element(out, "name", module.getNameAsString());
            out.writeStartElement("dependencies");
            for (var dependency : module.getImports()) {
                if (!ModelUtil.isForBackend(dependency.getNativeBackends(), Backend.Java)) continue;
                var target = dependency.getModule();
                if (target.getNameAsString().equals("fenix.java.classpath")) continue;
                String name = JdkModules.canonicalName(target.getNameAsString(), target.getVersion());
                if (java.lang.module.ModuleFinder.ofSystem().find(name).isPresent()) continue;
                String[] dep = coordinates(target);
                out.writeStartElement("dependency");
                element(out, "groupId", dep[0]); element(out, "artifactId", dep[1]);
                if (dep[2] != null) element(out, "classifier", dep[2]);
                element(out, "version", target.getVersion());
                if (dependency.isOptional()) element(out, "optional", "true");
                out.writeEndElement();
            }
            out.writeEndElement(); out.writeEndElement(); out.writeEndDocument(); out.close();
        } catch (XMLStreamException e) { throw new IOException("Cannot generate module pom", e); }
        var properties = new Properties();
        properties.setProperty("groupId", coordinates[0]); properties.setProperty("artifactId", coordinates[1]);
        properties.setProperty("version", module.getVersion());
        var text = new StringWriter(); properties.store(text, null);
        // Properties.store adds a wall-clock timestamp. Preserve its escaping, omit the comment.
        String stable = text.toString().lines().filter(line -> !line.startsWith("#")).sorted()
                .collect(java.util.stream.Collectors.joining("\n", "", "\n"));
        return Map.of(path + "pom.xml", bytes.toByteArray(), path + "pom.properties", stable.getBytes(StandardCharsets.ISO_8859_1));
    }
    private static void element(XMLStreamWriter out, String name, String value) throws XMLStreamException {
        out.writeStartElement(name); out.writeCharacters(value); out.writeEndElement();
    }
}
