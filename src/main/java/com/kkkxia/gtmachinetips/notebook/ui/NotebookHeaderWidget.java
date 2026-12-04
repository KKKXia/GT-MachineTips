package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.UUID;

import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** GitHub-style top bar with the global edit-lock action. */
@SideOnly(Side.CLIENT)
public class NotebookHeaderWidget extends Widget<NotebookHeaderWidget> implements Interactable {

    private final LineClientState state;

    public NotebookHeaderWidget(LineClientState state) {
        this.state = state;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        int height = getArea().height;
        NotebookDraw.rect(0, 0, width, height, NotebookDraw.SURFACE);
        NotebookDraw.rect(0, height - 1, width, 1, NotebookDraw.BORDER);

        NotebookDraw.text(
            StatCollector.translateToLocal("gui.gtmachinetips.notebook.breadcrumb"),
            8,
            4,
            0.7f,
            NotebookDraw.MUTED,
            false);

        String title = state.hasSelection() ? state.selectedTitle()
            : StatCollector.translateToLocal("gui.gtmachinetips.notebook.title");
        NotebookDraw.text(NotebookDraw.trim(title, width - 150, 1f), 8, 14, 1f, NotebookDraw.TEXT, false);

        String meta = state.hasSelection() ? state.selectedSummary()
            : StatCollector.translateToLocal("gui.gtmachinetips.notebook.empty_hint");
        NotebookDraw.text(NotebookDraw.trim(meta, width - 150, 0.7f), 8, 29, 0.7f, NotebookDraw.MUTED, false);

        int buttonWidth = 94;
        int buttonX = width - buttonWidth - 8;
        int buttonY = 14;
        boolean lockedByOther = state.hasSelection() && state.isEditLockedByOther(state.selectedLineIdForUi());
        boolean active = state.activeEditLockLineId() != null;
        boolean canStart = state.hasSelection() && !lockedByOther && !state.isBusy();
        int buttonColor = lockedByOther || (!active && !canStart) ? NotebookDraw.SURFACE_ALT : NotebookDraw.BLUE;
        if (buttonColor == NotebookDraw.SURFACE_ALT) {
            NotebookDraw.outlinedRoundedRect(
                buttonX,
                buttonY,
                buttonWidth,
                18,
                4,
                NotebookDraw.SURFACE_ALT,
                NotebookDraw.BORDER);
        } else {
            NotebookDraw.roundedRect(buttonX, buttonY, buttonWidth, 18, 4, buttonColor);
        }
        String buttonText;
        if (lockedByOther) {
            buttonText = StatCollector.translateToLocal("gui.gtmachinetips.notebook.locked");
        } else if (state.isActiveEditLockSelf()) {
            buttonText = StatCollector.translateToLocal("gui.gtmachinetips.notebook.finish_edit");
        } else if (active) {
            buttonText = StatCollector.translateToLocal("gui.gtmachinetips.notebook.cancel_edit");
        } else {
            buttonText = StatCollector.translateToLocal("gui.gtmachinetips.notebook.enter_edit");
        }
        int textColor = buttonColor == NotebookDraw.SURFACE_ALT ? NotebookDraw.MUTED : 0xFFFFFFFF;
        NotebookDraw.text(
            NotebookDraw.trim(buttonText, buttonWidth - 8, 0.75f),
            buttonX + (buttonWidth - NotebookDraw.textWidth(buttonText, 0.75f)) / 2,
            buttonY + 5,
            0.75f,
            textColor,
            false);

        if (state.hasSelection() && lockedByOther) {
            LineClientState.EditLockInfo lock = state.editLockInfo(state.selectedLineIdForUi());
            String owner = lock == null || lock.ownerName()
                .isEmpty() ? StatCollector.translateToLocal("gui.gtmachinetips.notebook.someone") : lock.ownerName();
            String lockText = StatCollector.translateToLocalFormatted("gui.gtmachinetips.notebook.locked_by", owner);
            NotebookDraw.text(
                NotebookDraw.trim(lockText, width - 130, 0.7f),
                width - NotebookDraw.textWidth(lockText, 0.7f) - 8,
                35,
                0.7f,
                NotebookDraw.AMBER,
                false);
        }
    }

    @Override
    public @NotNull Interactable.Result onMousePressed(int mouseButton) {
        if (mouseButton != 0 || !state.hasSelection() || state.isBusy()) return Result.STOP;
        int width = getArea().width;
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        if (!NotebookDraw.inside(mx, my, width - 102, 14, 94, 18)) return Result.ACCEPT;

        UUID selected = state.selectedLineIdForUi();
        if (selected == null) return Result.STOP;
        if (state.isEditLockedByOther(selected)) return Result.STOP;
        if (state.activeEditLockLineId() != null) {
            state.endEditLock();
        } else {
            state.beginEditLock(selected);
        }
        return Result.SUCCESS;
    }
}
