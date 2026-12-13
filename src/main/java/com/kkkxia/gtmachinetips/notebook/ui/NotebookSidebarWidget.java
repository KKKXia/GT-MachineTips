package com.kkkxia.gtmachinetips.notebook.ui;

import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Collapsible line selector; one widget variant for each width. */
@SideOnly(Side.CLIENT)
public class NotebookSidebarWidget extends Widget<NotebookSidebarWidget> implements Interactable {

    private static final int HEADER_HEIGHT = 30;
    private static final int ROW_HEIGHT = 32;
    private static final int FOOTER_HEIGHT = 54;

    private final LineClientState state;
    private final NotebookUiState ui;
    private final boolean expanded;

    public NotebookSidebarWidget(LineClientState state, NotebookUiState ui, boolean expanded) {
        this.state = state;
        this.ui = ui;
        this.expanded = expanded;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        int height = getArea().height;
        NotebookDraw.rect(0, 0, width, height, NotebookDraw.BG);
        NotebookDraw.rect(width - 1, 0, 1, height, NotebookDraw.BORDER);
        if (!expanded) {
            drawCollapsed(height);
            return;
        }

        NotebookDraw.text(
            StatCollector.translateToLocal("gui.gtmachinetips.notebook.lines"),
            10,
            9,
            0.75f,
            NotebookDraw.MUTED,
            false);
        drawChevron(width - 20, 8, true);

        int visibleRows = visibleRows();
        if (state.lineCount() == 0) {
            NotebookDraw.text(
                StatCollector.translateToLocal("gui.gtmachinetips.notebook.no_lines"),
                10,
                HEADER_HEIGHT + 8,
                0.7f,
                NotebookDraw.MUTED,
                false);
        } else {
            int start = Math.min(ui.sidebarScroll(), Math.max(0, state.lineCount() - visibleRows));
            for (int row = 0; row < visibleRows; row++) {
                int index = start + row;
                if (index >= state.lineCount()) break;
                drawLineRow(index, HEADER_HEIGHT + row * ROW_HEIGHT);
            }
        }
        drawFooterActions(height);
    }

    private void drawCollapsed(int height) {
        drawChevron(6, 8, false);
        int count = Math.min(state.lineCount(), 10);
        for (int i = 0; i < count; i++) {
            ProductionLine line = state.lineAt(i);
            if (line == null) continue;
            boolean selected = line.id()
                .equals(state.selectedLineIdForUi());
            NotebookDraw.rect(8, 32 + i * 16, 8, 2, selected ? NotebookDraw.BLUE : NotebookDraw.BORDER);
        }
        if (count == 0) {
            NotebookDraw.text("·", 10, 34, 0.7f, NotebookDraw.MUTED, false);
        }
    }

    private void drawLineRow(int index, int y) {
        ProductionLine line = state.lineAt(index);
        if (line == null) return;
        int width = getArea().width;
        boolean selected = line.id()
            .equals(state.selectedLineIdForUi());
        if (selected) {
            NotebookDraw.rect(0, y, width - 1, ROW_HEIGHT - 2, 0x332F81F7);
            NotebookDraw.rect(0, y, 2, ROW_HEIGHT - 2, NotebookDraw.BLUE);
        }
        NotebookDraw.text(
            NotebookDraw.trim(line.name(), width - 30, 0.72f),
            10,
            y + 7,
            0.72f,
            selected ? NotebookDraw.TEXT : 0xFFC9D1D9,
            false);
        String count = StatCollector
            .translateToLocalFormatted("gui.gtmachinetips.notebook.machine_count", line.machineCount());
        NotebookDraw.text(NotebookDraw.trim(count, width - 30, 0.62f), 10, y + 19, 0.62f, NotebookDraw.MUTED, false);

        LineClientState.EditLockInfo lock = state.editLockInfo(line.id());
        if (lock != null && lock.locked()) {
            int color = lock.self() ? NotebookDraw.GREEN : NotebookDraw.AMBER;
            NotebookDraw.rect(width - 12, y + 13, 4, 4, color);
        }
    }

