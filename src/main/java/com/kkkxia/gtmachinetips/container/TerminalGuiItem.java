package com.kkkxia.gtmachinetips.container;

import net.minecraft.item.ItemStack;

import appeng.api.implementations.guiobjects.IGuiItemObject;
import appeng.container.interfaces.IInventorySlotAware;

public class TerminalGuiItem implements IGuiItemObject, IInventorySlotAware {

    private final ItemStack stack;
    private final int slotIndex;

    public TerminalGuiItem(ItemStack stack, int slotIndex) {
        this.stack = stack;
        this.slotIndex = slotIndex;
    }

    @Override
    public ItemStack getItemStack() {
        return stack;
    }

    @Override
    public int getInventorySlot() {
        return slotIndex;
    }
}
