package com.kkkxia.gtmachinetips.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;

import com.kkkxia.gtmachinetips.CommonProxy;
import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;
import com.kkkxia.gtmachinetips.tip.TerminalSelection;

public final class SelectionToggleHandler {

    private SelectionToggleHandler() {}

    public static void toggle(EntityPlayerMP player) {
        if (player == null || !(player.openContainer instanceof ContainerMachineTipsTerminal)) {
            return;
        }

        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != CommonProxy.machineTipsTerminal) {
            return;
        }

        boolean selecting = !TerminalSelection.isSelecting(held);
        TerminalSelection.setSelecting(held, selecting);

        player.inventory.markDirty();
        if (player.inventoryContainer != null) {
            player.inventoryContainer.detectAndSendChanges();
        }

        if (selecting) {
            player.addChatMessage(new ChatComponentTranslation("gtmachinetips.msg.selectingHint"));
        }
    }
}
