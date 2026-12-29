package com.example.quickhud;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Webs {
    private static final Set<BlockPos> WEBS = new HashSet<>();
    private static final List<Vec3d[]> EDGES = new ArrayList<>();

    static void tick(MinecraftClient client, int ticks) {
        boolean outline = QuickHud.ENABLED[28];
        if (client.world == null || client.player == null || !outline) return;
        if (ticks % 5 == 0) scan(client);
        try (var scope = client.newGizmoScope()) {
            if (outline) {
                int color = QuickHud.argb(QuickHud.OUTLINE);
                for (Vec3d[] edge : EDGES) GizmoDrawing.line(edge[0], edge[1], color);
            }
        }
    }

    private static void scan(MinecraftClient client) {
        WEBS.clear();
        EDGES.clear();
        BlockPos center = client.player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-10, -5, -10), center.add(10, 6, 10))) {
            if (client.world.getBlockState(pos).isOf(Blocks.COBWEB)) WEBS.add(pos.toImmutable());
        }
        Set<String> seen = new HashSet<>();
        for (BlockPos web : WEBS) {
            for (int axis = 0; axis < 3; axis++) {
                for (int a = 0; a < 2; a++) {
                    for (int b = 0; b < 2; b++) {
                        int[] start = {web.getX(), web.getY(), web.getZ()};
                        int u = (axis + 1) % 3, v = (axis + 2) % 3;
                        start[u] += a;
                        start[v] += b;
                        if (!seen.add(axis + ":" + start[0] + "," + start[1] + "," + start[2])) continue;
                        // Look at the four blocks that share this edge
                        boolean[] filled = new boolean[4];
                        int count = 0;
                        for (int n = 0; n < 4; n++) {
                            int[] cell = start.clone();
                            cell[u] -= n & 1;
                            cell[v] -= n >> 1;
                            filled[n] = WEBS.contains(new BlockPos(cell[0], cell[1], cell[2]));
                            if (filled[n]) count++;
                        }
                        // Flat walls and insides have no edge, only corners do
                        boolean diagonal = count == 2 && filled[0] == filled[3];
                        if (count == 1 || count == 3 || diagonal) {
                            int[] end = start.clone();
                            end[axis] += 1;
                            EDGES.add(new Vec3d[] {new Vec3d(start[0], start[1], start[2]), new Vec3d(end[0], end[1], end[2])});
                        }
                    }
                }
            }
        }
    }
}
