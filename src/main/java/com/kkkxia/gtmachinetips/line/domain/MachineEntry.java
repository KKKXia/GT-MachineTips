package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

/**
 * One machine host in a production line. Machine name/key are display snapshots; no TileEntity or ItemStack is kept.
 * Canvas coordinates are the node position on the line board.
 */
public record MachineEntry(UUID id, MachineHost host, @Nullable String machineKey, @Nullable String machineName,
    @Nullable String recipeMapId, RecipeCard recipe, EnergySupply energy, int canvasX, int canvasY, long createdAt,
    long updatedAt, long revision) {

    public MachineEntry {
        Objects.requireNonNull(id, "");
        Objects.requireNonNull(host, "");
        machineKey = Objects.toString(machineKey, "");
        machineName = Objects.toString(machineName, "");
        recipeMapId = Objects.toString(recipeMapId, "");
        Objects.requireNonNull(recipe, "");
        Objects.requireNonNull(energy, "");
    }

    public static MachineEntry create(MachineHost host, String machineKey, String machineName, RecipeCard recipe,
        EnergySupply energy, long now) {
        return create(host, machineKey, machineName, "", recipe, energy, 0, 0, now);
    }

    public static MachineEntry create(MachineHost host, String machineKey, String machineName, String recipeMapId,
        RecipeCard recipe, EnergySupply energy, long now) {
        return create(host, machineKey, machineName, recipeMapId, recipe, energy, 0, 0, now);
    }

    public static MachineEntry create(MachineHost host, String machineKey, String machineName, String recipeMapId,
        RecipeCard recipe, EnergySupply energy, int canvasX, int canvasY, long now) {
        return new MachineEntry(
            UUID.randomUUID(),
            host,
            machineKey,
            machineName,
            recipeMapId,
            recipe,
            energy,
            canvasX,
            canvasY,
            now,
            now,
            1L);
    }

    public MachineEntry withRecipe(RecipeCard newRecipe, long now) {
        return new MachineEntry(
            id,
            host,
            machineKey,
            machineName,
            recipeMapId,
            newRecipe,
            energy,
            canvasX,
            canvasY,
            createdAt,
            now,
            revision + 1L);
    }

    public MachineEntry withEnergy(EnergySupply newEnergy, long now) {
        return new MachineEntry(
            id,
            host,
            machineKey,
            machineName,
            recipeMapId,
            recipe,
            newEnergy,
            canvasX,
            canvasY,
            createdAt,
            now,
            revision + 1L);
    }

    public MachineEntry withCanvasPosition(int newCanvasX, int newCanvasY, long now) {
        return new MachineEntry(
            id,
            host,
            machineKey,
            machineName,
            recipeMapId,
            recipe,
            energy,
            newCanvasX,
            newCanvasY,
            createdAt,
            now,
            revision + 1L);
    }

    public MachineEntry withContent(MachineHost newHost, String newMachineKey, String newMachineName,
        String newRecipeMapId, RecipeCard newRecipe, EnergySupply newEnergy, int newCanvasX, int newCanvasY,
        long newCreatedAt, long newUpdatedAt, long newRevision) {
        return new MachineEntry(
            id,
            newHost,
            newMachineKey,
            newMachineName,
            newRecipeMapId,
            newRecipe,
            newEnergy,
            newCanvasX,
            newCanvasY,
            newCreatedAt,
            newUpdatedAt,
            newRevision);
    }

    public boolean sameContent(MachineEntry other) {
        return other != null && host.equals(other.host)
            && machineKey.equals(other.machineKey)
            && machineName.equals(other.machineName)
            && recipeMapId.equals(other.recipeMapId)
            && recipe.equals(other.recipe)
            && energy.equals(other.energy)
            && canvasX == other.canvasX
            && canvasY == other.canvasY;
    }
}
