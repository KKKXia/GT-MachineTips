package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class LinesSnapshotMessage implements IMessage {

    private NBTTagList lines = new NBTTagList();
    private long revision;

    public LinesSnapshotMessage() {}

    public LinesSnapshotMessage(NBTTagList lines, long revision) {
        this.lines = lines == null ? new NBTTagList() : lines;
        this.revision = revision;
    }

    public NBTTagList lines() {
        return lines;
    }

    public long revision() {
        return revision;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag != null) {
            revision = tag.getLong("revision");
            lines = tag.getTagList("lines", Constants.NBT.TAG_COMPOUND);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("revision", revision);
        tag.setTag("lines", lines);
        ByteBufUtils.writeTag(buf, tag);
    }
}
