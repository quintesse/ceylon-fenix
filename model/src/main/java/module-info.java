module org.eclipse.ceylon.model {
    requires transitive org.eclipse.ceylon.common;
    requires java.xml;
    requires static java.compiler;
    requires static jdk.compiler;
    exports org.eclipse.ceylon.compiler.java.metadata;
    exports org.eclipse.ceylon.model.cmr;
    exports org.eclipse.ceylon.model.loader;
    exports org.eclipse.ceylon.model.loader.impl.reflect;
    exports org.eclipse.ceylon.model.loader.impl.reflect.mirror;
    exports org.eclipse.ceylon.model.loader.impl.reflect.model;
    exports org.eclipse.ceylon.model.loader.mirror;
    exports org.eclipse.ceylon.model.loader.model;
    exports org.eclipse.ceylon.model.runtime;
    exports org.eclipse.ceylon.model.typechecker.context;
    exports org.eclipse.ceylon.model.typechecker.model;
    exports org.eclipse.ceylon.model.typechecker.util;
}
