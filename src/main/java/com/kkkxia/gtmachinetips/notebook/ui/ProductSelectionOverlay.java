package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.List;

import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Modal multi-select list for primary and secondary recipe outputs. */
@SideOnly(Side.CLIENT)
public final class ProductSelectionOverlay extends Widget<ProductSelectionOverlay> implements Interactable {

    private static final int CARD_W = 390;
    private static final int ROW_H = 20;
    private static final int HEADER_H = 28;
    private static final int FOOTER_H = 26;
    private static final int PADDING = 8;

    private final LineClientState state;

    public ProductSelectionOverlay(LineClientState state) {
        this.state = state;
        sizeRel(1f);
        setEnabledIf(w -> state.isProductSelectionOpen() && state.isMachineEditing());
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        int height = getArea().height;
        NotebookDraw.rect(0, 0, width, height, 0xC0000000);

        List<RecipeProduct> outputs = state.machineRecipeOutputs();
        int cardH = HEADER_H + Math.max(1, outputs.size()) * ROW_H + FOOTER_H + PADDING * 2;
        int cardX = (width - CARD_W) / 2;
        int cardY = Math.max(4, (height - cardH) / 2);
        NotebookDraw.roundedRect(cardX, cardY, CARD_W, cardH, 6, NotebookDraw.BORDER);
        NotebookDraw.roundedRect(cardX + 1, cardY + 1, CARD_W - 2, cardH - 2, 5, NotebookDraw.SURFACE);

        NotebookDraw.text(
            StatCollector.translateToLocal("gui.gtmachinetips.machine.product_selection_title"),
            cardX + PADDING + 2,
            cardY + PADDING + 2,
            0.66f,
            NotebookDraw.TEXT,
            false);
        drawCloseButton(cardX, cardY, cardH);

        if (outputs.isEmpty()) {
            NotebookDraw.text(
                StatCollector.translateToLocal("gui.gtmachinetips.notebook.product_none"),
                cardX + PADDING + 2,
                cardY + HEADER_H + PADDING,
                0.58f,
                NotebookDraw.MUTED,
                false);
            return;
        }

        int rowY = cardY + HEADER_H + PADDING;
        for (int i = 0; i < outputs.size(); i++) {
            int y = rowY + i * ROW_H;
            drawRow(outputs.get(i), i, cardX + PADDING, y, CARD_W - PADDING * 2);
        }

        NotebookDraw.text(
            NotebookDraw.trim(
                StatCollector.translateToLocal("gui.gtmachinetips.machine.product_selection_hint"),
                CARD_W - 16,
                0.48f),
            cardX + PADDING,
            cardY + cardH - FOOTER_H + 1,
            0.48f,
            NotebookDraw.MUTED,
            false);
    }

    private void drawRow(RecipeProduct product, int index, int x, int y, int width) {
        NotebookDraw.roundedRect(x, y, width, ROW_H - 2, 3, NotebookDraw.SURFACE_ALT);
        if (product.isItem()) {
            GuiDraw.drawItem(product.item(), x + 2, y + 2, 14, 14, 0);
        } else {
            GuiDraw.drawFluidTexture(product.fluid(), x + 2, y + 2, 14, 14, 0);
        }
        String label = product.displayName();
        if (product.chance() < 1.0D) {
            label += " (" + Math.round(product.chance() * 100.0D) + "%)";
        }
        NotebookDraw.text(NotebookDraw.trim(label, width - 100, 0.52f), x + 20, y + 5, 0.52f, NotebookDraw.TEXT, false);
        drawToggle(x + width - 88, y + 2, "gui.gtmachinetips.machine.product_main", index, false);
        drawToggle(x + width - 44, y + 2, "gui.gtmachinetips.machine.product_secondary", index, true);
    }

    private void drawToggle(int x, int y, String labelKey, int index, boolean secondary) {
        boolean selected = state.isMachineProductSelected(index, secondary);
        int color = selected ? (secondary ? NotebookDraw.AMBER : NotebookDraw.GREEN) : NotebookDraw.BORDER;
        NotebookDraw.roundedRect(x, y, 40, 16, 3, color);
        NotebookDraw.text(
            StatCollector.translateToLocal(labelKey),
            x + (40 - NotebookDraw.textWidth(StatCollector.translateToLocal(labelKey), 0.52f)) / 2,
            y + 4,
            0.52f,
            selected ? 0xFF0D1117 : NotebookDraw.MUTED,
            false);
    }

    private void drawCloseButton(int cardX, int cardY, int cardH) {
        int x = cardX + CARD_W - 48;
        int y = cardY + PADDING;
        NotebookDraw.roundedRect(x, y, 40, 16, 3, NotebookDraw.BLUE);
        String label = StatCollector.translateToLocal("gui.gtmachinetips.machine.product_selection_close");
        NotebookDraw.text(label, x + (40 - NotebookDraw.textWidth(label, 0.52f)) / 2, y + 4, 0.52f, 0xFFFFFFFF, false);
    }

    private static int cardHeight(int outputCount) {
        return HEADER_H + Math.max(1, outputCount) * ROW_H + FOOTER_H + PADDING * 2;
    }

    private static int cardY(int height, int cardHeight) {
        return Math.max(4, (height - cardHeight) / 2);
    }

    @Override
    public @NotNull Interactable.Result onMousePressed(int mouseButton) {
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        int width = getArea().width;
        int height = getArea().height;
        List<RecipeProduct> outputs = state.machineRecipeOutputs();
        int cardH = cardHeight(outputs.size());
        int cardX = (width - CARD_W) / 2;
        int cardY = cardY(height, cardH);

        if (mouseButton == 0 && mx >= cardX + CARD_W - 48
            && mx < cardX + CARD_W - 8
            && my >= cardY + PADDING
            && my < cardY + PADDING + 16) {
            state.closeProductSelection();
            return Result.SUCCESS;
        }

        if (!NotebookDraw.inside(mx, my, cardX, cardY, CARD_W, cardH)) {
            state.closeProductSelection();
            return Result.SUCCESS;
        }

        int rowY = cardY + HEADER_H + PADDING;
        for (int i = 0; i < outputs.size(); i++) {
            int y = rowY + i * ROW_H;
            int mainX = cardX + CARD_W - PADDING - 88;
            int secondaryX = cardX + CARD_W - PADDING - 44;
            if (my >= y + 2 && my < y + 18) {
                if (mx >= mainX && mx < mainX + 40) {
                    state.toggleMachineProduct(i, false);
                    return Result.SUCCESS;
                }
                if (mx >= secondaryX && mx < secondaryX + 40) {
                    state.toggleMachineProduct(i, true);
                    return Result.SUCCESS;
                }
            }
        }
        return Result.SUCCESS;
    }
}
