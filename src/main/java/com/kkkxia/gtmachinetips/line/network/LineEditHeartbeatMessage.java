package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class LineEditHeartbeatMessage implements IMessage {

    private String lineId = "";

    public LineEditHeartbeatMessage() {}

    public LineEditHeartbeatMessage(String lineId) {
        this.lineId = lineId == null ? "" : lineId;
    }

    public String lineId() {
        return lineId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag != null) lineId = tag.getString("line");
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("line", lineId);
        ByteBufUtils.writeTag(buf, tag);
    }
}
