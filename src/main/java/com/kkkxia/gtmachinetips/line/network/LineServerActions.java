package com.kkkxia.gtmachinetips.line.network;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.kkkxia.gtmachinetips.item.EngineeringNotebookItem;
import com.kkkxia.gtmachinetips.line.domain.LineValidationException;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.store.LineNbt;
import com.kkkxia.gtmachinetips.line.store.LineStore;

/** Server-side line operations, always executed from the tick END task queue. */
public final class LineServerActions {

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");
    private static final Consumer<String> WARN = message -> LOG.warn(message);

    private LineServerActions() {}

    public static void requestLines(EntityPlayerMP player) {
        if (!canUse(player)) return;
        LineStore store = LineStore.get();
        if (store == null) return;
        LineNetwork.sendLinesSnapshot(
            player,
            new LinesSnapshotMessage(LineNbt.writeLines(store.getLines()), store.getStoreRevision()));
    }

    public static void saveLine(EntityPlayerMP player, SaveLineMessage message) {
        if (!canUse(player)) {
            sendSaveResult(player, message.requestId(), false, LineMessages.NOT_HOLDING_NOTEBOOK, null, 0L);
            return;
        }
        LineStore store = LineStore.get();
        if (store == null) {
            sendSaveResult(player, message.requestId(), false, LineMessages.SERVER_UNAVAILABLE, null, 0L);
            return;
        }

        ProductionLine line;
        try {
            line = LineNbt.readLine(message.line(), WARN);
        } catch (RuntimeException e) {
            LOG.warn("Rejecting malformed line from {}", player.getCommandSenderName(), e);
            sendSaveResult(player, message.requestId(), false, LineMessages.INVALID, null, store.getStoreRevision());
            return;
        }

        try {
            ProductionLine saved = store.saveLine(line, message.targetRevision());
            sendSaveResult(player, message.requestId(), true, LineMessages.SAVED, saved, store.getStoreRevision());
        } catch (LineValidationException e) {
            ProductionLine current = store.getLine(line.id());
            sendSaveResult(
                player,
                message.requestId(),
                false,
                LineMessages.keyForCode(e.code()),
                current,
                store.getStoreRevision());
        } catch (RuntimeException e) {
            LOG.warn("Failed to save line for {}", player.getCommandSenderName(), e);
            sendSaveResult(player, message.requestId(), false, LineMessages.INVALID, null, store.getStoreRevision());
        }
    }

    public static void deleteLine(EntityPlayerMP player, DeleteLineMessage message) {
        if (!canUse(player)) {
            sendDeleteResult(
                player,
                message.requestId(),
                false,
                LineMessages.NOT_HOLDING_NOTEBOOK,
                message.lineId(),
                0L);
            return;
        }
        LineStore store = LineStore.get();
        if (store == null) {
            sendDeleteResult(player, message.requestId(), false, LineMessages.SERVER_UNAVAILABLE, message.lineId(), 0L);
            return;
        }

        UUID lineId;
        try {
            lineId = UUID.fromString(message.lineId());
        } catch (IllegalArgumentException e) {
            sendDeleteResult(
                player,
                message.requestId(),
                false,
                LineMessages.INVALID,
                message.lineId(),
                store.getStoreRevision());
            return;
        }

        try {
            store.deleteLine(lineId, message.targetRevision());
            sendDeleteResult(
                player,
                message.requestId(),
                true,
                LineMessages.DELETED,
                lineId.toString(),
                store.getStoreRevision());
        } catch (LineValidationException e) {
            sendDeleteResult(
                player,
                message.requestId(),
                false,
                LineMessages.keyForCode(e.code()),
                lineId.toString(),
                store.getStoreRevision());
        } catch (RuntimeException e) {
            LOG.warn("Failed to delete line {} for {}", lineId, player.getCommandSenderName(), e);
            sendDeleteResult(
                player,
                message.requestId(),
                false,
                LineMessages.INVALID,
                lineId.toString(),
                store.getStoreRevision());
        }
    }

    private static void sendSaveResult(EntityPlayerMP player, int requestId, boolean success, String key,
        ProductionLine line, long revision) {
        LineNetwork.sendSaveResult(
            player,
            new SaveLineResultMessage(
                requestId,
                success,
                key,
                line == null ? null : LineNbt.writeLine(line),
                revision));
    }

    private static void sendDeleteResult(EntityPlayerMP player, int requestId, boolean success, String key,
        String lineId, long revision) {
        LineNetwork.sendDeleteResult(player, new DeleteLineResultMessage(requestId, success, key, lineId, revision));
    }

    private static boolean canUse(EntityPlayerMP player) {
        MinecraftServer server = MinecraftServer.getServer();
        if (player == null || server == null || !server.getConfigurationManager().playerEntityList.contains(player)) {
            return false;
        }
        ItemStack held = player.getHeldItem();
        return held != null && held.getItem() instanceof EngineeringNotebookItem;
    }
}
