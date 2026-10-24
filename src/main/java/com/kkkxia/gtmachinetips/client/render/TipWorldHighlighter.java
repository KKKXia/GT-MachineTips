package com.kkkxia.gtmachinetips.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.kkkxia.gtmachinetips.tip.TipMachine;
import com.kkkxia.gtmachinetips.tip.TipSummary;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class TipWorldHighlighter {

    private static final long DURATION_MS = 8000L;

    private static final float MIN_EDGE = -0.01f;
    private static final float MAX_EDGE = 1.01f;

    private static int dimension;
    private static int x;
    private static int y;
    private static int z;
    private static String machineNameKey;
    private static String machineNameFallback;
    private static String sender;
    private static long expireAt;

    public static void start(TipSummary tip, TipMachine machine) {
        if (tip == null || machine == null) {
            return;
        }

        start(
            machine.getDimension(),
            machine.getX(),
            machine.getY(),
            machine.getZ(),
            machine.getNameKey(),
            machine.getNameFallback(),
            tip.getSender());
    }

    public static void start(int dimension, int x, int y, int z, String machineNameKey, String machineNameFallback,
        String sender) {
        TipWorldHighlighter.dimension = dimension;
        TipWorldHighlighter.x = x;
        TipWorldHighlighter.y = y;
        TipWorldHighlighter.z = z;
        TipWorldHighlighter.machineNameKey = machineNameKey;
        TipWorldHighlighter.machineNameFallback = machineNameFallback;
        TipWorldHighlighter.sender = sender;
        expireAt = System.currentTimeMillis() + DURATION_MS;
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (System.currentTimeMillis() > expireAt) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP player = mc.thePlayer;
        if (player == null) {
            return;
        }

        World world = player.worldObj;
        if (world == null || world.provider.dimensionId != dimension) {
            return;
        }
        if (!world.blockExists(x, y, z)) {
            return;
        }

        RenderManager renderManager = RenderManager.instance;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        GL11.glTranslated(x - renderManager.viewerPosX, y - renderManager.viewerPosY, z - renderManager.viewerPosZ);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glLineWidth(2.5f);

        float alpha = (float) (0.45 + 0.45 * Math.sin(System.currentTimeMillis() / 200.0));
        GL11.glColor4f(1.0f, 0.75f, 0.2f, alpha);

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_LINES);
        addEdge(tessellator, MIN_EDGE, MIN_EDGE, MIN_EDGE, MAX_EDGE, MIN_EDGE, MIN_EDGE);
        addEdge(tessellator, MAX_EDGE, MIN_EDGE, MIN_EDGE, MAX_EDGE, MIN_EDGE, MAX_EDGE);
        addEdge(tessellator, MAX_EDGE, MIN_EDGE, MAX_EDGE, MIN_EDGE, MIN_EDGE, MAX_EDGE);
        addEdge(tessellator, MIN_EDGE, MIN_EDGE, MAX_EDGE, MIN_EDGE, MIN_EDGE, MIN_EDGE);
        addEdge(tessellator, MIN_EDGE, MAX_EDGE, MIN_EDGE, MAX_EDGE, MAX_EDGE, MIN_EDGE);
        addEdge(tessellator, MAX_EDGE, MAX_EDGE, MIN_EDGE, MAX_EDGE, MAX_EDGE, MAX_EDGE);
        addEdge(tessellator, MAX_EDGE, MAX_EDGE, MAX_EDGE, MIN_EDGE, MAX_EDGE, MAX_EDGE);
        addEdge(tessellator, MIN_EDGE, MAX_EDGE, MAX_EDGE, MIN_EDGE, MAX_EDGE, MIN_EDGE);
        addEdge(tessellator, MIN_EDGE, MIN_EDGE, MIN_EDGE, MIN_EDGE, MAX_EDGE, MIN_EDGE);
        addEdge(tessellator, MAX_EDGE, MIN_EDGE, MIN_EDGE, MAX_EDGE, MAX_EDGE, MIN_EDGE);
        addEdge(tessellator, MAX_EDGE, MIN_EDGE, MAX_EDGE, MAX_EDGE, MAX_EDGE, MAX_EDGE);
        addEdge(tessellator, MIN_EDGE, MIN_EDGE, MAX_EDGE, MIN_EDGE, MAX_EDGE, MAX_EDGE);
        tessellator.draw();

        GL11.glPushMatrix();
        GL11.glTranslated(0.5, 1.35, 0.5);
        GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
        GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
        GL11.glScalef(-0.025f, -0.025f, 0.025f);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glEnable(GL11.GL_TEXTURE_2D);

        String machineName = machineDisplay();
        mc.fontRenderer
            .drawStringWithShadow(machineName, -mc.fontRenderer.getStringWidth(machineName) / 2, 0, 0xFFFFFF);

        String senderLine = StatCollector
            .translateToLocalFormatted("gui.gtmachinetips.detail.title", sender == null ? "" : sender);
        mc.fontRenderer.drawStringWithShadow(senderLine, -mc.fontRenderer.getStringWidth(senderLine) / 2, 12, 0xAAAAAA);

        GL11.glPopMatrix();

        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static void addEdge(Tessellator tessellator, float x1, float y1, float z1, float x2, float y2, float z2) {
        tessellator.addVertex(x1, y1, z1);
        tessellator.addVertex(x2, y2, z2);
    }

    private static String machineDisplay() {
        String key = machineNameKey;
        if (key != null && !key.isEmpty() && !"GT5U.gui.title.unknown".equals(key)) {
            String translated = StatCollector.translateToLocal(key);
            if (!translated.equals(key)) {
                return translated;
            }
        }

        String fallback = machineNameFallback;
        if (fallback != null && !fallback.isEmpty()) {
            return fallback;
        }
        return StatCollector.translateToLocal("gui.gtmachinetips.unknownMachine");
    }
}
