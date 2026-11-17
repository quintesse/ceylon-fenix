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

import org.eclipse.ceylon.fenix.runtime.NumericValue;

/** Selected pinned native primitive methods; see IMPORTS.md. No runtime box. */
public final class Integer {
    static final long TWO_FIFTY_THREE = 1L << 53;
    private static final long POWER_BY_SQUARING_BREAKEVEN = 6;

    public static long plus(long value, long otherValue) {
        return value + otherValue;
    }

    public static long minus(long value, long otherValue) {
        return value - otherValue;
    }

    public static long times(long value, long otherValue) {
        return value * otherValue;
    }

    public static long divided(long value, long otherValue) {
        return value / otherValue;
    }

    private static long powerBySquaring(long base, long power) {
        long result = 1;
        long x = base;
        while (power != 0) {
            if ((power & 1L) == 1L) {
                result *= x;
                power -= 1;
            }
            x *= x;
            power /= 2;
        }
        return result;
    }

    private static long powerByMultiplying(long base, long power) {
        long result = 1;
        while (power > 0) {
            result *= base;
            power--;
        }
        return result;
    }

    public static long power(long value, long otherValue) {
        long power = otherValue;
        if (value == -1) {
            return power % 2 == 0 ? 1L : -1L;
        }
        else if (value == 1) {
            return 1L;
        }
        else if (power < 0) {
            throw new AssertionError(value + "^" + power + 
                    " cannot be represented as an Integer");
        }
        else if (power == 0) {
            return 1L;
        }
        else if (power == 1) {
            return value;
        }
        else if (power >= POWER_BY_SQUARING_BREAKEVEN) {
            return powerBySquaring(value, power);
        }
        else {
            return powerByMultiplying(value, power);
        }
    }

    public static double plus(long value, double otherValue) {
        return value + otherValue;
    }

    public static double minus(long value, double otherValue) {
        return value - otherValue;
    }

    public static double times(long value, double otherValue) {
        return value * otherValue;
    }

    public static double divided(long value, double otherValue) {
        return value / otherValue;
    }

    public static double power(long value, double otherValue) {
        return Math.pow(value, otherValue); // FIXME: ugly
    }

    public static long getMagnitude(long value) {
        return Math.abs(value);
    }

    public static long getFractionalPart(long value) {
        return 0;
    }

    public static long getWholePart(long value) {
        return value;
    }

    public static boolean getPositive(long value) {
        return value > 0;
    }

    public static boolean getNegative(long value) {
        return value < 0;
    }

    public static long getSign(long value) {
        if (value > 0)
            return 1;
        if (value < 0)
            return -1;
        return 0;
    }

    public static long remainder(long value, long otherValue) {
        return value % otherValue;
    }

    public static long modulo(long value, long modulus) {
        if(modulus < 0)
            throw new AssertionError("modulus must be positive: "+modulus);
        long ret = value % modulus;
        if(ret < 0)
            return ret + modulus;
        return ret;
    }

    public static boolean divides(long value, long otherValue) {
        return otherValue % value == 0;
    }

    public static long getNegated(long value) {
        return -value;
    }

    public static <T> T compare(long value, long otherValue, T smaller, T equal, T larger) {
        long x = value;
        long y = otherValue;
        return (x < y) ? smaller :
            ((x == y) ? equal : larger);
    }

    public static java.lang.String toString(long value) {
        return java.lang.Long.toString(value);
    }

    public static double getFloat(long value) {
        if (value <= -TWO_FIFTY_THREE || TWO_FIFTY_THREE <= value) {
            throw new OverflowException(value + " cannot be coerced into a 64 bit floating point value");
        }
        else {
            return (double) value;
        }
    }

    public static double getNearestFloat(long value) {
        return (double) value;
    }

    public static boolean getEven(long value) {
        return (value&1)==0;
    }

    public static boolean getUnit(long value) {
        return value==1;
    }

    public static boolean getZero(long value) {
        return value==0;
    }

    public static long getPredecessor(long value) {
        return value - 1;
    }

    public static long getSuccessor(long value) {
        return value + 1;
    }

    public static boolean equals(long value, java.lang.Object that) {
        if (that instanceof NumericValue && ((NumericValue)that).$integer()) {
            return value == ((NumericValue)that).$long();
        }
        else if (that instanceof NumericValue && !((NumericValue)that).$integer()) {
            return value == ((NumericValue)that).$double() 
                    && value > -TWO_FIFTY_THREE 
                    && value < TWO_FIFTY_THREE;
        }
        else {
            return false;
        }
    }

    public static int hashCode(long value) {
        return (int)(value ^ (value >>> 32));
    }

    public static boolean largerThan(long value, long other) {
        return value>other;
    }

    public static boolean notSmallerThan(long value, long other) {
        return value>=other;
    }

    public static boolean smallerThan(long value, long other) {
        return value<other;
    }

    public static boolean notLargerThan(long value, long other) {
        return value<=other;
    }

    public static long timesInteger(long value, long integer) {
        return value*integer;
    }

    public static long plusInteger(long value, long integer) {
        return value+integer;
    }

    public static long powerOfInteger(long value, long integer) {
        return power(value,integer);
    }
}
