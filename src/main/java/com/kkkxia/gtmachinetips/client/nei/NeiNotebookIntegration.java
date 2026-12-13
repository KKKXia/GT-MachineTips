package com.kkkxia.gtmachinetips.client.nei;

import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.GuiOpenEvent;

import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.recipe.GtRecipePool;
import com.kkkxia.gtmachinetips.line.recipe.RecipeCandidate;
import com.kkkxia.gtmachinetips.notebook.LineClientState;
import com.kkkxia.gtmachinetips.notebook.ui.NotebookCanvasWidget;

import codechicken.nei.event.NEIRegisterHandlerInfosEvent;
import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiOverlayButton;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.GuiRecipeButton;
import codechicken.nei.recipe.RecipeHandlerRef;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.recipe.RecipeMap;
import gregtech.nei.GTNEIDefaultHandler;

/** Client-only NEI bridge: opens a machine's recipe map and turns its overlay button into a notebook writer. */
@SideOnly(Side.CLIENT)
public final class NeiNotebookIntegration {

    public static boolean openRecipePool(String recipeMapId) {
        if (recipeMapId == null || recipeMapId.isEmpty()) return false;
        try {
            return GuiCraftingRecipe.openRecipeGui(recipeMapId);
        } catch (RuntimeException e) {
            return false;
        }
    }

    @SubscribeEvent
    public void onHandlerInfos(NEIRegisterHandlerInfosEvent event) {
        NotebookCanvasWidget.invalidateNativeRecipeCache();
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        LineClientState state = LineClientState.get();
        if (!state.isRecipePickActive()) return;
        GuiScreen gui = event.gui;
        if (gui == null || gui instanceof GuiRecipe<?>) return;
        state.cancelRecipePick();
    }

    @SubscribeEvent
    public void onRecipeButtons(GuiRecipeButton.UpdateRecipeButtonsEvent.Post event) {
        LineClientState state = LineClientState.get();
        if (!state.canAcceptNeiRecipe()) return;
        if (!(event.gui instanceof GuiRecipe<?>gui)) return;
        if (!(event.handlerRef.handler instanceof GTNEIDefaultHandler handler)) return;
        if (!state.recipePickMapId()
            .equals(recipeMapId(handler))) {
            return;
        }

        for (int i = 0; i < event.buttonList.size(); i++) {
            GuiRecipeButton button = event.buttonList.get(i);
            if (button instanceof GuiOverlayButton overlay) {
                event.buttonList
                    .set(i, new NotebookOverlayButton(gui, event.handlerRef, overlay.xPosition, overlay.yPosition));
                return;
            }
        }

        int x = Math.min(166, event.width) - GuiRecipeButton.BUTTON_WIDTH;
        int y = event.height - GuiRecipeButton.BUTTON_HEIGHT - 6;
        event.buttonList.add(new NotebookOverlayButton(gui, event.handlerRef, x, y));
    }

    private static String recipeMapId(GTNEIDefaultHandler handler) {
        RecipeMap<?> recipeMap = handler.getRecipeMap();
        return recipeMap == null ? "" : recipeMap.unlocalizedName;
    }

    private static final class NotebookOverlayButton extends GuiOverlayButton {

        private final GuiRecipe<?> recipeGui;

        private NotebookOverlayButton(GuiRecipe<?> recipeGui, RecipeHandlerRef handlerRef, int x, int y) {
            super(null, handlerRef, x, y);
            this.recipeGui = recipeGui;
            this.enabled = true;
        }

        @Override
        public List<String> handleTooltip(List<String> currenttip) {
            currenttip.add(StatCollector.translateToLocal("gui.gtmachinetips.recipe.write"));
            return currenttip;
        }

        @Override
        public Map<String, String> handleHotkeys(int mousex, int mousey, Map<String, String> hotkeys) {
            return hotkeys;
        }

        @Override
        public void lastKeyTyped(char keyChar, int keyID) {}

        @Override
        protected List<GuiOverlayButton.ItemOverlayState> ingredientsOverlay() {
            List<GuiOverlayButton.ItemOverlayState> overlays = super.ingredientsOverlay();
            this.enabled = true;
            return overlays;
        }

        @Override
        public void mouseReleased(int mouseX, int mouseY) {
            RecipeCard card = selectedCard();
            if (card == null) return;
            LineClientState.get()
                .acceptNeiRecipe(card);
            Minecraft.getMinecraft()
                .displayGuiScreen(this.recipeGui.prevGui);
        }

        private RecipeCard selectedCard() {
            if (!(this.handlerRef.handler instanceof GTNEIDefaultHandler handler)) return null;
            int index = this.handlerRef.recipeIndex;
            if (index < 0 || index >= handler.arecipes.size()
                || !(handler.arecipes.get(index) instanceof GTNEIDefaultHandler.CachedDefaultRecipe cached)) {
                return null;
            }
            RecipeCandidate candidate = GtRecipePool.fromGtRecipe(
                handler.getRecipeMap(),
                cached.mRecipe,
                handler.getHandlerId(),
                index,
                handler.getRecipeTabName());
            return candidate == null ? null
                : candidate.toRecipeCard()
                    .orElse(null);
        }
    }
}
