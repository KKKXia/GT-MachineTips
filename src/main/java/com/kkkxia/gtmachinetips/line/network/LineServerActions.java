package com.kkkxia.gtmachinetips.line.network;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.cleanroommc.modularui.factory.PlayerInventoryGuiFactory;
import com.kkkxia.gtmachinetips.item.EngineeringNotebookItem;
import com.kkkxia.gtmachinetips.line.capture.LineCaptureManager;
import com.kkkxia.gtmachinetips.line.domain.LineValidation;
import com.kkkxia.gtmachinetips.line.domain.LineValidationException;
import com.kkkxia.gtmachinetips.line.domain.MachineCandidate;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.lock.LineEditLockManager;
import com.kkkxia.gtmachinetips.line.overclock.MachineOverclockProfiles;
import com.kkkxia.gtmachinetips.line.store.LineNbt;
import com.kkkxia.gtmachinetips.line.store.LineStore;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.interfaces.tileentity.RecipeMapWorkable;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMap;

/** Server-side line operations, always executed from the tick END task queue. */
public final class LineServerActions {

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");
    private static final Consumer<String> WARN = message -> LOG.warn(message);

    private LineServerActions() {}

    public static void beginCapture(EntityPlayerMP player, BeginCaptureMessage message) {
        if (!canUse(player)) {
            LineNetwork.sendBeginCaptureResult(
                player,
                new BeginCaptureResultMessage(false, LineMessages.NOT_HOLDING_NOTEBOOK, message.lineId()));
            return;
        }
        LineStore store = LineStore.get();
        if (store == null) {
            LineNetwork.sendBeginCaptureResult(
                player,
                new BeginCaptureResultMessage(false, LineMessages.SERVER_UNAVAILABLE, message.lineId()));
            return;
        }
        UUID lineId;
        try {
            lineId = UUID.fromString(message.lineId());
        } catch (IllegalArgumentException e) {
            LineNetwork.sendBeginCaptureResult(
                player,
                new BeginCaptureResultMessage(false, LineMessages.CAPTURE_LINE_MISSING, message.lineId()));
            sendChat(player, LineMessages.CAPTURE_LINE_MISSING);
            return;
        }
        if (store.getLine(lineId) == null) {
            LineNetwork.sendBeginCaptureResult(
                player,
                new BeginCaptureResultMessage(false, LineMessages.CAPTURE_LINE_MISSING, lineId.toString()));
            sendChat(player, LineMessages.CAPTURE_LINE_MISSING);
            return;
        }
        if (LineEditLockManager.isHeldByOther(lineId, player.getUniqueID(), System.currentTimeMillis())) {
            LineNetwork.sendBeginCaptureResult(
                player,
                new BeginCaptureResultMessage(false, LineMessages.EDIT_LOCKED, lineId.toString()));
            sendChat(player, LineMessages.EDIT_LOCKED);
            return;
        }
        LineCaptureManager.begin(player.getUniqueID(), lineId);
        LineNetwork.sendBeginCaptureResult(
            player,
            new BeginCaptureResultMessage(true, LineMessages.CAPTURE_STARTED, lineId.toString()));
        sendChat(player, LineMessages.CAPTURE_STARTED);
        sendChat(player, LineMessages.CAPTURE_HINT);
    }

    public static void cancelCapture(EntityPlayerMP player) {
        if (player != null) LineCaptureManager.cancel(player.getUniqueID());
    }

    public static void acquireEditLock(EntityPlayerMP player, AcquireLineEditMessage message) {
        UUID lineId = parseLineId(message.lineId());
        if (lineId == null) {
            sendLineEditState(player, message.lineId(), "", false, LineMessages.INVALID);
            return;
        }
        if (!canUse(player)) {
            sendLineEditState(player, lineId.toString(), "", false, LineMessages.NOT_HOLDING_NOTEBOOK);
            return;
        }
        LineStore store = LineStore.get();
        if (store == null) {
            sendLineEditState(player, lineId.toString(), "", false, LineMessages.SERVER_UNAVAILABLE);
            return;
        }
        if (store.getLine(lineId) == null) {
            sendLineEditState(player, lineId.toString(), "", false, LineMessages.NOT_FOUND);
            return;
        }

        long now = System.currentTimeMillis();
        if (!LineEditLockManager.acquire(lineId, player.getUniqueID(), player.getCommandSenderName(), now)) {
            LineEditLockManager.Session owner = LineEditLockManager.get(lineId, now);
            sendLineEditState(
                player,
                lineId.toString(),
                owner == null ? "" : owner.playerName(),
                false,
                LineMessages.EDIT_LOCKED);
            return;
        }
        LineNetwork.broadcastLineEditLockState(lineId, player.getUniqueID(), player.getCommandSenderName());
    }

