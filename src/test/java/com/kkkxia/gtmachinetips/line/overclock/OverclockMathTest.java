package com.kkkxia.gtmachinetips.line.overclock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

public class OverclockMathTest {

    private static final RecipeCard RECIPE = new RecipeCard("test", 32L, 200, VoltageTier.LV, "");

    @Test
    public void standardMultiUsesPowerTiers() {
        OverclockResult result = OverclockMath
            .calculate(MachineOverclockProfile.standardMulti(2, 128L, 1), RECIPE, new EnergySupply(128L, 1.0D));

        assertEquals(OverclockResult.Status.OK, result.status());
        assertEquals(1, result.overclocks());
        assertEquals(128L, result.calculatedEut());
        assertEquals(100, result.calculatedDuration());
    }

    @Test
    public void standardSingleAppliesVoltageTierCap() {
        OverclockResult result = OverclockMath
            .calculate(MachineOverclockProfile.standardSingle(2, 128L, 1), RECIPE, new EnergySupply(512L, 2.0D));

        assertEquals(OverclockResult.Status.OK, result.status());
        assertTrue(result.clippedVoltage());
        assertTrue(result.clippedAmperage());
        assertEquals(1, result.overclocks());
        assertEquals(128L, result.calculatedEut());
    }

    @Test
    public void noOverclockKeepsRecipe() {
        OverclockResult result = OverclockMath
            .calculate(MachineOverclockProfile.noOverclock(1, 32L, 1), RECIPE, new EnergySupply(128L, 1.0D));

        assertEquals(OverclockResult.Status.OK, result.status());
        assertEquals(0, result.overclocks());
        assertEquals(32L, result.calculatedEut());
        assertEquals(200, result.calculatedDuration());
    }

    @Test
    public void reportsInsufficientPowerAndUnsupportedProfiles() {
        OverclockResult insufficient = OverclockMath
            .calculate(MachineOverclockProfile.standardMulti(1, 32L, 1), RECIPE, new EnergySupply(8L, 1.0D));
        assertEquals(OverclockResult.Status.INSUFFICIENT_POWER, insufficient.status());

        OverclockResult unsupported = OverclockMath
            .calculate(MachineOverclockProfile.unsupportedSpecial(1, 32L, 1), RECIPE, new EnergySupply(128L, 1.0D));
        assertEquals(OverclockResult.Status.UNSUPPORTED, unsupported.status());
        assertFalse(unsupported.hasResult());

        OverclockResult unknown = OverclockMath
            .calculate(MachineOverclockProfile.unknown(), RECIPE, new EnergySupply(128L, 1.0D));
        assertEquals(OverclockResult.Status.UNKNOWN_PROFILE, unknown.status());
    }
}
