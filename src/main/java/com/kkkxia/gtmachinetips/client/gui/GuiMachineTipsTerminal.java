package com.kkkxia.gtmachinetips.client.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;

import com.kkkxia.gtmachinetips.Config;
import com.kkkxia.gtmachinetips.client.render.TipWorldHighlighter;
import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.TipNetwork;
import com.kkkxia.gtmachinetips.network.packet.C2SDeleteTip;
import com.kkkxia.gtmachinetips.network.packet.C2SMarkRead;
import com.kkkxia.gtmachinetips.network.packet.C2SRequestTipDetail;
import com.kkkxia.gtmachinetips.network.packet.C2SRequestTips;
import com.kkkxia.gtmachinetips.network.packet.C2SSendTip;
import com.kkkxia.gtmachinetips.network.packet.C2SToggleSelecting;
import com.kkkxia.gtmachinetips.tip.TipMachine;
import com.kkkxia.gtmachinetips.tip.TipSummary;
import com.kkkxia.gtmachinetips.tip.TipValidation;

import appeng.api.config.Settings;
import appeng.api.config.TerminalStyle;
import appeng.client.gui.AEBaseGui;
import appeng.client.gui.widgets.GuiAeButton;
import appeng.client.gui.widgets.GuiImgButton;
import appeng.client.gui.widgets.GuiScrollbar;
import appeng.client.gui.widgets.GuiSimpleImgButton;
import appeng.client.gui.widgets.MEGuiTextField;
import appeng.core.localization.ColorUtils;

public class GuiMachineTipsTerminal extends AEBaseGui {

    private static final int PANEL_WIDTH = 195;

    private static final int FIELD_WIDTH = 171;
    private static final int FIELD_HEIGHT = 14;

    private static final int PREVIEW_X = 12;
    private static final int PREVIEW_WIDTH = FIELD_WIDTH;
    private static final int PREVIEW_LABEL_GAP = 12;
    private static final int PREVIEW_TEXT_X = 16;
    private static final int PREVIEW_TEXT_WIDTH = 165;
    private static final int PREVIEW_TEXT_OFFSET_Y = 4;
    private static final int PREVIEW_LINE_HEIGHT = 10;

    private static final int MACHINE_BAR_Y = 24;
    private static final int MACHINE_LIST_X = 12;
    private static final int MACHINE_LIST_Y = 42;
    private static final int MACHINE_LIST_WIDTH = 160;
    private static final int MACHINE_ROW_HEIGHT = 12;
    private static final int MACHINE_TEXT_WIDTH = 156;

    private static final int ADD_MACHINE_BUTTON_ID = 5;
    private static final int ADD_MACHINE_BUTTON_X = 123;
    private static final int ADD_MACHINE_BUTTON_Y = 23;
    private static final int ADD_MACHINE_BUTTON_WIDTH = 64;
    private static final int ADD_MACHINE_BUTTON_HEIGHT = 16;

    private static final int LIST_X = 12;
    private static final int LIST_WIDTH = FIELD_WIDTH;
    private static final int LIST_ROW_HEIGHT = 11;
    private static final int LIST_MAX_ROWS = 6;

    private static final int SEND_BUTTON_X = 139;
    private static final int SEND_BUTTON_WIDTH = 48;
    private static final int SEND_BUTTON_HEIGHT = 16;
    private static final int SEND_BUTTON_ID = 1;

    private static final int STATUS_X = 12;
    private static final int STATUS_MAX_WIDTH = 122;

    private static final int RECEIVE_LIST_X = 12;
    private static final int RECEIVE_LIST_Y = 24;
    private static final int RECEIVE_LIST_WIDTH = 160;
    private static final int RECEIVE_ROW_HEIGHT = 22;
    private static final int SCROLLBAR_X = 175;
    private static final int SCROLLBAR_WIDTH = 12;

    private static final int DETAIL_HEADER_Y = 24;
    private static final int DETAIL_MACHINE_Y = 34;
    private static final int DETAIL_MACHINE_ROW_HEIGHT = 10;
    private static final int DETAIL_MACHINE_WIDTH = 160;
    private static final int DETAIL_LINE_HEIGHT = 10;
    private static final int DETAIL_LOCATE_BUTTON_ID = 4;
    private static final int DETAIL_BACK_BUTTON_ID = 2;
    private static final int DETAIL_DELETE_BUTTON_ID = 3;

    private final MEGuiTextField recipientField;
    private final MEGuiTextField contentField;

    private GuiAeButton sendButton;
    private GuiAeButton addMachineButton;
    private GuiSimpleImgButton pageButton;
    private GuiImgButton styleButton;
    private GuiAeButton locateButton;
    private GuiAeButton backButton;
    private GuiAeButton deleteButton;

    private final GuiScrollbar scrollbar = new GuiScrollbar();

    private boolean receivePage;
    private List<TipSummary> tips = Collections.emptyList();
    private boolean tipsLoading;

    private List<TipMachine> selectedMachines = Collections.emptyList();
    private boolean selectingMachines;
    private String cachedMachinesBlob;

    private boolean detailOpen;
    private boolean detailLoading;
    private TipSummary selectedTip;
    private String detailContent;
    private List<String> detailLines = Collections.emptyList();
    private List<TipMachine> detailMachines = Collections.emptyList();
    private int selectedMachineIndex;

