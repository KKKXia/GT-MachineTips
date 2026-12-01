package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class BeginCaptureResultMessage implements IMessage {

    private boolean success;
    private String messageKey = "";
    private String lineId = "";

    public BeginCaptureResultMessage() {}

    public BeginCaptureResultMessage(boolean success, String messageKey, String lineId) {
        this.success = success;
        this.messageKey = messageKey == null ? "" : messageKey;
        this.lineId = lineId == null ? "" : lineId;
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

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag != null) {
            success = tag.getBoolean("success");
            messageKey = tag.getString("message");
            lineId = tag.getString("line");
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("success", success);
        tag.setString("message", messageKey);
        tag.setString("line", lineId);
        ByteBufUtils.writeTag(buf, tag);
    }
}
