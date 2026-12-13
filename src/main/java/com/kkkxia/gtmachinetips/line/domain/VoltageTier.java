package com.kkkxia.gtmachinetips.line.domain;

/**
 * GT voltage tiers. The standard voltages mirror {@code GTValues.V};
 */
public enum VoltageTier {

    ULV(8L),
    LV(32L),
    MV(128L),
    HV(512L),
    EV(2048L),
    IV(8192L),
    LuV(32768L),
    ZPM(131072L),
    UV(524288L),
    UHV(2097152L),
    UEV(8388608L),
    UIV(33554432L),
    UMV(134217728L),
    UXV(536870912L),
    MAX(2147483640L);

    private final long standardVoltage;

    VoltageTier(long standardVoltage) {
        this.standardVoltage = standardVoltage;
    }

    public long standardVoltage() {
        return standardVoltage;
    }

    /**
     * First standard tier at or above the value, matching GT getTier (240 -> HV).
     */
    public static VoltageTier tierForVoltage(long voltage) {
        if (voltage <= 0L) {
            return ULV;
        }
        for (VoltageTier tier : values()) {
            if (voltage <= tier.standardVoltage) {
                return tier;
            }
        }
        return MAX;
    }

    /**
     * The tier used to compare a recipe's raw power. GT treats the ULV boundary as LV for overclocking, but recipe
     * minimum tiers are still displayed as the tier containing the raw EU/t value.
     */
    public static VoltageTier tierForRecipeEut(long rawEut) {
        return tierForVoltage(Math.max(rawEut, 0L));
    }

    public static VoltageTier fromName(String name) {
        if (name == null) {
            return null;
        }
        String trimmed = name.trim();
        for (VoltageTier tier : values()) {
            if (tier.name()
                .equalsIgnoreCase(trimmed)) {
                return tier;
            }
        }
        return null;
    }
}
