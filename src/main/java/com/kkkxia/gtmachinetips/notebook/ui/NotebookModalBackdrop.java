package com.kkkxia.gtmachinetips.notebook.ui;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.widget.Widget;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Catches clicks behind modal cards so the canvas does not receive them. */
@SideOnly(Side.CLIENT)
public final class NotebookModalBackdrop extends Widget<NotebookModalBackdrop> implements Interactable {

    public NotebookModalBackdrop() {
        pos(0, 0);
        sizeRel(1f);
        disableThemeBackground(true);
    }

    @Override
    public @NotNull Result onMousePressed(int mouseButton) {
        return Result.SUCCESS;
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        return true;
    }
}
