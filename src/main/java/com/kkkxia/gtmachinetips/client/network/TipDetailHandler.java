package com.kkkxia.gtmachinetips.client.network;

import net.minecraft.client.Minecraft;

import com.kkkxia.gtmachinetips.client.gui.GuiMachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.packet.S2CTipDetail;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public class TipDetailHandler implements IMessageHandler<S2CTipDetail, IMessage> {

    @Override
    public IMessage onMessage(S2CTipDetail message, MessageContext ctx) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (Minecraft.getMinecraft().currentScreen instanceof GuiMachineTipsTerminal gui) {
                    gui.onTipDetail(message.getId(), message.getContent(), message.getMachines());
                }
            });
        return null;
    }
}
