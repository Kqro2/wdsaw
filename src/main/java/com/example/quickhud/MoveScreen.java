package com.example.quickhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MoveScreen extends Screen {
    private static final String[] NAMES = {"Text", "Keys", "Armor"};
    private final Screen parent;
    private int held = -1;
    private double grabX, grabY;

    public MoveScreen(Screen parent) {
        super(Text.literal("Move HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(width / 2 - 82, height - 50, 80, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), b ->
                System.arraycopy(QuickHud.DEFAULT_POS, 0, QuickHud.POS, 0, QuickHud.POS.length))
                .dimensions(width / 2 + 2, height - 50, 80, 20).build());
    }

    // x, y, width, height of each movable part
    private int[] box(int i) {
        int[] p = QuickHud.POS;
        if (i == 0) return new int[] {p[0], p[1], 90, 60};
        if (i == 1) return new int[] {width - p[2], p[3], 64, 64};
        return new int[] {width - p[4] - 26, height / 2 + p[5], 42, 90};
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "Drag the boxes, then press Done",
                width / 2, height - 66, 0xFFFFFFFF);
        for (int i = 0; i < NAMES.length; i++) {
            int[] b = box(i);
            context.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x80FFFFFF);
            context.drawTextWithShadow(textRenderer, NAMES[i], b[0] + 3, b[1] + 3, 0xFFFFFF55);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int i = 0; i < NAMES.length; i++) {
            int[] b = box(i);
            if (click.x() >= b[0] && click.x() < b[0] + b[2] && click.y() >= b[1] && click.y() < b[1] + b[3]) {
                held = i;
                grabX = click.x() - b[0];
                grabY = click.y() - b[1];
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (held < 0) return super.mouseDragged(click, offsetX, offsetY);
        int[] b = box(held);
        int x = Math.max(0, Math.min(width - b[2], (int) (click.x() - grabX)));
        int y = Math.max(0, Math.min(height - b[3], (int) (click.y() - grabY)));
        int[] p = QuickHud.POS;
        if (held == 0) {
            p[0] = x;
            p[1] = y;
        } else if (held == 1) {
            p[2] = width - x;
            p[3] = y;
        } else {
            p[4] = width - x - 26;
            p[5] = y - height / 2;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        held = -1;
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        QuickHud.save();
        client.setScreen(parent);
    }
}
