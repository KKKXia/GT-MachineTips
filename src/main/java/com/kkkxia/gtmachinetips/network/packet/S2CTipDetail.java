package com.kkkxia.gtmachinetips.network.packet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import com.kkkxia.gtmachinetips.tip.TipMachine;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public class S2CTipDetail implements IMessage {

    private UUID id;
    private String content;
    private List<TipMachine> machines = Collections.emptyList();

    public S2CTipDetail() {}

    public S2CTipDetail(UUID id, String content, List<TipMachine> machines) {
        this.id = id;
        this.content = content;
        this.machines = machines == null ? Collections.emptyList() : machines;
    }

    public UUID getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public List<TipMachine> getMachines() {
        return machines;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        try {
            this.id = UUID.fromString(ByteBufUtils.readUTF8String(buf));
        } catch (IllegalArgumentException e) {
            this.id = new UUID(0L, 0L);
        }
        this.content = ByteBufUtils.readUTF8String(buf);

        int count = buf.readInt();
        if (count < 0) {
            count = 0;
        }
        count = Math.min(count, TipMachine.MAX_MACHINES);

        List<TipMachine> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int dimension = buf.readInt();
            int x = buf.readInt();
            int y = buf.readInt();
            int z = buf.readInt();
            String key = ByteBufUtils.readUTF8String(buf);
            String fallback = ByteBufUtils.readUTF8String(buf);
            list.add(new TipMachine(dimension, x, y, z, key, fallback));
        }
        this.machines = list;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.id == null ? "" : this.id.toString());
        ByteBufUtils.writeUTF8String(buf, this.content == null ? "" : this.content);

        List<TipMachine> list = this.machines == null ? Collections.emptyList() : this.machines;
        int count = Math.min(list.size(), TipMachine.MAX_MACHINES);
        buf.writeInt(count);
        for (int i = 0; i < count; i++) {
            TipMachine machine = list.get(i);
            buf.writeInt(machine.getDimension());
            buf.writeInt(machine.getX());
            buf.writeInt(machine.getY());
            buf.writeInt(machine.getZ());
            ByteBufUtils.writeUTF8String(buf, machine.getNameKey() == null ? "" : machine.getNameKey());
            ByteBufUtils.writeUTF8String(buf, machine.getNameFallback() == null ? "" : machine.getNameFallback());
        }
    }
}
