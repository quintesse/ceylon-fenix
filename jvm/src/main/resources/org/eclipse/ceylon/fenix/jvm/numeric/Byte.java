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
import org.eclipse.ceylon.fenix.runtime.ByteValue;
/** Pinned primitive method slice; see IMPORTS.md. */
public final class Byte {
    public static boolean getEven(byte value) {
        return (value & 1) == 0;
    }

    public static boolean getZero(byte value) {
        return value == 0;
    }

    public static boolean getUnit(byte value) {
        return value == 1;
    }

    public static byte getNegated(byte value) {
        return (byte)-value;
    }

    public static byte plus(byte value, byte other) {
        return (byte) (value+other);
    }

    public static byte minus(byte value, byte other) {
        return (byte) (value-other);
    }

    public static byte and(byte value, byte other) {
        return (byte) (value & other);
    }

    public static byte or(byte value, byte other) {
        return (byte) (value | other);
    }

    public static byte xor(byte value, byte other) {
        return (byte) (value ^ other);
    }

    public static byte getNot(byte value) {
        return (byte) ~value;
    }

    public static byte leftLogicalShift(byte value, long shift) {
        return (byte) (value<<(shift&7));
    }

    public static byte rightArithmeticShift(byte value, long shift) {
        return (byte) (value>>(shift&7));
    }

    public static byte rightLogicalShift(byte value, long shift) {
        return (byte) ((0xff&value)>>>(shift&7));
    }

    public static byte clear(byte value, long index) {
        if (index < 0 || index > 7) {
            return value;
        }
        int mask = 1 << index;
        return (byte) ((0xff&value) & ~mask);
    }

    public static byte flip(byte value, long index) {
        if (index < 0 || index > 7) {
            return value;
        }
        int mask = 1 << index;
        return (byte) ((0xff&value) ^ mask);
    }

    public static byte set(byte value, long index) {
        return set(value, index, true);
    }

    public static byte set(byte value, long index, boolean bit) {
        if (index < 0 || index > 7) {
            return value;
        }
        int mask = 1 << index;
        int masked = bit ? 
                (0xff&value) | mask : 
                (0xff&value) & ~mask;
        return (byte) masked;
    }

    public static boolean get(byte value, long index) {
        if (index < 0 || index > 7) {
            return false;
        }
        int mask = 1 << index;
        return ((0xff&value) & mask) != 0;
    }

    public static long getUnsigned(byte value) {
        return 0xff&value;
    }

    public static long getSigned(byte value) {
        return value;
    }

    public static boolean equals(byte value, java.lang.Object obj) {
        if (obj instanceof ByteValue) {
            return value==((ByteValue) obj).$byte();
        }
        else {
            return false;
        }
    }

    public static byte getPredecessor(byte value) {
        return (byte) (value-1);
    }

    public static byte getSuccessor(byte value) {
        return (byte) (value+1);
    }

    public static int hashCode(byte value) {
        return value;
    }

    public static java.lang.String toString(byte value) {
        return Integer.toString(0xff&value);
    }

    public static byte neighbour(byte value, long offset) {
        return (byte) (value + offset);
    }

    public static long offset(byte value, byte other) {
        return ((byte) (value - other)) & 0xff;
    }

    public static long offsetSign(byte value, byte other) {
        return value==other ? 0 : 1;
    }
}
