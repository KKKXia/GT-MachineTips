package com.kkkxia.gtmachinetips.line.domain;

/**
 * A recorded energy supply, not a live measurement and not the recipe demand. The display form is amperage × voltage.
 */
public record EnergySupply(long voltage, double amperage) {

    public static final double MAX_AMPERAGE = 1_000_000.0D;

    public EnergySupply {
        if (voltage <= 0L || voltage > VoltageTier.MAX.standardVoltage()) {
            throw new IllegalArgumentException("voltage");
        }
        if (!Double.isFinite(amperage) || amperage <= 0.0D || amperage > MAX_AMPERAGE) {
            throw new IllegalArgumentException("amperage");
        }
    }

    public double eut() {
        return voltage * amperage;
    }
}
