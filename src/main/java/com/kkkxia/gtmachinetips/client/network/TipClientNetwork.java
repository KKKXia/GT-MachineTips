package com.kkkxia.gtmachinetips.client.network;

import com.kkkxia.gtmachinetips.network.TipNetwork;
import com.kkkxia.gtmachinetips.network.packet.S2CSendResult;

import cpw.mods.fml.relauncher.Side;

public final class TipClientNetwork {

    private TipClientNetwork() {}

    public static void init() {
        TipNetwork.INSTANCE.registerMessage(SendResultHandler.class, S2CSendResult.class, 1, Side.CLIENT);
    }
}
