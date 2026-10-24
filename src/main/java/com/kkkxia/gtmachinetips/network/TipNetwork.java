package com.kkkxia.gtmachinetips.network;

import com.kkkxia.gtmachinetips.network.packet.C2SDeleteTip;
import com.kkkxia.gtmachinetips.network.packet.C2SMarkRead;
import com.kkkxia.gtmachinetips.network.packet.C2SRequestTipDetail;
import com.kkkxia.gtmachinetips.network.packet.C2SRequestTips;
import com.kkkxia.gtmachinetips.network.packet.C2SSendTip;
import com.kkkxia.gtmachinetips.network.packet.C2SToggleSelecting;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public final class TipNetwork {

    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel("gtmachinetips");

    private TipNetwork() {}

    public static void initCommon() {
        INSTANCE.registerMessage(C2SSendTip.Handler.class, C2SSendTip.class, 0, Side.SERVER);
        INSTANCE.registerMessage(C2SRequestTips.Handler.class, C2SRequestTips.class, 2, Side.SERVER);
        INSTANCE.registerMessage(C2SRequestTipDetail.Handler.class, C2SRequestTipDetail.class, 4, Side.SERVER);
        INSTANCE.registerMessage(C2SDeleteTip.Handler.class, C2SDeleteTip.class, 6, Side.SERVER);
        INSTANCE.registerMessage(C2SMarkRead.Handler.class, C2SMarkRead.class, 7, Side.SERVER);
        INSTANCE.registerMessage(C2SToggleSelecting.Handler.class, C2SToggleSelecting.class, 8, Side.SERVER);
    }
}
