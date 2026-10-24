package com.kkkxia.gtmachinetips.network;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.kkkxia.gtmachinetips.CommonProxy;
import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.packet.S2CSendResult;
import com.kkkxia.gtmachinetips.tip.MachineTip;
import com.kkkxia.gtmachinetips.tip.TerminalSelection;
import com.kkkxia.gtmachinetips.tip.TipMachine;
import com.kkkxia.gtmachinetips.tip.TipStore;
import com.kkkxia.gtmachinetips.tip.TipValidation;

public final class TipSendHandler {

    private TipSendHandler() {}

    public static void handle(EntityPlayerMP player, String recipientRaw, String contentRaw) {
        if (!(player.openContainer instanceof ContainerMachineTipsTerminal)) {
            send(player, false, TipValidation.MSG_NO_TERMINAL, "");
            return;
        }

        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != CommonProxy.machineTipsTerminal) {
            send(player, false, TipValidation.MSG_NO_TERMINAL, "");
            return;
        }

        String recipient = TipValidation.trim(recipientRaw);
        String content = TipValidation.trim(contentRaw);

        String error = TipValidation.validateRecipient(recipient);
        if (error != null) {
            send(player, false, error, recipient);
            return;
        }

        error = TipValidation.validateContent(content);
        if (error != null) {
            send(player, false, error, recipient);
            return;
        }

        List<TipMachine> machines = TerminalSelection.getMachines(held);
        if (machines.isEmpty()) {
            send(player, false, TipValidation.MSG_NO_MACHINES, "");
            return;
        }

        TipStore store = TipStore.get();
        if (store == null || store.isFull(recipient)) {
            send(player, false, TipValidation.MSG_INBOX_FULL, recipient);
            return;
        }

        MachineTip tip = MachineTip.create(player.getCommandSenderName(), recipient, machines, content);
        if (!store.addTip(tip)) {
            send(player, false, TipValidation.MSG_INBOX_FULL, recipient);
            return;
        }

        TerminalSelection.clear(held);
        player.inventory.markDirty();
        if (player.inventoryContainer != null) {
            player.inventoryContainer.detectAndSendChanges();
        }

        send(player, true, TipValidation.MSG_SENT, recipient);

        EntityPlayerMP recipientPlayer = MachineTipsStateSender.findOnline(recipient);
        if (recipientPlayer != null) {
            MachineTipsStateSender.send(recipientPlayer);
        }
    }

    private static void send(EntityPlayerMP player, boolean success, String key, String arg) {
        TipNetwork.INSTANCE.sendTo(new S2CSendResult(success, key, arg), player);
    }
}
