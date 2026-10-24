package com.kkkxia.gtmachinetips.client.network;

import net.minecraft.client.Minecraft;

import com.kkkxia.gtmachinetips.client.gui.GuiMachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.packet.S2CSendResult;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public class SendResultHandler implements IMessageHandler<S2CSendResult, IMessage> {

    @Override
    public IMessage onMessage(S2CSendResult message, MessageContext ctx) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (Minecraft.getMinecraft().currentScreen instanceof GuiMachineTipsTerminal gui) {
                    gui.onSendResult(message.isSuccess(), message.getMessageKey(), message.getArg());
                }
            });
        return null;
    }
}