    private int statusTicks;
    private boolean statusError;
    private String statusMessage = "";

    private String playerData = "";
    private List<String> players = Collections.emptyList();

    private String completionPrefix;
    private List<String> completionMatches = Collections.emptyList();
    private int completionIndex = -1;

    private String cachedLookupPrefix;
    private List<String> cachedMatches = Collections.emptyList();

    private String cachedPreviewText;
    private List<String> cachedPreviewLines = Collections.emptyList();

    public GuiMachineTipsTerminal(InventoryPlayer inventory) {
        super(new ContainerMachineTipsTerminal(inventory));
        this.xSize = PANEL_WIDTH;
        this.ySize = this.getPanelHeight();

        this.recipientField = new MEGuiTextField(FIELD_WIDTH, FIELD_HEIGHT);
        this.recipientField.setMaxStringLength(32);
        this.recipientField.setText(Minecraft.getMinecraft().thePlayer.getCommandSenderName());
        this.recipientField.setCursorPositionEnd();

        this.contentField = new MEGuiTextField(FIELD_WIDTH, FIELD_HEIGHT);
        this.contentField.setMaxStringLength(1000);
    }

    @Override
    public void initGui() {
        this.ySize = this.getPanelHeight();
        this.cachedPreviewText = null;
        super.initGui();

        this.recipientField.x = this.guiLeft + 12;
        this.recipientField.y = this.guiTop + this.getRecipientFieldY();
        this.contentField.x = this.guiLeft + 12;
        this.contentField.y = this.guiTop + this.getContentFieldY();

        this.refreshPlayers();

        this.pageButton = new GuiSimpleImgButton(
            this.guiLeft - 18,
            this.guiTop + 8,
            this.receivePage ? 48 : 49,
            StatCollector.translateToLocal(
                this.receivePage ? "gui.gtmachinetips.page.toSend" : "gui.gtmachinetips.page.toReceive"));
        this.buttonList.add(this.pageButton);

        this.styleButton = new GuiImgButton(
            this.guiLeft - 18,
            this.guiTop + 28,
            Settings.TERMINAL_STYLE,
            Config.terminalTall ? TerminalStyle.TALL : TerminalStyle.SMALL);
        this.buttonList.add(this.styleButton);

        if (!this.receivePage) {
            this.recipientField.setFocused(true);

            this.addMachineButton = new GuiAeButton(
                ADD_MACHINE_BUTTON_ID,
                this.guiLeft + ADD_MACHINE_BUTTON_X,
                this.guiTop + ADD_MACHINE_BUTTON_Y,
                ADD_MACHINE_BUTTON_WIDTH,
                ADD_MACHINE_BUTTON_HEIGHT,
                StatCollector.translateToLocal(
                    this.selectingMachines ? "gui.gtmachinetips.machines.stop" : "gui.gtmachinetips.machines.add"),
                StatCollector.translateToLocal("gui.gtmachinetips.machines.add.tooltip"));
            this.buttonList.add(this.addMachineButton);

            this.sendButton = new GuiAeButton(
                SEND_BUTTON_ID,
                this.guiLeft + SEND_BUTTON_X,
                this.guiTop + this.getSendButtonY(),
                SEND_BUTTON_WIDTH,
                SEND_BUTTON_HEIGHT,
                StatCollector.translateToLocal("gui.gtmachinetips.send"),
                StatCollector.translateToLocal("gui.gtmachinetips.send.tooltip"));
            this.buttonList.add(this.sendButton);

            this.backButton = null;
            this.deleteButton = null;
            this.locateButton = null;

            int rows = this.getMachineVisibleRows();
            this.scrollbar.setLeft(SCROLLBAR_X)
                .setTop(MACHINE_LIST_Y)
                .setWidth(SCROLLBAR_WIDTH)
                .setHeight(rows * MACHINE_ROW_HEIGHT);
            this.scrollbar.setRange(0, Math.max(0, this.selectedMachines.size() - rows), rows);
            this.setScrollBar(this.scrollbar);
            return;
        }

        this.sendButton = null;
        this.addMachineButton = null;
        this.recipientField.setFocused(false);
        this.contentField.setFocused(false);

        if (this.detailOpen) {
            this.locateButton = new GuiAeButton(
                DETAIL_LOCATE_BUTTON_ID,
                this.guiLeft + 12,
                this.guiTop + this.getDetailButtonY(),
                48,
                16,
                StatCollector.translateToLocal("gui.gtmachinetips.locate"),
                "");
            this.backButton = new GuiAeButton(
                DETAIL_BACK_BUTTON_ID,
                this.guiLeft + 64,
                this.guiTop + this.getDetailButtonY(),
                48,
                16,
                StatCollector.translateToLocal("gui.gtmachinetips.back"),
                "");
            this.deleteButton = new GuiAeButton(
                DETAIL_DELETE_BUTTON_ID,
                this.guiLeft + 116,
                this.guiTop + this.getDetailButtonY(),
                48,
                16,
                StatCollector.translateToLocal("gui.gtmachinetips.delete"),
                "");
            this.buttonList.add(this.locateButton);
            this.buttonList.add(this.backButton);
            this.buttonList.add(this.deleteButton);

            int lines = this.getDetailVisibleLines();
            this.scrollbar.setLeft(SCROLLBAR_X)
                .setTop(this.getDetailContentTop())
                .setWidth(SCROLLBAR_WIDTH)
                .setHeight(lines * DETAIL_LINE_HEIGHT);
            this.scrollbar.setRange(0, Math.max(0, this.detailLines.size() - lines), lines);
        } else {
            this.locateButton = null;
            this.backButton = null;
            this.deleteButton = null;

            int rows = this.getReceiveVisibleRows();
            this.scrollbar.setLeft(SCROLLBAR_X)
                .setTop(RECEIVE_LIST_Y)
                .setWidth(SCROLLBAR_WIDTH)
                .setHeight(rows * RECEIVE_ROW_HEIGHT);
            this.scrollbar.setRange(0, Math.max(0, this.tips.size() - rows), rows);
        }
        this.setScrollBar(this.scrollbar);
    }

