package com.example.quickhud;

import com.example.quickhud.mixin.GameRendererAccessor;
import com.example.quickhud.mixin.OverlayTextureAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class QuickHud implements ClientModInitializer {
    public static final String[] NAMES = {"Coordinates", "Direction", "FPS", "World time", "Ping above heads", "Ping in tab list", "Flat item drops",
            "Own ping", "CPS", "Keystrokes", "Armor", "Speed", "Biome", "Real clock", "Crosshair dot",
            "Day number", "Light level", "Chunk", "Memory", "Server", "Players", "Playtime", "Health", "Food", "Level", "Arrows", "Totems", "Angles",
            "Web outline", "Web fill", "Target info", "Cooldown", "Gapples", "Pearls", "Low armor", "Auto sprint", "Zoom", "Text background", "Rainbow text", "Compass", "Held item", "Combo", "Low health", "Accent bar"};
    public static final boolean[] ENABLED = {true, true, true, false, true, true, true,
            true, true, false, true, false, false, false, false,
            false, false, false, false, false, false, false, false, false, false, false, false, false, true, false, true, true, false, false, true, true, true, false, false, false, false, false, true, false};
    public static KeyBinding openKey;
    public static int saturation = 100;
    public static int itemSize = 100;
    public static boolean onlyChosen = false;
    public static final java.util.Set<String> CHOSEN = new java.util.TreeSet<>();
    private static int shownWebColor = -1;
    public static final int[] OUTLINE = {100, 100, 100}, WEB = {100, 80, 0};
    public static int theme = 0, crosshair = 0, combo = 0;
    public static long lastHit = 0;
    public static int measuredPing = -1;
    // text x, text y, keystrokes from right, keystrokes y, armor from right, armor from middle
    public static final int[] POS = {5, 5, 68, 5, 22, -45};
    public static final int[] DEFAULT_POS = POS.clone();
    private static int ticks;
    private static final long START = System.currentTimeMillis();
    public static int red = 100, green = 0, blue = 0;
    private static boolean tintDirty = true;
    private static final java.util.ArrayDeque<Long> CLICKS = new java.util.ArrayDeque<>();
    private static boolean wasAttacking;
    private static double lastX, lastZ, speed;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("quickhud.properties");

    @Override
    public void onInitializeClient() {
        load();
        Kills.init();
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register(
                (state, view, pos, tintIndex) -> webColor(), net.minecraft.block.Blocks.COBWEB);
        for (int i : new int[] {1,3,11,12,13,15,16,17,18,19,20,21,22,23,24,25,26,27,30,32,33,34,36}) ENABLED[i] = false;
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Open Kqro's HUD", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT,
                KeyBinding.Category.create(Identifier.of("quickhud", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            applyColors(client);
            if (client.getNetworkHandler() == null) measuredPing = -1;
            else if (++ticks % 40 == 0) {
                client.getNetworkHandler().sendPacket(new net.minecraft.network.packet.c2s.query.QueryPingC2SPacket(
                        net.minecraft.util.Util.getMeasuringTimeMs()));
            }
            Webs.tick(client, ticks);
            Kills.tick(client);
            if (client.player != null && ENABLED[35] && client.options.forwardKey.isPressed()) {
                client.options.sprintKey.setPressed(true);
            }
            // Chunks have to be redrawn for a new web color, so wait until the menu is closed
            if (client.world != null && client.currentScreen == null && webColor() != shownWebColor) {
                shownWebColor = webColor();
                client.worldRenderer.reload();
            }
            if (client.player != null) {
                speed = Math.hypot(client.player.getX() - lastX, client.player.getZ() - lastZ) * 20;
                lastX = client.player.getX();
                lastZ = client.player.getZ();
            }
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HudScreen());
            }
        });
        HudElementRegistry.addLast(Identifier.of("quickhud", "hud"), (context, tickCounter) -> render(context));
    }

    public static int argb(int[] c) {
        return 0xFF000000 | (c[0] * 255 / 100) << 16 | (c[1] * 255 / 100) << 8 | (c[2] * 255 / 100);
    }

    public static int webColor() {
        if (!ENABLED[29]) return -1;
        return argb(WEB);
    }

    public static void hitColorChanged() {
        tintDirty = true;
    }

    public static void applyColors(MinecraftClient client) {
        if (tintDirty && client.gameRenderer != null) {
            var overlay = ((GameRendererAccessor) client.gameRenderer).quickhud$getOverlay();
            var texture = ((OverlayTextureAccessor) overlay).quickhud$getTexture();
            int argb = 0xB2000000 | (red * 255 / 100) << 16 | (green * 255 / 100) << 8 | (blue * 255 / 100);
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 16; x++) texture.getImage().setColorArgb(x, y, argb);
            }
            texture.upload();
            tintDirty = false;
        }
        if (client.world == null) return;
        Identifier current = client.gameRenderer.getPostProcessorId();
        if (saturation != 100) {
            Identifier wanted = Identifier.of("quickhud", "sat_" + saturation);
            if (!wanted.equals(current)) ((GameRendererAccessor) client.gameRenderer).quickhud$setPostProcessor(wanted);
        } else if (current != null && current.getNamespace().equals("quickhud")) {
            client.gameRenderer.clearPostProcessor();
        }
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden
                || client.getDebugHud().shouldShowDebugHud()) return;

        List<String> lines = new ArrayList<>();
        if (ENABLED[0]) lines.add("XYZ: " + client.player.getBlockX() + " " + client.player.getBlockY() + " " + client.player.getBlockZ());
        if (ENABLED[1]) lines.add("Facing: " + client.player.getHorizontalFacing().asString());
        if (ENABLED[2]) lines.add("FPS: " + client.getCurrentFps());
        if (ENABLED[3]) {
            long t = (client.world.getTimeOfDay() + 6000) % 24000;
            lines.add(String.format("Time: %02d:%02d", t / 1000, (t % 1000) * 60 / 1000));
        }
        long now = System.currentTimeMillis();
        var handler = client.getNetworkHandler();
        if (ENABLED[7] && handler != null) {
            var entry = handler.getPlayerListEntry(client.player.getUuid());
            if (entry != null) lines.add("Ping: " + (measuredPing >= 0 ? measuredPing : entry.getLatency()) + "ms");
        }
        boolean attacking = client.currentScreen == null && client.options.attackKey.isPressed();
        if (attacking && !wasAttacking) CLICKS.add(now);
        wasAttacking = attacking;
        while (!CLICKS.isEmpty() && now - CLICKS.peekFirst() > 1000) CLICKS.removeFirst();
        if (ENABLED[8]) lines.add("CPS: " + CLICKS.size());
        if (ENABLED[11]) lines.add(String.format("Speed: %.1f blocks/s", speed));
        if (ENABLED[12]) client.world.getBiome(client.player.getBlockPos()).getKey()
                .ifPresent(key -> lines.add("Biome: " + key.getValue().getPath().replace('_', ' ')));
        if (ENABLED[13]) {
            var time = java.time.LocalTime.now();
            lines.add(String.format("Clock: %02d:%02d", time.getHour(), time.getMinute()));
        }
        var player = client.player;
        var pos = player.getBlockPos();
        if (ENABLED[15]) lines.add("Day: " + client.world.getTimeOfDay() / 24000);
        if (ENABLED[16]) lines.add("Light: " + client.world.getLightLevel(pos));
        if (ENABLED[17]) lines.add("Chunk: " + (pos.getX() >> 4) + " " + (pos.getZ() >> 4));
        if (ENABLED[18]) {
            Runtime r = Runtime.getRuntime();
            lines.add("Memory: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB");
        }
        if (ENABLED[19] && client.getCurrentServerEntry() != null) lines.add("Server: " + client.getCurrentServerEntry().address);
        if (ENABLED[20] && handler != null) lines.add("Players: " + handler.getPlayerList().size());
        if (ENABLED[21]) lines.add("Session: " + (now - START) / 60000 + " min");
        if (ENABLED[22]) lines.add(String.format("Health: %.1f", player.getHealth()));
        if (ENABLED[23]) lines.add(String.format("Food: %d (saturation %.1f)",
                player.getHungerManager().getFoodLevel(), player.getHungerManager().getSaturationLevel()));
        if (ENABLED[24]) lines.add("Level: " + player.experienceLevel);
        int arrows = 0, totems = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            var stack = player.getInventory().getStack(i);
            if (stack.isOf(net.minecraft.item.Items.ARROW)) arrows += stack.getCount();
            if (stack.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) totems += stack.getCount();
        }
        if (ENABLED[25]) lines.add("Arrows: " + arrows);
        if (ENABLED[26]) lines.add("Totems: " + totems);
        if (ENABLED[27]) lines.add(String.format("Yaw: %.1f Pitch: %.1f",
                net.minecraft.util.math.MathHelper.wrapDegrees(player.getYaw()), player.getPitch()));
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        if (ENABLED[9]) {
            var o = client.options;
            key(context, client, "W", width - POS[2] + 22, POS[3], 20, o.forwardKey.isPressed());
            key(context, client, "A", width - POS[2] + 0, POS[3] + 22, 20, o.leftKey.isPressed());
            key(context, client, "S", width - POS[2] + 22, POS[3] + 22, 20, o.backKey.isPressed());
            key(context, client, "D", width - POS[2] + 44, POS[3] + 22, 20, o.rightKey.isPressed());
            key(context, client, "LMB", width - POS[2] + 0, POS[3] + 44, 31, o.attackKey.isPressed());
            key(context, client, "RMB", width - POS[2] + 33, POS[3] + 44, 31, o.useKey.isPressed());
        }
        if (ENABLED[10]) {
            var slots = new net.minecraft.entity.EquipmentSlot[] {
                    net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                    net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET,
                    net.minecraft.entity.EquipmentSlot.MAINHAND};
            int row = height / 2 + POS[5];
            for (var slot : slots) {
                var stack = client.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                context.drawItem(stack, width - POS[4], row);
                if (stack.isDamageable()) {
                    String left = String.valueOf(stack.getMaxDamage() - stack.getDamage());
                    context.drawTextWithShadow(client.textRenderer, left,
                            width - POS[4] - 4 - client.textRenderer.getWidth(left), row + 4, 0xFFFFFFFF);
                }
                row += 18;
            }
        }
        if (ENABLED[14]) {
            int cx = width / 2, cy = height / 2, color = HudScreen.accent();
            if (crosshair == 0) context.fill(cx - 1, cy - 1, cx + 1, cy + 1, color);
            if (crosshair == 1) {
                context.fill(cx - 5, cy, cx + 6, cy + 1, color);
                context.fill(cx, cy - 5, cx + 1, cy + 6, color);
            }
            if (crosshair == 2) {
                context.fill(cx - 4, cy - 4, cx + 5, cy - 3, color);
                context.fill(cx - 4, cy + 4, cx + 5, cy + 5, color);
                context.fill(cx - 4, cy - 3, cx - 3, cy + 4, color);
                context.fill(cx + 4, cy - 3, cx + 5, cy + 4, color);
            }
        }
        if (client.player.hurtTime > 0 || now - lastHit > 3000) combo = 0;
        if (ENABLED[41] && combo > 1) context.drawCenteredTextWithShadow(client.textRenderer,
                combo + " hit combo", width / 2, height / 2 - 36, HudScreen.accent());
        if (ENABLED[42] && client.player.getHealth() <= 6) {
            context.fill(0, 0, width, 4, 0x90FF0000);
            context.fill(0, height - 4, width, height, 0x90FF0000);
            context.fill(0, 4, 4, height - 4, 0x90FF0000);
            context.fill(width - 4, 4, width, height - 4, 0x90FF0000);
        }
        int gapples = 0, pearls = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            var stack = player.getInventory().getStack(i);
            if (stack.isOf(net.minecraft.item.Items.GOLDEN_APPLE)
                    || stack.isOf(net.minecraft.item.Items.ENCHANTED_GOLDEN_APPLE)) gapples += stack.getCount();
            if (stack.isOf(net.minecraft.item.Items.ENDER_PEARL)) pearls += stack.getCount();
        }
        if (ENABLED[32]) lines.add("Golden apples: " + gapples);
        if (ENABLED[33]) lines.add("Ender pearls: " + pearls);
        if (ENABLED[30] && client.targetedEntity instanceof net.minecraft.entity.LivingEntity target) {
            context.drawCenteredTextWithShadow(client.textRenderer, String.format("%s  %.1f HP  %.1f m",
                    target.getName().getString(), target.getHealth(), player.distanceTo(target)),
                    width / 2, height / 2 + 20, 0xFFFFFFFF);
        }
        float charge = player.getAttackCooldownProgress(0.0f);
        if (ENABLED[31] && charge < 1.0f) {
            context.drawCenteredTextWithShadow(client.textRenderer, (int) (charge * 100) + "%",
                    width / 2, height / 2 + 9, 0xFFFFFF55);
        }
        if (ENABLED[34]) {
            for (var slot : new net.minecraft.entity.EquipmentSlot[] {
                    net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                    net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET}) {
                var armor = player.getEquippedStack(slot);
                if (armor.isDamageable() && (armor.getMaxDamage() - armor.getDamage()) * 100 < armor.getMaxDamage() * 15) {
                    context.drawCenteredTextWithShadow(client.textRenderer, "Low armor!",
                            width / 2, height / 2 - 24, 0xFFFF5555);
                    break;
                }
            }
        }
        int y = POS[1];
        int textColor = ENABLED[38] ? 0xFF000000 | net.minecraft.util.math.MathHelper.hsvToRgb(
                (now % 4000) / 4000f, 0.8f, 1f) : 0xFFFFFFFF;
        if (ENABLED[39]) {
            String[] points = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            for (int i = 0; i < 8; i++) {
                float turn = net.minecraft.util.math.MathHelper.wrapDegrees(i * 45 - player.getYaw());
                if (Math.abs(turn) < 70) {
                    context.drawCenteredTextWithShadow(client.textRenderer, points[i],
                            width / 2 + (int) turn, 4, Math.abs(turn) < 23 ? 0xFFFFFF55 : 0xFFFFFFFF);
                }
            }
        }
        var held = player.getMainHandStack();
        if (ENABLED[40] && !held.isEmpty()) {
            String name = held.getName().getString();
            if (held.isDamageable()) name += " (" + (held.getMaxDamage() - held.getDamage()) + ")";
            context.drawCenteredTextWithShadow(client.textRenderer, name, width / 2, height - 72, 0xFFFFFFFF);
        }
        for (String line : lines) {
            int split = line.indexOf(": ");
            String label = split < 0 ? line : line.substring(0, split);
            String value = split < 0 ? "" : line.substring(split + 2);
            int labelWidth = client.textRenderer.getWidth(label);
            int chip = labelWidth + (split < 0 ? 0 : client.textRenderer.getWidth(value) + 7) + 12;
            if (ENABLED[37]) HudScreen.rounded(context, POS[0], y, chip, 14, 0xB0101018);
            if (ENABLED[43]) context.fill(POS[0], y + 2, POS[0] + 2, y + 12, HudScreen.accent());
            context.drawTextWithShadow(client.textRenderer, label, POS[0] + 6, y + 3,
                    ENABLED[38] ? textColor : HudScreen.accent());
            context.drawTextWithShadow(client.textRenderer, value, POS[0] + 13 + labelWidth, y + 3, 0xFFFFFFFF);
            y += 16;
        }
    }

    private static void key(DrawContext context, MinecraftClient client, String label,
                            int x, int y, int w, boolean down) {
        HudScreen.rounded(context, x, y, w, 20, down ? HudScreen.accent() : 0xB0101018);
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + w / 2, y + 6,
                0xFFFFFFFF);
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
            for (int i = 0; i < NAMES.length; i++) {
                ENABLED[i] = Boolean.parseBoolean(p.getProperty(NAMES[i], String.valueOf(ENABLED[i])));
            }
            saturation = number(p, "saturation", saturation, 200) / 10 * 10;
            itemSize = Math.max(50, number(p, "itemSize", itemSize, 300));
            theme = number(p, "theme", theme, 5);
            crosshair = number(p, "crosshair", crosshair, 2);
            for (int i = 0; i < 3; i++) {
                OUTLINE[i] = number(p, "outline" + i, OUTLINE[i], 100);
                WEB[i] = number(p, "web" + i, WEB[i], 100);
            }
            for (int i = 0; i < POS.length; i++) {
                try {
                    POS[i] = Integer.parseInt(p.getProperty("pos" + i, String.valueOf(POS[i])));
                } catch (NumberFormatException e) {
                    POS[i] = DEFAULT_POS[i];
                }
            }
            for (int i : new int[] {1,3,11,12,13,15,16,17,18,19,20,21,22,23,24,25,26,27,30,32,33,34,36}) ENABLED[i] = false;
            Kills.effect = number(p, "killEffect", Kills.effect, Kills.EFFECTS.length - 1);
            Kills.sound = number(p, "killSound", Kills.sound, Kills.SOUNDS.length - 1);
            onlyChosen = Boolean.parseBoolean(p.getProperty("onlyChosen", "false"));
            for (String id : p.getProperty("chosen", "").split(",")) {
                if (!id.isBlank()) CHOSEN.add(id);
            }
            red = number(p, "red", red, 100);
            green = number(p, "green", green, 100);
            blue = number(p, "blue", blue, 100);
        } catch (IOException e) {
            System.err.println("Quick HUD could not load settings: " + e);
        }
    }

    private static int number(Properties p, String key, int fallback, int max) {
        try {
            return Math.max(0, Math.min(max, Integer.parseInt(p.getProperty(key, String.valueOf(fallback)))));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < NAMES.length; i++) p.setProperty(NAMES[i], String.valueOf(ENABLED[i]));
        p.setProperty("saturation", String.valueOf(saturation));
        p.setProperty("itemSize", String.valueOf(itemSize));
        p.setProperty("theme", String.valueOf(theme));
        p.setProperty("crosshair", String.valueOf(crosshair));
        for (int i = 0; i < 3; i++) {
            p.setProperty("outline" + i, String.valueOf(OUTLINE[i]));
            p.setProperty("web" + i, String.valueOf(WEB[i]));
        }
        for (int i = 0; i < POS.length; i++) p.setProperty("pos" + i, String.valueOf(POS[i]));
        p.setProperty("killEffect", String.valueOf(Kills.effect));
        p.setProperty("killSound", String.valueOf(Kills.sound));
        p.setProperty("onlyChosen", String.valueOf(onlyChosen));
        p.setProperty("chosen", String.join(",", CHOSEN));
        p.setProperty("red", String.valueOf(red));
        p.setProperty("green", String.valueOf(green));
        p.setProperty("blue", String.valueOf(blue));
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Quick HUD");
        } catch (IOException e) {
            System.err.println("Quick HUD could not save settings: " + e);
        }
    }
}
