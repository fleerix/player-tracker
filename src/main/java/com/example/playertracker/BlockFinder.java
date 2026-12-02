package com.example.playertracker;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Scans only the chunks the client has already been sent, then points an
 * action bar arrow at the nearest match. Nothing is drawn through walls.
 */
public class BlockFinder {

    private static final int MAX_HITS = 20000;
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private static Block target = null;
    private static BlockPos targetPos = null;
    private static int radius = 64;

    public static boolean wasCapped = false;

    public static List<BlockPos> scan(Block block, int radius) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer me = mc.player;
        List<BlockPos> hits = new ArrayList<>();
        wasCapped = false;
        if (level == null || me == null) return hits;

        BlockPos origin = me.blockPosition();
        int ocx = origin.getX() >> 4, ocz = origin.getZ() >> 4;
        int cr = (radius >> 4) + 1;
        long r2 = (long) radius * radius;
        Predicate<BlockState> pred = s -> s.is(block);

        outer:
        for (int cx = ocx - cr; cx <= ocx + cr; cx++) {
            for (int cz = ocz - cr; cz <= ocz + cr; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section.hasOnlyAir() || !section.maybeHas(pred)) continue;
                    int baseY = level.getSectionYFromSectionIndex(i) << 4;
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                if (!section.getBlockState(x, y, z).is(block)) continue;
                                BlockPos p = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                                if (p.distSqr(origin) > r2) continue;
                                hits.add(p);
                                if (hits.size() >= MAX_HITS) { wasCapped = true; break outer; }
                            }
                        }
                    }
                }
            }
        }
        hits.sort(Comparator.comparingDouble(p -> p.distSqr(origin)));
        return hits;
    }

    public static void start(Block b, int r, BlockPos pos) {
        target = b; radius = r; targetPos = pos;
    }

    public static boolean stop() {
        boolean was = target != null;
        target = null; targetPos = null;
        return was;
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) { stop(); }

    public static void onClientTick(ClientTickEvent.Post event) {
        if (target == null) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        ClientLevel level = mc.level;
        if (me == null || level == null) return;

        long t = level.getGameTime();
        // once a second: make sure our target block still exists, otherwise pick the next nearest
        if (t % 20 == 0 && (targetPos == null || !level.getBlockState(targetPos).is(target))) {
            List<BlockPos> hits = scan(target, radius);
            if (hits.isEmpty()) {
                me.displayClientMessage(Component.literal("No more "
                        + target.getName().getString() + " within " + radius + " blocks. Finder stopped."), false);
                stop();
                return;
            }
            targetPos = hits.get(0);
        }
        if (targetPos == null || t % 4 != 0) return;

        double dx = targetPos.getX() + 0.5 - me.getX();
        double dy = targetPos.getY() + 0.5 - me.getY();
        double dz = targetPos.getZ() + 0.5 - me.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float targetYaw = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
        float rel = Mth.wrapDegrees(targetYaw - me.getYRot());
        int idx = Math.floorMod(Math.round(rel / 45f), 8);
        String vertical = dy > 2 ? " ▲" : dy < -2 ? " ▼" : "";

        mc.gui.setOverlayMessage(Component.literal(String.format("%s  %s  %.0fm%s  [%d, %d, %d]",
                ARROWS[idx], target.getName().getString(), dist, vertical,
                targetPos.getX(), targetPos.getY(), targetPos.getZ())).withStyle(ChatFormatting.AQUA), false);
    }
}
