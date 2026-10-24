package com.kkkxia.gtmachinetips.network.packet;

import net.minecraft.entity.player.EntityPlayerMP;

import com.kkkxia.gtmachinetips.network.ServerTaskQueue;
import com.kkkxia.gtmachinetips.network.TipListHandler;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class C2SRequestTips implements IMessage {

    public C2SRequestTips() {}

    @Override
    public void fromBytes(ByteBuf buf) {}

    @Override
    public void toBytes(ByteBuf buf) {}

    public static class Handler implements IMessageHandler<C2SRequestTips, IMessage> {

        @Override
        public IMessage onMessage(C2SRequestTips message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            ServerTaskQueue.enqueue(() -> TipListHandler.handleRequest(player));
            return null;
        }
    }
}
