package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.Stencil;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineLink;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Infinite production-line canvas with manual pan/zoom and node hit testing. */
@SideOnly(Side.CLIENT)
public class NotebookCanvasWidget extends Widget<NotebookCanvasWidget> implements Interactable {

    private static final int NODE_W = 112;
    private static final int NODE_H = 56;
    private static final int EMPTY_W = 112;
    private static final int EMPTY_H = 56;
    private static final float MIN_ZOOM = 0.7f;
    private static final float MAX_ZOOM = 1.7f;

    private final LineClientState state;
    private final NotebookUiState ui;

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

    public NotebookCanvasWidget(LineClientState state, NotebookUiState ui) {
        this.state = state;
        this.ui = ui;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int width = getArea().width;
        int height = getArea().height;

        NotebookDraw.rect(0, 0, width, height, NotebookDraw.BG);
        if (!fitted || !sameLine() || lastEditable != state.isActiveEditLockSelf()) {
            fit();
        }
        drawGrid(width, height);

        ProductionLine line = state.selectedLine()
            .orElse(null);
        if (line == null) {
            drawCentered(StatCollector.translateToLocal("gui.gtmachinetips.notebook.pick_line"), width, height);
            return;
        }

        Stencil.apply(0, 0, width, height, context);
        try {
            drawEmptySlot(line);
            drawLinks(line);
            if (connecting) {
                MachineEntry from = find(line, connectingFrom);
                if (from != null) {
                    int[] port = outputPort(from);
                    drawCurve(port[0], port[1], connectX, connectY, NotebookDraw.BLUE, 2);
                    NotebookDraw.rect(connectX - 2, connectY - 2, 4, 4, NotebookDraw.BLUE);
                }
            }
            drawNodes(line);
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

    private void drawNodes(ProductionLine line) {
        UUID activeId = ui.selectedMachineId()
            .isEmpty() ? null : parse(ui.selectedMachineId());
        for (MachineEntry machine : line.machines()) {
            int x = screenX(machine);
            int y = screenY(machine);
            int w = Math.max(34, Math.round(NODE_W * zoom));
            int h = Math.max(18, Math.round(NODE_H * zoom));
            boolean selected = machine.id()
                .equals(activeId);
            int fill = selected ? 0xFF1C2A3A : NotebookDraw.SURFACE;
            int border = selected ? NotebookDraw.BLUE : NotebookDraw.BORDER;
            if (state.isActiveEditLockSelf()) {
                NotebookDraw.outlinedRoundedRect(x, y, w, h, 5, fill, border);
                NotebookDraw.dashedRect(x, y, w, h, 0x552F81F7);
            } else {
                NotebookDraw.outlinedRoundedRect(x, y, w, h, 5, fill, border);
            }

            int accent = tierColor(machine);
            NotebookDraw.roundedRect(
                x + 7,
                y + 7,
                Math.max(8, Math.round(16 * zoom)),
                Math.max(8, Math.round(16 * zoom)),
                3,
                accent);
            NotebookDraw.text("M", x + 11, y + 10, Math.max(0.45f, 0.62f * zoom), 0xFFFFFFFF, false);

            float textScale = 0.68f;
            String name = machine.machineName()
                .isEmpty() ? machine.machineKey() : machine.machineName();
            if (name == null || name.isEmpty()) {
                name = StatCollector.translateToLocal("gui.gtmachinetips.notebook.unknown_machine");
            }
            NotebookDraw
                .text(NotebookDraw.trim(name, w - 42, textScale), x + 29, y + 8, textScale, NotebookDraw.TEXT, false);
            String recipe = machine.recipe()
                .name();
            if (recipe == null || recipe.isEmpty()) {
                recipe = StatCollector.translateToLocal("gui.gtmachinetips.notebook.no_recipe");
            }
            NotebookDraw
                .text(NotebookDraw.trim(recipe, w - 38, 0.58f), x + 29, y + 20, 0.58f, NotebookDraw.MUTED, false);
            String supply = String.format(
                Locale.ROOT,
                "%sA × %sV",
                trimNumber(
                    machine.energy()
                        .amperage()),
                machine.energy()
                    .voltage());
            NotebookDraw.text(NotebookDraw.trim(supply, w - 16, 0.55f), x + 7, y + h - 11, 0.55f, accent, false);

            if (state.isActiveEditLockSelf()) {
                int mid = y + h / 2;
                NotebookDraw.rect(x - 2, mid - 2, 4, 4, NotebookDraw.BLUE);
                NotebookDraw.rect(x + w - 2, mid - 2, 4, 4, NotebookDraw.AMBER);
            }
        }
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
                MachineLink edge = edgeAt(line, mx, my);
                if (edge != null) {
                    removeLink(line, edge);
                    return Result.SUCCESS;
                }
                if (connecting) {
                    connecting = false;
                    connectingFrom = null;
                }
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

            for (MachineEntry machine : line.machines()) {
                int x = screenX(machine);
                int y = screenY(machine);
                int w = Math.max(34, Math.round(NODE_W * zoom));
                int h = Math.max(18, Math.round(NODE_H * zoom));
                int mid = y + h / 2;
                if (NotebookDraw.inside(mx, my, x + w - 7, mid - 6, 12, 12)) {
                    connecting = true;
                    connectingFrom = machine.id();
                    connectX = mx;
                    connectY = my;
                    return Result.SUCCESS;
                }
                if (NotebookDraw.inside(mx, my, x, y, w, h)) {
                    draggingNode = true;
                    dragMachineId = machine.id();
                    dragDx = 0;
                    dragDy = 0;
                    ui.selectMachine(
                        machine.id()
                            .toString());
                    return Result.SUCCESS;
                }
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
        } else {
            for (MachineEntry machine : line.machines()) {
                int x = screenX(machine);
                int y = screenY(machine);
                int w = Math.max(34, Math.round(NODE_W * zoom));
                int h = Math.max(18, Math.round(NODE_H * zoom));
                if (NotebookDraw.inside(mx, my, x, y, w, h)) {
                    ui.selectMachine(
                        machine.id()
                            .toString());
                    return Result.SUCCESS;
                }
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
            maxY = Math.max(maxY, machine.canvasY() + NODE_H);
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

    private int screenX(MachineEntry machine) {
        int x = Math.round(panX + machine.canvasX() * zoom);
        return x + (machine.id()
            .equals(dragMachineId) ? dragDx : 0);
    }

    private int screenY(MachineEntry machine) {
        int y = Math.round(panY + machine.canvasY() * zoom);
        return y + (machine.id()
            .equals(dragMachineId) ? dragDy : 0);
    }

    private int[] outputPort(MachineEntry machine) {
        return new int[] { screenX(machine) + Math.max(34, Math.round(NODE_W * zoom)),
            screenY(machine) + Math.max(18, Math.round(NODE_H * zoom)) / 2 };
    }

    private int[] inputPort(MachineEntry machine) {
        return new int[] { screenX(machine), screenY(machine) + Math.max(18, Math.round(NODE_H * zoom)) / 2 };
    }

    private MachineEntry machineAt(ProductionLine line, int mx, int my) {
        for (MachineEntry machine : line.machines()) {
            int x = screenX(machine);
            int y = screenY(machine);
            int w = Math.max(34, Math.round(NODE_W * zoom));
            int h = Math.max(18, Math.round(NODE_H * zoom));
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
            maxY = Math.max(maxY, machine.canvasY() + NODE_H);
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
}
