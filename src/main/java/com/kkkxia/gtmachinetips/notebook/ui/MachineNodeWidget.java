package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.List;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.ScrollWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widget.scroll.VerticalScrollData;
import com.cleanroommc.modularui.widgets.FluidDisplayWidget;
import com.cleanroommc.modularui.widgets.ItemDisplayWidget;
import com.cleanroommc.modularui.widgets.ScrollingTextWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;
import com.kkkxia.gtmachinetips.line.overclock.ExpectedProduction;
import com.kkkxia.gtmachinetips.line.overclock.OverclockMath;
import com.kkkxia.gtmachinetips.line.overclock.OverclockResult;
import com.kkkxia.gtmachinetips.line.overclock.ProductionFormat;
import com.kkkxia.gtmachinetips.line.overclock.ProductionRates;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;

/** One MUI2 machine node; the canvas remains responsible for pan/zoom, links and layout persistence. */
@SideOnly(Side.CLIENT)
public final class MachineNodeWidget extends ParentWidget<MachineNodeWidget> implements Interactable {

    private static final int TEXT = 0xFFE6EDF3;
    private static final int MUTED = 0xFF8B949E;
    private static final int FAINT = 0xFF6E7681;
    private static final int SUPPLY = 0xFF98A5B4;
    private static final int BORDER = 0xFF30363D;
    private static final int SURFACE = 0xFF161B22;
    private static final int SURFACE_ALT = 0xFF202832;
    private static final int RULE = 0xFF21262D;
    private static final int GREEN = 0xFF3FB950;
    private static final int AMBER = 0xFFD29922;
    private static final int BLUE = 0xFF2F81F7;
    private static final int BLUE_SOFT = 0xFF132D4A;
    private static final int AMBER_SOFT = 0xFF272115;
    private static final int RED = 0xFFF85149;

    private final NotebookCanvasWidget canvas;
    private final MachineEntry machine;
    private final int height;

    public MachineNodeWidget(NotebookCanvasWidget canvas, MachineEntry machine) {
        this.canvas = canvas;
        this.machine = machine;
        this.height = MachineNodeLayout.height(machine);
        width(MachineNodeLayout.WIDTH);
        height(this.height);
        pos(0, 0);
        disableThemeBackground(true);
        transform((widget, stack) -> {
            stack.translate(canvas.screenX(machine), canvas.screenY(machine));
            stack.scale(canvas.zoom(), canvas.zoom());
        });
        child(buildContent());
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        int color = canvas.isNodeSelected(machine) ? BLUE
            : isHovering() ? 0xFF58A6FF : MachineNodeLayout.isWarning(machine) ? 0xFF5F4A20 : BORDER;
        NotebookDraw.outlinedRoundedRect(0, 0, getArea().width, getArea().height, 6, SURFACE, color);
    }

    @Override
    public boolean canHover() {
        return true;
    }

    @Override
    public @NotNull Result onMousePressed(int mouseButton) {
        return canvas.onNodePressed(machine, mouseButton);
    }

    @Override
    public boolean onMouseRelease(int mouseButton) {
        return canvas.onNodeReleased(machine, mouseButton);
    }

    @Override
    public void onMouseDrag(int mouseButton, long timeSinceClick) {
        canvas.onNodeDragged(machine, mouseButton);
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        return canvas.onNodeScrolled(machine, scrollDirection, amount);
    }

    private Flow buildContent() {
        Flow root = Flow.column()
            .sizeRel(1f);
        root.child(buildHeader());
        root.child(rule());
        if (MachineNodeLayout.isWarning(machine)) {
            root.child(buildWarningBody());
        } else {
            root.child(buildSectionHeader());
            root.child(buildProducts());
        }
        root.child(rule());
        root.child(buildFooter());
        return root;
    }

    private Flow buildHeader() {
        Flow header = Flow.row()
            .widthRel(1f)
            .height(MachineNodeLayout.HEADER_H)
            .padding(9, 0)
            .childPadding(7);
        header.child(machineIcon());
        Flow copy = Flow.column()
            .height(32)
            .expanded()
            .childPadding(1);
        copy.child(scrollingText(machineDisplayName(), TEXT, 0.8f, 15));
        copy.child(text(recipeDisplayName(), MUTED, 0.55f, 11).widthRel(1f));
        header.child(copy);
        return header;
    }

    private IWidget machineIcon() {
        Flow icon = Flow.row()
            .size(30)
            .background(
                new Rectangle().color(SURFACE_ALT)
                    .cornerRadius(4));
        ItemStack stack = machine.machineIcon();
        if (stack != null) {
            icon.child(
                new ItemDisplayWidget().size(24)
                    .item(stack)
                    .disableThemeBackground(true));
        } else {
            icon.child(
                new TextWidget<>(IKey.str(initial(machineDisplayName()))).color(MUTED)
                    .scale(0.8f)
                    .size(24)
                    .textAlign(Alignment.Center));
        }
        return icon;
    }

