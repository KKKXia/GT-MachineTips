package com.kkkxia.gtmachinetips.notebook.ui;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

import gregtech.api.modularui2.GTWidgetThemes;

/**
 * Temporary shell for the rebuilt notebook. The project, note and task pages will replace it once the new store exists.
 */
public class NotebookPanel {

    public ModularPanel build() {
        ModularPanel panel = ModularPanel.defaultPanel("engineering_notebook", 220, 120);
        panel.child(
            Flow.column()
                .sizeRel(1f, 1f)
                .mainAxisAlignment(Alignment.MainAxis.CENTER)
                .crossAxisAlignment(Alignment.CrossAxis.CENTER)
                .childPadding(6)
                .child(
                    new TextWidget<>(IKey.lang("gui.gtmachinetips.notebook.title")).widthRel(1f)
                        .height(20)
                        .textAlign(Alignment.Center))
                .child(
                    new TextWidget<>(IKey.lang("gui.gtmachinetips.notebook.rebuilding")).widthRel(1f)
                        .height(20)
                        .textAlign(Alignment.Center)));
        return panel.widgetTheme(GTWidgetThemes.BACKGROUND_TERMINAL);
    }
}
