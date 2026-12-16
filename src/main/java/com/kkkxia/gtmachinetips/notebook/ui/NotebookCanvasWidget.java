package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.util.StatCollector;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.Stencil;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.ScrollWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineLink;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import codechicken.nei.PositionedStack;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Infinite production-line canvas with manual pan/zoom and node hit testing. */
@SideOnly(Side.CLIENT)
public class NotebookCanvasWidget extends ParentWidget<NotebookCanvasWidget> implements Interactable {

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");
    private static final long NEI_RETRY_COOLDOWN_MS = 5_000L;
    private static volatile int neiReloadGeneration;

    private static final int NODE_W = MachineNodeLayout.WIDTH;
    private static final int NODE_H = 56;
    private static final int RATE_LINE_STEP = 9;
    private static final int MAX_RATE_LINES = 4;
    private static final int EMPTY_W = 120;
    private static final int EMPTY_H = 56;
    private static final int NEI_PADDING_X = 8;
    private static final int NEI_PADDING_TOP = 12;
    private static final int NEI_PADDING_BOTTOM = 8;
    private static final int NEI_HINT_HEIGHT = 12;
    private static final int MIN_PANEL_W = 120;
    private static final int MIN_PANEL_H = 70;
    private static final float MIN_ZOOM = 0.7f;
    private static final float MAX_ZOOM = 1.7f;

    private final LineClientState state;
    private final NotebookUiState ui;
    private final ParentWidget<?> nodeLayer;
    private final NodeClipWidget nodeClip;
    private final RecipeHoverOverlayWidget hoverOverlay;
    private long nodeLayerRevision = Long.MIN_VALUE;

    private UUID canvasLineId;
    private float zoom = 1f;
    private float panX = 24f;
    private float panY = 24f;
    private boolean fitted;
    private boolean lastEditable;

    private int lastMouseX;
    private int lastMouseY;
    private boolean panning;
    private boolean moved;
    private boolean draggingNode;
    private UUID dragMachineId;
    private int dragDx;
    private int dragDy;
    private boolean connecting;
    private UUID connectingFrom;
    private int connectX;
    private int connectY;
    private UUID selectedEdgeFrom;
    private UUID selectedEdgeTo;

    private UUID hoverMachineId;
    private UUID recipeMachineId;
    private int hoverPanelX;
    private int hoverPanelY;
    private int hoverPanelW;
    private int hoverPanelH;
    private float recipeScale = 1f;
    private NotebookNeiRecipeWidget recipeWidget;
    private String recipeWidgetKey = "";
    private String recipeWidgetFailureKey = "";
    private long recipeWidgetRetryAt;
    private int recipeWidgetGeneration = -1;
    private final List<HoverSlot> hoverSlots = new ArrayList<>();

    public NotebookCanvasWidget(LineClientState state, NotebookUiState ui) {
        this.state = state;
        this.ui = ui;
        this.nodeLayer = new ParentWidget<>().sizeRel(1f)
            .disableThemeBackground(true);
        this.nodeClip = new NodeClipWidget();
        this.nodeClip.child(this.nodeLayer);
        this.hoverOverlay = new RecipeHoverOverlayWidget();
        child(this.nodeClip);
        child(this.hoverOverlay);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        syncNodeWidgets();
    }

    @Override
    public boolean canHover() {
        return true;
    }

    private void syncNodeWidgets() {
        ProductionLine line = state.selectedLine()
            .orElse(null);
        long revision = line == null ? Long.MIN_VALUE : line.revision();
        if (revision == nodeLayerRevision && nodeLayer.hasChildren()) return;
        nodeLayerRevision = revision;
        nodeLayer.removeAll();
        if (line == null || line.machines()
            .isEmpty()) {
            nodeLayer.scheduleResize();
            return;
        }
        for (MachineEntry machine : line.machines()) {
            nodeLayer.child(new MachineNodeWidget(this, machine));
        }
        nodeLayer.scheduleResize();
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        int height = getArea().height;

        NotebookDraw.rect(0, 0, width, height, NotebookDraw.BG);
        boolean editable = state.isActiveEditLockSelf();
        if (lastEditable != editable) {
            closeRecipeHover();
        }
        if (!fitted || !sameLine() || lastEditable != editable) {
            fit();
        }
        drawGrid(width, height);

        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null) {
            hoverMachineId = null;
            drawCentered(StatCollector.translateToLocal("gui.gtmachinetips.notebook.pick_line"), width, height);
            return;
        }
        if (line.machines()
            .isEmpty()) {
            hoverMachineId = null;
        }

