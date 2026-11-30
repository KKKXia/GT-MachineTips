package com.kkkxia.gtmachinetips.line.network;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class DeleteLineMessage implements IMessage {

    private String lineId = "";
    private long targetRevision;
    private int requestId;

    public DeleteLineMessage() {}

    public DeleteLineMessage(UUID lineId, long targetRevision, int requestId) {
        this.lineId = lineId == null ? "" : lineId.toString();
        this.targetRevision = targetRevision;
        this.requestId = requestId;
    }

    public String lineId() {
        return lineId;
    }

    public long targetRevision() {
        return targetRevision;
    }

    public int requestId() {
        return requestId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag != null) {
            lineId = tag.getString("line");
            targetRevision = tag.getLong("target");
            requestId = tag.getInteger("request");
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("line", lineId);
        tag.setLong("target", targetRevision);
        tag.setInteger("request", requestId);
        ByteBufUtils.writeTag(buf, tag);
    }
}
