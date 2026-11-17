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
public final class Float {
    private static final double TWO_FIFTY_TWO = (double) (1L << 52);

    public static double plus(double value, double otherValue) {
        return value + otherValue;
    }

    public static double minus(double value, double otherValue) {
        return value - otherValue;
    }

    public static double times(double value, double otherValue) {
        return value * otherValue;
    }

    public static double divided(double value, double otherValue) {
        return value / otherValue;
    }

    public static double power(double value, double otherValue) {
        if (otherValue==0.0 && 
                !Double.isNaN(value)) {
            return 1.0;
        }
        else if (otherValue==1.0) {
            return value;
        }
        else if (otherValue==2.0) {
            return value*value;
        }
        else if (otherValue==3.0) {
            return value*value*value;
        }
        else if (otherValue==4.0) {
            double sqr = value*value;
            return sqr*sqr;
        }
        else if (otherValue==5.0) {
            double sqr = value*value;
            return sqr*sqr*value;
        }
        else if (otherValue==6.0) {
            double sqr = value*value;
            return sqr*sqr*sqr;
        }
        //TODO: other positive integer powers for which
        //      multiplying is faster than pow()
        else if (otherValue==0.5) {
            return Math.sqrt(value);
        }
        else if (otherValue==0.25) {
            return Math.sqrt(Math.sqrt(value));
        }
        else if (otherValue==-1.0) {
            return 1.0/value;
        }
        else if (otherValue==-2.0) {
            return 1.0/value/value;
        }
        else if (otherValue==-3.0) {
            return 1.0/value/value/value;
        }
        else if (otherValue==-4.0) {
            double sqr = value*value;
            return 1/sqr/sqr;
        }
        else if (otherValue==-5.0) {
            double sqr = value*value;
            return 1/sqr/sqr/value;
        }
        else if (otherValue==-6.0) {
            double sqr = value*value;
            return 1/sqr/sqr/sqr;
        }
        else if (otherValue==-0.5) {
            return 1.0/Math.sqrt(value);
        }
        else if (otherValue==-0.25) {
            return 1.0/Math.sqrt(Math.sqrt(value));
        }
        else if (value==1.0) {
            return 1.0;
        }
        else if (value==-1.0 && 
                (otherValue == Double.POSITIVE_INFINITY || 
                 otherValue == Double.NEGATIVE_INFINITY)) {
            return 1.0;
        }
        else {
            //NOTE: this function is _really_ slow!
            return Math.pow(value, otherValue);
        }
    }

    public static double plus(double value, long otherValue) {
        return value + otherValue;
    }

    public static double minus(double value, long otherValue) {
        return value - otherValue;
    }

    public static double times(double value, long otherValue) {
        return value * otherValue;
    }

    public static double divided(double value, long otherValue) {
        return value / otherValue;
    }

    public static double power(double value, long otherValue) {
        return powerOfInteger(value, otherValue);
    }

    public static double getMagnitude(double value) {
        return Math.abs(value);
    }

    public static double getFractionalPart(double value) {
        if (value <= -TWO_FIFTY_TWO) {
            return -0d;
        }
        else if (value >= TWO_FIFTY_TWO) {
            return 0d;
        }
        else if (Double.isNaN(value)) {
            return Double.NaN;
        }
        else {
            double result = value - (long) value;
            if (result == 0 && (1/value) < 0) {
                return -0d;
            }
            else {
                return result;
            }
        }
    }

    public static double getWholePart(double value) {
        if (value <= -TWO_FIFTY_TWO || 
            value >= TWO_FIFTY_TWO) {
            return value;
        }
        else if (Double.isNaN(value)) {
            return Double.NaN;
        }
        else {
            long result = (long) value;
            if (result == 0 && (1/value) < 0) {
                return -0.0d;
            }
            else {
                return result;
            }
        }
    }

    public static boolean getPositive(double value) {
        return value > 0;
    }

