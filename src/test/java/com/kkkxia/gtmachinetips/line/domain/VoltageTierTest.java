package com.kkkxia.gtmachinetips.line.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class VoltageTierTest {

    @Test
    public void standardVoltageBoundariesMatchGtRanges() {
        assertEquals(VoltageTier.ULV, VoltageTier.tierForVoltage(8L));
        assertEquals(VoltageTier.LV, VoltageTier.tierForVoltage(9L));
        assertEquals(VoltageTier.LV, VoltageTier.tierForVoltage(32L));
        assertEquals(VoltageTier.MV, VoltageTier.tierForVoltage(33L));
        assertEquals(VoltageTier.HV, VoltageTier.tierForVoltage(240L));
        assertEquals(VoltageTier.HV, VoltageTier.tierForVoltage(512L));
        assertEquals(VoltageTier.EV, VoltageTier.tierForVoltage(513L));
        assertEquals(VoltageTier.MAX, VoltageTier.tierForVoltage(VoltageTier.MAX.standardVoltage()));
    }

    @Test
    public void recipeTierUsesRawEut() {
        assertEquals(VoltageTier.ULV, VoltageTier.tierForRecipeEut(0L));
        assertEquals(VoltageTier.ULV, VoltageTier.tierForRecipeEut(8L));
        assertEquals(VoltageTier.LV, VoltageTier.tierForRecipeEut(9L));
        assertEquals(VoltageTier.HV, VoltageTier.tierForRecipeEut(480L));
    }

    @Test
    public void namesRoundTrip() {
        assertEquals(VoltageTier.HV, VoltageTier.fromName("hv"));
        assertEquals(VoltageTier.LuV, VoltageTier.fromName(" LuV "));
        assertNull(VoltageTier.fromName("not-a-tier"));
        assertNull(VoltageTier.fromName(null));
    }
}