        Stencil.apply(0, 0, width, height, context);
        try {
            drawEmptySlot(line);
            drawLinks(line);
            drawPorts(line);
            if (connecting) {
                MachineEntry from = find(line, connectingFrom);
                if (from != null) {
                    int[] port = outputPort(from);
                    drawCurve(port[0], port[1], connectX, connectY, NotebookDraw.BLUE, 2);
                    NotebookDraw.rect(connectX - 2, connectY - 2, 4, 4, NotebookDraw.BLUE);
                }
            }
            updateHover(line, width, height);
        } finally {
            Stencil.remove();
        }
        if (line.machines()
            .isEmpty() && !state.isActiveEditLockSelf()) {
            drawCentered(StatCollector.translateToLocal("gui.gtmachinetips.machine.empty"), width, height);
        }
        drawZoomControls(width, height);
    }

    private void drawGrid(int width, int height) {
        int spacing = Math.max(12, Math.round(20 * zoom));
        int offsetX = Math.round(panX) % spacing;
        int offsetY = Math.round(panY) % spacing;
        for (int x = offsetX; x < width; x += spacing) {
            for (int y = offsetY; y < height; y += spacing) {
                NotebookDraw.rect(x, y, 1, 1, 0x4421262D);
            }
        }
    }

    private void drawCentered(String text, int width, int height) {
        NotebookDraw
            .text(text, (width - NotebookDraw.textWidth(text, 0.8f)) / 2, height / 2, 0.8f, NotebookDraw.MUTED, false);
    }

    private static int nodeHeight(MachineEntry machine) {
        return MachineNodeLayout.height(machine);
    }

    private void updateHover(ProductionLine line, int width, int height) {
        int mx = mouseX();
        int my = mouseY();
        if (draggingNode || panning || connecting) {
            hoverMachineId = null;
            closeRecipeHover();
            return;
        }

        MachineEntry direct = machineAt(line, mx, my);
        hoverMachineId = direct == null ? null : direct.id();
        boolean editable = state.isActiveEditLockSelf();

        if (recipeMachineId != null) {
            MachineEntry panelMachine = find(line, recipeMachineId);
            if (panelMachine == null) {
                closeRecipeHover();
            }
        }

        if (recipeMachineId == null) {
            hoverSlots.clear();
            return;
        }
        MachineEntry machine = find(line, recipeMachineId);
        if (machine == null) {
            closeRecipeHover();
            return;
        }
        ensureRecipeWidget(machine);
        computeHoverPanel(machine, width, height);
    }

    private void closeRecipeHover() {
        recipeMachineId = null;
        hoverSlots.clear();
    }

    public static void invalidateNativeRecipeCache() {
        neiReloadGeneration++;
    }

    private void ensureRecipeWidget(MachineEntry machine) {
        if (recipeWidgetGeneration != neiReloadGeneration) {
            recipeWidgetGeneration = neiReloadGeneration;
            recipeWidget = null;
            recipeWidgetKey = "";
            recipeWidgetFailureKey = "";
            recipeWidgetRetryAt = 0L;
        }

        RecipeCard card = machine.recipe();
        String key = machine.recipeMapId() + '|'
            + card.neiHandlerId()
            + '|'
            + card.neiRecipeIndex()
            + '|'
            + card.outputs()
                .hashCode();
        if (key.equals(recipeWidgetKey) && recipeWidget != null) return;

        long now = System.currentTimeMillis();
        if (key.equals(recipeWidgetFailureKey) && now < recipeWidgetRetryAt) return;

        long started = System.nanoTime();
        recipeWidget = NotebookNeiRecipeWidget.create(machine.recipeMapId(), card);
        recipeWidgetKey = key;
        long elapsedMs = (System.nanoTime() - started) / 1_000_000L;
        if (recipeWidget != null) {
            recipeWidgetFailureKey = "";
            recipeWidgetRetryAt = 0L;
            if (elapsedMs >= 500L) {
                LOG.info(
                    "Native NEI recipe lookup took {} ms (map={}, handler={}, index={})",
                    elapsedMs,
                    machine.recipeMapId(),
                    card.neiHandlerId(),
                    card.neiRecipeIndex());
            }
            return;
        }

        if (!key.equals(recipeWidgetFailureKey)) {
            LOG.warn(
                "Native NEI recipe unavailable (map={}, handler={}, index={}, outputs={})",
                machine.recipeMapId(),
                card.neiHandlerId(),
                card.neiRecipeIndex(),
                card.outputs()
                    .size());
            recipeWidgetFailureKey = key;
        }
        recipeWidgetRetryAt = now + NEI_RETRY_COOLDOWN_MS;
    }

    private void computeHoverPanel(MachineEntry machine, int width, int height) {
        int nativeW = recipeWidget == null ? MIN_PANEL_W : Math.max(1, recipeWidget.w);
        int nativeH = recipeWidget == null ? 28 : Math.max(1, recipeWidget.h);
        int maxW = Math.max(MIN_PANEL_W, width - 8);
        int maxH = Math.max(MIN_PANEL_H, height - 8);
        float scaleW = (maxW - NEI_PADDING_X * 2) / (float) nativeW;
        float scaleH = (maxH - NEI_PADDING_TOP - NEI_PADDING_BOTTOM - NEI_HINT_HEIGHT) / (float) nativeH;
        recipeScale = Math.max(0.45f, Math.min(1f, Math.min(scaleW, scaleH)));
        hoverPanelW = Math.min(maxW, Math.round(nativeW * recipeScale) + NEI_PADDING_X * 2);
        hoverPanelH = Math
            .min(maxH, Math.round(nativeH * recipeScale) + NEI_PADDING_TOP + NEI_PADDING_BOTTOM + NEI_HINT_HEIGHT);

        int nodeX = screenX(machine);
        int nodeY = screenY(machine);
        int nodeW = Math.max(34, Math.round(NODE_W * zoom));
        int nodeH = Math.max(18, Math.round(nodeHeight(machine) * zoom));
        int panelX = nodeX + nodeW + 8;
        int panelY = nodeY;
        if (panelX + hoverPanelW > width - 4) {
            int left = nodeX - hoverPanelW - 8;
            if (left >= 4) {
                panelX = left;
            } else {
                panelX = nodeX;
                panelY = nodeY + nodeH + 8;
                if (panelY + hoverPanelH > height) {
                    panelY = nodeY - hoverPanelH - 8;
                }
            }
        }
        hoverPanelX = clamp(panelX, 4, Math.max(4, width - hoverPanelW - 4));
        hoverPanelY = clamp(panelY, 4, Math.max(4, height - hoverPanelH - 4));

        hoverSlots.clear();
        if (recipeWidget == null) return;
        int originX = hoverPanelX + NEI_PADDING_X;
        int originY = hoverPanelY + NEI_PADDING_TOP;
        int yShift = recipeWidget.recipeYShift();
        List<PositionedStack> outputs = recipeWidget.outputStacks();
        for (int i = 0; i < outputs.size(); i++) {
            PositionedStack output = outputs.get(i);
            int size = Math.max(8, Math.round(output.width * recipeScale));
            int slotX = originX + Math.round(output.relx * recipeScale);
            int slotY = originY + Math.round((output.rely + yShift) * recipeScale);
            hoverSlots.add(new HoverSlot(i, slotX, slotY, size));
        }
    }

    private boolean insideHoverPanel(int mouseX, int mouseY) {
        return recipeMachineId != null
            && NotebookDraw.inside(mouseX, mouseY, hoverPanelX, hoverPanelY, hoverPanelW, hoverPanelH);
    }

    private boolean insideHoverRegion(MachineEntry machine, int mouseX, int mouseY) {
        int nodeX = screenX(machine);
        int nodeY = screenY(machine);
        int nodeW = Math.max(34, Math.round(NODE_W * zoom));
        int nodeH = Math.max(18, Math.round(nodeHeight(machine) * zoom));
        int minX = Math.min(nodeX, hoverPanelX);
        int minY = Math.min(nodeY, hoverPanelY);
        int maxX = Math.max(nodeX + nodeW, hoverPanelX + hoverPanelW);
        int maxY = Math.max(nodeY + nodeH, hoverPanelY + hoverPanelH);
        return NotebookDraw.inside(mouseX, mouseY, minX, minY, maxX - minX, maxY - minY);
    }

    private void drawRecipeHover(ProductionLine line) {
        if (recipeMachineId == null) return;
        MachineEntry machine = find(line, recipeMachineId);
        if (machine == null) return;
        RecipeCard recipe = machine.recipe();
        int x = hoverPanelX;
        int y = hoverPanelY;
        NotebookDraw.roundedRect(x, y, hoverPanelW, hoverPanelH, 6, NotebookDraw.BORDER);
        NotebookDraw.roundedRect(x + 1, y + 1, hoverPanelW - 2, hoverPanelH - 2, 5, NotebookDraw.SURFACE);

        if (recipeWidget == null) {
            NotebookDraw.text(
                StatCollector.translateToLocal("gui.gtmachinetips.notebook.recipe_unavailable"),
                x + NEI_PADDING_X,
                y + NEI_PADDING_TOP + 4,
                0.55f,
                NotebookDraw.MUTED,
                false);
            return;
        }

        int originX = x + NEI_PADDING_X;
        int originY = y + NEI_PADDING_TOP;
        NotebookDraw.roundedRect(x + 1, y + 1, hoverPanelW - 2, hoverPanelH - 2, 5, 0xFFE8E8E8);
        GL11.glPushMatrix();
        GL11.glTranslatef(originX, originY, 0f);
        GL11.glScalef(recipeScale, recipeScale, 1f);
        recipeWidget.setLocation(0, 0);
        recipeWidget
            .draw(Math.round((mouseX() - originX) / recipeScale), Math.round((mouseY() - originY) / recipeScale));
        GL11.glPopMatrix();

        for (HoverSlot slot : hoverSlots) {
            boolean primary = recipe.isPrimaryProduct(slot.index());
            boolean secondary = recipe.isSecondaryProduct(slot.index());
            if (!primary && !secondary) continue;
            int color = primary ? NotebookDraw.BLUE : 0xFFA371F7;
            int left = slot.x() - 1;
            int top = slot.y() - 1;
            int size = slot.size() + 2;
            drawCornerBrackets(left, top, size, color);

        }

        String hint = state.isActiveEditLockSelf()
            ? StatCollector.translateToLocal("gui.gtmachinetips.notebook.recipe_select_hint")
            : StatCollector.translateToLocal("gui.gtmachinetips.notebook.recipe_view_hint");
        NotebookDraw.text(
            NotebookDraw.trim(hint, hoverPanelW - 12, 0.45f),
            x + 6,
            y + hoverPanelH - 10,
            0.45f,
            NotebookDraw.MUTED,
            false);
    }

    private final class RecipeHoverOverlayWidget extends Widget<RecipeHoverOverlayWidget> implements Interactable {

        private RecipeHoverOverlayWidget() {
            sizeRel(1f);
            disableThemeBackground(true);
        }

        @Override
        public boolean canHover() {
            if (recipeMachineId == null) return false;
            int mx = getContext().getAbsMouseX() - getArea().x;
            int my = getContext().getAbsMouseY() - getArea().y;
            return insideHoverPanel(mx, my);
        }

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            ProductionLine line = state.selectedLine()
                .orElse(null);
            if (line != null) drawRecipeHover(line);
        }

        @Override
        public @NotNull Interactable.Result onMousePressed(int mouseButton) {
            int mx = getContext().getAbsMouseX() - getArea().x;
            int my = getContext().getAbsMouseY() - getArea().y;
            if (!insideHoverPanel(mx, my)) return Interactable.Result.IGNORE;
            if (state.isActiveEditLockSelf() && (mouseButton == 0 || mouseButton == 1)) {
                for (HoverSlot slot : hoverSlots) {
                    if (NotebookDraw.inside(mx, my, slot.x(), slot.y(), slot.size(), slot.size())) {
                        state.selectRecipeProduct(recipeMachineId, slot.index(), mouseButton == 1);
                        return Interactable.Result.SUCCESS;
                    }
                }
            }
            return Interactable.Result.SUCCESS;
        }

        @Override
        public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
            return true;
        }
    }

    /** Clips the MUI2 node layer to the canvas viewport without introducing a real scroll axis. */
    private static final class NodeClipWidget extends ScrollWidget<NodeClipWidget> {

        private NodeClipWidget() {
            sizeRel(1f);
            disableThemeBackground(true);
        }

        @Override
        public boolean canHover() {
            return true;
        }

        @Override
        public boolean canClickThrough() {
            return true;
        }
    }

    private int mouseX() {
        return getContext().getAbsMouseX() - getArea().x;
    }

    private int mouseY() {
        return getContext().getAbsMouseY() - getArea().y;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private void drawLinks(ProductionLine line) {
        for (MachineLink link : line.links()) {
            MachineEntry from = find(line, link.fromMachineId());
            MachineEntry to = find(line, link.toMachineId());
            if (from == null || to == null) continue;
            int[] a = outputPort(from);
            int[] b = inputPort(to);
            boolean selected = link.fromMachineId()
                .equals(selectedEdgeFrom)
                && link.toMachineId()
                    .equals(selectedEdgeTo);
            int color = selected ? NotebookDraw.BLUE : 0xFF58A6FF;
            drawCurve(a[0], a[1], b[0], b[1], color, selected ? 2 : 1);
            drawArrow(b[0], b[1], color);
            if (selected) {
                int mx = (a[0] + b[0]) / 2;
                int my = (a[1] + b[1]) / 2;
                NotebookDraw.roundedRect(mx - 5, my - 5, 10, 10, 5, NotebookDraw.RED);
                NotebookDraw.text("x", mx - 2, my - 3, 0.55f, 0xFFFFFFFF, false);
            }
        }
    }

    private void drawPorts(ProductionLine line) {
        if (!state.isActiveEditLockSelf()) return;
        for (MachineEntry machine : line.machines()) {
            int x = screenX(machine);
            int y = screenY(machine);
            int w = Math.max(34, Math.round(NODE_W * zoom));
            int h = Math.max(18, Math.round(nodeHeight(machine) * zoom));
            int mid = y + h / 2;
            NotebookDraw.rect(x - 2, mid - 2, 4, 4, NotebookDraw.BLUE);
            NotebookDraw.rect(x + w - 2, mid - 2, 4, 4, NotebookDraw.AMBER);
        }
    }

    private void drawEmptySlot(ProductionLine line) {
        if (!state.isActiveEditLockSelf()) return;
        int[] pos = emptySlot(line);
        int x = Math.round(panX + pos[0] * zoom);
        int y = Math.round(panY + pos[1] * zoom);
        int w = Math.max(34, Math.round(EMPTY_W * zoom));
        int h = Math.max(18, Math.round(EMPTY_H * zoom));
        NotebookDraw.dashedRect(x, y, w, h, NotebookDraw.BORDER);
        NotebookDraw.text("+", x + w / 2 - 3, y + h / 2 - 7, 0.9f, NotebookDraw.BLUE, false);
        NotebookDraw.text(
            NotebookDraw.trim(StatCollector.translateToLocal("gui.gtmachinetips.notebook.empty_slot"), w - 8, 0.55f),
            x + 5,
            y + h - 11,
            0.55f,
            NotebookDraw.MUTED,
            false);
    }

    private void drawZoomControls(int width, int height) {
        int baseX = width - 74;
        int baseY = height - 22;
        NotebookDraw.roundedRect(baseX, baseY, 18, 16, 3, NotebookDraw.SURFACE_ALT);
        NotebookDraw.roundedRect(baseX + 20, baseY, 18, 16, 3, NotebookDraw.SURFACE_ALT);
        NotebookDraw.roundedRect(baseX + 40, baseY, 26, 16, 3, NotebookDraw.SURFACE_ALT);
        NotebookDraw.text("-", baseX + 7, baseY + 4, 0.8f, NotebookDraw.MUTED, false);
        NotebookDraw.text("+", baseX + 27, baseY + 4, 0.8f, NotebookDraw.MUTED, false);
        NotebookDraw.text("FIT", baseX + 46, baseY + 6, 0.45f, NotebookDraw.MUTED, false);
    }

    @Override
    public @NotNull Interactable.Result onMousePressed(int mouseButton) {
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        int width = getArea().width;
        int height = getArea().height;
        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null || state.isBusy()) return Result.ACCEPT;
        if (!fitted) fit();

        if (mouseButton == 0 && my >= height - 24) {
            if (NotebookDraw.inside(mx, my, width - 74, height - 22, 18, 16)) {
                zoom(1.1f, mx, my);
                return Result.SUCCESS;
            }
            if (NotebookDraw.inside(mx, my, width - 54, height - 22, 18, 16)) {
                zoom(1f / 1.1f, mx, my);
                return Result.SUCCESS;
            }
            if (NotebookDraw.inside(mx, my, width - 34, height - 22, 26, 16)) {
                fit();
                return Result.SUCCESS;
            }
        }

        boolean editable = state.isActiveEditLockSelf();
        if (mouseButton == 1) {
            if (editable) {
                if (connecting) {
                    connecting = false;
                    connectingFrom = null;
                    return Result.SUCCESS;
                }
                MachineLink edge = edgeAt(line, mx, my);
                if (edge != null) {
                    removeLink(line, edge);
                    return Result.SUCCESS;
                }
                closeRecipeHover();
            }
            return Result.STOP;
        }
        if (mouseButton != 0) return Result.STOP;

        lastMouseX = mx;
        lastMouseY = my;
        moved = false;

        if (editable) {
            int[] empty = emptySlot(line);
            int ex = Math.round(panX + empty[0] * zoom);
            int ey = Math.round(panY + empty[1] * zoom);
            int ew = Math.max(34, Math.round(EMPTY_W * zoom));
            int eh = Math.max(18, Math.round(EMPTY_H * zoom));
            if (NotebookDraw.inside(mx, my, ex, ey, ew, eh)) {
                state.beginCaptureAt(empty[0], empty[1]);
                if (state.isCapturing()) {
                    Minecraft.getMinecraft()
                        .displayGuiScreen(null);
                }
                return Result.SUCCESS;
            }

            if (selectedEdgeFrom != null && selectedEdgeTo != null) {
                MachineEntry from = find(line, selectedEdgeFrom);
                MachineEntry to = find(line, selectedEdgeTo);
                if (from != null && to != null) {
                    int[] a = outputPort(from);
                    int[] b = inputPort(to);
                    int mxMid = (a[0] + b[0]) / 2;
                    int myMid = (a[1] + b[1]) / 2;
                    if (NotebookDraw.inside(mx, my, mxMid - 7, myMid - 7, 14, 14)) {
                        removeLink(line, new MachineLink(selectedEdgeFrom, selectedEdgeTo));
                        return Result.SUCCESS;
                    }
                }
            }

            MachineLink edge = edgeAt(line, mx, my);
            if (edge != null) {
                selectedEdgeFrom = edge.fromMachineId();
                selectedEdgeTo = edge.toMachineId();
                return Result.SUCCESS;
            }
        }

        selectedEdgeFrom = null;
        selectedEdgeTo = null;
        panning = true;
        return Result.SUCCESS;
    }

    @Override
    public void onMouseDrag(int mouseButton, long timeSinceClick) {
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        int dx = mx - lastMouseX;
        int dy = my - lastMouseY;
        if (Math.abs(mx - lastMouseX) + Math.abs(my - lastMouseY) > 1) moved = true;
        if (connecting) {
            connectX = mx;
            connectY = my;
        } else if (draggingNode) {
            dragDx += dx;
            dragDy += dy;
        } else if (panning) {
            panX += dx;
            panY += dy;
        }
        lastMouseX = mx;
        lastMouseY = my;
    }

    @Override
    public boolean onMouseRelease(int mouseButton) {
        if (mouseButton != 0) return false;
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null) return true;

        if (connecting) {
            if (!state.isActiveEditLockSelf() || state.isBusy()) {
                connecting = false;
                connectingFrom = null;
                return true;
            }
            MachineEntry from = find(line, connectingFrom);
            MachineEntry target = machineAt(line, mx, my);
            if (from != null && target != null
                && !target.id()
                    .equals(from.id())) {
                List<MachineLink> links = new ArrayList<>(line.links());
                MachineLink link = new MachineLink(from.id(), target.id());
                if (!links.contains(link)) {
                    links.add(link);
                    state.saveGraph(line.machines(), links);
                }
            }
            connecting = false;
            connectingFrom = null;
            return true;
        }
        if (draggingNode) {
            MachineEntry machine = find(line, dragMachineId);
            draggingNode = false;
            dragMachineId = null;
            if (machine != null && moved && state.isActiveEditLockSelf()) {
                int newX = machine.canvasX() + Math.round(dragDx / zoom);
                int newY = machine.canvasY() + Math.round(dragDy / zoom);
                List<MachineEntry> machines = new ArrayList<>(line.machines());
                long now = System.currentTimeMillis();
                for (int i = 0; i < machines.size(); i++) {
                    if (machines.get(i)
                        .id()
                        .equals(machine.id())) {
                        machines.set(i, machine.withCanvasPosition(newX, newY, now));
                        break;
                    }
                }
                state.saveGraph(machines, line.links());
            } else if (machine != null && !moved && state.isActiveEditLockSelf()) {
                List<MachineEntry> machines = line.machines();
                for (int i = 0; i < machines.size(); i++) {
                    if (machines.get(i)
                        .id()
                        .equals(machine.id())) {
                        state.beginMachineEditAt(i);
                        break;
                    }
                }
            }
            dragDx = 0;
            dragDy = 0;
            return true;
        }
        if (panning) {
            panning = false;
            if (!moved) {
                selectedEdgeFrom = null;
                selectedEdgeTo = null;
                ui.selectMachine("");
            }
        }
        return true;
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        if (state.selectedLine()
            .isEmpty()) return false;
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        zoom(scrollDirection.isUp() ? 1.1f : 1f / 1.1f, mx, my);
        return true;
    }

    Interactable.Result onNodePressed(MachineEntry machine, int mouseButton) {
        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null || state.isBusy()) return Interactable.Result.STOP;
        int mx = getContext().getAbsMouseX() - getArea().x;
        int my = getContext().getAbsMouseY() - getArea().y;
        if (mouseButton == 1) {
            if (state.isActiveEditLockSelf()) {
                if (connecting) {
                    connecting = false;
                    connectingFrom = null;
                } else {
                    toggleRecipePanel(machine.id());
                    hoverMachineId = machine.id();
                }
            }
            return Interactable.Result.SUCCESS;
        }
        if (mouseButton != 0) return Interactable.Result.STOP;

        int x = screenX(machine);
        int y = screenY(machine);
        int w = Math.max(34, Math.round(NODE_W * zoom));
        int h = Math.max(18, Math.round(nodeHeight(machine) * zoom));
        int mid = y + h / 2;
        if (state.isActiveEditLockSelf() && NotebookDraw.inside(mx, my, x + w - 7, mid - 6, 12, 12)) {
            connecting = true;
            connectingFrom = machine.id();
            connectX = mx;
            connectY = my;
            return Interactable.Result.SUCCESS;
        }
        if (state.isActiveEditLockSelf()) {
            draggingNode = true;
            dragMachineId = machine.id();
            dragDx = 0;
            dragDy = 0;
            lastMouseX = mx;
            lastMouseY = my;
            moved = false;
            ui.selectMachine(
                machine.id()
                    .toString());
        } else {
            ui.selectMachine(
                machine.id()
                    .toString());
            toggleRecipePanel(machine.id());
        }
        return Interactable.Result.SUCCESS;
    }

    void onNodeDragged(MachineEntry machine, int mouseButton) {
        onMouseDrag(mouseButton, 0L);
    }

    boolean onNodeReleased(MachineEntry machine, int mouseButton) {
        return onMouseRelease(mouseButton);
    }

    boolean onNodeScrolled(MachineEntry machine, UpOrDown direction, int amount) {
        return onMouseScroll(direction, amount);
    }

    private void zoom(float factor, int mouseX, int mouseY) {
        float old = zoom;
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * factor));
        if (zoom == old) return;
        float worldX = (mouseX - panX) / old;
        float worldY = (mouseY - panY) / old;
        panX = mouseX - worldX * zoom;
        panY = mouseY - worldY * zoom;
    }

    private void fit() {
        ProductionLine line = state.selectedLine()
            .orElse(null);
        canvasLineId = state.selectedLineIdForUi();
        fitted = true;
        lastEditable = state.isActiveEditLockSelf();
        int width = Math.max(1, getArea().width);
        int height = Math.max(1, getArea().height);
        if (line == null || line.machines()
            .isEmpty()) {
            zoom = 1f;
            if (line != null && state.isActiveEditLockSelf()) {
                panX = (width - EMPTY_W) / 2f - 10;
                panY = (height - EMPTY_H) / 2f - 4;
            } else {
                panX = width / 2f - 20;
                panY = height / 2f - 20;
            }
            return;
        }
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (MachineEntry machine : line.machines()) {
            minX = Math.min(minX, machine.canvasX());
            minY = Math.min(minY, machine.canvasY());
            maxX = Math.max(maxX, machine.canvasX() + NODE_W);
            maxY = Math.max(maxY, machine.canvasY() + nodeHeight(machine));
        }
        if (lastEditable) {
            int[] empty = emptySlot(line);
            minX = Math.min(minX, empty[0]);
            maxX = Math.max(maxX, empty[0] + EMPTY_W);
            maxY = Math.max(maxY, empty[1] + EMPTY_H);
        }
        float w = Math.max(1, maxX - minX);
        float h = Math.max(1, maxY - minY);
        zoom = Math.max(0.7f, Math.min(1.25f, Math.min((width - 28f) / w, (height - 28f) / h)));
        panX = (width - w * zoom) / 2f - minX * zoom;
        panY = (height - h * zoom) / 2f - minY * zoom;
    }

    private boolean sameLine() {
        return canvasLineId != null && canvasLineId.equals(state.selectedLineIdForUi());
    }

    int screenX(MachineEntry machine) {
        int x = Math.round(panX + machine.canvasX() * zoom);
        return x + (machine.id()
            .equals(dragMachineId) ? dragDx : 0);
    }

    int screenY(MachineEntry machine) {
        int y = Math.round(panY + machine.canvasY() * zoom);
        return y + (machine.id()
            .equals(dragMachineId) ? dragDy : 0);
    }

    float zoom() {
        return zoom;
    }

    boolean isNodeSelected(MachineEntry machine) {
        return machine.id()
            .toString()
            .equals(ui.selectedMachineId());
    }

    private int[] outputPort(MachineEntry machine) {
        return new int[] { screenX(machine) + Math.max(34, Math.round(NODE_W * zoom)),
            screenY(machine) + Math.max(18, Math.round(nodeHeight(machine) * zoom)) / 2 };
    }

    private int[] inputPort(MachineEntry machine) {
        return new int[] { screenX(machine),
            screenY(machine) + Math.max(18, Math.round(nodeHeight(machine) * zoom)) / 2 };
    }

    private MachineEntry machineAt(ProductionLine line, int mx, int my) {
        for (MachineEntry machine : line.machines()) {
            int x = screenX(machine);
            int y = screenY(machine);
            int w = Math.max(34, Math.round(NODE_W * zoom));
            int h = Math.max(18, Math.round(nodeHeight(machine) * zoom));
            if (NotebookDraw.inside(mx, my, x, y, w, h)) return machine;
        }
        return null;
    }

    private MachineLink edgeAt(ProductionLine line, int mx, int my) {
        for (MachineLink link : line.links()) {
            MachineEntry from = find(line, link.fromMachineId());
            MachineEntry to = find(line, link.toMachineId());
            if (from == null || to == null) continue;
            int[] a = outputPort(from);
            int[] b = inputPort(to);
            if (distanceToCurve(a[0], a[1], b[0], b[1], mx, my) < 5) return link;
        }
        return null;
    }

    private void drawCurve(int x0, int y0, int x1, int y1, int color, int thickness) {
        int steps = 18;
        int prevX = x0;
        int prevY = y0;
        int bend = Math.max(18, Math.abs(x1 - x0) / 2);
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps;
            float u = 1 - t;
            int cx = Math
                .round(u * u * u * x0 + 3 * u * u * t * (x0 + bend) + 3 * u * t * t * (x1 - bend) + t * t * t * x1);
            int cy = Math.round(u * u * u * y0 + 3 * u * u * t * y0 + 3 * u * t * t * y1 + t * t * t * y1);
            for (int k = 0; k < thickness; k++) {
                NotebookDraw.line(prevX + k, prevY, cx + k, cy, color);
            }
            prevX = cx;
            prevY = cy;
        }
    }

    private float distanceToCurve(int x0, int y0, int x1, int y1, int px, int py) {
        float best = Float.MAX_VALUE;
        int bend = Math.max(18, Math.abs(x1 - x0) / 2);
        for (int i = 0; i <= 24; i++) {
            float t = i / 24f;
            float u = 1 - t;
            float x = u * u * u * x0 + 3 * u * u * t * (x0 + bend) + 3 * u * t * t * (x1 - bend) + t * t * t * x1;
            float y = u * u * u * y0 + 3 * u * u * t * y0 + 3 * u * t * t * y1 + t * t * t * y1;
            float dx = x - px;
            float dy = y - py;
            best = Math.min(best, (float) Math.sqrt(dx * dx + dy * dy));
        }
        return best;
    }

    private void drawArrow(int x, int y, int color) {
        NotebookDraw.rect(x - 5, y - 2, 3, 4, color);
        NotebookDraw.rect(x - 3, y - 1, 3, 2, color);
    }

    private void removeLink(ProductionLine line, MachineLink link) {
        List<MachineLink> links = new ArrayList<>(line.links());
        links.remove(link);
        selectedEdgeFrom = null;
        selectedEdgeTo = null;
        state.saveGraph(line.machines(), links);
    }

    private int[] emptySlot(ProductionLine line) {
        if (line.machines()
            .isEmpty()) return new int[] { 10, 4 };
        int minX = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (MachineEntry machine : line.machines()) {
            minX = Math.min(minX, machine.canvasX());
            maxY = Math.max(maxY, machine.canvasY() + nodeHeight(machine));
        }
        return new int[] { minX, maxY + 24 };
    }

    private static MachineEntry find(ProductionLine line, UUID id) {
        return line.findMachine(id)
            .orElse(null);
    }

    private static UUID parse(String value) {
        try {
            return value == null || value.isEmpty() ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int tierColor(MachineEntry machine) {
        int ordinal = machine.recipe()
            .minVoltageTier()
            .ordinal();
        int[] colors = { 0xFF58A6FF, 0xFF3FB950, 0xFFD29922, 0xFFF85149, 0xFFA371F7, 0xFF39C5CF };
        return colors[Math.max(0, ordinal) % colors.length];
    }

    private static String trimNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.001) return Long.toString(Math.round(value));
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private record HoverSlot(int index, int x, int y, int size) {}

    private void toggleRecipePanel(UUID machineId) {
        if (machineId == null) return;
        if (machineId.equals(recipeMachineId)) {
            closeRecipeHover();
        } else {
            recipeMachineId = machineId;
            hoverMachineId = machineId;
        }
    }

    private static void drawCornerBrackets(int x, int y, int size, int color) {
        int arm = Math.max(3, Math.min(6, size / 3));
        // top-left
        NotebookDraw.rect(x, y, arm, 1, color);
        NotebookDraw.rect(x, y, 1, arm, color);
        // top-right
        NotebookDraw.rect(x + size - arm, y, arm, 1, color);
        NotebookDraw.rect(x + size - 1, y, 1, arm, color);
        // bottom-left
        NotebookDraw.rect(x, y + size - 1, arm, 1, color);
        NotebookDraw.rect(x, y + size - arm, 1, arm, color);
        // bottom-right
        NotebookDraw.rect(x + size - arm, y + size - 1, arm, 1, color);
        NotebookDraw.rect(x + size - 1, y + size - arm, 1, arm, color);
    }
}
