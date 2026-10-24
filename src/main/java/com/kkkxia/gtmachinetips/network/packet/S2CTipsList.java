package com.kkkxia.gtmachinetips.network.packet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import com.kkkxia.gtmachinetips.tip.TipSummary;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public class S2CTipsList implements IMessage {

    private static final int MAX_TIPS = 64;

    private List<TipSummary> tips = Collections.emptyList();

    public S2CTipsList() {}

    public S2CTipsList(List<TipSummary> tips) {
        this.tips = tips == null ? Collections.emptyList() : tips;
    }

    public List<TipSummary> getTips() {
        return tips;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int count = buf.readInt();
        if (count < 0) {
            count = 0;
        }
        count = Math.min(count, MAX_TIPS);

        List<TipSummary> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            UUID id;
            try {
                id = UUID.fromString(ByteBufUtils.readUTF8String(buf));
            } catch (IllegalArgumentException e) {
                id = new UUID(0L, 0L);
            }
            String sender = ByteBufUtils.readUTF8String(buf);
            String machineKey = ByteBufUtils.readUTF8String(buf);
            String machineFallback = ByteBufUtils.readUTF8String(buf);
            int dimension = buf.readInt();
            int x = buf.readInt();
            int y = buf.readInt();
            int z = buf.readInt();
            int machineCount = buf.readInt();
            String preview = ByteBufUtils.readUTF8String(buf);
            boolean read = buf.readBoolean();
            list.add(
                new TipSummary(
                    id,
                    sender,
                    machineKey,
                    machineFallback,
                    dimension,
                    x,
                    y,
                    z,
                    preview,
                    read,
                    machineCount));
        }
        this.tips = list;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.tips.size());
        for (TipSummary tip : this.tips) {
            ByteBufUtils.writeUTF8String(
                buf,
                tip.getId() == null ? ""
                    : tip.getId()
                        .toString());
            ByteBufUtils.writeUTF8String(buf, tip.getSender() == null ? "" : tip.getSender());
            ByteBufUtils.writeUTF8String(buf, tip.getMachineNameKey() == null ? "" : tip.getMachineNameKey());
            ByteBufUtils.writeUTF8String(buf, tip.getMachineNameFallback() == null ? "" : tip.getMachineNameFallback());
            buf.writeInt(tip.getDimension());
            buf.writeInt(tip.getX());
            buf.writeInt(tip.getY());
            buf.writeInt(tip.getZ());
            buf.writeInt(tip.getMachineCount());
            ByteBufUtils.writeUTF8String(buf, tip.getPreview() == null ? "" : tip.getPreview());
            buf.writeBoolean(tip.isRead());
        }
    }
}
