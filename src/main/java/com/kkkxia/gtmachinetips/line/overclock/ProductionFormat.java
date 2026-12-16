package com.kkkxia.gtmachinetips.line.overclock;

import java.util.Locale;

/** Compact number formatting shared by node widgets and previews. */
public final class ProductionFormat {

    private ProductionFormat() {}

    public static String rate(double perSecond) {
        if (perSecond >= 100.0D) return String.format(Locale.ROOT, "%.0f", perSecond);
        if (perSecond >= 10.0D) return String.format(Locale.ROOT, "%.1f", perSecond);
        if (perSecond >= 1.0D) return String.format(Locale.ROOT, "%.2f", perSecond);
        return String.format(Locale.ROOT, "%.3f", perSecond);
    }
}
