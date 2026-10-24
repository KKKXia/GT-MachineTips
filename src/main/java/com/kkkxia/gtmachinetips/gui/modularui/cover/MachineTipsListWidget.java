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

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.client.render.TipWorldHighlighter;
import com.kkkxia.gtmachinetips.network.TipNetwork;
import com.kkkxia.gtmachinetips.network.packet.C2SDeleteTip;
import com.kkkxia.gtmachinetips.network.packet.C2SMarkRead;

/**
 * Draws the tips attached to the machine the cover belongs to. The tips are synced as a single tab separated string by
 * the cover GUI.
 */
public class MachineTipsListWidget extends Widget<MachineTipsListWidget> implements Interactable {

    private static final int WIDTH = 190;
    private static final int HEIGHT = 110;
    private static final int ROW_HEIGHT = 22;
    private static final int VISIBLE_ROWS = 5;

    private static final int SENDER_X = 6;
    private static final int TEXT_WIDTH = 104;

    private static final int BUTTON_Y = 5;
    private static final int BUTTON_HEIGHT = 12;
    private static final int LOCATE_X = 114;
    private static final int LOCATE_WIDTH = 24;
    private static final int DELETE_X = 140;
    private static final int DELETE_WIDTH = 24;
    private static final int READ_X = 166;
    private static final int READ_WIDTH = 20;
    private static final float BUTTON_SCALE = 0.75f;

    private static final int COLOR_SENDER_UNREAD = 0xFFFFFFFF;
    private static final int COLOR_SENDER_READ = 0xFFA0A0A0;
    private static final int COLOR_PREVIEW = 0xFFB0B0B0;
    private static final int COLOR_UNREAD_DOT = 0xFFFFD24A;
    private static final int COLOR_ROW_HOVER = 0x20FFFFFF;

    private final StringSyncValue tipsValue;
    private final int dimension;
    private final int x;
    private final int y;
    private final int z;
    private final String machineNameKey;
    private final String machineNameFallback;

    private final Set<String> locallyDeleted = new HashSet<>();
    private final Set<String> locallyRead = new HashSet<>();

    private List<TipRow> rows = Collections.emptyList();
    private String lastBlob;
    private int scroll;

    public MachineTipsListWidget(StringSyncValue tipsValue, int dimension, int x, int y, int z, String machineNameKey,
        String machineNameFallback) {
        this.tipsValue = tipsValue;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.machineNameKey = machineNameKey;
        this.machineNameFallback = machineNameFallback;
        size(WIDTH, HEIGHT);
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        ensureRows();

        FontRenderer fontRenderer = Minecraft.getMinecraft().fontRenderer;
        if (this.rows.isEmpty()) {
            String empty = StatCollector.translateToLocal("gui.gtmachinetips.cover.empty");
            GuiDraw.drawText(
                empty,
                (WIDTH - fontRenderer.getStringWidth(empty)) / 2f,
                HEIGHT / 2f - 4,
                1f,
                0xFFAAAAAA,
                false);
            return;
        }

        int mouseX = context.getMouseX();
        int mouseY = context.getMouseY();
        int end = Math.min(this.rows.size(), this.scroll + VISIBLE_ROWS);
        for (int i = this.scroll; i < end; i++) {
            int rowY = (i - this.scroll) * ROW_HEIGHT;
            TipRow row = this.rows.get(i);

            if (mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                GuiDraw.drawRect(0, rowY, WIDTH, ROW_HEIGHT, COLOR_ROW_HOVER);
            }
            if (!row.read) {
                GuiDraw.drawRect(1, rowY + 3, 3, 3, COLOR_UNREAD_DOT);
            }

            String sender = trim(fontRenderer, row.sender, TEXT_WIDTH);
            GuiDraw.drawText(sender, SENDER_X, rowY + 2, 1f, row.read ? COLOR_SENDER_READ : COLOR_SENDER_UNREAD, false);

            String preview = trim(fontRenderer, row.preview, TEXT_WIDTH + 10);
            GuiDraw.drawText(preview, SENDER_X, rowY + 11, 0.9f, COLOR_PREVIEW, false);

            drawButton(
                fontRenderer,
                StatCollector.translateToLocal("gui.gtmachinetips.locate"),
                LOCATE_X,
                rowY + BUTTON_Y,
                LOCATE_WIDTH,
                isOver(mouseX, mouseY, rowY, LOCATE_X, LOCATE_WIDTH),
                0xFFFFFFFF);
            drawButton(
                fontRenderer,
                StatCollector.translateToLocal("gui.gtmachinetips.delete"),
                DELETE_X,
                rowY + BUTTON_Y,
                DELETE_WIDTH,
                isOver(mouseX, mouseY, rowY, DELETE_X, DELETE_WIDTH),
                0xFFFFFFFF);
            drawButton(
                fontRenderer,
                StatCollector.translateToLocal("gui.gtmachinetips.cover.read"),
                READ_X,
                rowY + BUTTON_Y,
                READ_WIDTH,
                isOver(mouseX, mouseY, rowY, READ_X, READ_WIDTH),
                row.read ? 0xFF808080 : 0xFFFFFFFF);
        }

        drawScrollBar();
    }