    private int getPanelHeight() {
        int available = Math.max(160, this.height - 40);
        int limit;
        if (Config.terminalTall) {
            limit = 420;
        } else {
            limit = this.receivePage ? 220 : 260;
        }
        return Math.min(available, limit);
    }

    private int getReceiveVisibleRows() {
        return Math.max(4, (this.getPanelHeight() - RECEIVE_LIST_Y - 18) / RECEIVE_ROW_HEIGHT);
    }

    private int getMachineVisibleRows() {
        return Config.terminalTall ? 8 : 3;
    }

    private int getDetailVisibleLines() {
        int top = this.getDetailContentTop();
        int bottom = this.getPanelHeight() - 34;
        return Math.max(1, (bottom - top) / DETAIL_LINE_HEIGHT);
    }

    private int getDetailContentTop() {
        return DETAIL_MACHINE_Y + this.detailMachines.size() * DETAIL_MACHINE_ROW_HEIGHT + 6;
    }

    private int getRecipientLabelY() {
        return MACHINE_LIST_Y + this.getMachineVisibleRows() * MACHINE_ROW_HEIGHT + 6;
    }

    private int getRecipientFieldY() {
        return this.getRecipientLabelY() + 12;
    }

    private int getContentLabelY() {
        return this.getRecipientFieldY() + FIELD_HEIGHT + 6;
    }

    private int getContentFieldY() {
        return this.getContentLabelY() + 12;
    }

    private int getSendButtonY() {
        return this.getPanelHeight() - 26;
    }

    private int getStatusY() {
        return this.getPanelHeight() - 22;
    }

    private int getPreviewTop() {
        return this.getContentFieldY() + FIELD_HEIGHT + 6;
    }

    private int getPreviewBoxTop() {
        return this.getPreviewTop() + PREVIEW_LABEL_GAP;
    }

    private int getPreviewBottom() {
        return this.getPanelHeight() - 34;
    }

    private int getPlayerListY() {
        return this.getRecipientFieldY() + FIELD_HEIGHT + 2;
    }

