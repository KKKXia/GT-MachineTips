package com.kkkxia.gtmachinetips.line.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.RecipeMapWorkable;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;

/**
 * Common GT RecipeMap access; the client NEI adapter reuses {@link #fromGtRecipe} for its query results.
 */
public final class GtRecipePool {

    private GtRecipePool() {}

    public static List<RecipeCandidate> all(RecipeMap<?> recipeMap) {
        if (recipeMap == null) {
            return List.of();
        }
        Map<String, RecipeCandidate> unique = new LinkedHashMap<>();
        for (GTRecipe recipe : recipeMap.getAllRecipes()) {
            if (recipe == null || recipe.mHidden || recipe.mFakeRecipe) {
                continue;
            }
            RecipeCandidate candidate = fromGtRecipe(recipeMap, recipe, "", -1, "");
            if (candidate != null) {
                unique.putIfAbsent(candidate.fingerprint(), candidate);
            }
        }
        return List.copyOf(unique.values());
    }

    public static List<RecipeCandidate> byMapId(String recipeMapId) {
        if (recipeMapId == null || recipeMapId.isEmpty()) {
            return List.of();
        }
        return all(RecipeMap.ALL_RECIPE_MAPS.get(recipeMapId));
    }

    public static List<RecipeCandidate> forMachine(IMetaTileEntity metaTileEntity) {
        if (!(metaTileEntity instanceof RecipeMapWorkable workable)) {
            return List.of();
        }
        Map<String, RecipeCandidate> unique = new LinkedHashMap<>();
        for (RecipeMap<?> recipeMap : workable.getAvailableRecipeMaps()) {
            for (RecipeCandidate candidate : all(recipeMap)) {
                unique.putIfAbsent(candidate.fingerprint(), candidate);
            }
        }
        RecipeMap<?> primaryMap = workable.getRecipeMap();
        if (unique.isEmpty() && primaryMap != null) {
            for (RecipeCandidate candidate : all(primaryMap)) {
                unique.putIfAbsent(candidate.fingerprint(), candidate);
            }
        }
        return List.copyOf(unique.values());
    }

    public static List<RecipeCandidate> forMachineStack(ItemStack machineStack) {
        if (machineStack == null) {
            return List.of();
        }
        IMetaTileEntity metaTileEntity = ItemMachines.getMetaTileEntity(machineStack);
        return forMachine(metaTileEntity);
    }

    /** Converts one GT recipe; mEUt includes the map amperage, so the tier uses mEUt / amperage. */
    public static RecipeCandidate fromGtRecipe(RecipeMap<?> recipeMap, GTRecipe recipe, String handlerId,
        int recipeIndex, String displayPrefix) {
        if (recipeMap == null || recipe == null) {
            return null;
        }
        int amperage = Math.max(1, recipeMap.getAmperage());
        long rawEut = Math.max(0L, (long) recipe.mEUt);
        int duration = Math.max(1, recipe.mDuration);
        String mapName = translate(recipeMap.unlocalizedName);
        String prefix = displayPrefix == null || displayPrefix.trim()
            .isEmpty() ? mapName : displayPrefix.trim();
        String outputName = firstOutputName(recipe);
        String displayName = outputName.isEmpty() ? prefix : prefix + " · " + outputName;
        return new RecipeCandidate(
            displayName,
            recipeMap.unlocalizedName,
            handlerId,
            recipeIndex,
            rawEut,
            duration,
            amperage,
            VoltageTier.tierForRecipeEut(rawEut / amperage),
            copyItems(recipe.mInputs),
            copyItems(recipe.mOutputs),
            itemOutputChances(recipe),
            copyFluids(recipe.mFluidInputs),
            copyFluids(recipe.mFluidOutputs),
            fluidOutputChances(recipe));
    }

    private static String firstOutputName(GTRecipe recipe) {
        if (recipe.mOutputs != null) {
            for (ItemStack stack : recipe.mOutputs) {
                if (stack != null) {
                    return stack.getDisplayName();
                }
            }
        }
        if (recipe.mFluidOutputs != null) {
            for (FluidStack stack : recipe.mFluidOutputs) {
                if (stack != null && stack.getFluid() != null) {
                    return stack.getLocalizedName();
                }
            }
        }
        return "";
    }

    private static String translate(String key) {
        if (key == null || key.isEmpty()) {
            return "";
        }
        String localized = StatCollector.translateToLocal(key);
        return localized == null || localized.equals(key) ? key : localized;
    }

    private static List<ItemStack> copyItems(ItemStack[] source) {
        if (source == null || source.length == 0) {
            return List.of();
        }
        List<ItemStack> copy = new ArrayList<>(source.length);
        for (ItemStack stack : source) {
            if (stack != null) {
                copy.add(stack.copy());
            }
        }
        return List.copyOf(copy);
    }

    private static List<FluidStack> copyFluids(FluidStack[] source) {
        if (source == null || source.length == 0) {
            return List.of();
        }
        List<FluidStack> copy = new ArrayList<>(source.length);
        for (FluidStack stack : source) {
            if (stack != null) {
                copy.add(stack.copy());
            }
        }
        return List.copyOf(copy);
    }

    private static List<Float> itemOutputChances(GTRecipe recipe) {
        if (recipe.mOutputs == null || recipe.mOutputs.length == 0) return List.of();
        List<Float> result = new ArrayList<>(recipe.mOutputs.length);
        for (int i = 0; i < recipe.mOutputs.length; i++) {
            if (recipe.mOutputs[i] != null) {
                result.add(chance(recipe.getOutputChance(i)));
            }
        }
        return List.copyOf(result);
    }

    private static List<Float> fluidOutputChances(GTRecipe recipe) {
        if (recipe.mFluidOutputs == null || recipe.mFluidOutputs.length == 0) return List.of();
        List<Float> result = new ArrayList<>(recipe.mFluidOutputs.length);
        for (int i = 0; i < recipe.mFluidOutputs.length; i++) {
            if (recipe.mFluidOutputs[i] != null) {
                result.add(chance(recipe.getFluidOutputChance(i)));
            }
        }
        return List.copyOf(result);
    }

    private static float chance(int value) {
        return Math.max(0.0F, Math.min(1.0F, value / 10_000.0F));
    }
}
