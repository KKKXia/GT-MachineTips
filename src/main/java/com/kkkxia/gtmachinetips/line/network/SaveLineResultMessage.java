package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class SaveLineResultMessage implements IMessage {

    private int requestId;
    private boolean success;
    private String messageKey = "";
    private NBTTagCompound line = new NBTTagCompound();
    private long revision;

    public SaveLineResultMessage() {}

    public SaveLineResultMessage(int requestId, boolean success, String messageKey, NBTTagCompound line,
        long revision) {
        this.requestId = requestId;
        this.success = success;
        this.messageKey = messageKey == null ? "" : messageKey;
        this.line = line == null ? new NBTTagCompound() : line;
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

    public NBTTagCompound line() {
        return line;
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
            line = tag.getCompoundTag("line");
            revision = tag.getLong("revision");
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("request", requestId);
        tag.setBoolean("success", success);
        tag.setString("message", messageKey);
        tag.setTag("line", line);
        tag.setLong("revision", revision);
        ByteBufUtils.writeTag(buf, tag);
    }
}
