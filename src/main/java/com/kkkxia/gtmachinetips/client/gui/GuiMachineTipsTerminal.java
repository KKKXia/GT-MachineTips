package com.kkkxia.gtmachinetips.client.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;

import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;

import appeng.client.gui.AEBaseGui;
import appeng.client.gui.widgets.MEGuiTextField;
import appeng.core.localization.ColorUtils;

public class GuiMachineTipsTerminal extends AEBaseGui {

    private static final int PANEL_WIDTH = 195;
    private static final int PANEL_HEIGHT = 96;

    private static final int FIELD_WIDTH = 175;
    private static final int FIELD_HEIGHT = 12;

    private static final int LIST_X = 12;
    private static final int LIST_Y = 46;
    private static final int LIST_WIDTH = FIELD_WIDTH;
    private static final int LIST_ROW_HEIGHT = 10;
    private static final int LIST_MAX_ROWS = 6;

    private final MEGuiTextField recipientField;
    private final MEGuiTextField contentField;

    private String playerData = "";
    private List<String> players = Collections.emptyList();

    private String completionPrefix;
    private List<String> completionMatches = Collections.emptyList();
    private int completionIndex = -1;

    private String cachedLookupPrefix;
    private List<String> cachedMatches = Collections.emptyList();

    public GuiMachineTipsTerminal(InventoryPlayer inventory, TileEntity tile) {
        super(new ContainerMachineTipsTerminal(inventory, tile));
        this.xSize = PANEL_WIDTH;
        this.ySize = PANEL_HEIGHT;

        this.recipientField = new MEGuiTextField(FIELD_WIDTH, FIELD_HEIGHT);
        this.recipientField.setMaxStringLength(32);
        this.recipientField.setText(Minecraft.getMinecraft().thePlayer.getCommandSenderName());

        this.contentField = new MEGuiTextField(FIELD_WIDTH, FIELD_HEIGHT);
        this.contentField.setMaxStringLength(1000);
    }

    @Override
    public void initGui() {
        super.initGui();

        this.recipientField.x = this.guiLeft + 12;
        this.recipientField.y = this.guiTop + 33;
        this.contentField.x = this.guiLeft + 12;
        this.contentField.y = this.guiTop + 63;

        this.recipientField.setFocused(true);
        this.refreshPlayers();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.refreshPlayers();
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
        this.recipientField.drawTextBox();
        this.contentField.drawTextBox();
    }

    @Override
    public void drawFG(int offsetX, int offsetY, int mouseX, int mouseY) {
        int textColor = ColorUtils.guiTextColorGray.getColor();

        this.fontRendererObj
            .drawString(StatCollector.translateToLocal("gui.gtmachinetips.terminal.title"), 10, 8, textColor);
        this.fontRendererObj
            .drawString(StatCollector.translateToLocal("gui.gtmachinetips.recipient"), 12, 22, textColor);
        this.fontRendererObj.drawString(StatCollector.translateToLocal("gui.gtmachinetips.content"), 12, 52, textColor);

        String hint = StatCollector.translateToLocal("gui.gtmachinetips.hint");
        this.fontRendererObj
            .drawString(hint, this.xSize - 7 - this.fontRendererObj.getStringWidth(hint), 78, textColor);

        this.drawPlayerList(mouseX - this.guiLeft, mouseY - this.guiTop);
    }

    @Override
    protected boolean enableSpaceClicking() {
        return false;
    }

    @Override
    protected void keyTyped(char character, int key) {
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

    private void drawPanel(int x, int y) {
        drawRect(x, y, x + this.xSize, y + this.ySize, 0xFF000000);
        drawRect(x + 1, y + 1, x + this.xSize - 1, y + this.ySize - 1, 0xFFC6C6C6);
        drawRect(x + 6, y + 6, x + this.xSize - 6, y + this.ySize - 6, 0xFF373737);
        drawRect(x + 7, y + 7, x + this.xSize - 7, y + this.ySize - 7, 0xFF8B8B8B);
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
        int listBottom = LIST_Y + rows * LIST_ROW_HEIGHT;

        drawRect(LIST_X - 1, LIST_Y - 1, LIST_X + LIST_WIDTH + 1, listBottom + 1, 0xFF000000);
        drawRect(LIST_X, LIST_Y, LIST_X + LIST_WIDTH, listBottom, 0xFF8B8B8B);

        int textColor = ColorUtils.guiTextColorGray.getColor();
        for (int i = 0; i < rows; i++) {
            int rowY = LIST_Y + i * LIST_ROW_HEIGHT;
            boolean hovered = mouseX >= LIST_X && mouseX < LIST_X + LIST_WIDTH
                && mouseY >= rowY
                && mouseY < rowY + LIST_ROW_HEIGHT;
            boolean completing = this.completionPrefix != null && i == this.completionIndex;

            if (hovered || completing) {
                drawRect(
                    LIST_X,
                    rowY,
                    LIST_X + LIST_WIDTH,
                    rowY + LIST_ROW_HEIGHT,
                    completing ? 0xFF555555 : 0xFF373737);
            }

            this.fontRendererObj
                .drawString(matches.get(i), LIST_X + 2, rowY + 1, hovered || completing ? 0xFFFFFF : textColor);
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
        if (mouseX < LIST_X || mouseX >= LIST_X + LIST_WIDTH || mouseY < LIST_Y) {
            return -1;
        }

        int row = (mouseY - LIST_Y) / LIST_ROW_HEIGHT;
        return row >= 0 && row < rows ? row : -1;
    }
}
