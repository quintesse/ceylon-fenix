/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/
package ceylon.language;

import java.lang.ref.SoftReference;

import ceylon.language.impl.BaseIterator;
import org.eclipse.ceylon.compiler.java.Util;
import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
import org.eclipse.ceylon.compiler.java.metadata.Ignore;
import org.eclipse.ceylon.compiler.java.metadata.Name;
import org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes;
import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.metadata.Variance;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

/** Bounded projection of the native Tuple with one payload and the canonical empty tail. */
@Ceylon(major = 8)
@SatisfiedTypes({"[Element+]"})
@TypeParameters({
    @TypeParameter(value = "Element", variance = Variance.OUT, satisfies = {}, caseTypes = {}),
    @TypeParameter(value = "First", variance = Variance.OUT, satisfies = {"Element"}, caseTypes = {}),
    @TypeParameter(value = "Rest", variance = Variance.OUT, satisfies = {"[Element*]"}, caseTypes = {},
            defaultValue = "ceylon.language::Empty")
})
@SharedAnnotation$annotation$
@FinalAnnotation$annotation$
@NativeAnnotation$annotation$(backends = {})
// Java cannot express Empty as a subtype of Sequential<Element> for every Element.
// The checked Ceylon bound and constructor's canonical-tail check supply that proof.
@SuppressWarnings({"rawtypes", "unchecked"})
public final class Tuple<Element, First extends Element, Rest extends Sequential>
        implements Sequence<Element>, ReifiedType {
    private final java.lang.Object[] array;
    private final Sequential<?> rest;

    public Tuple(@Ignore TypeDescriptor $reifiedElement,
            @Ignore TypeDescriptor $reifiedFirst, @Ignore TypeDescriptor $reifiedRest,
            @Name("first") @TypeInfo("First") First first, @Name("rest") @TypeInfo("Rest") Rest rest) {
        if (rest != empty_.get_()) {
            throw new IllegalArgumentException("The projected Tuple requires the canonical empty tail");
        }
        var element = elementType(first);
        if (!element.equals($reifiedElement) || !element.equals($reifiedFirst)
                || !emptyType().equals($reifiedRest)) {
            throw new IllegalArgumentException("The projected Tuple requires exact element, first and empty descriptors");
        }
        this.array = new java.lang.Object[] { first };
        this.rest = rest;
    }

    @Override
    @TypeInfo("First")
    @SuppressWarnings("unchecked")
    public final First getFirst() {
        return (First)getFromFirst(0);
    }

    @Override
    @TypeInfo("Rest")
    @SuppressWarnings("unchecked")
    public Rest getRest() {
        return (Rest) empty_.get_();
    }

    @Override
    @TypeInfo("ceylon.language::Integer")
    public final long getSize() {
        return array.length + rest.getSize();
    }

    @Override
    @TypeInfo("ceylon.language::Null|Element")
    @SuppressWarnings("unchecked")
    public final Element getFromFirst(@Name("index") final long index) {
        if (index < 0) {
            return null;
        } else if (index >= array.length) {
            return (Element)rest.getFromFirst(index-array.length);
        }
        else {
            return (Element)array[Util.toInt(index)];
        }
    }

    @Override
    @TypeInfo("ceylon.language::Iterator<Element>")
    public ceylon.language.Iterator<Element> iterator() {
        return new TupleIterator();
    }

    @Ignore
    private volatile SoftReference<TypeDescriptor> $cachedType = null;

    @Override
    @Ignore
    public TypeDescriptor $getType$() {
        SoftReference<TypeDescriptor> cachedType = $cachedType;
        TypeDescriptor type = cachedType!=null ? cachedType.get() : null;
        if (type==null) {
            synchronized (this) {
                cachedType = $cachedType;
                type = cachedType!=null ? cachedType.get() : null;
                if (type==null) {
                    type = computeType();
                    $cachedType = new SoftReference<TypeDescriptor>(type);
                }
            }
        }
        return type;
    }

    private TypeDescriptor computeType() {
        // Empty contributes no element to the tuple's union.
        TypeDescriptor element = elementType(array[0]);
        return TypeDescriptor.klass(Tuple.class, element, element, emptyType());
    }

    private static TypeDescriptor emptyType() {
        return TypeDescriptor.klass(Empty.class);
    }

    private static TypeDescriptor elementType(java.lang.Object value) {
        if (value instanceof Character character) return character.$getType$();
        if (value instanceof Integer) return TypeDescriptor.klass(Integer.class);
        throw new IllegalArgumentException("The projected Tuple requires a boxed Integer or Character");
    }

    protected TypeDescriptor $getReifiedElement$() {
        return $getType$().arguments().getFirst();
    }

    @Ignore
    private class TupleIterator extends BaseIterator<Element> {
        private TupleIterator() {
            super($getReifiedElement$());
        }

        private long idx = 0;

        private Iterator<?> restIter = rest.iterator();

        @Override
        public java.lang.Object next() {
            if (idx < array.length) {
                return array[Util.toInt(idx++)];
            }
            else {
                return restIter.next();
            }
        }

        @Override
        public java.lang.String toString() {
            return "TupleIterator";
        }
    }
}
