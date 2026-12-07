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

import java.util.*;
import java.lang.module.ModuleFinder;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.common.JVMModuleUtil;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.util.JdkModules;

/** Fenix: legacy Java9ModuleDescriptor mapping emitted as stock javac source. */
public final class Java9Util {
    private Java9Util() {}

    public static String moduleInfo(Module module, Set<String> packages, Map<String, String> resolvedNames) {
        var requires = new TreeMap<String, boolean[]>();
        for (var dependency : module.getImports()) {
            if (!ModelUtil.isForBackend(dependency.getNativeBackends(), Backend.Java)) continue;
            var target = dependency.getModule();
            String name = JdkModules.canonicalName(target.getNameAsString(), target.getVersion());
            if (!ModuleFinder.ofSystem().find(name).isPresent()) name = resolvedNames.get(name);
            if (name == null || name.equals(module.getNameAsString()) || name.equals("java.base")) continue;
            var flags = requires.computeIfAbsent(name, n -> new boolean[]{false, true});
            flags[0] |= dependency.isExport(); flags[1] &= dependency.isOptional();
        }
        if (module.isLanguageModule()) {
            requires.put("org.eclipse.ceylon.common", new boolean[]{true, false});
            requires.put("org.eclipse.ceylon.model", new boolean[]{true, false});
            requires.put("java.compiler", new boolean[]{false, true});
        } else requires.putIfAbsent("ceylon.language", new boolean[]{false, false});
        StringBuilder text = new StringBuilder("module ").append(module.getNameAsString()).append(" {\n");
        requires.forEach((name, flags) -> text.append("    requires ").append(flags[1] ? "static " : "")
                .append(flags[0] ? "transitive " : "").append(name).append(";\n"));
        var exported = new HashSet<String>();
        for (var pkg : module.getPackages()) if (pkg.isShared()) exported.add(JVMModuleUtil.quoteJavaKeywords(pkg.getNameAsString()));
        for (String pkg : new TreeSet<>(packages)) {
            // Runtime support/impl packages are part of the Java calling convention.
            if (module.isLanguageModule() || exported.contains(pkg)) text.append("    exports ").append(pkg).append(";\n");
            if (!module.isLanguageModule()) text.append("    opens ").append(pkg)
                    .append(" to ceylon.language, org.eclipse.ceylon.model;\n");
            else text.append("    opens ").append(pkg).append(" to org.eclipse.ceylon.model;\n");
        }
        MetaInfServices.services(module).forEach((service, implementations) -> {
            text.append("    uses ").append(service).append(";\n");
            text.append("    provides ").append(service).append(" with ").append(String.join(", ", implementations)).append(";\n");
        });
        return text.append("}\n").toString();
    }
}
