package com.kkkxia.gtmachinetips.line.network;

import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.kkkxia.gtmachinetips.GTMachineTips;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/** Minimal server-authoritative line channel; packet handlers only enqueue work for tick END. */
public final class LineNetwork {

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");
    private static final Queue<Runnable> SERVER_TASKS = new ConcurrentLinkedQueue<>();
    private static final Queue<Runnable> CLIENT_TASKS = new ConcurrentLinkedQueue<>();

    private static SimpleNetworkWrapper channel;
    private static boolean initialized;

    private LineNetwork() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(GTMachineTips.MODID);
        channel.registerMessage(RequestLinesHandler.class, RequestLinesMessage.class, 0, Side.SERVER);
        channel.registerMessage(LinesSnapshotHandler.class, LinesSnapshotMessage.class, 1, Side.CLIENT);
        channel.registerMessage(SaveLineHandler.class, SaveLineMessage.class, 2, Side.SERVER);
        channel.registerMessage(SaveLineResultHandler.class, SaveLineResultMessage.class, 3, Side.CLIENT);
        channel.registerMessage(DeleteLineHandler.class, DeleteLineMessage.class, 4, Side.SERVER);
        channel.registerMessage(DeleteLineResultHandler.class, DeleteLineResultMessage.class, 5, Side.CLIENT);
        channel.registerMessage(BeginCaptureHandler.class, BeginCaptureMessage.class, 6, Side.SERVER);
        channel.registerMessage(BeginCaptureResultHandler.class, BeginCaptureResultMessage.class, 7, Side.CLIENT);
        channel.registerMessage(CancelCaptureHandler.class, CancelCaptureMessage.class, 8, Side.SERVER);
        channel.registerMessage(CaptureResultHandler.class, CaptureResultMessage.class, 9, Side.CLIENT);
        channel.registerMessage(AcquireLineEditHandler.class, AcquireLineEditMessage.class, 10, Side.SERVER);
        channel.registerMessage(ReleaseLineEditHandler.class, ReleaseLineEditMessage.class, 11, Side.SERVER);
        channel.registerMessage(LineEditHeartbeatHandler.class, LineEditHeartbeatMessage.class, 12, Side.SERVER);
        channel.registerMessage(LineEditLockStateHandler.class, LineEditLockStateMessage.class, 13, Side.CLIENT);
    }

    public static void requestLines() {
        if (channel != null) channel.sendToServer(new RequestLinesMessage());
    }

    public static void saveLine(ProductionLine line, long targetRevision, int requestId) {
        if (channel != null) channel.sendToServer(new SaveLineMessage(line, targetRevision, requestId));
    }

    public static void deleteLine(UUID lineId, long targetRevision, int requestId) {
        if (channel != null) channel.sendToServer(new DeleteLineMessage(lineId, targetRevision, requestId));
    }

    public static void beginCapture(UUID lineId) {
        if (channel != null && lineId != null) {
            channel.sendToServer(new BeginCaptureMessage(lineId.toString()));
        }
    }

    public static void cancelCapture() {
        if (channel != null) channel.sendToServer(new CancelCaptureMessage());
    }

    public static void acquireEditLock(UUID lineId) {
        if (channel != null && lineId != null) channel.sendToServer(new AcquireLineEditMessage(lineId.toString()));
    }

    public static void releaseEditLock(UUID lineId) {
        if (channel != null && lineId != null) channel.sendToServer(new ReleaseLineEditMessage(lineId.toString()));
    }

    public static void heartbeatEditLock(UUID lineId) {
        if (channel != null && lineId != null) channel.sendToServer(new LineEditHeartbeatMessage(lineId.toString()));
    }

    public static void sendLinesSnapshot(EntityPlayerMP player, LinesSnapshotMessage message) {
        if (channel != null && player != null) channel.sendTo(message, player);
    }

    public static void sendSaveResult(EntityPlayerMP player, SaveLineResultMessage message) {
        if (channel != null && player != null) channel.sendTo(message, player);
    }

    public static void sendDeleteResult(EntityPlayerMP player, DeleteLineResultMessage message) {
        if (channel != null && player != null) channel.sendTo(message, player);
    }

    public static void sendBeginCaptureResult(EntityPlayerMP player, BeginCaptureResultMessage message) {
        if (channel != null && player != null) channel.sendTo(message, player);
    }

    public static void sendCaptureResult(EntityPlayerMP player, CaptureResultMessage message) {
        if (channel != null && player != null) channel.sendTo(message, player);
    }

    public static void sendLineEditLockState(EntityPlayerMP player, LineEditLockStateMessage message) {
        if (channel != null && player != null && message != null) channel.sendTo(message, player);
    }

    public static void broadcastLineEditLockState(UUID lineId, UUID ownerId, String ownerName) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || lineId == null) return;
        for (EntityPlayerMP player : server.getConfigurationManager().playerEntityList) {
            boolean self = ownerId != null && ownerId.equals(player.getUniqueID());
            sendLineEditLockState(player, new LineEditLockStateMessage(lineId.toString(), ownerName, self, ""));
        }
    }

    public static void enqueueServer(Runnable task) {
        if (task != null) SERVER_TASKS.add(task);
    }

    public static void enqueueClient(Runnable task) {
        if (task != null) CLIENT_TASKS.add(task);
    }

    public static void drainServer() {
        drain(SERVER_TASKS, "server");
    }

    public static void drainClient() {
        drain(CLIENT_TASKS, "client");
    }

    public static void clearServerQueue() {
        SERVER_TASKS.clear();
    }

    public static void clearClientQueue() {
        CLIENT_TASKS.clear();
    }

    private static void drain(Queue<Runnable> queue, String side) {
        Runnable task;
        while ((task = queue.poll()) != null) {
            try {
                task.run();
            } catch (Throwable t) {
                LOG.error("Line network {} task failed", side, t);
            }
        }
    }

    public static final class RequestLinesHandler implements IMessageHandler<RequestLinesMessage, IMessage> {

        @Override
        public IMessage onMessage(RequestLinesMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.requestLines(player));
            return null;
        }
    }

    public static final class SaveLineHandler implements IMessageHandler<SaveLineMessage, IMessage> {

        @Override
        public IMessage onMessage(SaveLineMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.saveLine(player, message));
            return null;
        }
    }

    public static final class DeleteLineHandler implements IMessageHandler<DeleteLineMessage, IMessage> {

        @Override
        public IMessage onMessage(DeleteLineMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.deleteLine(player, message));
            return null;
        }
    }

    public static final class LinesSnapshotHandler implements IMessageHandler<LinesSnapshotMessage, IMessage> {

        @Override
        public IMessage onMessage(LinesSnapshotMessage message, MessageContext ctx) {
            enqueueClient(() -> GTMachineTips.proxy.handleLinesSnapshot(message));
            return null;
        }
    }

    public static final class SaveLineResultHandler implements IMessageHandler<SaveLineResultMessage, IMessage> {

        @Override
        public IMessage onMessage(SaveLineResultMessage message, MessageContext ctx) {
            enqueueClient(() -> GTMachineTips.proxy.handleSaveLineResult(message));
            return null;
        }
    }

    public static final class DeleteLineResultHandler implements IMessageHandler<DeleteLineResultMessage, IMessage> {

        @Override
        public IMessage onMessage(DeleteLineResultMessage message, MessageContext ctx) {
            enqueueClient(() -> GTMachineTips.proxy.handleDeleteLineResult(message));
            return null;
        }
    }

    public static final class BeginCaptureHandler implements IMessageHandler<BeginCaptureMessage, IMessage> {

        @Override
        public IMessage onMessage(BeginCaptureMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.beginCapture(player, message));
            return null;
        }
    }

    public static final class BeginCaptureResultHandler
        implements IMessageHandler<BeginCaptureResultMessage, IMessage> {

        @Override
        public IMessage onMessage(BeginCaptureResultMessage message, MessageContext ctx) {
            enqueueClient(() -> GTMachineTips.proxy.handleBeginCaptureResult(message));
            return null;
        }
    }

    public static final class CancelCaptureHandler implements IMessageHandler<CancelCaptureMessage, IMessage> {

        @Override
        public IMessage onMessage(CancelCaptureMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.cancelCapture(player));
            return null;
        }
    }

    public static final class CaptureResultHandler implements IMessageHandler<CaptureResultMessage, IMessage> {

        @Override
        public IMessage onMessage(CaptureResultMessage message, MessageContext ctx) {
            enqueueClient(() -> GTMachineTips.proxy.handleCaptureResult(message));
            return null;
        }
    }

    public static final class AcquireLineEditHandler implements IMessageHandler<AcquireLineEditMessage, IMessage> {

        @Override
        public IMessage onMessage(AcquireLineEditMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.acquireEditLock(player, message));
            return null;
        }
    }

    public static final class ReleaseLineEditHandler implements IMessageHandler<ReleaseLineEditMessage, IMessage> {

        @Override
        public IMessage onMessage(ReleaseLineEditMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.releaseEditLock(player, message));
            return null;
        }
    }

    public static final class LineEditHeartbeatHandler implements IMessageHandler<LineEditHeartbeatMessage, IMessage> {

        @Override
        public IMessage onMessage(LineEditHeartbeatMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            enqueueServer(() -> LineServerActions.heartbeatEditLock(player, message));
            return null;
        }
    }

    public static final class LineEditLockStateHandler implements IMessageHandler<LineEditLockStateMessage, IMessage> {

        @Override
        public IMessage onMessage(LineEditLockStateMessage message, MessageContext ctx) {
            enqueueClient(() -> GTMachineTips.proxy.handleLineEditLockState(message));
            return null;
        }
    }
}
