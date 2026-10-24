package com.kkkxia.gtmachinetips.network.packet;

import net.minecraft.entity.player.EntityPlayerMP;

import com.kkkxia.gtmachinetips.network.SelectionToggleHandler;
import com.kkkxia.gtmachinetips.network.ServerTaskQueue;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class C2SToggleSelecting implements IMessage {

    public C2SToggleSelecting() {}

    @Override
    public void fromBytes(ByteBuf buf) {}

    @Override
    public void toBytes(ByteBuf buf) {}

    public static class Handler implements IMessageHandler<C2SToggleSelecting, IMessage> {

        @Override
        public IMessage onMessage(C2SToggleSelecting message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            ServerTaskQueue.enqueue(() -> SelectionToggleHandler.toggle(player));
            return null;
        }
    }
}
