package com.kkkxia.gtmachinetips.line.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MachineOverclockProfileTest {

    @Test
    public void roundTripsProfileNbt() {
        MachineOverclockProfile profile = MachineOverclockProfile.standardSingle(5, 2_048L, 3);
        MachineOverclockProfile decoded = MachineOverclockProfile.readFromNbt(profile.writeToNbt());

        assertEquals(profile, decoded);
    }

    @Test
    public void missingProfileTagFallsBackToUnknown() {
        assertEquals(
            MachineOverclockProfile.unknown(),
            MachineOverclockProfile.readFromNbt(new net.minecraft.nbt.NBTTagCompound()));
    }
}