    @Override
    public Interactable.Result onMousePressed(int mouseButton) {
        if (mouseButton != 0) {
            return Interactable.Result.ACCEPT;
        }
        ensureRows();

        int mouseX = getContext().getMouseX();
        int mouseY = getContext().getMouseY();
        int end = Math.min(this.rows.size(), this.scroll + VISIBLE_ROWS);
        for (int i = this.scroll; i < end; i++) {
            int rowY = (i - this.scroll) * ROW_HEIGHT;
            if (mouseY < rowY || mouseY >= rowY + ROW_HEIGHT) {
                continue;
            }
            TipRow row = this.rows.get(i);
            if (isOver(mouseX, mouseY, rowY, LOCATE_X, LOCATE_WIDTH)) {
                locate(row);
                return Interactable.Result.SUCCESS;
            }
            if (isOver(mouseX, mouseY, rowY, DELETE_X, DELETE_WIDTH)) {
                delete(row);
                return Interactable.Result.SUCCESS;
            }
            if (isOver(mouseX, mouseY, rowY, READ_X, READ_WIDTH)) {
                markRead(row);
                return Interactable.Result.SUCCESS;
            }
        }
        return Interactable.Result.ACCEPT;
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        ensureRows();
        int max = Math.max(0, this.rows.size() - VISIBLE_ROWS);
        if (max <= 0) {
            return false;
        }
        this.scroll = Math.max(0, Math.min(max, this.scroll + (scrollDirection.isDown() ? 1 : -1)));
        return true;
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
        }
    }

    private void ensureRows() {
        String blob = this.tipsValue.getValue();
        if (blob == null) {
            blob = "";
        }
        if (blob.equals(this.lastBlob)) {
            return;
        }
        this.lastBlob = blob;

        List<TipRow> parsed = new ArrayList<>();
        if (!blob.isEmpty()) {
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
        }
        this.rows = parsed;
        this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.rows.size() - VISIBLE_ROWS)));
    }

    private void drawScrollBar() {
        if (this.rows.size() <= VISIBLE_ROWS) {
            return;
        }
        int trackHeight = VISIBLE_ROWS * ROW_HEIGHT;
        GuiDraw.drawRect(WIDTH - 2, 0, 2, trackHeight, 0x30FFFFFF);

        int thumbHeight = Math.max(12, trackHeight * VISIBLE_ROWS / this.rows.size());
        int maxScroll = this.rows.size() - VISIBLE_ROWS;
        int thumbY = (trackHeight - thumbHeight) * this.scroll / maxScroll;
        GuiDraw.drawRect(WIDTH - 2, thumbY, 2, thumbHeight, 0xFFB0B0B0);
    }

    private void drawButton(FontRenderer fontRenderer, String label, int buttonX, int buttonY, int width,
        boolean hovered, int color) {
        GuiDraw.drawRect(buttonX, buttonY, width, BUTTON_HEIGHT, hovered ? 0x80FFFFFF : 0x30FFFFFF);
        int textWidth = (int) (fontRenderer.getStringWidth(label) * BUTTON_SCALE);
        GuiDraw.drawText(
            label,
            buttonX + (width - textWidth) / 2f,
            buttonY + (BUTTON_HEIGHT - 8 * BUTTON_SCALE) / 2f,
            BUTTON_SCALE,
            color,
            false);
    }

    private static boolean isOver(int mouseX, int mouseY, int rowY, int buttonX, int width) {
        return mouseX >= buttonX && mouseX < buttonX + width
            && mouseY >= rowY + BUTTON_Y
            && mouseY < rowY + BUTTON_Y + BUTTON_HEIGHT;
    }

    private static String trim(FontRenderer fontRenderer, String text, int width) {
        if (text == null) {
            return "";
        }
        return fontRenderer.trimStringToWidth(text, width);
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
