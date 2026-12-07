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

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.eclipse.ceylon.common.JVMModuleUtil;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Fenix: legacy JarOutputRepositoryManager/MetaInfServices, for complete batches. */
public final class MetaInfServices {
    private MetaInfServices() {}
    public static Map<String, Set<String>> services(Module module) {
        var services = new TreeMap<String, Set<String>>();
        for (var entry : module.getServices().entrySet()) {
            var implementations = new TreeSet<String>();
            for (var implementation : entry.getValue()) implementations.add(binaryName(implementation.getQualifiedNameString()));
            services.put(binaryName(entry.getKey().getQualifiedNameString()), implementations);
        }
        return services;
    }
    private static String binaryName(String name) { return JVMModuleUtil.quoteJavaKeywords(name.replace("::", ".")); }
    public static Map<String, byte[]> entries(Module module) {
        var entries = new TreeMap<String, byte[]>();
        services(module).forEach((service, implementations) -> entries.put("META-INF/services/" + service,
                (String.join("\n", implementations) + "\n").getBytes(StandardCharsets.UTF_8)));
        return entries;
    }
    public static byte[] merge(byte[] before, byte[] after) {
        var implementations = new TreeSet<String>();
        new String(before, StandardCharsets.UTF_8).lines().filter(s -> !s.isBlank()).forEach(implementations::add);
        new String(after, StandardCharsets.UTF_8).lines().filter(s -> !s.isBlank()).forEach(implementations::add);
        return (String.join("\n", implementations) + "\n").getBytes(StandardCharsets.UTF_8);
    }
}