    public static void releaseEditLock(EntityPlayerMP player, ReleaseLineEditMessage message) {
        UUID lineId = parseLineId(message.lineId());
        if (lineId == null) {
            sendLineEditState(player, message.lineId(), "", false, LineMessages.INVALID);
            return;
        }
        if (player == null) return;

        if (LineEditLockManager.release(lineId, player.getUniqueID())) {
            LineNetwork.broadcastLineEditLockState(lineId, null, "");
            return;
        }
        LineEditLockManager.Session owner = LineEditLockManager.get(lineId, System.currentTimeMillis());
        sendLineEditState(
            player,
            lineId.toString(),
            owner == null ? "" : owner.playerName(),
            false,
            owner == null ? "" : LineMessages.EDIT_LOCKED);
    }

    public static void heartbeatEditLock(EntityPlayerMP player, LineEditHeartbeatMessage message) {
        UUID lineId = parseLineId(message.lineId());
        if (lineId == null) {
            sendLineEditState(player, message.lineId(), "", false, LineMessages.INVALID);
            return;
        }
        if (player == null) return;

        if (!canUse(player)) {
            if (LineEditLockManager.release(lineId, player.getUniqueID())) {
                LineNetwork.broadcastLineEditLockState(lineId, null, "");
            }
            sendLineEditState(player, lineId.toString(), "", false, LineMessages.NOT_HOLDING_NOTEBOOK);
            return;
        }

        long now = System.currentTimeMillis();
        if (!LineEditLockManager.heartbeat(lineId, player.getUniqueID(), now)) {
            LineEditLockManager.Session owner = LineEditLockManager.get(lineId, now);
            sendLineEditState(
                player,
                lineId.toString(),
                owner == null ? "" : owner.playerName(),
                false,
                owner == null ? "" : LineMessages.EDIT_LOCKED);
            return;
        }
        sendLineEditState(player, lineId.toString(), player.getCommandSenderName(), true, "");
    }

    private static void sendLineEditState(EntityPlayerMP player, String lineId, String ownerName, boolean self,
        String messageKey) {
        LineNetwork.sendLineEditLockState(player, new LineEditLockStateMessage(lineId, ownerName, self, messageKey));
    }

