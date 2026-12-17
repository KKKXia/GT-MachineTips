package com.kkkxia.gtmachinetips.line.overclock;

import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;

import gregtech.api.util.OverclockCalculator;

/** Standard GT overclock calculation; special machine modifiers are deliberately excluded. */
public final class OverclockMath {

    private OverclockMath() {}

    public static OverclockResult calculate(MachineEntry machine) {
        return calculate(machine.overclockProfile(), machine.recipe(), machine.energy());
    }

    public static OverclockResult calculate(MachineOverclockProfile profile, RecipeCard recipe, EnergySupply supply) {
        if (profile.family() == MachineOverclockProfile.OverclockFamily.UNKNOWN) {
            return OverclockResult.unknownProfile();
        }
        if (profile.family() == MachineOverclockProfile.OverclockFamily.UNSUPPORTED_SPECIAL) {
            return OverclockResult.unsupported();
        }
        if (recipe.rawEut() <= 0L || recipe.durationTicks() < 1) {
            return OverclockResult.invalidRecipe();
        }

        long requestedAmperage = Math.max(1L, (long) Math.floor(supply.amperage()));
        boolean fractionalAmperage = Math.abs(supply.amperage() - requestedAmperage) > 0.0001D;
        long voltage = supply.voltage();
        long amperage = requestedAmperage;
        boolean clippedVoltage = false;
        boolean clippedAmperage = false;

        if (profile.ratedVoltage() > 0L && voltage > profile.ratedVoltage()) {
            voltage = profile.ratedVoltage();
            clippedVoltage = true;
        }
        if (profile.ratedAmperage() > 0 && amperage > profile.ratedAmperage()) {
            amperage = profile.ratedAmperage();
            clippedAmperage = true;
        }

        long effectivePower;
        try {
            effectivePower = Math.multiplyExact(voltage, amperage);
        } catch (ArithmeticException e) {
            return OverclockResult.invalidRecipe();
        }
        if (effectivePower < recipe.rawEut()) {
            return new OverclockResult(
                OverclockResult.Status.INSUFFICIENT_POWER,
                0,
                recipe.rawEut(),
                recipe.durationTicks(),
                effectivePower,
                clippedVoltage,
                clippedAmperage,
                fractionalAmperage);
        }

        try {
            OverclockCalculator calculator = new OverclockCalculator();
            if (profile.family() == MachineOverclockProfile.OverclockFamily.NO_OVERCLOCK) {
                calculator = OverclockCalculator.ofNoOverclock(recipe.rawEut(), recipe.durationTicks());
            } else if (profile.family() == MachineOverclockProfile.OverclockFamily.STANDARD_SINGLE) {
                calculator.setRecipeEUt(recipe.rawEut())
                    .setDuration(recipe.durationTicks())
                    .setEUt(effectivePower)
                    .setAmperage(1L)
                    .setAmperageOC(false)
                    .setMaxTierSkips(profile.maxTierSkips());
            } else {
                calculator.setRecipeEUt(recipe.rawEut())
                    .setDuration(recipe.durationTicks())
                    .setEUt(voltage)
                    .setAmperage(amperage)
                    .setAmperageOC(true)
                    .setMaxTierSkips(profile.maxTierSkips());
            }
            calculator.calculate();
            return new OverclockResult(
                OverclockResult.Status.OK,
                calculator.getPerformedOverclocks(),
                calculator.getConsumption(),
                calculator.getDuration(),
                effectivePower,
                clippedVoltage,
                clippedAmperage,
                fractionalAmperage);
        } catch (RuntimeException e) {
            return OverclockResult.invalidRecipe();
        }
    }
}
