package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class DeleteLineResultMessage implements IMessage {

    private int requestId;
    private boolean success;
    private String messageKey = "";
    private String lineId = "";
    private long revision;

    public DeleteLineResultMessage() {}

    public DeleteLineResultMessage(int requestId, boolean success, String messageKey, String lineId, long revision) {
        this.requestId = requestId;
        this.success = success;
        this.messageKey = messageKey == null ? "" : messageKey;
        this.lineId = lineId == null ? "" : lineId;
        this.revision = revision;
    }

    public int requestId() {
        return requestId;
    }

    public boolean success() {
        return success;
    }

    public String messageKey() {
        return messageKey;
    }

    public String lineId() {
        return lineId;
    }

    public long revision() {
        return revision;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag != null) {
            requestId = tag.getInteger("request");
            success = tag.getBoolean("success");
            messageKey = tag.getString("message");
            lineId = tag.getString("line");
            revision = tag.getLong("revision");
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("request", requestId);
        tag.setBoolean("success", success);
        tag.setString("message", messageKey);
        tag.setString("line", lineId);
        tag.setLong("revision", revision);
        ByteBufUtils.writeTag(buf, tag);
    }
}
