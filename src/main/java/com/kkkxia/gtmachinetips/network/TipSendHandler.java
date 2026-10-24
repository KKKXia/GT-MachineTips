package com.kkkxia.gtmachinetips.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.kkkxia.gtmachinetips.CommonProxy;
import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.packet.S2CSendResult;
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

        send(player, false, TipValidation.MSG_NO_MACHINES, "");
    }

    private static void send(EntityPlayerMP player, boolean success, String key, String arg) {
        TipNetwork.INSTANCE.sendTo(new S2CSendResult(success, key, arg), player);
    }
}
