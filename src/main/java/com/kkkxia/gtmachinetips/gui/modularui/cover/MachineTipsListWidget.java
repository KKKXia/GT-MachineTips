package com.kkkxia.gtmachinetips.gui.modularui.cover;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.SingleChildWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.kkkxia.gtmachinetips.client.render.TipWorldHighlighter;
import com.kkkxia.gtmachinetips.network.TipNetwork;
import com.kkkxia.gtmachinetips.network.packet.C2SDeleteTip;
import com.kkkxia.gtmachinetips.network.packet.C2SMarkRead;

/**
 * Lists the tips attached to the machine the cover belongs to. The tips are synced as a single tab separated string by
 * the cover GUI.
 */
public class MachineTipsListWidget extends SingleChildWidget<MachineTipsListWidget> {

    private static final int WIDTH = 188;
    private static final int HEIGHT = 110;
    private static final int ROW_HEIGHT = 22;
    private static final int TEXT_WIDTH = 68;
    private static final int BUTTON_WIDTH = 34;
    private static final int BUTTON_HEIGHT = 14;

    private static final int COLOR_SENDER_UNREAD = 0xFFFFFFFF;
    private static final int COLOR_SENDER_READ = 0xFFA0A0A0;
    private static final int COLOR_PREVIEW = 0xFFB0B0B0;
    private static final int COLOR_UNREAD_DOT = 0xFFFFD24A;
    private static final int COLOR_ROW_HOVER = 0x20FFFFFF;
    private static final int COLOR_EMPTY = 0xFFAAAAAA;
    private static final int COLOR_LABEL = 0xFFFFFFFF;
    private static final int COLOR_LABEL_READ = 0xFF808080;

    private final StringSyncValue tipsValue;
    private final int dimension;
    private final int x;
    private final int y;
    private final int z;
    private final String machineNameKey;
    private final String machineNameFallback;

    private final ListWidget<IWidget, ?> list;
    private final Set<String> locallyDeleted = new HashSet<>();
    private final Set<String> locallyRead = new HashSet<>();

    private List<TipRow> rows = Collections.emptyList();
    private String lastBlob;

    public MachineTipsListWidget(StringSyncValue tipsValue, int dimension, int x, int y, int z, String machineNameKey,
        String machineNameFallback) {
        this.tipsValue = tipsValue;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.machineNameKey = machineNameKey;
        this.machineNameFallback = machineNameFallback;

        this.list = new ListWidget<>().scrollDirection(GuiAxis.Y)
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .width(WIDTH)
            .height(HEIGHT);
        size(WIDTH, HEIGHT);
        child(this.list);
    }

    @Override
    public void onInit() {
        super.onInit();
        ensureRows();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        ensureRows();
    }

    private void locate(TipRow row) {
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (player == null) {
            return;
        }
        if (player.worldObj.provider.dimensionId != this.dimension) {
            player.addChatMessage(new ChatComponentTranslation("gtmachinetips.msg.otherDimension"));
            return;
        }

        player.closeScreen();

        double dx = this.x + 0.5 - player.posX;
        double dy = this.y + 0.5 - (player.posY + player.getEyeHeight());
        double dz = this.z + 0.5 - player.posZ;
        float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float pitch = (float) (-(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI));
        pitch = Math.max(-90f, Math.min(90f, pitch));

        player.rotationYaw = yaw;
        player.rotationPitch = pitch;
        player.prevRotationYaw = yaw;
        player.prevRotationPitch = pitch;

        TipWorldHighlighter
            .start(this.dimension, this.x, this.y, this.z, this.machineNameKey, this.machineNameFallback, row.sender);
    }

    private void delete(TipRow row) {
        TipNetwork.INSTANCE.sendToServer(new C2SDeleteTip(row.id));
        this.locallyDeleted.add(row.id);
        this.lastBlob = null;
    }

    private void markRead(TipRow row) {
        if (!row.read) {
            row.read = true;
            this.locallyRead.add(row.id);
            TipNetwork.INSTANCE.sendToServer(new C2SMarkRead(row.id));
            this.lastBlob = null;
        }
    }

    /**
     * Rebuilds the rows only when the synced blob or the local read/deleted state changed, instead of every frame.
     */
    private void ensureRows() {
        String blob = this.tipsValue.getValue();
        if (blob == null) {
            blob = "";
        }
        if (blob.equals(this.lastBlob)) {
            return;
        }
        this.lastBlob = blob;
        this.rows = parseRows(blob);
        rebuildRows();
    }

