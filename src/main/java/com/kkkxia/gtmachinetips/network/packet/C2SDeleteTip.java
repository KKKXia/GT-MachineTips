package com.kkkxia.gtmachinetips.network.packet;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import com.kkkxia.gtmachinetips.network.ServerTaskQueue;
import com.kkkxia.gtmachinetips.network.TipListHandler;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class C2SDeleteTip implements IMessage {

    private String id;

    public C2SDeleteTip() {}

    public C2SDeleteTip(String id) {
        this.id = id;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.id = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.id == null ? "" : this.id);
    }

    public static class Handler implements IMessageHandler<C2SDeleteTip, IMessage> {

        @Override
        public IMessage onMessage(C2SDeleteTip message, MessageContext ctx) {
            UUID id;
            try {
                id = UUID.fromString(message.id);
            } catch (IllegalArgumentException e) {
                return null;
            }
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            ServerTaskQueue.enqueue(() -> TipListHandler.handleDelete(player, id));
            return null;
        }
    }
}