    private Flow buildSectionHeader() {
        Flow section = Flow.row()
            .widthRel(1f)
            .height(MachineNodeLayout.SECTION_H)
            .padding(9, 0)
            .childPadding(4);
        section.child(langText("gui.gtmachinetips.node.outputs", FAINT, 0.55f, 12));
        Flow legend = Flow.row()
            .height(12)
            .childPadding(2);
        legend.child(dot(GREEN));
        legend.child(langText("gui.gtmachinetips.node.primary", FAINT, 0.45f, 11));
        legend.child(dot(AMBER));
        legend.child(langText("gui.gtmachinetips.node.secondary", FAINT, 0.45f, 11));
        section.child(legend);
        section.child(
            new Widget<>().expanded()
                .disableThemeBackground(true));
        section.child(langText("gui.gtmachinetips.node.expected_rate", FAINT, 0.5f, 12));
        return section;
    }

    private IWidget buildProducts() {
        int bodyHeight = MachineNodeLayout.bodyHeight(machine);
        List<ExpectedProduction> productions = ProductionRates.forMachine(machine);
        if (productions.isEmpty()) {
            return langText("gui.gtmachinetips.node.no_products", MUTED, 0.55f, bodyHeight).paddingLeft(9)
                .widthRel(1f);
        }
        int scrollHeight = Math.min(MachineNodeLayout.MAX_ROWS, productions.size()) * MachineNodeLayout.ROW_H;
        VerticalScrollData scrollData = new VerticalScrollData(false, 3);
        scrollData.setScrollSize(productions.size() * MachineNodeLayout.ROW_H);
        scrollData.texture(
            new Rectangle().color(0xFF40536D)
                .cornerRadius(2));
        ScrollWidget<?> scroll = new ProductScrollWidget(scrollData);
        scroll.widthRel(1f)
            .height(scrollHeight)
            .disableThemeBackground(true)
            .showScrollShadows(false);
        scroll.getScrollArea()
            .setScrollBarBackgroundColor(0xFF202733);
        Flow rows = Flow.column()
            .widthRel(1f)
            .height(productions.size() * MachineNodeLayout.ROW_H)
            .childPadding(0);
        for (ExpectedProduction production : productions) {
            rows.child(buildProductRow(production));
        }
        scroll.child(rows);
        return scroll;
    }

    private Flow buildProductRow(ExpectedProduction production) {
        Flow row = Flow.row()
            .widthRel(1f)
            .height(MachineNodeLayout.ROW_H)
            .padding(4, 0)
            .childPadding(4);
        row.child(
            new Widget<>().width(2)
                .height(13)
                .background(
                    new Rectangle().color(production.secondary() ? AMBER : GREEN)
                        .cornerRadius(1)));
        row.child(productIcon(production.product()));
        row.child(
            scrollingText(
                production.product()
                    .displayName(),
                0xFFCBD5E1,
                0.55f,
                12).expanded());
        if (production.product()
            .chance() < 1.0D) {
            row.child(
                chip(
                    Math.round(
                        production.product()
                            .chance() * 100.0D)
                        + "%",
                    26,
                    MUTED,
                    SURFACE_ALT));
        }
        row.child(
            text(ProductionFormat.rate(production.perSecond()) + "/s", TEXT, 0.62f, 12).width(48)
                .textAlign(Alignment.CenterRight));
        return row;
    }

    private IWidget productIcon(RecipeProduct product) {
        Flow box = Flow.row()
            .size(15)
            .background(
                new Rectangle().color(SURFACE_ALT)
                    .cornerRadius(3));
        if (product.isItem()) {
            box.child(
                new ItemDisplayWidget().size(13)
                    .item(product.item())
                    .disableThemeBackground(true));
        } else {
            box.child(
                new FluidDisplayWidget().size(13)
                    .value(product.fluid())
                    .displayAmount(false)
                    .disableThemeBackground(true));
        }
        return box;
    }

    private Flow buildWarningBody() {
        OverclockResult result = OverclockMath.calculate(machine);
        String title;
        String hint;
        switch (result.status()) {
            case UNKNOWN_PROFILE -> {
                title = "gui.gtmachinetips.node.no_profile";
                hint = "gui.gtmachinetips.node.recapture_hint";
            }
            case UNSUPPORTED -> {
                title = "gui.gtmachinetips.node.unsupported";
                hint = "gui.gtmachinetips.node.unsupported_hint";
            }
            case INSUFFICIENT_POWER -> {
                title = "gui.gtmachinetips.node.insufficient";
                hint = StatCollectorHelper.format("gui.gtmachinetips.node.insufficient_hint", result.calculatedEut());
            }
            case INVALID_RECIPE -> {
                title = "gui.gtmachinetips.node.invalid";
                hint = "gui.gtmachinetips.node.invalid_hint";
            }
            default -> {
                title = "gui.gtmachinetips.node.invalid";
                hint = "gui.gtmachinetips.node.invalid_hint";
            }
        }
        Flow body = Flow.column()
            .widthRel(1f)
            .height(MachineNodeLayout.WARNING_BODY_H)
            .padding(9, 2)
            .childPadding(1);
        Flow line = Flow.row()
            .widthRel(1f)
            .height(18)
            .childPadding(5);
        line.child(circle("!"));
        line.child(langText(title, AMBER, 0.55f, 14).expanded());
        body.child(line);
        body.child(text(hint, MUTED, 0.5f, 12).widthRel(1f));
        return body;
    }

