package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiRecipeButton;
import codechicken.nei.recipe.ICraftingHandler;
import codechicken.nei.recipe.RecipeHandlerRef;
import codechicken.nei.recipe.widget.RecipeWidget;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.util.GTRecipe;
import gregtech.nei.GTNEIDefaultHandler;

/** Native NEI recipe widget embedded in the notebook canvas. */
@SideOnly(Side.CLIENT)
public final class NotebookNeiRecipeWidget extends RecipeWidget {

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");

    private NotebookNeiRecipeWidget(RecipeHandlerRef ref) {
        super(ref);
        showAsWidget(true);
        update();
    }

    public static NotebookNeiRecipeWidget create(String recipeMapId, RecipeCard card) {
        if (card == null || recipeMapId == null || recipeMapId.isEmpty()) {
            return null;
        }
        try {
            List<ICraftingHandler> handlers = GuiCraftingRecipe.getCraftingHandlers(recipeMapId);
            GTNEIDefaultHandler fallback = null;
            for (ICraftingHandler candidate : handlers) {
                if (!(candidate instanceof GTNEIDefaultHandler handler) || handler.getRecipeMap() == null
                    || !recipeMapId.equals(handler.getRecipeMap().unlocalizedName)
                    || handler.arecipes.isEmpty()) {
                    continue;
                }
                if (fallback == null) fallback = handler;
                boolean sameHandler = card.neiHandlerId()
                    .isEmpty()
                    || card.neiHandlerId()
                        .equals(handler.getHandlerId());
                int index = card.neiRecipeIndex();
                if (sameHandler && matchesAt(handler, index, card)) {
                    return build(handler, index);
                }
                int found = matchRecipe(handler, card);
                if (found >= 0) {
                    return build(handler, found);
                }
            }
            if (fallback == null) return null;
            int found = matchRecipe(fallback, card);
            return build(fallback, found);
        } catch (RuntimeException e) {
            LOG.debug("Native NEI recipe lookup failed for {}", recipeMapId, e);
            return null;
        }
    }

    private static NotebookNeiRecipeWidget build(GTNEIDefaultHandler handler, int recipeIndex) {
        int index = recipeIndex >= 0 && recipeIndex < handler.arecipes.size() ? recipeIndex : 0;
        return new NotebookNeiRecipeWidget(RecipeHandlerRef.of(handler, index));
    }

    private static boolean matchesAt(GTNEIDefaultHandler handler, int index, RecipeCard card) {
        if (card.outputs()
            .isEmpty()) {
            return index >= 0 && index < handler.arecipes.size();
        }
        return index >= 0 && index < handler.arecipes.size()
            && handler.arecipes.get(index) instanceof GTNEIDefaultHandler.CachedDefaultRecipe cached
            && matches(cached.mRecipe, card);
    }

    private static int matchRecipe(GTNEIDefaultHandler handler, RecipeCard card) {
        if (card.outputs()
            .isEmpty()) {
            return -1;
        }
        for (int i = 0; i < handler.arecipes.size(); i++) {
            if (handler.arecipes.get(i) instanceof GTNEIDefaultHandler.CachedDefaultRecipe cached
                && matches(cached.mRecipe, card)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean matches(GTRecipe recipe, RecipeCard card) {
        List<RecipeProduct> outputs = card.outputs();
        int index = 0;
        for (ItemStack item : recipe.mOutputs) {
            if (item == null) continue;
            if (index >= outputs.size()) return outputs.size() >= 12;
            RecipeProduct product = outputs.get(index++);
            if (!product.isItem() || !sameItem(item, product.item())) return false;
        }
        for (FluidStack fluid : recipe.mFluidOutputs) {
            if (fluid == null) continue;
            if (index >= outputs.size()) return outputs.size() >= 12;
            RecipeProduct product = outputs.get(index++);
            if (!product.isFluid() || !sameFluid(fluid, product.fluid())) return false;
        }
        return index == outputs.size();
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return first != null && second != null && ItemStack.areItemStacksEqual(first, second);
    }

    private static boolean sameFluid(FluidStack first, FluidStack second) {
        return first != null && second != null && first.isFluidEqual(second) && first.amount == second.amount;
    }

    public List<PositionedStack> outputStacks() {
        return getOutputs();
    }

    public int recipeYShift() {
        return handlerInfo.getYShift();
    }

    @Override
    public List<GuiRecipeButton> getRecipeButtons() {
        return List.of();
    }
}