    public static boolean getNegative(double value) {
        return value < 0;
    }

    public static boolean getStrictlyPositive(double value) {
        return (Double.doubleToRawLongBits(value) >> 63)==0
                && !Double.isNaN(value);
    }

    public static boolean getStrictlyNegative(double value) {
        return (Double.doubleToRawLongBits(value) >> 63)!=0
                && !Double.isNaN(value);
    }

    public static long getSign(double value) {
        if (value > 0)
            return 1;
        if (value < 0)
            return -1;
        return 0;
    }

    public static double getNegated(double value) {
        return -value;
    }

    public static <T> T compare(double value, double otherValue, T smaller, T equal, T larger) {
        double x = value;
        double y = otherValue;
        if (Double.isNaN(x) || Double.isNaN(y)) {
            throw new Exception("NaN is not comparable");
        }
        return (x < y) ? smaller :
            ((x == y) ? equal : larger);
    }

    public static java.lang.String toString(double value) {
        return java.lang.Double.toString(value);
    }

    public static long getInteger(double value) {
        if (value >= Long.MIN_VALUE && 
            value <= Long.MAX_VALUE) {
            return (long) value;
        }
        else {
            throw new OverflowException(value + 
                    " cannot be coerced to a 64 bit integer");
        }
    }

    public static boolean equals(double value, java.lang.Object that) {
        if (that instanceof NumericValue && ((NumericValue)that).$integer()) {
            long intValue = ((NumericValue)that).$long();
            return value == intValue 
                    && intValue > -Integer.TWO_FIFTY_THREE 
                    && intValue < Integer.TWO_FIFTY_THREE;
        } 
        else if (that instanceof NumericValue && !((NumericValue)that).$integer()) {
            return value == ((NumericValue)that).$double();
        } 
        else {
            return false;
        }
    }

    public static int hashCode(double value) {
        long wholePart = (long) value;
        if (value == wholePart) {// make integers and floats have consistent hashes
            return Integer.hashCode(wholePart);
        } else {
            final long bits = Double.doubleToLongBits(value);
            return (int)(bits ^ (bits >>> 32));
        }
    }

    public static boolean largerThan(double value, double other) {
        return value>other;
    }

    public static boolean notSmallerThan(double value, double other) {
        return value>=other;
    }

    public static boolean smallerThan(double value, double other) {
        return value<other;
    }

    public static boolean notLargerThan(double value, double other) {
        return value<=other;
    }

    public static double timesInteger(double value, long integer) {
        return value*integer;
    }

    public static double plusInteger(double value, long integer) {
        return value+integer;
    }

    public static double powerOfInteger(double value, long integer) {
        if (integer == 0 && 
                !Double.isNaN(value)) {
            return 1.0;
        }
        else if (integer == 1) {
            return value;
        }
        else if (integer == 2) {
            return value*value;
        }
        else if (integer == 3) {
            return value*value*value;
        }
        else if (integer == 4) {
            double sqr = value*value;
            return sqr*sqr;
        }
        else if (integer == 5) {
            double sqr = value*value;
            return sqr*sqr*value;
        }
        else if (integer == 6) {
            double sqr = value*value;
            return sqr*sqr*sqr;
        }
        //TODO: other positive integer powers for which
        //      multiplication is more efficient than pow()
        else if (integer == -1) {
            return 1/value;
        }
        else if (integer == -2) {
            return 1/value/value;
        }
        else if (integer == -3) {
            return 1/value/value/value;
        }
        else if (integer == -4) {
            double sqr = value*value;
            return 1/sqr/sqr;
        }
        else if (integer == -5) {
            double sqr = value*value;
            return 1/sqr/sqr/value;
        }
        else if (integer == -6) {
            double sqr = value*value;
            return 1/sqr/sqr/sqr;
        }
        else {
            //NOTE: this function is _really_ slow!
            return Math.pow(value,integer);
        }
    }
}
