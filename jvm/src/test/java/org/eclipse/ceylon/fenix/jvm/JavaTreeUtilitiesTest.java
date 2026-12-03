package org.eclipse.ceylon.fenix.jvm;

import static org.junit.jupiter.api.Assertions.*;
import org.eclipse.ceylon.fenix.javatree.*;
import org.junit.jupiter.api.Test;

class JavaTreeUtilitiesTest {
    @Test void listsPreserveSourceOrderAcrossConcatenationAndSnapshots() {
        var first = List.of("a", "b");
        var buffer = new ListBuffer<String>().appendList(first).prepend("start");
        var published = buffer.toList();
        buffer.appendList(List.of("c", "d"));
        assertEquals(java.util.List.of("start", "a", "b"), published);
        assertEquals(java.util.List.of("start", "a", "b", "c", "d"), buffer.toList());
        assertEquals(java.util.List.of("z", "a", "b", "c"), first.prependList(List.of("z")).append("c"));
        assertEquals(java.util.List.of("b", "a"), first.reverse());
        assertEquals("b", first.last());
        assertEquals(java.util.List.of("a", "b"), first);
        assertThrows(IndexOutOfBoundsException.class, () -> first.get(2));
        assertThrows(java.util.NoSuchElementException.class, () -> List.nil().iterator().next());
    }

    @Test void buffersSupportTheQueueAndCollectionOperationsUsedByBuilders() {
        var buffer = new ListBuffer<Integer>();
        assertNull(buffer.first());
        buffer.add(2); buffer.prepend(1); buffer.appendList(new ListBuffer<Integer>().append(3));
        assertEquals(java.util.List.of(1, 2, 3), java.util.List.copyOf(buffer));
        assertEquals(1, buffer.next());
        assertEquals(2, buffer.first());
        assertEquals(3, buffer.last());
        assertTrue(buffer.contains(3));
        assertEquals(2, buffer.length());
        buffer.clear();
        assertFalse(buffer.nonEmpty());
    }

    @Test void compilationServicesAndNamesStayLocalAndInternedAcrossMakers() {
        var context = new Context();
        var names = Names.instance(context);
        var maker = TreeMaker.instance(context);
        var key = new Context.Key<String>();
        context.put(key, "service");
        assertEquals("service", context.get(key));
        assertSame(names, Names.instance(context));
        assertSame(maker, TreeMaker.instance(context));
        assertSame(Symtab.instance(context), Symtab.instance(context));
        assertSame(names.init, names.fromString("<init>"));
        assertTrue(names._this.contentEquals("this"));
        assertNotSame(names.fromString("x"), Names.instance(new Context()).fromString("x"));
        var local = maker.forToplevel(maker.TopLevel(List.nil(), null, List.nil()));
        var anonymous = local.AnonymousClassDef(local.Modifiers(0), List.nil());
        assertSame(names.empty, anonymous.name);
        assertEquals(31, maker.at(31).Ident(names.fromString("value")).getPreferredPosition());
        assertEquals(31, maker.pos);
    }

    @Test void positionsTrackMixedLineEndingsAndOptionalTabExpansion() {
        var chars = "one\r\n\ttwo\nthree\rfour".toCharArray();
        var plain = Position.makeLineMap(chars, chars.length, false);
        var tabs = Position.makeLineMap(chars, chars.length, true);
        assertEquals(5, plain.getStartPosition(2));
        assertEquals(2, plain.getLineNumber(5));
        assertEquals(2, plain.getColumnNumber(6));
        assertEquals(9, tabs.getColumnNumber(6));
        assertEquals(6, tabs.getPosition(2, 9));
        assertEquals(6L, tabs.getPosition(2L, 9L));
        assertEquals(3, plain.getLineNumber(10));
        assertEquals(16, plain.getPosition(4, 1));
        assertEquals(4L, tabs.getLineNumber(16L));
    }

    @Test void namedTypesAreSyntaxAndAllSymtabMembersPrint() throws Exception {
        var symbols = new Symtab();
        var printer = new JavaPrinter();
        int count = 0;
        for (var field : Symtab.class.getFields()) {
            var tree = (JCTree.JCExpression) field.get(symbols);
            assertFalse(printer.print(tree).isEmpty(), field.getName());
            count++;
        }
        assertEquals(145, count, "Update the inventory when the symbol surface changes");
        assertEquals("org.eclipse.ceylon.compiler.java.language.LazyIterable", printer.print(symbols.ceylonLazyIterableType));
        assertEquals("java.lang.Object", printer.print(symbols.objectType));
        assertEquals("boolean", printer.print(symbols.booleanType));
        assertEquals("org.eclipse.ceylon.compiler.java.runtime.serialization.$Serialization$", printer.print(symbols.ceylonSerializationType));
        assertEquals("org.eclipse.ceylon.common.NonNull", printer.print(symbols.ceylonAtNonNullType));
    }
}
