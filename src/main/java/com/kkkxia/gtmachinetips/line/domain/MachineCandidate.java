package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Captured machine snapshot; it is a draft until the notebook saves it as a MachineEntry. */
public record MachineCandidate(MachineHost host, String machineKey, String machineName, String recipeMapId,
    @Nullable ItemStack machineIcon, MachineOverclockProfile overclockProfile) {

    public MachineCandidate {
        Objects.requireNonNull(host, "host");
        machineKey = Objects.toString(machineKey, "");
        machineName = Objects.toString(machineName, "");
        recipeMapId = Objects.toString(recipeMapId, "");
        machineIcon = machineIcon == null ? null : machineIcon.copy();
        overclockProfile = overclockProfile == null ? MachineOverclockProfile.unknown() : overclockProfile;
    }

    public MachineCandidate(MachineHost host, String machineKey, String machineName, String recipeMapId) {
        this(host, machineKey, machineName, recipeMapId, null, MachineOverclockProfile.unknown());
    }

    public MachineCandidate(MachineHost host, String machineKey, String machineName, String recipeMapId,
        @Nullable ItemStack machineIcon) {
        this(host, machineKey, machineName, recipeMapId, machineIcon, MachineOverclockProfile.unknown());
    }
}
