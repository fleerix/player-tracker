package com.example.playertracker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * All mod behaviour lives here. Both the client commands (/find, /track) and the
 * chat-prefix fallback (.find, .track) call these, so they always behave the same.
 * Everything is purely client-side: nothing is sent to the server, no op needed.
 */
public final class Actions {
    private Actions() {}

    public static void say(String s) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal(s), false);
    }

    // ---------- find ----------

    public static int find(String blockId, int radius) {
        ResourceLocation id = ResourceLocation.tryParse(blockId);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            say("Unknown block: " + blockId);
            return 0;
        }
        Block block = BuiltInRegistries.BLOCK.get(id);
        List<BlockPos> hits = BlockFinder.scan(block, radius);
        if (hits.isEmpty()) {
            say("No " + id + " found within " + radius
                    + " blocks (only chunks your client has loaded are searched).");
            return 0;
        }
        var me = Minecraft.getInstance().player;
        StringBuilder sb = new StringBuilder("Found " + hits.size() + (BlockFinder.wasCapped ? "+" : "")
                + " " + id + " within " + radius + " blocks. Nearest:");
        for (int i = 0; i < Math.min(5, hits.size()); i++) {
            BlockPos p = hits.get(i);
            sb.append(String.format("\n  %d, %d, %d (%.0fm)", p.getX(), p.getY(), p.getZ(),
                    me == null ? 0.0 : Math.sqrt(p.distSqr(me.blockPosition()))));
        }
        say(sb.toString());
        BlockFinder.start(block, radius, hits.get(0));
        say("Pointing at the nearest one. /find stop (or .find stop) to end.");
        return 1;
    }

    public static int findStop() {
        say(BlockFinder.stop() ? "Stopped." : "Nothing is being searched for.");
        return 1;
    }

    // ---------- track ----------

    public static int track(String name) {
        var me = Minecraft.getInstance().player;
        if (me != null && me.getGameProfile().getName().equalsIgnoreCase(name)) {
            say("You can't track yourself.");
            return 0;
        }
        TrackManager.start(name);
        say("Now tracking " + name);
        return 1;
    }

    public static int trackStop() {
        say(TrackManager.stop() ? "Stopped tracking." : "You weren't tracking anyone.");
        return 1;
    }

    public static int trackLast(String name) {
        var seen = TrackManager.getLastSeen(name);
        ClientLevel level = Minecraft.getInstance().level;
        if (seen == null || level == null) {
            say("No data for " + name + " (only players you've been near are recorded).");
            return 0;
        }
        long secs = Math.max(0, (level.getGameTime() - seen.gameTime()) / 20);
        say(String.format("%s was last seen in %s at %d, %d, %d (%ds ago)",
                seen.name(), seen.dimension().location(),
                (int) seen.pos().x, (int) seen.pos().y, (int) seen.pos().z, secs));
        return 1;
    }

    public static void help() {
        say("PlayerTracker commands (client-side, no op needed):\n"
                + "  /find <block> [radius]   /find stop\n"
                + "  /track <player>   /track last <player>   /track stop\n"
                + "Fallback if slash commands are blocked: use a dot instead, e.g. .find diamond_ore");
    }
}
