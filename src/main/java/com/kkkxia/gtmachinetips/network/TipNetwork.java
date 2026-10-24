package com.kkkxia.gtmachinetips.network;

import com.kkkxia.gtmachinetips.network.packet.C2SSendTip;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public final class TipNetwork {

    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel("gtmachinetips");

    private TipNetwork() {}

    public static void initCommon() {
        INSTANCE.registerMessage(C2SSendTip.Handler.class, C2SSendTip.class, 0, Side.SERVER);
    }
}
