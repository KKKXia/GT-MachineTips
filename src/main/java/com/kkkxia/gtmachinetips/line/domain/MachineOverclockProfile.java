package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;

import net.minecraft.nbt.NBTTagCompound;

import org.jetbrains.annotations.Nullable;

/** Snapshot of a machine's standard overclock behavior; no live tile or GTRecipe reference is kept. */
public record MachineOverclockProfile(OverclockFamily family, int tier, long ratedVoltage, int ratedAmperage,
    int maxTierSkips) {

    public enum OverclockFamily {
        STANDARD_SINGLE,
        STANDARD_MULTI,
        NO_OVERCLOCK,
        UNSUPPORTED_SPECIAL,
        UNKNOWN
    }

    public MachineOverclockProfile {
        Objects.requireNonNull(family, "");
        tier = Math.max(0, Math.min(tier, 15));
        ratedVoltage = Math.max(0L, ratedVoltage);
        ratedAmperage = Math.max(0, ratedAmperage);
        maxTierSkips = Math.max(1, maxTierSkips);
    }

    public static MachineOverclockProfile unknown() {
        return new MachineOverclockProfile(OverclockFamily.UNKNOWN, 0, 0L, 0, 1);
    }

    public static MachineOverclockProfile standardSingle(int tier, long ratedVoltage, int ratedAmperage) {
        return new MachineOverclockProfile(OverclockFamily.STANDARD_SINGLE, tier, ratedVoltage, ratedAmperage, 1);
    }

    public static MachineOverclockProfile standardMulti(int tier, long ratedVoltage, int ratedAmperage) {
        return new MachineOverclockProfile(OverclockFamily.STANDARD_MULTI, tier, ratedVoltage, ratedAmperage, 1);
    }

    public static MachineOverclockProfile noOverclock(int tier, long ratedVoltage, int ratedAmperage) {
        return new MachineOverclockProfile(OverclockFamily.NO_OVERCLOCK, tier, ratedVoltage, ratedAmperage, 1);
    }

    public static MachineOverclockProfile unsupportedSpecial(int tier, long ratedVoltage, int ratedAmperage) {
        return new MachineOverclockProfile(OverclockFamily.UNSUPPORTED_SPECIAL, tier, ratedVoltage, ratedAmperage, 1);
    }

    public boolean hasStandardLogic() {
        return family == OverclockFamily.STANDARD_SINGLE || family == OverclockFamily.STANDARD_MULTI;
    }

    public NBTTagCompound writeToNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("family", family.name());
        tag.setInteger("tier", tier);
        tag.setLong("ratedVoltage", ratedVoltage);
        tag.setInteger("ratedAmperage", ratedAmperage);
        tag.setInteger("maxTierSkips", maxTierSkips);
        return tag;
    }

    public static @Nullable MachineOverclockProfile readFromNbt(NBTTagCompound tag) {
        if (tag == null) return null;
        OverclockFamily family;
        try {
            family = OverclockFamily.valueOf(tag.getString("family"));
        } catch (IllegalArgumentException e) {
            return unknown();
        }
        return new MachineOverclockProfile(
            family,
            tag.getInteger("tier"),
            tag.getLong("ratedVoltage"),
            tag.getInteger("ratedAmperage"),
            tag.getInteger("maxTierSkips"));
    }
}
