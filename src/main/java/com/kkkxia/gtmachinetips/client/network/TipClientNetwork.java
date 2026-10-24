package com.kkkxia.gtmachinetips.client.network;

import com.kkkxia.gtmachinetips.network.TipNetwork;
import com.kkkxia.gtmachinetips.network.packet.S2CMachineTipsState;
import com.kkkxia.gtmachinetips.network.packet.S2CSendResult;
import com.kkkxia.gtmachinetips.network.packet.S2CTipDetail;
import com.kkkxia.gtmachinetips.network.packet.S2CTipsList;

import cpw.mods.fml.relauncher.Side;

public final class TipClientNetwork {

    private TipClientNetwork() {}

    public static void init() {
        TipNetwork.INSTANCE.registerMessage(SendResultHandler.class, S2CSendResult.class, 1, Side.CLIENT);
        TipNetwork.INSTANCE.registerMessage(TipsListHandler.class, S2CTipsList.class, 3, Side.CLIENT);
        TipNetwork.INSTANCE.registerMessage(TipDetailHandler.class, S2CTipDetail.class, 5, Side.CLIENT);
        TipNetwork.INSTANCE.registerMessage(MachineTipsStateHandler.class, S2CMachineTipsState.class, 9, Side.CLIENT);
    }
}
