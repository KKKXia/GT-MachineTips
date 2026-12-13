package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.nbt.NBTTagCompound;

import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.store.LineNbt;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class SaveLineMessage implements IMessage {

    private NBTTagCompound line = new NBTTagCompound();
    private long targetRevision;
    private int requestId;

    public SaveLineMessage() {}

    public SaveLineMessage(ProductionLine line, long targetRevision, int requestId) {
        this.line = LineNbt.writeLine(line);
        this.targetRevision = targetRevision;
        this.requestId = requestId;
    }

    public NBTTagCompound line() {
        return line;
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
            line = tag.getCompoundTag("line");
            targetRevision = tag.getLong("target");
            requestId = tag.getInteger("request");
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("line", line);
        tag.setLong("target", targetRevision);
        tag.setInteger("request", requestId);
        ByteBufUtils.writeTag(buf, tag);
    }
}
