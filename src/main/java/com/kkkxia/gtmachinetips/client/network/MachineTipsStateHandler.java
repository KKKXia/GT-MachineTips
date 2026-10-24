package com.kkkxia.gtmachinetips.client.network;

import com.kkkxia.gtmachinetips.client.MachineTipsClientCache;
import com.kkkxia.gtmachinetips.network.packet.S2CMachineTipsState;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public class MachineTipsStateHandler implements IMessageHandler<S2CMachineTipsState, IMessage> {

    @Override
    public IMessage onMessage(S2CMachineTipsState message, MessageContext ctx) {
        MachineTipsClientCache.setMachines(message.getMachines());
        return null;
    }
}
