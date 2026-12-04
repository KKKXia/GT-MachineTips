package com.kkkxia.gtmachinetips.notebook.ui;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Status / control hint strip. */
@SideOnly(Side.CLIENT)
public class NotebookFooterWidget extends Widget<NotebookFooterWidget> {

    private final LineClientState state;

    public NotebookFooterWidget(LineClientState state) {
        this.state = state;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        int height = getArea().height;
        NotebookDraw.rect(0, 0, width, height, NotebookDraw.SURFACE_ALT);
        NotebookDraw.rect(0, 0, width, 1, NotebookDraw.BORDER);

        String status = state.statusText();
        if (status == null || status.isEmpty()) {
            status = state.isActiveEditLockSelf()
                ? StatCollector.translateToLocal("gui.gtmachinetips.notebook.edit_hint")
                : StatCollector.translateToLocal("gui.gtmachinetips.notebook.view_hint");
        }
        NotebookDraw.text(NotebookDraw.trim(status, width - 120, 0.7f), 8, 6, 0.7f, NotebookDraw.MUTED, false);

        String links = StatCollector.translateToLocalFormatted(
            "gui.gtmachinetips.notebook.link_count",
            state.selectedLine()
                .map(
                    line -> line.links()
                        .size())
                .orElse(0));
        NotebookDraw.text(links, width - NotebookDraw.textWidth(links, 0.7f) - 8, 6, 0.7f, NotebookDraw.MUTED, false);
    }
}
