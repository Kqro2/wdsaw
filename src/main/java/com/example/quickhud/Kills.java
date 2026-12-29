package com.example.quickhud;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Kills {
    public static final String[] EFFECTS = {"Off", "Cherry blossom", "Hearts", "Flames", "Soul fire", "Souls",
            "Totem burst", "Snow", "End sparkles", "Music notes", "Witch magic", "Electric", "Fireworks",
            "Enchant runes", "Portal", "Green sparkles", "Lava pop", "Cloud puff", "Sculk souls",
            "Critical hits", "Sonic boom", "Pale leaves", "Glow"};
    private static final ParticleEffect[] PARTICLES = {null, ParticleTypes.CHERRY_LEAVES, ParticleTypes.HEART,
            ParticleTypes.FLAME, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SOUL, ParticleTypes.TOTEM_OF_UNDYING,
            ParticleTypes.SNOWFLAKE, ParticleTypes.END_ROD, ParticleTypes.NOTE, ParticleTypes.WITCH,
            ParticleTypes.ELECTRIC_SPARK, ParticleTypes.FIREWORK,
            ParticleTypes.ENCHANT, ParticleTypes.PORTAL, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.LAVA,
            ParticleTypes.CLOUD, ParticleTypes.SCULK_SOUL, ParticleTypes.CRIT, ParticleTypes.SONIC_BOOM,
            ParticleTypes.PALE_OAK_LEAVES, ParticleTypes.GLOW};
    public static final String[] SOUNDS = {"Off", "Level up", "XP ding", "Thunder", "Explosion", "Anvil", "Bell",
            "Dragon growl", "Wither death", "Totem", "Challenge complete", "Amethyst chime", "Glass break",
            "Beacon", "Firework", "Blaze death", "Villager yes", "Pling",
            "Victory", "Lightning strike", "Crystal shatter", "Heavy smash", "Death bell", "Magic sparkle",
            "Boss slain", "Warden boom"};
    // Layered sounds, written as id:pitch and played together
    private static final String[][] MIXES = {
            {"entity.player.levelup:1.2", "ui.toast.challenge_complete:1.0", "entity.firework_rocket.twinkle:1.0"},
            {"entity.lightning_bolt.thunder:1.0", "entity.lightning_bolt.impact:1.0"},
            {"block.glass.break:0.8", "block.amethyst_block.break:1.2", "block.amethyst_block.chime:1.5"},
            {"block.anvil.land:0.6", "entity.generic.explode:0.8", "entity.player.attack.crit:0.8"},
            {"block.bell.use:0.5", "block.bell.resonate:0.7"},
            {"block.enchantment_table.use:1.4", "block.amethyst_block.chime:1.8", "entity.experience_orb.pickup:0.7"},
            {"entity.wither.death:1.2", "ui.toast.challenge_complete:1.0"},
            {"entity.warden.sonic_boom:1.0"}};
    private static final String[] IDS = {null, "entity.player.levelup", "entity.experience_orb.pickup",
            "entity.lightning_bolt.thunder", "entity.generic.explode", "block.anvil.land", "block.bell.use",
            "entity.ender_dragon.growl", "entity.wither.death", "item.totem.use", "ui.toast.challenge_complete",
            "block.amethyst_block.chime", "block.glass.break", "block.beacon.activate",
            "entity.firework_rocket.blast", "entity.blaze.death", "entity.villager.yes", "block.note_block.pling"};
    public static int effect = 1, sound = 1;

    // Entities you hit recently, with the time of the last hit
    private static final Map<LivingEntity, Long> HITS = new HashMap<>();
    private static final List<Vec3d> ACTIVE = new ArrayList<>();
    private static final List<Integer> AGE = new ArrayList<>();

    static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living && living.isAlive()) {
                HITS.put(living, System.currentTimeMillis());
                QuickHud.combo++;
                QuickHud.lastHit = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
    }

    static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            HITS.clear();
            ACTIVE.clear();
            AGE.clear();
            return;
        }
        long now = System.currentTimeMillis();
        var iterator = HITS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            LivingEntity target = entry.getKey();
            if (target.isDead()) {
                play(client, new Vec3d(target.getX(), target.getY(), target.getZ()));
                iterator.remove();
            } else if (now - entry.getValue() > 5000) {
                iterator.remove();
            }
        }
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            spawn(client, ACTIVE.get(i));
            AGE.set(i, AGE.get(i) + 1);
            if (AGE.get(i) >= 20) {
                ACTIVE.remove(i);
                AGE.remove(i);
            }
        }
    }

    private static void play(MinecraftClient client, Vec3d pos) {
        if (effect > 0) {
            ACTIVE.add(pos);
            AGE.add(0);
        }
        playSound(client);
    }

    static void playSound(MinecraftClient client) {
        if (sound <= 0 || client.player == null) return;
        if (sound < IDS.length) {
            play(client, IDS[sound], 1.0f);
            return;
        }
        for (String layer : MIXES[sound - IDS.length]) {
            String[] parts = layer.split(":");
            play(client, parts[0], Float.parseFloat(parts[1]));
        }
    }

    private static void play(MinecraftClient client, String id, float pitch) {
        client.player.playSound(SoundEvent.of(Identifier.ofVanilla(id)), 1.0f, pitch);
    }

    // A preview two blocks in front of you
    static void test(MinecraftClient client) {
        if (client.player == null) return;
        Vec3d look = client.player.getRotationVector();
        play(client, new Vec3d(client.player.getX() + look.x * 3, client.player.getY(), client.player.getZ() + look.z * 3));
    }

    private static void spawn(MinecraftClient client, Vec3d pos) {
        if (effect <= 0) return;
        var random = client.world.random;
        // Big particles would fill the screen, so send fewer of them
        String name = EFFECTS[effect];
        int amount = name.equals("Sonic boom") || name.equals("Lava pop") ? 1 : 6;
        for (int i = 0; i < amount; i++) {
            client.world.addParticleClient(PARTICLES[effect],
                    pos.x + random.nextGaussian() * 0.4, pos.y + 0.3 + random.nextDouble() * 1.5,
                    pos.z + random.nextGaussian() * 0.4,
                    random.nextGaussian() * 0.08, random.nextDouble() * 0.08, random.nextGaussian() * 0.08);
        }
    }
}
