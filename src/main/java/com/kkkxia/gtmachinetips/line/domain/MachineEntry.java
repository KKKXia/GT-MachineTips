package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

/**
 * One machine host in a production line. Machine name/key are display snapshots; no TileEntity or ItemStack is kept.
 */
public record MachineEntry(UUID id, MachineHost host, @Nullable String machineKey, @Nullable String machineName,
    RecipeCard recipe, EnergySupply energy, long createdAt, long updatedAt, long revision) {

    public MachineEntry {
        Objects.requireNonNull(id, "");
        Objects.requireNonNull(host, "");
        machineKey = Objects.toString(machineKey, "");
        machineName = Objects.toString(machineName, "");
        Objects.requireNonNull(recipe, "");
        Objects.requireNonNull(energy, "");
    }

    public static MachineEntry create(MachineHost host, String machineKey, String machineName, RecipeCard recipe,
        EnergySupply energy, long now) {
        return new MachineEntry(UUID.randomUUID(), host, machineKey, machineName, recipe, energy, now, now, 1L);
    }

    public MachineEntry withRecipe(RecipeCard newRecipe, long now) {
        return new MachineEntry(id, host, machineKey, machineName, newRecipe, energy, createdAt, now, revision + 1L);
    }

    public MachineEntry withEnergy(EnergySupply newEnergy, long now) {
        return new MachineEntry(id, host, machineKey, machineName, recipe, newEnergy, createdAt, now, revision + 1L);
    }

    public MachineEntry withContent(MachineHost newHost, String newMachineKey, String newMachineName,
        RecipeCard newRecipe, EnergySupply newEnergy, long newCreatedAt, long newUpdatedAt, long newRevision) {
        return new MachineEntry(
            id,
            newHost,
            newMachineKey,
            newMachineName,
            newRecipe,
            newEnergy,
            newCreatedAt,
            newUpdatedAt,
            newRevision);
    }

    public boolean sameContent(MachineEntry other) {
        return other != null && host.equals(other.host)
            && machineKey.equals(other.machineKey)
            && machineName.equals(other.machineName)
            && recipe.equals(other.recipe)
            && energy.equals(other.energy);
    }
}
