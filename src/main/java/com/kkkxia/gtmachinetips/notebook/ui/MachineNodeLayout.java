package com.kkkxia.gtmachinetips.notebook.ui;

import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.overclock.OverclockMath;
import com.kkkxia.gtmachinetips.line.overclock.OverclockResult;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Shared node geometry; the canvas hit boxes and the MUI2 node must agree exactly. */
@SideOnly(Side.CLIENT)
public final class MachineNodeLayout {

    public static final int WIDTH = 216;
    public static final int HEADER_H = 46;
    public static final int SECTION_H = 22;
    public static final int ROW_H = 19;
    public static final int FOOTER_H = 23;
    public static final int RULE_H = 1;
    public static final int MAX_ROWS = 4;
    public static final int WARNING_BODY_H = 38;

    private MachineNodeLayout() {}

    public static boolean isWarning(MachineEntry machine) {
        return OverclockMath.calculate(machine)
            .status() != OverclockResult.Status.OK;
    }

    public static int selectedProductCount(MachineEntry machine) {
        return machine.recipe()
            .primaryProductIndices()
            .size()
            + machine.recipe()
                .secondaryProductIndices()
                .size();
    }

    public static int visibleRows(MachineEntry machine) {
        if (isWarning(machine)) return 0;
        return Math.min(MAX_ROWS, Math.max(1, selectedProductCount(machine)));
    }

    public static int bodyHeight(MachineEntry machine) {
        return isWarning(machine) ? WARNING_BODY_H : visibleRows(machine) * ROW_H;
    }

    public static int height(MachineEntry machine) {
        int section = isWarning(machine) ? 0 : SECTION_H;
        return HEADER_H + RULE_H + section + bodyHeight(machine) + RULE_H + FOOTER_H;
    }
}
