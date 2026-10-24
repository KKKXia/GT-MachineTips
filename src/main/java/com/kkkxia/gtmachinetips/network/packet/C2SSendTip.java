package com.kkkxia.gtmachinetips.network.packet;

import net.minecraft.entity.player.EntityPlayerMP;

import com.kkkxia.gtmachinetips.network.ServerTaskQueue;
import com.kkkxia.gtmachinetips.network.TipSendHandler;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class C2SSendTip implements IMessage {

    private String recipient;
    private String content;

    public C2SSendTip() {}

    public C2SSendTip(String recipient, String content) {
        this.recipient = recipient;
        this.content = content;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.recipient = ByteBufUtils.readUTF8String(buf);
        this.content = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.recipient == null ? "" : this.recipient);
        ByteBufUtils.writeUTF8String(buf, this.content == null ? "" : this.content);
    }

    public static class Handler implements IMessageHandler<C2SSendTip, IMessage> {

        @Override
        public IMessage onMessage(C2SSendTip message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            ServerTaskQueue.enqueue(() -> TipSendHandler.handle(player, message.recipient, message.content));
            return null;
        }
    }
}