    private int getDetailButtonY() {
        return this.getPanelHeight() - 26;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.statusTicks > 0) {
            this.statusTicks--;
        }
        this.refreshPlayers();
        this.refreshMachines();
    }

    private void refreshMachines() {
        ContainerMachineTipsTerminal container = (ContainerMachineTipsTerminal) this.inventorySlots;
        String blob = container.machinesBlob == null ? "" : container.machinesBlob;
        boolean selecting = container.selecting;
        if (blob.equals(this.cachedMachinesBlob) && selecting == this.selectingMachines) {
            return;
        }

        this.cachedMachinesBlob = blob;
        this.selectingMachines = selecting;
        this.selectedMachines = parseMachines(blob);

        if (this.receivePage) {
            return;
        }

        int rows = this.getMachineVisibleRows();
        this.scrollbar.setRange(0, Math.max(0, this.selectedMachines.size() - rows), rows);
        if (this.addMachineButton != null) {
            this.addMachineButton.displayString = StatCollector
                .translateToLocal(selecting ? "gui.gtmachinetips.machines.stop" : "gui.gtmachinetips.machines.add");
        }
    }

    private static List<TipMachine> parseMachines(String blob) {
        if (blob == null || blob.isEmpty()) {
            return Collections.emptyList();
        }

        List<TipMachine> machines = new ArrayList<>();
        for (String line : blob.split("\n")) {
            if (line.isEmpty()) {
                continue;
            }
            String[] fields = line.split("\t", -1);
            if (fields.length != 6) {
                continue;
            }
            try {
                machines.add(
                    new TipMachine(
                        Integer.parseInt(fields[0]),
                        Integer.parseInt(fields[1]),
                        Integer.parseInt(fields[2]),
                        Integer.parseInt(fields[3]),
                        fields[4],
                        fields[5]));
            } catch (NumberFormatException ignored) {
                // Skip malformed entries
            }
        }
        return machines;
    }

    private void refreshPlayers() {
        String raw = ((ContainerMachineTipsTerminal) this.inventorySlots).playerList;
        if (raw == null) {
            raw = "";
        }
        if (raw.equals(this.playerData)) {
            return;
        }

        this.playerData = raw;
        this.players = raw.isEmpty() ? Collections.emptyList() : Arrays.asList(raw.split("\n"));
        this.cachedLookupPrefix = null;
        this.resetCompletion();
    }

    @Override
    public void drawBG(int offsetX, int offsetY, int mouseX, int mouseY) {
        this.drawPanel(offsetX, offsetY);
        drawRect(offsetX + 10, offsetY + 20, offsetX + this.xSize - 10, offsetY + 21, 0xFF373737);

        if (this.receivePage) {
            return;
        }

        this.drawMachineListBox(offsetX, offsetY);
        this.drawFieldBox(this.recipientField);
        this.drawFieldBox(this.contentField);
        this.recipientField.drawTextBox();
        this.contentField.drawTextBox();
        this.drawPreviewBox(offsetX, offsetY);
    }

    private void drawMachineListBox(int offsetX, int offsetY) {
        int limit = this.getMachineVisibleRows();
        int left = offsetX + MACHINE_LIST_X;
        int top = offsetY + MACHINE_LIST_Y;
        int right = offsetX + MACHINE_LIST_X + MACHINE_LIST_WIDTH;
        int bottom = offsetY + MACHINE_LIST_Y + limit * MACHINE_ROW_HEIGHT;

        drawRect(left, top, right, bottom, 0xFF373737);
        drawRect(left + 1, top + 1, right - 1, bottom - 1, 0x40000000);
    }

    private void drawPreviewBox(int offsetX, int offsetY) {
        int boxTop = this.getPreviewBoxTop();
        int boxBottom = this.getPreviewBottom();
        if (boxBottom <= boxTop) {
            return;
        }

        int left = offsetX + PREVIEW_X;
        int right = offsetX + PREVIEW_X + PREVIEW_WIDTH;
        drawRect(left, offsetY + boxTop, right, offsetY + boxBottom, 0xFF373737);
        drawRect(left + 1, offsetY + boxTop + 1, right - 1, offsetY + boxBottom - 1, 0x40000000);
    }

    @Override
    public void drawFG(int offsetX, int offsetY, int mouseX, int mouseY) {
        int textColor = ColorUtils.guiTextColorGray.getColor();

        this.fontRendererObj
            .drawString(StatCollector.translateToLocal("gui.gtmachinetips.terminal.title"), 10, 8, textColor);

        if (this.receivePage) {
            this.drawReceiveFG(mouseX - this.guiLeft, mouseY - this.guiTop, textColor);
            return;
        }

        this.drawMachineList(textColor);
        this.fontRendererObj.drawString(
            StatCollector.translateToLocal("gui.gtmachinetips.recipient"),
            12,
            this.getRecipientLabelY(),
            textColor);
        this.fontRendererObj.drawString(
            StatCollector.translateToLocal("gui.gtmachinetips.content"),
            12,
            this.getContentLabelY(),
            textColor);

        String hint = StatCollector.translateToLocal("gui.gtmachinetips.hint");
        this.fontRendererObj.drawString(
            hint,
            Math.max(12, this.xSize - 8 - this.fontRendererObj.getStringWidth(hint)),
            this.getRecipientLabelY(),
            textColor);

        String counter = this.contentField.getText()
            .length() + "/1000";
        this.fontRendererObj.drawString(
            counter,
            Math.max(12, this.xSize - 8 - this.fontRendererObj.getStringWidth(counter)),
            this.getContentLabelY(),
            textColor);

        this.drawPreview();

        this.drawPlayerList(mouseX - this.guiLeft, mouseY - this.guiTop);

        if (this.statusTicks > 0 && !this.statusMessage.isEmpty()) {
            this.fontRendererObj.drawString(
                this.fontRendererObj.trimStringToWidth(this.statusMessage, STATUS_MAX_WIDTH),
                STATUS_X,
                this.getStatusY(),
                this.statusError ? 0xAA0000 : 0x006600);
        }
    }

    private void drawPreview() {
        this.fontRendererObj.drawString(
            StatCollector.translateToLocal("gui.gtmachinetips.preview"),
            PREVIEW_X,
            this.getPreviewTop(),
            ColorUtils.guiTextColorGray.getColor());

        int boxTop = this.getPreviewBoxTop();
        int boxBottom = this.getPreviewBottom();
        if (boxBottom <= boxTop) {
            return;
        }

        String content = this.contentField.getText();
        if (content == null || content.isEmpty()) {
            this.fontRendererObj.drawString(
                StatCollector.translateToLocal("gui.gtmachinetips.preview.empty"),
                PREVIEW_TEXT_X,
                boxTop + PREVIEW_TEXT_OFFSET_Y,
                0x808080);
            return;
        }

        List<String> lines = this.getPreviewLines(content);
        int maxLines = Math.max(0, (boxBottom - boxTop) / PREVIEW_LINE_HEIGHT);
        int end = Math.min(lines.size(), maxLines);
        for (int i = 0; i < end; i++) {
            this.fontRendererObj.drawString(
                lines.get(i),
                PREVIEW_TEXT_X,
                boxTop + PREVIEW_TEXT_OFFSET_Y + i * PREVIEW_LINE_HEIGHT,
                0xFFFFFF);
        }
    }

    private List<String> getPreviewLines(String content) {
        if (!content.equals(this.cachedPreviewText)) {
            this.cachedPreviewText = content;
            this.cachedPreviewLines = this.fontRendererObj.listFormattedStringToWidth(content, PREVIEW_TEXT_WIDTH);
        }
        return this.cachedPreviewLines;
    }

    private void drawMachineList(int textColor) {
        String count = StatCollector
            .translateToLocalFormatted("gui.gtmachinetips.machines.count", this.selectedMachines.size());
        this.fontRendererObj.drawString(count, 12, MACHINE_BAR_Y, textColor);

        int rows = this.getMachineVisibleRows();
        if (this.selectedMachines.isEmpty()) {
            String none = StatCollector.translateToLocal("gui.gtmachinetips.machines.none");
            int x = MACHINE_LIST_X + (MACHINE_LIST_WIDTH - this.fontRendererObj.getStringWidth(none)) / 2;
            int y = MACHINE_LIST_Y + rows * MACHINE_ROW_HEIGHT / 2 - 4;
            this.fontRendererObj.drawString(none, x, y, textColor);
            return;
        }

        int scroll = this.scrollbar.getCurrentScroll();
        int end = Math.min(this.selectedMachines.size(), scroll + rows);
        for (int i = scroll; i < end; i++) {
            int rowY = MACHINE_LIST_Y + (i - scroll) * MACHINE_ROW_HEIGHT;
            TipMachine machine = this.selectedMachines.get(i);
            String line = machineDisplay(
                machine) + " (" + machine.getX() + ", " + machine.getY() + ", " + machine.getZ() + ")";
            this.fontRendererObj
                .drawString(this.fontRendererObj.trimStringToWidth(line, MACHINE_TEXT_WIDTH), 14, rowY + 2, textColor);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button == this.styleButton) {
            Config.setTerminalTall(!Config.terminalTall);
            this.reinitalize();
            return;
        }

        if (button == this.pageButton) {
            this.togglePage();
            return;
        }

        if (this.receivePage) {
            if (button == this.locateButton) {
                this.locateSelectedTip();
                return;
            }
            if (button == this.backButton) {
                this.clearDetail();
                this.reinitalize();
                return;
            }
            if (button == this.deleteButton) {
                this.deleteSelectedTip();
                return;
            }
            super.actionPerformed(button);
            return;
        }

        if (button == this.addMachineButton) {
            TipNetwork.INSTANCE.sendToServer(new C2SToggleSelecting());
            return;
        }

        if (button != this.sendButton) {
            super.actionPerformed(button);
            return;
        }

        if (this.selectedMachines.isEmpty()) {
            this.showStatus(TipValidation.MSG_NO_MACHINES, "", true);
            return;
        }

        String recipient = TipValidation.trim(this.recipientField.getText());
        String content = TipValidation.trim(this.contentField.getText());

        String error = TipValidation.validateRecipient(recipient);
        if (error == null) {
            error = TipValidation.validateContent(content);
        }
        if (error != null) {
            this.showStatus(error, "", true);
            return;
        }

        TipNetwork.INSTANCE.sendToServer(new C2SSendTip(recipient, content));
    }

    private void togglePage() {
        this.receivePage = !this.receivePage;
        this.clearDetail();

        if (this.receivePage) {
            this.recipientField.setFocused(false);
            this.contentField.setFocused(false);
            this.tipsLoading = true;
            TipNetwork.INSTANCE.sendToServer(new C2SRequestTips());
        }

        this.reinitalize();
    }

    private void clearDetail() {
        this.detailOpen = false;
        this.detailLoading = false;
        this.selectedTip = null;
        this.detailContent = null;
        this.detailLines = Collections.emptyList();
        this.detailMachines = Collections.emptyList();
        this.selectedMachineIndex = 0;
    }

    private void openDetail(TipSummary tip) {
        this.selectedTip = tip;
        this.detailOpen = true;
        this.detailContent = null;
        this.detailLines = Collections.emptyList();
        this.detailMachines = Collections.emptyList();
        this.selectedMachineIndex = 0;
        this.detailLoading = true;

        if (!tip.isRead()) {
            tip.markRead();
            TipNetwork.INSTANCE.sendToServer(
                new C2SMarkRead(
                    tip.getId()
                        .toString()));
        }
        TipNetwork.INSTANCE.sendToServer(
            new C2SRequestTipDetail(
                tip.getId()
                    .toString()));

        this.reinitalize();
    }

    public void onTipDetail(UUID id, String content, List<TipMachine> machines) {
        if (this.selectedTip == null || !this.selectedTip.getId()
            .equals(id)) {
            return;
        }

        this.detailContent = content == null ? "" : content;
        this.detailLines = this.fontRendererObj.listFormattedStringToWidth(this.detailContent, RECEIVE_LIST_WIDTH);
        this.detailMachines = machines == null ? Collections.emptyList() : new ArrayList<>(machines);
        this.selectedMachineIndex = 0;
        this.detailLoading = false;
        this.reinitalize();
    }

    public void onTipsList(List<TipSummary> list) {
        this.tips = list == null ? Collections.emptyList() : list;
        this.tipsLoading = false;

        if (this.selectedTip != null && !containsTip(this.selectedTip.getId())) {
            this.clearDetail();
        }

        this.reinitalize();
    }

    private boolean containsTip(UUID id) {
        for (TipSummary tip : this.tips) {
            if (tip.getId()
                .equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void deleteSelectedTip() {
        if (this.selectedTip == null) {
            return;
        }

        TipNetwork.INSTANCE.sendToServer(
            new C2SDeleteTip(
                this.selectedTip.getId()
                    .toString()));
        this.clearDetail();
        this.tipsLoading = true;
        this.reinitalize();
    }

    private void locateSelectedTip() {
        TipSummary tip = this.selectedTip;
        if (tip == null || this.detailMachines.isEmpty()) {
            return;
        }

        int index = Math.max(0, Math.min(this.selectedMachineIndex, this.detailMachines.size() - 1));
        TipMachine machine = this.detailMachines.get(index);

        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (player.worldObj.provider.dimensionId != machine.getDimension()) {
            this.showStatus("gtmachinetips.msg.otherDimension", "", true);
            player.addChatMessage(new ChatComponentTranslation("gtmachinetips.msg.otherDimension"));
            return;
        }

        player.closeScreen();

        double dx = machine.getX() + 0.5 - player.posX;
        double dy = machine.getY() + 0.5 - (player.posY + player.getEyeHeight());
        double dz = machine.getZ() + 0.5 - player.posZ;
        float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float pitch = (float) (-(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI));
        pitch = Math.max(-90f, Math.min(90f, pitch));

        player.rotationYaw = yaw;
        player.rotationPitch = pitch;
        player.prevRotationYaw = yaw;
        player.prevRotationPitch = pitch;

        TipWorldHighlighter.start(tip, machine);
    }

    public void onSendResult(boolean success, String key, String arg) {
        this.showStatus(key, arg, !success);
        if (success) {
            this.contentField.setText("");
        }
    }

    private void showStatus(String key, String arg, boolean error) {
        this.statusTicks = 100;
        this.statusError = error;
        this.statusMessage = StatCollector.translateToLocalFormatted(key, arg == null ? "" : arg);
    }

    @Override
    protected boolean enableSpaceClicking() {
        return false;
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (this.receivePage) {
            super.keyTyped(character, key);
            return;
        }

        if (key == Keyboard.KEY_TAB && this.recipientField.isFocused()) {
            this.completePlayerName();
            return;
        }

        boolean handled = this.recipientField.textboxKeyTyped(character, key)
            || this.contentField.textboxKeyTyped(character, key);
        if (handled) {
            this.resetCompletion();
        } else {
            super.keyTyped(character, key);
        }
    }

    @Override
    protected void mouseClicked(int xCoord, int yCoord, int btn) {
        int localX = xCoord - this.guiLeft;
        int localY = yCoord - this.guiTop;

        if (this.receivePage) {
            if (!this.detailOpen && btn == 0) {
                int index = this.getTipIndex(localX, localY);
                if (index >= 0) {
                    this.openDetail(this.tips.get(index));
                    return;
                }
            }
            if (this.detailOpen && btn == 0) {
                int index = this.getDetailMachineIndex(localX, localY);
                if (index >= 0) {
                    this.selectedMachineIndex = index;
                    return;
                }
            }
            super.mouseClicked(xCoord, yCoord, btn);
            return;
        }

        if (btn == 0 && this.recipientField.isFocused()) {
            int index = this.getPlayerListIndex(localX, localY);
            if (index >= 0) {
                this.recipientField.setText(
                    this.getMatches(this.getDisplayPrefix())
                        .get(index));
                this.recipientField.setCursorPositionEnd();
                this.resetCompletion();
                return;
            }
        }

        this.recipientField.mouseClicked(xCoord, yCoord, btn);
        this.contentField.mouseClicked(xCoord, yCoord, btn);
        this.resetCompletion();
        super.mouseClicked(xCoord, yCoord, btn);
    }

    private int getTipIndex(int localX, int localY) {
        if (localX < RECEIVE_LIST_X || localX > RECEIVE_LIST_X + RECEIVE_LIST_WIDTH) {
            return -1;
        }

        int listBottom = RECEIVE_LIST_Y + this.getReceiveVisibleRows() * RECEIVE_ROW_HEIGHT;
        if (localY < RECEIVE_LIST_Y || localY >= listBottom) {
            return -1;
        }

        int row = (localY - RECEIVE_LIST_Y) / RECEIVE_ROW_HEIGHT;
        int index = this.scrollbar.getCurrentScroll() + row;
        return index >= 0 && index < this.tips.size() ? index : -1;
    }

    private int getDetailMachineIndex(int localX, int localY) {
        if (localX < MACHINE_LIST_X || localX > MACHINE_LIST_X + MACHINE_LIST_WIDTH) {
            return -1;
        }

        int count = this.detailMachines.size();
        int bottom = DETAIL_MACHINE_Y + count * DETAIL_MACHINE_ROW_HEIGHT;
        if (localY < DETAIL_MACHINE_Y || localY >= bottom) {
            return -1;
        }

        return (localY - DETAIL_MACHINE_Y) / DETAIL_MACHINE_ROW_HEIGHT;
    }

    private void drawReceiveFG(int mouseX, int mouseY, int textColor) {
        if (this.detailOpen && this.selectedTip != null) {
            this.drawTipDetail(textColor);
        } else {
            this.drawTipList(mouseX, mouseY, textColor);
        }
    }

    private void drawTipList(int mouseX, int mouseY, int textColor) {
        int listCenterY = RECEIVE_LIST_Y + this.getReceiveVisibleRows() * RECEIVE_ROW_HEIGHT / 2 - 4;

        if (this.tipsLoading) {
            this.drawCenteredText("gui.gtmachinetips.loading", listCenterY, textColor);
            return;
        }
        if (this.tips.isEmpty()) {
            this.drawCenteredText("gui.gtmachinetips.empty", listCenterY, textColor);
            return;
        }

        int scroll = this.scrollbar.getCurrentScroll();
        int end = Math.min(this.tips.size(), scroll + this.getReceiveVisibleRows());
        for (int i = scroll; i < end; i++) {
            int rowY = RECEIVE_LIST_Y + (i - scroll) * RECEIVE_ROW_HEIGHT;
            TipSummary tip = this.tips.get(i);

            boolean hovered = mouseX >= RECEIVE_LIST_X && mouseX <= RECEIVE_LIST_X + RECEIVE_LIST_WIDTH
                && mouseY >= rowY
                && mouseY < rowY + RECEIVE_ROW_HEIGHT;
            if (hovered) {
                drawRect(
                    RECEIVE_LIST_X,
                    rowY,
                    RECEIVE_LIST_X + RECEIVE_LIST_WIDTH,
                    rowY + RECEIVE_ROW_HEIGHT,
                    0x40000000);
            }

            if (!tip.isRead()) {
                drawRect(14, rowY + 5, 17, rowY + 8, 0xFFFFD24A);
            }

            String sender = tip.getSender() == null ? "" : tip.getSender();
            int machineCount = tip.getMachineCount();
            String firstLine = sender + " · "
                + machineDisplay(tip)
                + (machineCount > 1 ? " +" + (machineCount - 1) : "");
            this.fontRendererObj.drawString(
                this.fontRendererObj.trimStringToWidth(firstLine, RECEIVE_LIST_WIDTH - 8),
                20,
                rowY + 3,
                tip.isRead() ? textColor : 0xFFFFFF);

            String secondLine = "(" + tip.getX()
                + ", "
                + tip.getY()
                + ", "
                + tip.getZ()
                + ") · "
                + (tip.getPreview() == null ? "" : tip.getPreview());
            this.fontRendererObj.drawString(
                this.fontRendererObj.trimStringToWidth(secondLine, RECEIVE_LIST_WIDTH),
                14,
                rowY + 12,
                textColor);
        }
    }

    private void drawTipDetail(int textColor) {
        TipSummary tip = this.selectedTip;
        String sender = tip.getSender() == null ? "" : tip.getSender();

        String header = StatCollector.translateToLocalFormatted("gui.gtmachinetips.detail.title", sender);
        this.fontRendererObj.drawString(
            this.fontRendererObj.trimStringToWidth(header, RECEIVE_LIST_WIDTH),
            12,
            DETAIL_HEADER_Y,
            textColor);

        for (int i = 0; i < this.detailMachines.size(); i++) {
            int rowY = DETAIL_MACHINE_Y + i * DETAIL_MACHINE_ROW_HEIGHT;
            if (i == this.selectedMachineIndex) {
                drawRect(
                    MACHINE_LIST_X,
                    rowY,
                    MACHINE_LIST_X + DETAIL_MACHINE_WIDTH,
                    rowY + DETAIL_MACHINE_ROW_HEIGHT,
                    0x40000000);
            }
            TipMachine machine = this.detailMachines.get(i);
            String line = machineDisplay(machine) + " · "
                + StatCollector.translateToLocalFormatted(
                    "gui.gtmachinetips.tip.coords",
                    machine.getX(),
                    machine.getY(),
                    machine.getZ(),
                    machine.getDimension());
            this.fontRendererObj.drawString(
                this.fontRendererObj.trimStringToWidth(line, DETAIL_MACHINE_WIDTH),
                12,
                rowY + 1,
                textColor);
        }

        int contentTop = this.getDetailContentTop();
        if (this.detailLoading || this.detailContent == null) {
            this.drawCenteredText("gui.gtmachinetips.loading", contentTop, textColor);
            return;
        }

        int scroll = this.scrollbar.getCurrentScroll();
        int end = Math.min(this.detailLines.size(), scroll + this.getDetailVisibleLines());
        for (int i = scroll; i < end; i++) {
            this.fontRendererObj
                .drawString(this.detailLines.get(i), 12, contentTop + (i - scroll) * DETAIL_LINE_HEIGHT, 0x202020);
        }
    }

    private void drawCenteredText(String key, int y, int color) {
        String text = StatCollector.translateToLocal(key);
        int x = RECEIVE_LIST_X + (RECEIVE_LIST_WIDTH - this.fontRendererObj.getStringWidth(text)) / 2;
        this.fontRendererObj.drawString(text, x, y, color);
    }

    private static String machineDisplay(TipMachine machine) {
        if (machine == null) {
            return StatCollector.translateToLocal("gui.gtmachinetips.unknownMachine");
        }

        String key = machine.getNameKey();
        if (key != null && !key.isEmpty() && !"GT5U.gui.title.unknown".equals(key)) {
            String translated = StatCollector.translateToLocal(key);
            if (!translated.equals(key)) {
                return translated;
            }
        }

        String fallback = machine.getNameFallback();
        if (fallback != null && !fallback.isEmpty()) {
            return fallback;
        }
        return StatCollector.translateToLocal("gui.gtmachinetips.unknownMachine");
    }

    private static String machineDisplay(TipSummary tip) {
        String key = tip.getMachineNameKey();
        if (key != null && !key.isEmpty() && !"GT5U.gui.title.unknown".equals(key)) {
            String translated = StatCollector.translateToLocal(key);
            if (!translated.equals(key)) {
                return translated;
            }
        }

        String fallback = tip.getMachineNameFallback();
        if (fallback != null && !fallback.isEmpty()) {
            return fallback;
        }
        return StatCollector.translateToLocal("gui.gtmachinetips.unknownMachine");
    }

    private void drawPanel(int x, int y) {
        drawRect(x, y, x + this.xSize, y + this.ySize, 0xFF000000);
        drawRect(x + 1, y + 1, x + this.xSize - 1, y + this.ySize - 1, 0xFFC6C6C6);
        drawRect(x + 6, y + 6, x + this.xSize - 6, y + this.ySize - 6, 0xFF373737);
        drawRect(x + 7, y + 7, x + this.xSize - 7, y + this.ySize - 7, 0xFF8B8B8B);
    }

    private void drawFieldBox(MEGuiTextField field) {
        int left = field.x - 2;
        int top = field.y - 2;
        int right = field.x + field.w + 2;
        int bottom = field.y + field.h + 2;

        drawRect(left, top, right, bottom, field.isFocused() ? 0xFFC6C6C6 : 0xFF373737);
        drawRect(left + 1, top + 1, right - 1, bottom - 1, 0x80000000);
    }

    private void drawPlayerList(int mouseX, int mouseY) {
        if (!this.recipientField.isFocused()) {
            return;
        }

        List<String> matches = this.getMatches(this.getDisplayPrefix());
        if (matches.isEmpty()) {
            return;
        }

        int rows = Math.min(matches.size(), LIST_MAX_ROWS);
        int listY = this.getPlayerListY();
        int listBottom = listY + rows * LIST_ROW_HEIGHT;

        drawRect(LIST_X - 1, listY - 1, LIST_X + LIST_WIDTH + 1, listBottom + 1, 0xFF000000);
        drawRect(LIST_X, listY, LIST_X + LIST_WIDTH, listBottom, 0xFF373737);
        drawRect(LIST_X + 1, listY + 1, LIST_X + LIST_WIDTH - 1, listBottom - 1, 0xFF8B8B8B);

        int textColor = ColorUtils.guiTextColorGray.getColor();
        for (int i = 0; i < rows; i++) {
            int rowY = listY + i * LIST_ROW_HEIGHT;
            boolean hovered = mouseX >= LIST_X + 1 && mouseX < LIST_X + LIST_WIDTH - 1
                && mouseY >= rowY
                && mouseY < rowY + LIST_ROW_HEIGHT;
            boolean completing = this.completionPrefix != null && i == this.completionIndex;

            if (hovered || completing) {
                drawRect(
                    LIST_X + 1,
                    rowY,
                    LIST_X + LIST_WIDTH - 1,
                    rowY + LIST_ROW_HEIGHT,
                    completing ? 0xFF555555 : 0xFF373737);
            }

            this.fontRendererObj
                .drawString(matches.get(i), LIST_X + 3, rowY + 2, hovered || completing ? 0xFFFFFF : textColor);
        }
    }

    private void completePlayerName() {
        if (this.completionPrefix == null) {
            this.completionPrefix = this.recipientField.getText();
            this.completionMatches = this.getMatches(this.completionPrefix);
            this.completionIndex = -1;
        }

        if (this.completionMatches.isEmpty()) {
            return;
        }

        this.completionIndex = (this.completionIndex + 1) % this.completionMatches.size();
        this.recipientField.setText(this.completionMatches.get(this.completionIndex));
        this.recipientField.setCursorPositionEnd();
    }

    private void resetCompletion() {
        this.completionPrefix = null;
        this.completionMatches = Collections.emptyList();
        this.completionIndex = -1;
    }

    private String getDisplayPrefix() {
        return this.completionPrefix != null ? this.completionPrefix : this.recipientField.getText();
    }

    private List<String> getMatches(String prefix) {
        String normalized = prefix.toLowerCase(Locale.ROOT);
        if (normalized.equals(this.cachedLookupPrefix)) {
            return this.cachedMatches;
        }

        this.cachedLookupPrefix = normalized;
        List<String> matches = new ArrayList<>();
        for (String name : this.players) {
            if (name.toLowerCase(Locale.ROOT)
                .startsWith(normalized)) {
                matches.add(name);
            }
        }
        this.cachedMatches = matches;
        return matches;
    }

    private int getPlayerListIndex(int mouseX, int mouseY) {
        List<String> matches = this.getMatches(this.getDisplayPrefix());
        int rows = Math.min(matches.size(), LIST_MAX_ROWS);
        int listY = this.getPlayerListY();
        if (mouseX < LIST_X + 1 || mouseX >= LIST_X + LIST_WIDTH - 1 || mouseY < listY) {
            return -1;
        }

        int row = (mouseY - listY) / LIST_ROW_HEIGHT;
        return row >= 0 && row < rows ? row : -1;
    }
}
