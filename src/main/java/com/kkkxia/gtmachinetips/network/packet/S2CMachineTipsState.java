package com.kkkxia.gtmachinetips.network.packet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.kkkxia.gtmachinetips.tip.TipMachine;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/**
 * Server to client state packet carrying the machines which currently have tips for the player. It is used to draw the
 * red dot on the machine tips cover tab.
 */
public class S2CMachineTipsState implements IMessage {

    private static final int MAX_MACHINES = 512;

    private List<TipMachine> machines = Collections.emptyList();

    public S2CMachineTipsState() {}

    public S2CMachineTipsState(List<TipMachine> machines) {
        this.machines = machines == null ? Collections.emptyList() : machines;
    }

    public List<TipMachine> getMachines() {
        return machines;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int count = buf.readInt();
        if (count < 0) {
            count = 0;
        }
        count = Math.min(count, MAX_MACHINES);

        List<TipMachine> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int dimension = buf.readInt();
            int x = buf.readInt();
            int y = buf.readInt();
            int z = buf.readInt();
            list.add(new TipMachine(dimension, x, y, z, "", ""));
        }
        this.machines = list;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int count = Math.min(this.machines.size(), MAX_MACHINES);
        buf.writeInt(count);
        for (int i = 0; i < count; i++) {
            TipMachine machine = this.machines.get(i);
            buf.writeInt(machine.getDimension());
            buf.writeInt(machine.getX());
            buf.writeInt(machine.getY());
            buf.writeInt(machine.getZ());
        }
    }
}
