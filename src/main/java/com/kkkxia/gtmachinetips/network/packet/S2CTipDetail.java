package com.kkkxia.gtmachinetips.network.packet;

import java.util.UUID;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public class S2CTipDetail implements IMessage {

    private UUID id;
    private String content;

    public S2CTipDetail() {}

    public S2CTipDetail(UUID id, String content) {
        this.id = id;
        this.content = content;
    }

    public UUID getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        try {
            this.id = UUID.fromString(ByteBufUtils.readUTF8String(buf));
        } catch (IllegalArgumentException e) {
            this.id = new UUID(0L, 0L);
        }
        this.content = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.id == null ? "" : this.id.toString());
        ByteBufUtils.writeUTF8String(buf, this.content == null ? "" : this.content);
    }
}
