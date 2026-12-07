/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
// Fenix: use qualified metadata names without a classfile loader.
package org.eclipse.ceylon.model.loader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.ceylon.model.loader.mirror.AnnotationMirror;
import org.eclipse.ceylon.model.typechecker.model.Annotation;

/** 
 * Enumerates the language module annotations and allows them to be loaded from mirrors
 */
public enum LanguageAnnotation {
    /* modifier annotations */
    ANNOTATION("annotation", 1L<<0, "ceylon.language.AnnotationAnnotation$annotation$"),
    SHARED("shared", 1L<<1, "ceylon.language.SharedAnnotation$annotation$"),
    VARIABLE("variable", 1L<<2, "ceylon.language.VariableAnnotation$annotation$"),
    ABSTRACT("abstract", 1L<<3, "ceylon.language.AbstractAnnotation$annotation$"),
    SEALED("sealed", 1L<<4, "ceylon.language.SealedAnnotation$annotation$"),
    FINAL("final", 1L<<5, "ceylon.language.FinalAnnotation$annotation$"),
    ACTUAL("actual", 1L<<6, "ceylon.language.ActualAnnotation$annotation$"),
    FORMAL("formal", 1L<<7, "ceylon.language.FormalAnnotation$annotation$"),
    DEFAULT("default", 1L<<8, "ceylon.language.DefaultAnnotation$annotation$"),
    LATE("late", 1L<<9, "ceylon.language.LateAnnotation$annotation$"),
    OPTIONAL("optional", 1L<<11, "ceylon.language.OptionalAnnotation$annotation$"),
    SERIALIZABLE("serializable", 1L<<12, "ceylon.language.SerializableAnnotation$annotation$"),

    /* documentation annotations */
    DOC("doc", 0, "ceylon.language.DocAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            anno.addPositionalArgument((String)mirror.getValue("description"));
            return Collections.singletonList(anno);
        }
    },
    THROWS("throws", 0, "ceylon.language.ThrownExceptionAnnotation$annotations$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            @SuppressWarnings("unchecked")
            List<AnnotationMirror> thrownExceptions = (List<AnnotationMirror>)mirror.getValue("value");
            List<Annotation> result = new ArrayList<Annotation>(thrownExceptions.size());
            for (AnnotationMirror thrown : thrownExceptions) {
                Annotation anno = new Annotation(name);
                // can't decode the declaration
                anno.addPositionalArgument(parseMetamodelReference((String)thrown.getValue("type")));
                anno.addPositionalArgument((String)thrown.getValue("when"));
                result.add(anno);
            }
            return result;
        }
    },
    BY("by", 0, "ceylon.language.AuthorsAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            @SuppressWarnings("unchecked")
            List<String> authors = (List<String>)mirror.getValue("authors");
            for (String author : authors) {
                anno.addPositionalArgument(author);
            }
            return Collections.singletonList(anno);
        }
    },
    NATIVE("native", 0, "ceylon.language.NativeAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            @SuppressWarnings("unchecked")
            List<String> backends = (List<String>)mirror.getValue("backends");
            if (backends != null) {
                for (String backend : backends) {
                    anno.addPositionalArgument(backend);
                }
            }
            return Collections.singletonList(anno);
        }
    },
    SEE("see", 0, "ceylon.language.SeeAnnotation$annotations$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            @SuppressWarnings("unchecked")
            List<AnnotationMirror> sees = (List<AnnotationMirror>)mirror.getValue("value");
            List<Annotation> result = new ArrayList<Annotation>(sees.size());
            for (AnnotationMirror see : sees) {
                Annotation anno = new Annotation(name);
                // can't decode the declaration
                @SuppressWarnings("unchecked")
                List<String> elements = (List<String>)see.getValue("programElements");
                for (String s : elements) {
                    anno.addPositionalArgument(parseMetamodelReference(s));
                }
                result.add(anno);
            }
            return result;
        }

    },
    LICENSE("license", 0, "ceylon.language.LicenseAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            anno.addPositionalArgument((String)mirror.getValue("description"));
            return Collections.singletonList(anno);
        }
    },
    LABEL("label", 0, "ceylon.language.LabelAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            anno.addPositionalArgument((String)mirror.getValue("name"));
            return Collections.singletonList(anno);
        }
    },
    DEPRECATED("deprecated", 0, "ceylon.language.DeprecationAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            anno.addPositionalArgument((String)mirror.getValue("description"));
            return Collections.singletonList(anno);
        }
    },
    TAGGED("tagged", 0, "ceylon.language.TagsAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            @SuppressWarnings("unchecked")
            List<String> tags = (List<String>)mirror.getValue("tags");
            for (String tag : tags) {
                anno.addPositionalArgument(tag);
            }
            return Collections.singletonList(anno);
        }
    },
    SUPPRESS_WARNINGS("suppressWarnings", 0, "ceylon.language.SuppressWarningsAnnotation$annotation$") {
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            @SuppressWarnings("unchecked")
            List<String> warnings = (List<String>)mirror.getValue("warnings");
            for (String tag : warnings) {
                anno.addPositionalArgument(tag);
            }
            return Collections.singletonList(anno);
        }
    },
    // the name of the function is "aliased" but its type is "AliasesAnnotation"
    ALIASES("aliased", 0, "ceylon.language.AliasesAnnotation$annotation$"){
        public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
            Annotation anno = new Annotation(name);
            @SuppressWarnings("unchecked")
            List<String> aliases = (List<String>)mirror.getValue("aliases");
            for (String alias : aliases) {
                anno.addPositionalArgument(alias);
            }
            return Collections.singletonList(anno);
        }
    };
    
    /**
     * The unqualified Ceylon name of the annotation, e.g. {@code shared}
     */
    public final String name;
    
    /** 
     * The mask used to address this modifier when encoded as a long. 
     * zero if this annotation is not a model annotation 
     */
    public final long mask;
    /**
     * The qualifier Java name of the annotation type, e.g. {@code ceylon.language.Shared$annotation$}
     */
    public final String annotationType;
    
    LanguageAnnotation(String name, long mask, String annotationType) {
        this.name = name;
        this.mask = mask;
        this.annotationType = annotationType;
    }
    
    /** 
     * Whether this annotation is a <em>modifier annotation</em> 
     * (i.e. one whose annotation class is nullary, and 
     * therefore whose presence/absence is all that matters) 
     */
    public boolean isModifier() {
        return mask != 0;
    }
    
    /**
     * Construct a Ceylon annotation model from the information stored in 
     * the mirror of the Ceylon annotation. 
     * @param mirror The mirror of the Ceylon annotation.
     * @return
     */
    public List<Annotation> makeFromCeylonAnnotation(AnnotationMirror mirror) {
        return Collections.singletonList(new Annotation(name));
    }
    
    protected String parseMetamodelReference(String s) {
        // Ugly hack to save us having to actually parse the output of
        // ExpressionTransfomer.serializeReferenceable() in order to get the 
        // unqualified name
        return s.replaceAll("^.*::[CIAVFP]", "").replaceAll("^.*\\.[CIAVFP]", "");
    }
}
