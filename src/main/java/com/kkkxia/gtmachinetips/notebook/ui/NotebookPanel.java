package com.kkkxia.gtmachinetips.notebook.ui;

import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.modularui2.GTWidgetThemes;

/** Dark GitHub-style engineering notebook shell. */
@SideOnly(Side.CLIENT)
public final class NotebookPanel {

    public static final int WIDTH = 540;
    public static final int HEIGHT = 340;

    private final LineClientState state;
    private final NotebookUiState ui = new NotebookUiState();

    public NotebookPanel(LineClientState state) {
        this.state = state;
    }

    public ModularPanel build() {
        ModularPanel panel = ModularPanel.defaultPanel("engineering_notebook", WIDTH, HEIGHT)
            .widgetTheme(GTWidgetThemes.BACKGROUND_TERMINAL);
        panel.onCloseAction(this::onClose);

        Flow expandedContent = buildContent(396, false);
        Flow collapsedContent = buildContent(508, true);

        NotebookSidebarWidget expandedSidebar = new NotebookSidebarWidget(state, ui, true);
        NotebookSidebarWidget collapsedSidebar = new NotebookSidebarWidget(state, ui, false);
        expandedSidebar.width(136)
            .height(268);
        expandedSidebar.setEnabled(!ui.sidebarCollapsed());
        expandedSidebar.setEnabledIf(w -> !ui.sidebarCollapsed());
        collapsedSidebar.width(24)
            .height(268);
        collapsedSidebar.setEnabled(ui.sidebarCollapsed());
        collapsedSidebar.setEnabledIf(w -> ui.sidebarCollapsed());
        Flow body = Flow.row()
            .width(532)
            .height(268)
            .collapseDisabledChild(true)
            .child(expandedSidebar)
            .child(collapsedSidebar)
            .child(expandedContent)
            .child(collapsedContent);

        Flow root = Flow.column()
            .width(540)
            .height(340)
            .padding(4)
            .background(new Rectangle().color(NotebookDraw.BG))
            .child(
                new NotebookHeaderWidget(state).width(532)
                    .height(46))
            .child(body)
            .child(
                new NotebookFooterWidget(state).width(532)
                    .height(18));
        panel.child(root);

        panel.child(LineEditorOverlay.buildEditor(state));
        panel.child(LineEditorOverlay.buildDelete(state));
        panel.child(MachineEditorOverlay.build(state));
        panel.child(new ProductSelectionOverlay(state));
        return panel;
    }

    private Flow buildContent(int width, boolean collapsedVariant) {
        NotebookCanvasWidget canvas = new NotebookCanvasWidget(state, ui);
        NotebookMachineListWidget machineList = new NotebookMachineListWidget(state, ui);
        canvas.width(width)
            .height(240);
        canvas.setEnabled(ui.tab() == NotebookUiState.TAB_GRAPH);
        canvas.setEnabledIf(w -> ui.tab() == NotebookUiState.TAB_GRAPH);
        machineList.width(width)
            .height(240);
        machineList.setEnabled(ui.tab() == NotebookUiState.TAB_MACHINES);
        machineList.setEnabledIf(w -> ui.tab() == NotebookUiState.TAB_MACHINES);

        Flow tabs = Flow.column()
            .width(width)
            .height(28)
            .child(
                new NotebookTabsWidget(ui).width(width)
                    .height(28));
        Flow content = Flow.column()
            .width(width)
            .height(268)
            .collapseDisabledChild(true)
            .child(tabs)
            .child(canvas)
            .child(machineList);
        content.setEnabled(collapsedVariant == ui.sidebarCollapsed());
        content.setEnabledIf(w -> collapsedVariant == ui.sidebarCollapsed());
        return content;
    }

    private void onClose() {
        if (!state.isCapturing() && !state.isRecipePickActive()) {
            state.endEditLock();
        }
        state.onScreenClosed();
    }
}
