package com.kkkxia.gtmachinetips.notebook.ui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Purely client-side shell state for the engineering notebook. */
@SideOnly(Side.CLIENT)
public final class NotebookUiState {

    public static final int TAB_GRAPH = 0;
    public static final int TAB_MACHINES = 1;

    private int tab = TAB_GRAPH;
    private boolean sidebarCollapsed;
    private int sidebarScroll;
    private int machineScroll;
    private String selectedMachineId = "";

    public int tab() {
        return tab;
    }

    public void tab(int tab) {
        this.tab = tab == TAB_MACHINES ? TAB_MACHINES : TAB_GRAPH;
    }

    public boolean sidebarCollapsed() {
        return sidebarCollapsed;
    }

    public void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
    }

    public int sidebarScroll() {
        return sidebarScroll;
    }

    public void sidebarScroll(int value) {
        sidebarScroll = Math.max(0, value);
    }

    public int machineScroll() {
        return machineScroll;
    }

    public void machineScroll(int value) {
        machineScroll = Math.max(0, value);
    }

    public String selectedMachineId() {
        return selectedMachineId;
    }

    public void selectMachine(String machineId) {
        selectedMachineId = machineId == null ? "" : machineId;
    }
}