    private static UUID parseLineId(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Returns true when the click belonged to a capture session, even if the target was rejected.
     */
    public static boolean captureMachine(EntityPlayerMP player, int x, int y, int z) {
        LineCaptureManager.Session session = LineCaptureManager.get(player.getUniqueID());
        if (session == null) return false;
        if (!isHoldingNotebook(player)) {
            LineCaptureManager.cancel(player.getUniqueID());
            LineNetwork.sendCaptureResult(
                player,
                new CaptureResultMessage(
                    false,
                    LineMessages.NOT_HOLDING_NOTEBOOK,
                    session.lineId()
                        .toString(),
                    null));
            return true;
        }
        if (!player.worldObj.blockExists(x, y, z)) {
            sendChat(player, LineMessages.CAPTURE_NOT_LOADED);
            return true;
        }
        if (player.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) > 64.0D) {
            sendChat(player, LineMessages.CAPTURE_TOO_FAR);
            return true;
        }

        if (!(player.worldObj.getTileEntity(x, y, z) instanceof IGregTechTileEntity tile)) {
            sendChat(player, LineMessages.CAPTURE_NOT_GT);
            return true;
        }
        IMetaTileEntity metaTile = tile.getMetaTileEntity();
        if (metaTile == null) {
            sendChat(player, LineMessages.CAPTURE_NOT_GT);
            return true;
        }
        if (metaTile instanceof MTEHatch) {
            sendChat(player, LineMessages.CAPTURE_HATCH);
            return true;
        }
        if (!(metaTile instanceof RecipeMapWorkable) && !(metaTile instanceof MTEMultiBlockBase)) {
            sendChat(player, LineMessages.CAPTURE_NOT_GT);
            return true;
        }

        LineStore store = LineStore.get();
        if (store == null) {
            sendChat(player, LineMessages.SERVER_UNAVAILABLE);
            return true;
        }
        if (store.getLine(session.lineId()) == null) {
            LineCaptureManager.consume(player.getUniqueID());
            LineNetwork.sendCaptureResult(
                player,
                new CaptureResultMessage(
                    false,
                    LineMessages.CAPTURE_LINE_MISSING,
                    session.lineId()
                        .toString(),
                    null));
            sendChat(player, LineMessages.CAPTURE_LINE_MISSING);
            return true;
        }

        MachineHost host = new MachineHost(player.worldObj.provider.dimensionId, x, y, z);
        if (store.getLineByHost(host) != null) {
            sendChat(player, LineMessages.CAPTURE_DUPLICATE);
            return true;
        }

        LineCaptureManager.consume(player.getUniqueID());
        String machineName = metaTile.getLocalName();
        if (machineName == null || machineName.trim()
            .isEmpty()) {
            machineName = metaTile.getMetaName();
        }
        if (machineName == null || machineName.trim()
            .isEmpty()) {
            machineName = "GT machine";
        }
        RecipeMap<?> recipeMap = recipeMap(metaTile);
        String recipeMapId = recipeMap == null ? "" : recipeMap.unlocalizedName;
        if (recipeMapId.isEmpty()) {
            sendChat(player, LineMessages.CAPTURE_NO_RECIPE_MAP);
        }
        ItemStack machineIcon = null;
        try {
            ItemStack icon = metaTile.getStackForm(1);
            if (icon != null) machineIcon = icon.copy();
        } catch (RuntimeException ignored) {
            // Some custom MTEs do not expose an item form.
        }
        MachineOverclockProfile overclockProfile;
        try {
            overclockProfile = MachineOverclockProfiles.capture(metaTile, recipeMap);
        } catch (RuntimeException e) {
            LOG.warn("Failed to capture overclock profile for {} at {}", metaTile.getMetaName(), host, e);
            overclockProfile = MachineOverclockProfile.unknown();
        }
        MachineCandidate candidate = new MachineCandidate(
            host,
            truncate(metaTile.getMetaName(), LineValidation.MAX_MACHINE_KEY),
            truncate(machineName, LineValidation.MAX_MACHINE_NAME),
            truncate(recipeMapId, LineValidation.MAX_RECIPE_MAP_ID),
            machineIcon,
            overclockProfile);
        LineNetwork.sendCaptureResult(
            player,
            new CaptureResultMessage(
                true,
                "",
                session.lineId()
                    .toString(),
                candidate));
        PlayerInventoryGuiFactory.INSTANCE.openFromMainHand(player);
        return true;
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) return "";
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static RecipeMap<?> recipeMap(IMetaTileEntity metaTile) {
        if (metaTile instanceof RecipeMapWorkable workable) {
            RecipeMap<?> recipeMap = workable.getRecipeMap();
            if (recipeMap != null) return recipeMap;
            for (RecipeMap<?> available : workable.getAvailableRecipeMaps()) {
                if (available != null) return available;
            }
        } else if (metaTile instanceof MTEMultiBlockBase multiblock) {
            return multiblock.getRecipeMap();
        }
        return null;
    }

    public static boolean hasCaptureSession(EntityPlayerMP player) {
        return player != null && LineCaptureManager.get(player.getUniqueID()) != null;
    }

    public static void sendChat(EntityPlayerMP player, String key) {
        if (player != null) {
            player.addChatComponentMessage(new ChatComponentText(StatCollector.translateToLocal(key)));
        }
    }

    public static void requestLines(EntityPlayerMP player) {
        if (!canUse(player)) return;
        LineStore store = LineStore.get();
        if (store == null) return;
        LineNetwork.sendLinesSnapshot(
            player,
            new LinesSnapshotMessage(LineNbt.writeLines(store.getLines()), store.getStoreRevision()));
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, LineEditLockManager.Session> entry : LineEditLockManager.snapshot(now)
            .entrySet()) {
            LineEditLockManager.Session session = entry.getValue();
            boolean self = session.playerId()
                .equals(player.getUniqueID());
            sendLineEditState(
                player,
                entry.getKey()
                    .toString(),
                session.playerName(),
                self,
                "");
        }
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

        if (LineEditLockManager.isHeldByOther(line.id(), player.getUniqueID(), System.currentTimeMillis())) {
            sendSaveResult(
                player,
                message.requestId(),
                false,
                LineMessages.EDIT_LOCKED,
                store.getLine(line.id()),
                store.getStoreRevision());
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

        if (LineEditLockManager.isHeldByOther(lineId, player.getUniqueID(), System.currentTimeMillis())) {
            sendDeleteResult(
                player,
                message.requestId(),
                false,
                LineMessages.EDIT_LOCKED,
                lineId.toString(),
                store.getStoreRevision());
            return;
        }

        try {
            store.deleteLine(lineId, message.targetRevision());
            LineEditLockManager.forceRelease(lineId);
            LineNetwork.broadcastLineEditLockState(lineId, null, "");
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
        return player != null && server != null
            && server.getConfigurationManager().playerEntityList.contains(player)
            && isHoldingNotebook(player);
    }

    private static boolean isHoldingNotebook(EntityPlayerMP player) {
        ItemStack held = player == null ? null : player.getHeldItem();
        return held != null && held.getItem() instanceof EngineeringNotebookItem;
    }
}
