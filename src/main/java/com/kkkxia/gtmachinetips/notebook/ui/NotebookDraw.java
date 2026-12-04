package com.kkkxia.gtmachinetips.notebook.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

import com.cleanroommc.modularui.drawable.GuiDraw;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Small drawing helpers shared by the notebook shell and canvas. */
@SideOnly(Side.CLIENT)
public final class NotebookDraw {

    public static final int BG = 0xFF0D1117;
    public static final int SURFACE = 0xFF161B22;
    public static final int SURFACE_ALT = 0xFF21262D;
    public static final int BORDER = 0xFF30363D;
    public static final int TEXT = 0xFFE6EDF3;
    public static final int MUTED = 0xFF8B949E;
    public static final int BLUE = 0xFF2F81F7;
    public static final int GREEN = 0xFF3FB950;
    public static final int AMBER = 0xFFD29922;
    public static final int RED = 0xFFF85149;
    public static final int PURPLE = 0xFFA371F7;

    private NotebookDraw() {}

    public static void rect(int x, int y, int width, int height, int color) {
        GuiDraw.drawRect(x, y, width, height, color);
    }

    public static void roundedRect(int x, int y, int width, int height, int radius, int color) {
        GuiDraw.drawRoundedRect(x, y, width, height, color, Math.max(0, radius), 6);
    }

    public static void outlinedRoundedRect(int x, int y, int width, int height, int radius, int fill, int border) {
        roundedRect(x, y, width, height, radius, border);
        if (width > 2 && height > 2) {
            roundedRect(x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), fill);
        }
    }

    public static void dashedRect(int x, int y, int width, int height, int color) {
        int dash = 4;
        for (int i = 0; i < width; i += dash * 2) {
            int w = Math.min(dash, width - i);
            rect(x + i, y, w, 1, color);
            rect(x + i, y + height - 1, w, 1, color);
        }
        for (int i = 0; i < height; i += dash * 2) {
            int h = Math.min(dash, height - i);
            rect(x, y + i, 1, h, color);
            rect(x + width - 1, y + i, 1, h, color);
        }
    }

    public static void line(int x0, int y0, int x1, int y1, int color) {
        int dx = x1 - x0;
        int dy = y1 - y0;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps <= 0) {
            rect(x0, y0, 1, 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x0 + dx * i / steps;
            int y = y0 + dy * i / steps;
            rect(x, y, 1, 1, color);
        }
    }

    public static void text(String text, int x, int y, float scale, int color, boolean shadow) {
        if (text == null || text.isEmpty()) return;
        GuiDraw.drawText(text, x, y, scale, color, shadow);
    }

    public static int textWidth(String text, float scale) {
        if (text == null || text.isEmpty()) return 0;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        return (int) Math.ceil(font.getStringWidth(text) * scale);
    }

    public static String trim(String text, int maxWidth, float scale) {
        if (text == null) return "";
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int max = (int) Math.floor(maxWidth / Math.max(0.01f, scale));
        if (font.getStringWidth(text) <= max) return text;
        String cut = font.trimStringToWidth(text, Math.max(1, max - font.getStringWidth("...")));
        return cut + "...";
    }

    public static boolean inside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }
}
