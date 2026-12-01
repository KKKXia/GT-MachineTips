package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class LineEditLockStateMessage implements IMessage {

    private String lineId = "";
    private String ownerName = "";
    private boolean locked;
    private boolean self;
    private String messageKey = "";

    public LineEditLockStateMessage() {}

    public LineEditLockStateMessage(String lineId, String ownerName, boolean self, String messageKey) {
        this.lineId = lineId == null ? "" : lineId;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.locked = !this.ownerName.isEmpty();
        this.self = self;
        this.messageKey = messageKey == null ? "" : messageKey;
    }

    public String lineId() {
        return lineId;
    }

    public String ownerName() {
        return ownerName;
    }

    public boolean locked() {
        return locked;
    }

    public boolean self() {
        return self;
    }

    public String messageKey() {
        return messageKey;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag != null) {
            lineId = tag.getString("line");
            ownerName = tag.getString("owner");
            locked = tag.getBoolean("locked");
            self = tag.getBoolean("self");
            messageKey = tag.getString("message");
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("line", lineId);
        tag.setString("owner", ownerName);
        tag.setBoolean("locked", locked);
        tag.setBoolean("self", self);
        tag.setString("message", messageKey);
        ByteBufUtils.writeTag(buf, tag);
    }
}
