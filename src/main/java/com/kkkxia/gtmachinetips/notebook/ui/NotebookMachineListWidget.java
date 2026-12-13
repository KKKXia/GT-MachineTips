package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.List;
import java.util.Locale;

import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Compact machine list for the second tab. */
@SideOnly(Side.CLIENT)
public class NotebookMachineListWidget extends Widget<NotebookMachineListWidget> implements Interactable {

    private static final int HEADER = 24;
    private static final int ROW = 30;

    private final LineClientState state;
    private final NotebookUiState ui;

    public NotebookMachineListWidget(LineClientState state, NotebookUiState ui) {
        this.state = state;
        this.ui = ui;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        int height = getArea().height;
        NotebookDraw.rect(0, 0, width, height, NotebookDraw.BG);
        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null) {
            NotebookDraw.text(
                StatCollector.translateToLocal("gui.gtmachinetips.notebook.pick_line"),
                (width - NotebookDraw
                    .textWidth(StatCollector.translateToLocal("gui.gtmachinetips.notebook.pick_line"), 0.7f)) / 2,
                height / 2,
                0.7f,
                NotebookDraw.MUTED,
                false);
            return;
        }

        NotebookDraw.rect(0, HEADER - 1, width, 1, NotebookDraw.BORDER);
        NotebookDraw.text(
            StatCollector.translateToLocal("gui.gtmachinetips.notebook.machine"),
            8,
            8,
            0.6f,
            NotebookDraw.MUTED,
            false);
        NotebookDraw.text(
            StatCollector.translateToLocal("gui.gtmachinetips.notebook.recipe"),
            width / 2 + 6,
            8,
            0.6f,
            NotebookDraw.MUTED,
            false);
        NotebookDraw.text(
            StatCollector.translateToLocal("gui.gtmachinetips.notebook.supply"),
            width - 70,
            8,
            0.6f,
            NotebookDraw.MUTED,
            false);

        List<MachineEntry> machines = line.machines();
        int visible = Math.max(1, (height - HEADER) / ROW);
        int start = Math.min(ui.machineScroll(), Math.max(0, machines.size() - visible));
        if (machines.isEmpty()) {
            NotebookDraw.text(
                StatCollector.translateToLocal("gui.gtmachinetips.machine.empty"),
                8,
                HEADER + 8,
                0.65f,
                NotebookDraw.MUTED,
                false);
            return;
        }
        for (int i = 0; i < visible; i++) {
            int index = start + i;
            if (index >= machines.size()) break;
            MachineEntry machine = machines.get(index);
            int y = HEADER + i * ROW;
            NotebookDraw.rect(0, y, width, ROW - 1, index % 2 == 0 ? 0x33161B22 : 0x22161B22);
            boolean selected = machine.id()
                .toString()
                .equals(ui.selectedMachineId());
            if (selected) NotebookDraw.rect(0, y, 2, ROW - 1, NotebookDraw.BLUE);
            String name = machine.machineName()
                .isEmpty() ? machine.machineKey() : machine.machineName();
            NotebookDraw
                .text(NotebookDraw.trim(name, width / 2 - 18, 0.65f), 8, y + 6, 0.65f, NotebookDraw.TEXT, false);
            String recipe = machine.recipe()
                .name();
            NotebookDraw.text(
                NotebookDraw.trim(
                    recipe == null || recipe.isEmpty()
                        ? StatCollector.translateToLocal("gui.gtmachinetips.notebook.no_recipe")
                        : recipe,
                    width / 2 - 12,
                    0.55f),
                width / 2 + 6,
                y + 8,
                0.55f,
                NotebookDraw.MUTED,
                false);
            String supply = String.format(
                Locale.ROOT,
                "%sA × %sV",
                trim(
                    machine.energy()
                        .amperage()),
                machine.energy()
                    .voltage());
            NotebookDraw.text(NotebookDraw.trim(supply, 76, 0.55f), width - 72, y + 8, 0.55f, NotebookDraw.BLUE, false);
            NotebookDraw.text(
                Integer.toString(
                    line.links()
                        .stream()
                        .mapToInt(link -> link.involves(machine.id()) ? 1 : 0)
                        .sum()),
                width - 14,
                y + 18,
                0.5f,
                NotebookDraw.MUTED,
                false);
        }
    }

    @Override
    public @NotNull Interactable.Result onMousePressed(int mouseButton) {
        if (mouseButton != 0) return Result.STOP;
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null || my < HEADER) return Result.ACCEPT;
        int index = ui.machineScroll() + (my - HEADER) / ROW;
        if (index < 0 || index >= line.machineCount()) return Result.ACCEPT;
        MachineEntry machine = line.machines()
            .get(index);
        ui.selectMachine(
            machine.id()
                .toString());
        if (state.isActiveEditLockSelf()) state.beginMachineEditAt(index);
        return Result.SUCCESS;
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null) return false;
        int visible = Math.max(1, (getArea().height - HEADER) / ROW);
        int max = Math.max(0, line.machineCount() - visible);
        int next = Math.max(0, Math.min(max, ui.machineScroll() - scrollDirection.modifier));
        if (next == ui.machineScroll()) return false;
        ui.machineScroll(next);
        return true;
    }

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.001) return Long.toString(Math.round(value));
        return String.format(Locale.ROOT, "%.1f", value);
    }

}
