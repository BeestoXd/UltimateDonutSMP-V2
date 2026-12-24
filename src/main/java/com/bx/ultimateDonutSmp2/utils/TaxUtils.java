package com.bx.ultimateDonutSmp2.utils;

import java.math.BigDecimal;

/** A share of a payment that nobody gets (#452). */
public final class TaxUtils {

    private TaxUtils() {
    }

    /** The tax on an amount, rounded to cents. */
    public static double of(double amount, double percent) {
        if (!(amount > 0D) || !(percent > 0D)) {
            return 0D;
        }
        return Math.round(amount * Math.min(100D, percent)) / 100D;
    }

    /** 2 for 2.0 and 2.5 for 2.50. */
    public static String formatPercent(double percent) {
        return BigDecimal.valueOf(Math.clamp(percent, 0D, 100D)).stripTrailingZeros().toPlainString();
    }
}