    private List<TipRow> parseRows(String blob) {
        List<TipRow> parsed = new ArrayList<>();
        if (blob.isEmpty()) {
            return parsed;
        }
        for (String line : blob.split("\n")) {
            String[] fields = line.split("\t", -1);
            if (fields.length < 4) {
                continue;
            }
            String id = fields[0];
            if (id.isEmpty() || this.locallyDeleted.contains(id)) {
                continue;
            }
            boolean read = "1".equals(fields[3]) || this.locallyRead.contains(id);
            parsed.add(new TipRow(id, fields[1], fields[2], read));
        }
        return parsed;
    }

    private void rebuildRows() {
        int previousScroll = this.list.getScrollData()
            .getScroll();
        this.list.removeAll();

        if (this.rows.isEmpty()) {
            this.list.child(
                IKey.str(StatCollector.translateToLocal("gui.gtmachinetips.cover.empty"))
                    .color(COLOR_EMPTY)
                    .asWidget()
                    .size(WIDTH, HEIGHT)
                    .alignment(Alignment.Center));
        } else {
            for (TipRow row : this.rows) {
                this.list.child(buildRow(row));
            }
        }
        this.list.scheduleResize();

        // Content height is known from the row count, so the old offset can be clamped without waiting for layout.
        int maxScroll = Math.max(0, this.rows.size() * ROW_HEIGHT - HEIGHT);
        this.list.getScrollData()
            .scrollTo(this.list.getScrollArea(), Math.min(previousScroll, maxScroll));
    }

    private IWidget buildRow(TipRow row) {
        Flow textColumn = Flow.column()
            .width(TEXT_WIDTH)
            .coverChildrenHeight()
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .child(
                IKey.str(trim(row.sender, TEXT_WIDTH))
                    .color(row.read ? COLOR_SENDER_READ : COLOR_SENDER_UNREAD)
                    .asWidget()
                    .alignment(Alignment.CenterLeft))
            .child(
                IKey.str(trim(row.preview, TEXT_WIDTH))
                    .color(COLOR_PREVIEW)
                    .asWidget()
                    .alignment(Alignment.CenterLeft));

        return Flow.row()
            .size(WIDTH, ROW_HEIGHT)
            .padding(2, 2)
            .childPadding(2)
            .hoverBackground(new Rectangle().color(COLOR_ROW_HOVER))
            .child(unreadDot(row))
            .child(textColumn)
            .child(createButton("gui.gtmachinetips.locate", COLOR_LABEL, () -> locate(row)))
            .child(createButton("gui.gtmachinetips.delete", COLOR_LABEL, () -> delete(row)))
            .child(
                createButton(
                    "gui.gtmachinetips.cover.read",
                    row.read ? COLOR_LABEL_READ : COLOR_LABEL,
                    () -> markRead(row)));
    }

    private IWidget unreadDot(TipRow row) {
        Widget<?> dot = new Widget<>().size(3, 3)
            .disableThemeBackground(true);
        if (!row.read) {
            dot.background(new Rectangle().color(COLOR_UNREAD_DOT));
        }
        return dot;
    }

    private IWidget createButton(String langKey, int labelColor, Runnable action) {
        ButtonWidget<?> button = new ButtonWidget<>().size(BUTTON_WIDTH, BUTTON_HEIGHT);
        button.child(
            IKey.lang(langKey)
                .color(labelColor)
                .asWidget()
                .size(BUTTON_WIDTH, BUTTON_HEIGHT)
                .alignment(Alignment.Center))
            .onMouseTapped(mouseButton -> {
                action.run();
                return true;
            });
        return button;
    }

    /**
     * Widgets are also built on the logical server, where no {@link FontRenderer} exists.
     */
    private static String trim(String text, int width) {
        if (text == null) {
            return "";
        }
        FontRenderer fontRenderer = Minecraft.getMinecraft().fontRenderer;
        return fontRenderer == null ? text : fontRenderer.trimStringToWidth(text, width);
    }

    private static final class TipRow {

        private final String id;
        private final String sender;
        private final String preview;
        private boolean read;

        private TipRow(String id, String sender, String preview, boolean read) {
            this.id = id;
            this.sender = sender;
            this.preview = preview;
            this.read = read;
        }
    }
}
