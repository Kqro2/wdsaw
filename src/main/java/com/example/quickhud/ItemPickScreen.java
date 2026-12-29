package com.example.quickhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ItemPickScreen extends Screen {
    private final Screen parent;
    private final List<Item> shown = new ArrayList<>();
    private TextFieldWidget search;
    private int scroll = 0;

    public ItemPickScreen(Screen parent) {
        super(Text.literal("Pick items to resize"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        search = new TextFieldWidget(textRenderer, width / 2 - 100, 22, 200, 18, Text.literal("Search"));
        search.setPlaceholder(Text.literal("Search items..."));
        search.setChangedListener(query -> filter());
        addDrawableChild(search);
        setInitialFocus(search);
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(width / 2 - 40, height - 24, 80, 20).build());
        filter();
    }

    private void filter() {
        String query = search.getText().toLowerCase(Locale.ROOT).trim().replace(' ', '_');
        shown.clear();
        for (Item item : Registries.ITEM) {
            if (item != Items.AIR && Registries.ITEM.getId(item).getPath().contains(query)) shown.add(item);
        }
        scroll = 0;
    }

    private int columns() {
        return Math.max(1, (width - 20) / 20);
    }

    private int rows() {
        return Math.max(1, (height - 76) / 20);
    }

    // Which item is under the mouse, or -1
    private int indexAt(double x, double y) {
        int left = (width - columns() * 20) / 2;
        int column = (int) Math.floor((x - left) / 20);
        int row = (int) Math.floor((y - 48) / 20);
        if (column < 0 || column >= columns() || row < 0 || row >= rows()) return -1;
        int index = (row + scroll) * columns() + column;
        return index < shown.size() ? index : -1;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "Click an item to add or remove it (green = chosen)",
                width / 2, 8, 0xFFFFFFFF);
        int left = (width - columns() * 20) / 2;
        for (int n = 0; n < rows() * columns(); n++) {
            int index = scroll * columns() + n;
            if (index >= shown.size()) break;
            int x = left + n % columns() * 20, y = 48 + n / columns() * 20;
            Item item = shown.get(index);
            boolean chosen = QuickHud.CHOSEN.contains(Registries.ITEM.getId(item).toString());
            context.fill(x + 1, y + 1, x + 19, y + 19, chosen ? 0xFF2E9E46 : 0x60000000);
            context.drawItem(new ItemStack(item), x + 2, y + 2);
        }
        int hovered = indexAt(mouseX, mouseY);
        if (hovered >= 0) {
            context.drawTooltip(textRenderer, new ItemStack(shown.get(hovered)).getName(), mouseX, mouseY);
        }
        context.drawTextWithShadow(textRenderer, QuickHud.CHOSEN.size() + " chosen", 6, height - 12, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int index = indexAt(click.x(), click.y());
        if (index >= 0 && click.button() == 0) {
            String id = Registries.ITEM.getId(shown.get(index)).toString();
            if (!QuickHud.CHOSEN.remove(id)) {
                QuickHud.CHOSEN.add(id);
                QuickHud.onlyChosen = true;
            }
            QuickHud.save();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int last = Math.max(0, (shown.size() + columns() - 1) / columns() - rows());
        scroll = Math.max(0, Math.min(last, scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
