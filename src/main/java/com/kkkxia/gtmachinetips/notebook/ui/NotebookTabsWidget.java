package com.kkkxia.gtmachinetips.notebook.ui;

import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Graph / machine-list tab strip. */
@SideOnly(Side.CLIENT)
public class NotebookTabsWidget extends Widget<NotebookTabsWidget> implements Interactable {

    private static final int TAB_WIDTH = 72;

    private final NotebookUiState ui;

    public NotebookTabsWidget(NotebookUiState ui) {
        this.ui = ui;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        NotebookDraw.rect(0, 0, width, getArea().height, NotebookDraw.SURFACE);
        NotebookDraw.rect(0, getArea().height - 1, width, 1, NotebookDraw.BORDER);
        drawTab(0, "gui.gtmachinetips.notebook.graph_tab", ui.tab() == NotebookUiState.TAB_GRAPH);
        drawTab(TAB_WIDTH, "gui.gtmachinetips.notebook.machines_tab", ui.tab() == NotebookUiState.TAB_MACHINES);
    }

    private void drawTab(int x, String key, boolean selected) {
        int height = getArea().height;
        String text = StatCollector.translateToLocal(key);
        if (selected) {
            NotebookDraw.rect(x, height - 2, TAB_WIDTH, 2, NotebookDraw.BLUE);
        }
        NotebookDraw.text(
            text,
            x + (TAB_WIDTH - NotebookDraw.textWidth(text, 0.8f)) / 2,
            (height - 8) / 2,
            0.8f,
            selected ? NotebookDraw.TEXT : NotebookDraw.MUTED,
            false);
    }

    @Override
    public @NotNull Interactable.Result onMousePressed(int mouseButton) {
        if (mouseButton != 0) return Result.STOP;
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        if (my < 0 || my >= getArea().height) return Result.ACCEPT;
        if (mx >= 0 && mx < TAB_WIDTH) {
            ui.tab(NotebookUiState.TAB_GRAPH);
            return Result.SUCCESS;
        }
        if (mx >= TAB_WIDTH && mx < TAB_WIDTH * 2) {
            ui.tab(NotebookUiState.TAB_MACHINES);
            return Result.SUCCESS;
        }
        return Result.ACCEPT;
    }
}
