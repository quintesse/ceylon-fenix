package org.eclipse.ceylon.fenix.interop;

import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Request;

/** Exact java.base facts used to check the original JVM StringBuilder unit. */
public enum PlatformStringBuilder {
    CONSTRUCTOR("<init>", "()V"),
    APPEND("append", "(Ljava/lang/String;)Ljava/lang/StringBuilder;"),
    APPEND_CODE_POINT("appendCodePoint", "(I)Ljava/lang/StringBuilder;"),
    TEXT("toString", "()Ljava/lang/String;"),
    LENGTH("length", "()I"),
    CODE_POINT_AT("codePointAt", "(I)I"),
    CHAR_COUNT("java.lang.Character", "charCount", "(I)I"),
    CODE_POINT_COUNT("codePointCount", "(II)I"),
    DELETE("delete", "(II)Ljava/lang/StringBuilder;"),
    INDEX_OF("indexOf", "(Ljava/lang/String;I)I"),
    LAST_INDEX_OF("lastIndexOf", "(Ljava/lang/String;I)I"),
    INSERT_STRING("insert", "(ILjava/lang/String;)Ljava/lang/StringBuilder;"),
    INSERT_CHAR_ARRAY("insert", "(I[C)Ljava/lang/StringBuilder;"),
    OFFSET("offsetByCodePoints", "(II)I"),
    REPLACE("replace", "(IILjava/lang/String;)Ljava/lang/StringBuilder;"),
    REVERSE("reverse", "()Ljava/lang/StringBuilder;"),
    SET_LENGTH("setLength", "(I)V"),
    SUBSTRING_FROM("substring", "(I)Ljava/lang/String;"),
    SUBSTRING_RANGE("substring", "(II)Ljava/lang/String;"),
    TO_CHARS("java.lang.Character", "toChars", "(I)[C");

    public static final String OWNER = "java.lang.StringBuilder";
    public static final String DECLARING_BASE = "java.lang.AbstractStringBuilder";
    public static final String INDEX_ERROR = "java.lang.IndexOutOfBoundsException";
    public static final String CHAR_ARRAY = "java.lang.CharArray";
    private static final List<Request> REQUESTS = Arrays.stream(values()).map(PlatformStringBuilder::request).toList();

    private final Request request;

    PlatformStringBuilder(String name, String descriptor) {
        request = new Request(new Key(OWNER, name, descriptor), false, false);
    }

    PlatformStringBuilder(String owner, String name, String descriptor) {
        request = new Request(new Key(owner, name, descriptor), true, false);
    }

    public Key key() { return request.key(); }
    public Request request() { return request; }
    public static List<Request> requests() { return REQUESTS; }
}
