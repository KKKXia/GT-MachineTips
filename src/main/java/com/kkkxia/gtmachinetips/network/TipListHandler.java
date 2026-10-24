package com.kkkxia.gtmachinetips.network;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.packet.S2CTipDetail;
import com.kkkxia.gtmachinetips.network.packet.S2CTipsList;
import com.kkkxia.gtmachinetips.tip.MachineTip;
import com.kkkxia.gtmachinetips.tip.TipMachine;
import com.kkkxia.gtmachinetips.tip.TipStore;
import com.kkkxia.gtmachinetips.tip.TipSummary;

public final class TipListHandler {

    private static final int MAX_TIPS = 64;
    private static final int PREVIEW_LENGTH = 80;
    private static final int MAX_MACHINE_NAME_LENGTH = 32;

    private TipListHandler() {}

    public static void handleRequest(EntityPlayerMP player) {
        if (!(player.openContainer instanceof ContainerMachineTipsTerminal)) {
            return;
        }
        TipStore store = TipStore.get();
        if (store == null) {
            return;
        }

        String playerName = player.getCommandSenderName();
        List<MachineTip> tips = store.getTips(playerName);
        int count = Math.min(tips.size(), MAX_TIPS);

        List<TipSummary> summaries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            MachineTip tip = tips.get(i);
            String preview = tip.getContent() == null ? "" : tip.getContent();
            preview = preview.replace('\n', ' ')
                .replace('\r', ' ');
            if (preview.length() > PREVIEW_LENGTH) {
                preview = preview.substring(0, PREVIEW_LENGTH);
            }
            String machineNameFallback = tip.getMachineNameFallback();
            if (machineNameFallback != null && machineNameFallback.length() > MAX_MACHINE_NAME_LENGTH) {
                machineNameFallback = machineNameFallback.substring(0, MAX_MACHINE_NAME_LENGTH);
            }
            TipMachine first = tip.getFirstMachine();
            summaries.add(
                new TipSummary(
                    tip.getId(),
                    tip.getSender(),
                    tip.getMachineNameKey(),
                    machineNameFallback,
                    first == null ? 0 : first.getDimension(),
                    first == null ? 0 : first.getX(),
                    first == null ? 0 : first.getY(),
                    first == null ? 0 : first.getZ(),
                    preview,
                    tip.isRead(),
                    tip.getMachines()
                        .size()));
        }

        TipNetwork.INSTANCE.sendTo(new S2CTipsList(summaries), player);
    }

    public static void handleDetail(EntityPlayerMP player, UUID id) {
        if (!(player.openContainer instanceof ContainerMachineTipsTerminal)) {
            return;
        }
        TipStore store = TipStore.get();
        if (store == null) {
            return;
        }

        MachineTip tip = store.findTip(id, player.getCommandSenderName());
        if (tip != null) {
            TipNetwork.INSTANCE.sendTo(new S2CTipDetail(tip.getId(), tip.getContent(), tip.getMachines()), player);
        }
    }

    public static void handleDelete(EntityPlayerMP player, UUID id) {
        TipStore store = TipStore.get();
        if (store == null) {
            return;
        }
        store.deleteTip(id, player.getCommandSenderName());
        // The terminal also needs the refreshed list, the cover GUI relies on its synced values instead.
        if (player.openContainer instanceof ContainerMachineTipsTerminal) {
            handleRequest(player);
        }
        MachineTipsStateSender.send(player);
    }

    public static void handleMarkRead(EntityPlayerMP player, UUID id) {
        TipStore store = TipStore.get();
        if (store != null) {
            store.markRead(id, player.getCommandSenderName());
        }
    }
}
