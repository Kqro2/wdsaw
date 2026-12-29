package com.example.quickhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public class HudScreen extends Screen {
    private static final String[] TABS = {"General", "HUD", "Combat", "Visuals", "Webs", "Hit Color",
            "World", "Kills", "Design"};
    private static final String[] THEMES = {"Amethyst", "Ocean", "Crimson", "Emerald", "Gold", "Sakura"};
    private static final int[] ACCENTS = {0xFF8A5CF6, 0xFF3B9EFF, 0xFFF0444C, 0xFF2FCB78, 0xFFF5B52E, 0xFFFF77B7};
    private static final int[] PANELS = {0xF0161222, 0xF00E1824, 0xF01C1013, 0xF00F1B16, 0xF01C180E, 0xF01F121A};
    private static final String[] CROSSHAIRS = {"Dot", "Cross", "Square"};
    private static int tab = 0;
    private static boolean outlinePicker = false;

    // A clickable area drawn this frame
    private record Zone(int x, int y, int w, int h, BiConsumer<Double, Double> action) {}
    private final List<Zone> zones = new ArrayList<>();
    private Zone held;
    private final float[] slide = new float[64];
    private final long opened = System.currentTimeMillis();
    private int column;
    private DrawContext ctx;
    private int mx, my, left, top, panelW, panelH, cx, cw, row;

    public HudScreen() {
        super(Text.literal("Kqro's HUD"));
    }

    public static int accent() {
        return ACCENTS[QuickHud.theme];
    }

    public static void rounded(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        c.fill(x, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        ctx = context;
        mx = mouseX;
        my = mouseY;
        zones.clear();
        long time = System.currentTimeMillis();
        // The window slides up when it opens
        float ease = 1f - (float) Math.pow(1f - Math.min(1f, (time - opened) / 250f), 3);
        panelW = Math.min(390, width - 10);
        panelH = Math.min(240, height - 6);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2 + Math.round((1f - ease) * 24);
        cx = left + 10;
        cw = panelW - 20;
        row = top + 34;
        column = 0;

        int soft = accent() & 0x00FFFFFF;
        ctx.fillGradient(left - 2, top - 2, left + panelW + 2, top + panelH + 2, accent(), 0x40000000 | soft);
        rounded(ctx, left, top, panelW, panelH, PANELS[QuickHud.theme] | 0xFF000000);
        ctx.fillGradient(left, top + 2, left + panelW, top + 30, 0x55000000 | soft, soft);
        // Drifting sparks
        for (int i = 0; i < 18; i++) {
            int x = left + 6 + (int) ((i * 67L + time / (60 + i * 7)) % (panelW - 12));
            int y = top + panelH - 8 - (int) ((i * 41L + time / (45 + i * 5)) % (panelH - 16));
            ctx.fill(x, y, x + 1 + i % 2, y + 1 + i % 2, 0x50000000 | soft);
        }
        text("KQRO'S", left + 10, top + 7, accent());
        text("HUD", left + 14 + textRenderer.getWidth("KQRO'S"), top + 7, 0xFFFFFFFF);
        text(TABS[tab], left + 10, top + 18, 0xFF9A9AAA);
        text("v1.12", left + panelW - 34, top + 7, 0xFF777788);

        drawTab();
        drawDock();
    }

    // Icon bar at the bottom of the window
    private void drawDock() {
        Item[] icons = {Items.COMPASS, Items.MAP, Items.IRON_SWORD, Items.ENDER_EYE, Items.COBWEB,
                Items.REDSTONE, Items.GRASS_BLOCK, Items.SKELETON_SKULL, Items.PAINTING};
        int y = top + panelH - 30, w = cw / TABS.length;
        rounded(ctx, cx, y, cw, 24, 0x70000000);
        for (int i = 0; i < TABS.length; i++) {
            int x = cx + i * w + (cw - w * TABS.length) / 2;
            boolean hover = over(x, y, w, 24);
            if (i == tab || hover) rounded(ctx, x + 2, y + 2, w - 4, 20, i == tab ? accent() : 0x40FFFFFF);
            ctx.drawItem(new ItemStack(icons[i]), x + w / 2 - 8, y + (hover ? 2 : 4));
            if (hover) ctx.drawTooltip(textRenderer, Text.literal(TABS[i]), mx, my);
            final int target = i;
            zones.add(new Zone(x, y, w, 23, (a, b) -> tab = target));
        }
    }

    private void drawTab() {
        switch (tab) {
            case 0 -> {
                toggle(0, "Coordinates");
                toggle(2, "FPS");
                toggle(7, "My ping");
                toggle(35, "Auto sprint");
            }
            case 1 -> {
                toggle(37, "HUD chips");
                toggle(43, "Accent bar");
                toggle(38, "Rainbow text");
                toggle(39, "Compass bar");
                toggle(40, "Held item name");
                button("Move HUD...", () -> client.setScreen(new MoveScreen(this)));
            }
            case 2 -> {
                toggle(8, "CPS counter");
                toggle(9, "Keystrokes");
                toggle(10, "Armor durability");
                toggle(31, "Attack cooldown");
                toggle(41, "Combo counter");
                toggle(42, "Low health border");
                toggle(4, "Ping above heads");
                toggle(5, "Ping in tab list");
            }
            case 3 -> {
                toggle(6, "Flat dropped items");
                slider("Size", QuickHud.itemSize - 50, 250, t -> QuickHud.itemSize = 50 + Math.round(t * 25) * 10,
                        QuickHud.itemSize + "%");
                button(QuickHud.onlyChosen ? "Resize: chosen items" : "Resize: all items",
                        () -> QuickHud.onlyChosen = !QuickHud.onlyChosen);
                button("Pick items (" + QuickHud.CHOSEN.size() + ")...", () -> client.setScreen(new ItemPickScreen(this)));
                button("Clear picked items", () -> QuickHud.CHOSEN.clear());
                toggle(14, "Custom crosshair");
            }
            case 4 -> {
                toggle(29, "Color cobwebs");
                toggle(28, "Connected outline");
                button(outlinePicker ? "Editing: outline color" : "Editing: web color",
                        () -> outlinePicker = !outlinePicker);
                int[] c = outlinePicker ? QuickHud.OUTLINE : QuickHud.WEB;
                picker(c, () -> {});
            }
            case 5 -> {
                int[] c = {QuickHud.red, QuickHud.green, QuickHud.blue};
                picker(c, () -> {
                    QuickHud.red = c[0];
                    QuickHud.green = c[1];
                    QuickHud.blue = c[2];
                    QuickHud.hitColorChanged();
                });
            }
            case 6 -> {
                slider("Saturation", QuickHud.saturation, 200, t -> QuickHud.saturation = Math.round(t * 20) * 10,
                        QuickHud.saturation + "%");
                button("Reset to normal", () -> QuickHud.saturation = 100);
            }
            case 7 -> {
                cycle("Effect: " + Kills.EFFECTS[Kills.effect],
                        d -> Kills.effect = Math.floorMod(Kills.effect + d, Kills.EFFECTS.length));
                cycle("Sound: " + Kills.SOUNDS[Kills.sound], d -> {
                    Kills.sound = Math.floorMod(Kills.sound + d, Kills.SOUNDS.length);
                    Kills.playSound(client);
                });
                button("Test in world", () -> {
                    close();
                    Kills.test(client);
                });
            }
            default -> {
                cycle("Theme: " + THEMES[QuickHud.theme],
                        d -> QuickHud.theme = Math.floorMod(QuickHud.theme + d, THEMES.length));
                cycle("Crosshair: " + CROSSHAIRS[QuickHud.crosshair],
                        d -> QuickHud.crosshair = Math.floorMod(QuickHud.crosshair + d, CROSSHAIRS.length));
                toggle(14, "Custom crosshair");
            }
        }
    }

    private void text(String s, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, s, x, y, color);
    }

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // Ends an unfinished row of cards
    private void flush() {
        if (column == 1) row += 28;
        column = 0;
    }

    private void toggle(int i, String label) {
        int w = (cw - 6) / 2, x = cx + column * (w + 6), y = row;
        boolean on = QuickHud.ENABLED[i];
        boolean hover = over(x, y, w, 24);
        slide[i] += ((on ? 1f : 0f) - slide[i]) * 0.25f;
        rounded(ctx, x, y, w, 24, hover ? 0x40FFFFFF : 0x22FFFFFF);
        if (on) ctx.fill(x, y + 5, x + 2, y + 19, accent());
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(label, w - 36), x + 7, y + 8,
                on ? 0xFFFFFFFF : 0xFFAAAAB4);
        int sx = x + w - 27;
        rounded(ctx, sx, y + 7, 22, 10, on ? accent() : 0xFF45454F);
        int knob = sx + 1 + Math.round(slide[i] * 12);
        rounded(ctx, knob, y + 8, 8, 8, 0xFFFFFFFF);
        zones.add(new Zone(x, y, w, 24, (a, b) -> QuickHud.ENABLED[i] = !QuickHud.ENABLED[i]));
        if (++column == 2) {
            column = 0;
            row += 28;
        }
    }

    private void box(int x, int y, int w, int h, String label, Runnable action) {
        rounded(ctx, x, y, w, h, over(x, y, w, h) ? accent() : 0x30FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        zones.add(new Zone(x, y, w, h, (mouseX, mouseY) -> action.run()));
    }

    private void button(String label, Runnable action) {
        flush();
        box(cx, row, cw, 18, label, action);
        row += 22;
    }

    private void cycle(String label, java.util.function.IntConsumer change) {
        flush();
        int h = 18;
        box(cx, row, 20, h, "<", () -> change.accept(-1));
        box(cx + cw - 20, row, 20, h, ">", () -> change.accept(1));
        ctx.drawCenteredTextWithShadow(textRenderer, label, cx + cw / 2, row + (h - 8) / 2, 0xFFFFFFFF);
        row += 22;
    }

    private void slider(String label, int value, int max, java.util.function.Consumer<Float> set, String shown) {
        flush();
        int x = cx + 62, w = cw - 100, y = row;
        row += 18;
        text(label, cx, y + 3, 0xFFEEEEEE);
        ctx.fill(x, y + 5, x + w, y + 9, 0xFF4A4A52);
        int knob = x + value * w / max;
        ctx.fill(x, y + 5, knob, y + 9, accent());
        ctx.fill(knob - 3, y + 1, knob + 3, y + 13, 0xFFFFFFFF);
        text(shown, x + w + 8, y + 3, 0xFFFFFFFF);
        zones.add(new Zone(x - 4, y, w + 8, 14,
                (mouseX, mouseY) -> set.accept(MathHelper.clamp((float) (mouseX - x) / w, 0f, 1f))));
    }

    // RGB sliders, a preview and a spectrum, used for every color
    private void picker(int[] c, Runnable changed) {
        String[] names = {"Red", "Green", "Blue"};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            slider(names[i], c[i], 100, t -> {
                c[n] = Math.round(t * 100);
                changed.run();
            }, String.valueOf(c[i]));
        }
        int x = cx, y = row + 2, w = cw - 34, h = top + panelH - 36 - y;
        ctx.fill(cx + cw - 28, y, cx + cw, y + h, QuickHud.argb(c));
        for (int i = 0; i < w; i += 3) {
            for (int j = 0; j < h; j += 3) {
                ctx.fill(x + i, y + j, x + Math.min(i + 3, w), y + Math.min(j + 3, h),
                        spectrum((float) i / w, (float) j / h));
            }
        }
        zones.add(new Zone(x, y, w, h, (mouseX, mouseY) -> {
            int rgb = spectrum((float) (mouseX - x) / w, (float) (mouseY - y) / h);
            c[0] = (rgb >> 16 & 255) * 100 / 255;
            c[1] = (rgb >> 8 & 255) * 100 / 255;
            c[2] = (rgb & 255) * 100 / 255;
            changed.run();
        }));
    }

    private static int spectrum(float x, float y) {
        x = MathHelper.clamp(x, 0f, 0.999f);
        y = MathHelper.clamp(y, 0f, 1f);
        return 0xFF000000 | MathHelper.hsvToRgb(x, Math.min(1f, y * 2), Math.min(1f, (1 - y) * 2));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (Zone z : zones) {
            if (click.button() == 0 && click.x() >= z.x && click.x() < z.x + z.w
                    && click.y() >= z.y && click.y() < z.y + z.h) {
                held = z;
                z.action.accept(click.x(), click.y());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        // Only sliders and the spectrum react to dragging, not switches or buttons
        if (held != null && (tab == 3 || tab == 4 || tab == 5 || tab == 6) && (held.h == 14 || held.h > 24)) {
            held.action.accept(click.x(), click.y());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        held = null;
        QuickHud.save();
        return super.mouseReleased(click);
    }

    @Override
    public void removed() {
        QuickHud.save();
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (QuickHud.openKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
