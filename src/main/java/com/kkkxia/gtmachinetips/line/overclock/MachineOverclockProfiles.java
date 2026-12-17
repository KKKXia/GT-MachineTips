package com.kkkxia.gtmachinetips.line.overclock;

import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;

import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IOverclockDescriptionProvider;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.objects.overclockdescriber.EUNoOverclockDescriber;
import gregtech.api.objects.overclockdescriber.EUOverclockDescriber;
import gregtech.api.objects.overclockdescriber.OverclockDescriber;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTUtility;

/** Captures a stable overclock profile from a live machine; special machines are marked unsupported. */
public final class MachineOverclockProfiles {

    private MachineOverclockProfiles() {}

    public static MachineOverclockProfile capture(IMetaTileEntity metaTile, RecipeMap<?> recipeMap) {
        if (metaTile == null) return MachineOverclockProfile.unknown();

        if (metaTile instanceof IOverclockDescriptionProvider provider) {
            OverclockDescriber describer = provider.getOverclockDescriber();
            if (describer == null) return MachineOverclockProfile.unknown();
            if (metaTile instanceof MTEBasicMachine basic && describer.getClass() == EUOverclockDescriber.class) {
                int tier = describer.getTier();
                int amperage = basic.mAmperage > 0 ? basic.mAmperage : recipeMap == null ? 1 : recipeMap.getAmperage();
                return MachineOverclockProfile.standardSingle(tier, voltage(tier), Math.max(1, amperage));
            }
            if (describer.getClass() == EUNoOverclockDescriber.class) {
                int tier = describer.getTier();
                int amperage = recipeMap == null ? 1 : recipeMap.getAmperage();
                return MachineOverclockProfile.noOverclock(tier, voltage(tier), Math.max(1, amperage));
            }
            return MachineOverclockProfile.unsupportedSpecial(describer.getTier(), voltage(describer.getTier()), 0);
        }

        if (metaTile instanceof MTEMultiBlockBase multi) {
            long ratedVoltage = multi.getAverageInputVoltage();
            boolean singleAmp = multi.mEnergyHatches.size() == 1 && multi.getExoticEnergyHatches()
                .isEmpty();
            int ratedAmperage = singleAmp ? 1 : safeInt(multi.getMaxInputAmps());
            int tier = ratedVoltage > 0L ? GTUtility.getTier(ratedVoltage) : (int) multi.getInputVoltageTier();
            return MachineOverclockProfile.standardMulti(tier, ratedVoltage, ratedAmperage);
        }

        return MachineOverclockProfile.unknown();
    }

    private static long voltage(int tier) {
        int index = Math.max(0, Math.min(tier, GTValues.V.length - 1));
        return GTValues.V[index];
    }

    private static int safeInt(long value) {
        if (value <= 0L) return 0;
        if (value >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        return (int) value;
    }
}