    private void drawFooterActions(int height) {
        int baseY = height - FOOTER_HEIGHT;
        NotebookDraw.rect(0, baseY, getArea().width - 1, 1, NotebookDraw.BORDER);
        boolean canCreate = state.canCreate() && !state.isBusy()
            && !state.isCapturing()
            && state.activeEditLockLineId() == null;
        boolean hasLine = state.hasSelection();
        boolean busy = state.isBusy() || state.isCapturing();
        boolean locked = hasLine && state.isEditLockedByOther(state.selectedLineIdForUi());
        drawAction(
            0,
            baseY + 4,
            "gui.gtmachinetips.notebook.new_line",
            canCreate ? NotebookDraw.GREEN : NotebookDraw.MUTED);
        drawAction(
            0,
            baseY + 20,
            "gui.gtmachinetips.notebook.rename_line",
            hasLine && !busy && !locked ? NotebookDraw.TEXT : NotebookDraw.MUTED);
        drawAction(
            0,
            baseY + 36,
            "gui.gtmachinetips.notebook.delete_line",
            hasLine && !busy && !locked ? NotebookDraw.RED : NotebookDraw.MUTED);
    }

    private void drawAction(int x, int y, String key, int color) {
        NotebookDraw.text(
            NotebookDraw.trim(StatCollector.translateToLocal(key), getArea().width - 14, 0.65f),
            x + 10,
            y,
            0.65f,
            color,
            false);
    }

    private void drawChevron(int x, int y, boolean left) {
        NotebookDraw.text(left ? "<" : ">", x, y, 0.9f, NotebookDraw.MUTED, false);
    }

    private int visibleRows() {
        return Math.max(1, (getArea().height - HEADER_HEIGHT - FOOTER_HEIGHT) / ROW_HEIGHT);
    }

    @Override
    public @NotNull Interactable.Result onMousePressed(int mouseButton) {
        if (mouseButton != 0) return Result.STOP;
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        int width = getArea().width;
        int height = getArea().height;
        if (!expanded) {
            if (NotebookDraw.inside(mx, my, 0, 0, width, HEADER_HEIGHT)) {
                ui.toggleSidebar();
            } else if (state.lineCount() > 0) {
                ui.toggleSidebar();
            }
            return Result.SUCCESS;
        }

        if (NotebookDraw.inside(mx, my, width - 24, 0, 24, HEADER_HEIGHT)) {
            ui.toggleSidebar();
            return Result.SUCCESS;
        }

        int footerY = height - FOOTER_HEIGHT;
        if (my >= footerY + 4) {
            int action = (my - footerY - 4) / 16;
            if (action == 0) {
                if (state.canCreate() && !state.isBusy()
                    && !state.isCapturing()
                    && state.activeEditLockLineId() == null) {
                    state.beginCreate();
                }
            } else if (action == 1) {
                if (state.hasSelection() && !isLockedByOther() && !state.isBusy() && !state.isCapturing()) {
                    state.beginEdit();
                }
            } else if (action == 2) {
                if (state.hasSelection() && !isLockedByOther() && !state.isBusy() && !state.isCapturing()) {
                    state.beginDelete();
                }
            }
            return Result.SUCCESS;
        }

        if (my >= HEADER_HEIGHT && my < footerY && state.lineCount() > 0) {
            int visibleRows = visibleRows();
            int start = Math.min(ui.sidebarScroll(), Math.max(0, state.lineCount() - visibleRows));
            int row = (my - HEADER_HEIGHT) / ROW_HEIGHT;
            int index = start + row;
            if (row >= 0 && row < visibleRows && index < state.lineCount()) {
                ProductionLine line = state.lineAt(index);
                if (line != null && !isOtherLockActive(line.id())) {
                    state.selectLineAt(index);
                    ui.selectMachine("");
                }
            }
        }
        return Result.SUCCESS;
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        if (!expanded || state.lineCount() == 0) return false;
        int visibleRows = visibleRows();
        int max = Math.max(0, state.lineCount() - visibleRows);
        int next = ui.sidebarScroll() - scrollDirection.modifier;
        next = Math.max(0, Math.min(max, next));
        if (next == ui.sidebarScroll()) return false;
        ui.sidebarScroll(next);
        return true;
    }

    private boolean isLockedByOther() {
        return state.hasSelection() && state.isEditLockedByOther(state.selectedLineIdForUi());
    }

    private boolean isOtherLockActive(java.util.UUID lineId) {
        return state.activeEditLockLineId() != null && !state.activeEditLockLineId()
            .equals(lineId);
    }
}
