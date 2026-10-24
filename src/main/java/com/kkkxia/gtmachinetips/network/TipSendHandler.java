package com.kkkxia.gtmachinetips.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import com.kkkxia.gtmachinetips.CommonProxy;
import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.packet.S2CSendResult;
import com.kkkxia.gtmachinetips.tip.MachineTip;
import com.kkkxia.gtmachinetips.tip.TipStore;
import com.kkkxia.gtmachinetips.tip.TipValidation;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public final class TipSendHandler {

    private TipSendHandler() {}

    public static void handle(EntityPlayerMP player, String recipientRaw, String contentRaw) {
        if (!(player.openContainer instanceof ContainerMachineTipsTerminal container)) {
            send(player, false, TipValidation.MSG_NO_TERMINAL, "");
            return;
        }

        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != CommonProxy.machineTipsTerminal) {
            send(player, false, TipValidation.MSG_NO_TERMINAL, "");
            return;
        }

        TileEntity tile = container.getMachineTile();
        if (!(tile instanceof IGregTechTileEntity gtTile) || gtTile.getMetaTileEntity() == null
            || tile.getWorldObj() == null) {
            send(player, false, TipValidation.MSG_MACHINE_INVALID, "");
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

        TipStore store = TipStore.get();
        if (store == null) {
            send(player, false, TipValidation.MSG_MACHINE_INVALID, "");
            return;
        }
        if (store.isFull(recipient)) {
            send(player, false, TipValidation.MSG_INBOX_FULL, recipient);
            return;
        }

        IMetaTileEntity mte = gtTile.getMetaTileEntity();
        String key = mte.getLocalNameKey();
        String fallback = mte.getLocalName();

        MachineTip tip = MachineTip.create(
            player.getCommandSenderName(),
            recipient,
            tile.getWorldObj().provider.dimensionId,
            tile.xCoord,
            tile.yCoord,
            tile.zCoord,
            key,
            fallback,
            content);
        if (!store.addTip(tip)) {
            send(player, false, TipValidation.MSG_INBOX_FULL, recipient);
            return;
        }

        send(player, true, TipValidation.MSG_SENT, recipient);
    }

    private static void send(EntityPlayerMP player, boolean success, String key, String arg) {
        TipNetwork.INSTANCE.sendTo(new S2CSendResult(success, key, arg), player);
    }
}