    private Flow buildFooter() {
        OverclockResult result = OverclockMath.calculate(machine);
        Flow footer = Flow.row()
            .widthRel(1f)
            .height(MachineNodeLayout.FOOTER_H)
            .padding(9, 0)
            .childPadding(4);
        footer.child(
            chip(
                GTValues.VN[Math.min(
                    machine.overclockProfile()
                        .tier(),
                    GTValues.VN.length - 1)],
                19,
                MUTED,
                0xFF11161D));
        footer.child(
            text(
                String.format(
                    java.util.Locale.ROOT,
                    "%sV × %sA",
                    machine.energy()
                        .voltage(),
                    trimNumber(
                        machine.energy()
                            .amperage())),
                SUPPLY,
                0.5f,
                12).width(54)
                    .textAlign(Alignment.CenterLeft));
        footer.child(
            new Widget<>().expanded()
                .disableThemeBackground(true));
        footer.child(
            chip(
                result.status() == OverclockResult.Status.OK ? "OC ×" + result.overclocks() : "OC ?",
                27,
                result.status() == OverclockResult.Status.OK ? 0xFF79B8FF : AMBER,
                result.status() == OverclockResult.Status.OK ? BLUE_SOFT : AMBER_SOFT));
        footer.child(
            text(result.status() == OverclockResult.Status.OK ? result.calculatedEut() + " EU/t" : "", TEXT, 0.58f, 12)
                .width(48)
                .textAlign(Alignment.CenterRight));
        footer.child(
            text(result.status() == OverclockResult.Status.OK ? result.calculatedDuration() + "t" : "", MUTED, 0.5f, 12)
                .width(22)
                .textAlign(Alignment.CenterRight));
        return footer;
    }

    private static IWidget rule() {
        return new Widget<>().widthRel(1f)
            .height(MachineNodeLayout.RULE_H)
            .background(new Rectangle().color(RULE));
    }

    private static ScrollingTextWidget scrollingText(String value, int color, float scale, int height) {
        return new ScrollingTextWidget(IKey.str(value)).color(color)
            .scale(scale)
            .height(height);
    }

    private static TextWidget<?> text(String value, int color, float scale, int height) {
        return new TextWidget<>(IKey.str(value)).color(color)
            .scale(scale)
            .height(height);
    }

    private static TextWidget<?> langText(String key, int color, float scale, int height) {
        return new TextWidget<>(IKey.lang(key)).color(color)
            .scale(scale)
            .height(height);
    }

    private static TextWidget<?> chip(String value, int width, int color, int background) {
        return new TextWidget<>(IKey.str(value)).color(color)
            .scale(0.5f)
            .width(width)
            .height(13)
            .textAlign(Alignment.Center)
            .background(
                new Rectangle().color(background)
                    .cornerRadius(2));
    }

    private static IWidget circle(String value) {
        return new TextWidget<>(IKey.str(value)).color(AMBER)
            .scale(0.55f)
            .size(13)
            .textAlign(Alignment.Center)
            .background(new Rectangle().color(0xFF11161D));
    }

    private static IWidget dot(int color) {
        return new Widget<>().size(3)
            .background(
                new Rectangle().color(color)
                    .cornerRadius(2));
    }

    private String machineDisplayName() {
        String name = machine.machineName();
        if (name == null || name.isEmpty()) name = machine.machineKey();
        return name == null ? "" : name;
    }

    private String recipeDisplayName() {
        String recipe = machine.recipe()
            .name();
        return recipe == null ? "" : recipe;
    }

    private static String initial(String value) {
        return value == null || value.isEmpty() ? "M"
            : value.substring(0, 1)
                .toUpperCase(java.util.Locale.ROOT);
    }

    private static String trimNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.0001D) return Long.toString((long) Math.rint(value));
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private static final class StatCollectorHelper {

        static String format(String key, long value) {
            return net.minecraft.util.StatCollector.translateToLocalFormatted(key, value);
        }
    }

    private static final class ProductScrollWidget extends ScrollWidget<ProductScrollWidget> {

        private ProductScrollWidget(VerticalScrollData data) {
            super(data);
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
}
