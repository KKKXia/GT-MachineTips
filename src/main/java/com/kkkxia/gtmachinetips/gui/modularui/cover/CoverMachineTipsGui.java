package com.kkkxia.gtmachinetips.gui.modularui.cover;

import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.kkkxia.gtmachinetips.cover.CoverMachineTips;
import com.kkkxia.gtmachinetips.tip.MachineTip;
import com.kkkxia.gtmachinetips.tip.TipStore;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICoverable;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.modularui2.CoverGuiData;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.common.gui.modularui.cover.base.CoverBaseGui;

public class CoverMachineTipsGui extends CoverBaseGui<CoverMachineTips> {

    private static final int LIST_WIDTH = 188;
    private static final int MAX_TIPS = 32;
    private static final int PREVIEW_LENGTH = 80;
    private static final int MAX_SENDER_LENGTH = 32;
    private static final int MACHINE_NAME_LENGTH = 36;

    public CoverMachineTipsGui(CoverMachineTips cover) {
        super(cover);
    }

    @Override
    protected String getGuiId() {
        return "cover.machine_tips";
    }

    @Override
    public void addUIWidgets(PanelSyncManager syncManager, Flow column, CoverGuiData data) {
        int dimension = resolveDimension(data);
        int x = data.getX();
        int y = data.getY();
        int z = data.getZ();
        String playerName = data.getPlayer() == null ? ""
            : data.getPlayer()
                .getCommandSenderName();

        String[] machineName = resolveMachineName(data.getCoverable());

        StringSyncValue tipsValue = new StringSyncValue(() -> "", () -> buildTipsBlob(playerName, dimension, x, y, z));
        syncManager.syncValue("tips", tipsValue);

        column.child(
            IKey.str(trim(machineName[2], MACHINE_NAME_LENGTH))
                .asWidget()
                .width(LIST_WIDTH)
                .widgetTheme(GTWidgetThemes.TEXT_TITLE)
                .marginBottom(4));
        column.child(new MachineTipsListWidget(tipsValue, dimension, x, y, z, machineName[0], machineName[1]));
    }

    private static int resolveDimension(CoverGuiData data) {
        ICoverable coverable = data.getCoverable();
        if (coverable instanceof TileEntity tile && tile.getWorldObj() != null) {
            return tile.getWorldObj().provider.dimensionId;
        }
        return 0;
    }

    /**
     * @return the localization key, the display fallback and the localized display name of the covered machine.
     */
    private static String[] resolveMachineName(ICoverable coverable) {
        if (coverable instanceof IGregTechTileEntity gregTechTile) {
            IMetaTileEntity metaTileEntity = gregTechTile.getMetaTileEntity();
            if (metaTileEntity != null) {
                String key = metaTileEntity.getLocalNameKey();
                String name = metaTileEntity.getLocalName();
                if (key != null && !key.isEmpty() && !"GT5U.gui.title.unknown".equals(key)) {
                    return new String[] { key, name == null ? "" : name, name == null ? "" : name };
                }
                if (name != null && !name.isEmpty() && !"GT5U.gui.title.unknown".equals(name)) {
                    return new String[] { "", name, name };
                }
            }
        }
        String unknown = StatCollector.translateToLocal("gui.gtmachinetips.unknownMachine");
        return new String[] { "", unknown, unknown };
    }

    private static String buildTipsBlob(String playerName, int dimension, int x, int y, int z) {
        TipStore store = TipStore.get();
        if (store == null) {
            return "";
        }
        List<MachineTip> tips = store.getTipsForMachine(playerName, dimension, x, y, z);
        int count = Math.min(tips.size(), MAX_TIPS);

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                builder.append('\n');
            }
            MachineTip tip = tips.get(i);
            builder.append(tip.getId())
                .append('\t')
                .append(clean(tip.getSender(), MAX_SENDER_LENGTH))
                .append('\t')
                .append(clean(tip.getContent(), PREVIEW_LENGTH))
                .append('\t')
                .append(tip.isRead() ? '1' : '0');
        }
        return builder.toString();
    }

    private static String clean(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replace('\t', ' ')
            .replace('\n', ' ')
            .replace('\r', ' ');
        return trim(cleaned, maxLength);
    }

    private static String trim(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
