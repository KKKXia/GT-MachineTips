package com.kkkxia.gtmachinetips.line.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class EnergySupplyTest {

    @Test
    public void computesPowerAsVoltageTimesAmperage() {
        EnergySupply supply = new EnergySupply(512L, 2.0D);
        assertEquals(1024.0D, supply.eut(), 0.0001D);
    }

    @Test
    public void acceptsFractionalAverageCurrent() {
        EnergySupply supply = new EnergySupply(32L, 0.25D);
        assertEquals(8.0D, supply.eut(), 0.0001D);
    }

    @Test
    public void rejectsInvalidVoltageAndAmperage() {
        assertThrows(IllegalArgumentException.class, () -> new EnergySupply(0L, 1.0D));
        assertThrows(IllegalArgumentException.class, () -> new EnergySupply(-1L, 1.0D));
        assertThrows(IllegalArgumentException.class, () -> new EnergySupply(32L, 0.0D));
        assertThrows(IllegalArgumentException.class, () -> new EnergySupply(32L, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new EnergySupply(32L, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> new EnergySupply(32L, -1.0D));
    }
}
