package com.kkkxia.gtmachinetips.client.nei;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.kkkxia.gtmachinetips.line.recipe.GtRecipePool;
import com.kkkxia.gtmachinetips.line.recipe.RecipeCandidate;

import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiUsageRecipe;
import codechicken.nei.recipe.ICraftingHandler;
import codechicken.nei.recipe.IUsageHandler;
import codechicken.nei.recipe.RecipeCatalysts;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.nei.GTNEIDefaultHandler;

/** Client-only NEI query facade; copies results and never opens a GUI. Call on the client thread. */
@SideOnly(Side.CLIENT)
public final class NeiRecipeLookup {

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");

    private NeiRecipeLookup() {}

    public static boolean isAvailable() {
        return Loader.isModLoaded("NotEnoughItems");
    }

    /** Finds GT recipes producing the stack; non-GT handlers have no EU/t/duration and are skipped. */
    public static List<RecipeCandidate> findByOutput(ItemStack output) {
        if (output == null || !isAvailable()) {
            return List.of();
        }
        Map<String, RecipeCandidate> unique = new LinkedHashMap<>();
        try {
            for (ICraftingHandler handler : GuiCraftingRecipe.getCraftingHandlers("item", output)) {
                if (handler instanceof GTNEIDefaultHandler gtHandler) {
                    collect(gtHandler, unique);
                }
            }
        } catch (RuntimeException e) {
            LOG.warn("NEI output recipe lookup failed", e);
        }
        return List.copyOf(unique.values());
    }

    /** Finds a machine's recipes, preferring NEI catalysts and falling back to the GT RecipeMap. */
    public static List<RecipeCandidate> findByMachine(ItemStack machine) {
        if (machine == null) {
            return List.of();
        }
        Map<String, RecipeCandidate> unique = new LinkedHashMap<>();
        if (isAvailable()) {
            try {
                for (IUsageHandler handler : GuiUsageRecipe.getUsageHandlers("item", machine)) {
                    if (handler instanceof GTNEIDefaultHandler gtHandler
                        && RecipeCatalysts.containsCatalyst(gtHandler, machine)) {
                        collect(gtHandler, unique);
                    }
                }
            } catch (RuntimeException e) {
                LOG.warn("NEI catalyst recipe lookup failed", e);
            }
        }
        if (unique.isEmpty()) {
            for (RecipeCandidate candidate : GtRecipePool.forMachineStack(machine)) {
                unique.putIfAbsent(candidate.fingerprint(), candidate);
            }
        }
        return List.copyOf(unique.values());
    }

    /** Direct GT RecipeMap lookup; does not need NEI. */
    public static List<RecipeCandidate> findByRecipeMapId(String recipeMapId) {
        return GtRecipePool.byMapId(recipeMapId);
    }

    private static void collect(GTNEIDefaultHandler handler, Map<String, RecipeCandidate> unique) {
        for (int index = 0; index < handler.arecipes.size(); index++) {
            if (!(handler.arecipes.get(index) instanceof GTNEIDefaultHandler.CachedDefaultRecipe cachedRecipe)) {
                continue;
            }
            RecipeCandidate candidate = GtRecipePool.fromGtRecipe(
                handler.getRecipeMap(),
                cachedRecipe.mRecipe,
                handler.getHandlerId(),
                index,
                handler.getRecipeTabName());
            if (candidate != null) {
                unique.putIfAbsent(candidate.fingerprint(), candidate);
            }
        }
    }
}
