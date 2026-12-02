package com.example.playertracker;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TrackManager {

    public record LastSeen(String name, ResourceKey<Level> dimension, Vec3 pos, long gameTime) {}

    private static String targetName = null;
    private static final Map<String, LastSeen> LAST_SEEN = new HashMap<>();
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    public static void start(String name) { targetName = name; }

    public static boolean stop() {
        boolean was = targetName != null;
        targetName = null;
        return was;
    }

    public static LastSeen getLastSeen(String name) {
        return LAST_SEEN.get(name.toLowerCase(Locale.ROOT));
    }

    /** Names of everyone in the tab list (works on any server). */
    public static List<String> onlineNames() {
        List<String> out = new ArrayList<>();
        var conn = Minecraft.getInstance().getConnection();
        if (conn == null) return out;
        for (PlayerInfo info : conn.getOnlinePlayers()) out.add(info.getProfile().getName());
        return out;
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        targetName = null;
        LAST_SEEN.clear();
    }

    private static void record(ClientLevel level, AbstractClientPlayer p) {
        String name = p.getGameProfile().getName();
        LAST_SEEN.put(name.toLowerCase(Locale.ROOT),
                new LastSeen(name, level.dimension(), p.position(), level.getGameTime()));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        ClientLevel level = mc.level;
        if (me == null || level == null) return;

        long t = level.getGameTime();
        if (t % 20 == 0) {
            for (AbstractClientPlayer p : level.players()) if (p != me) record(level, p);
        }
        if (targetName == null || t % 4 != 0) return;

        // Is the target currently loaded in our world?
        AbstractClientPlayer target = null;
        for (AbstractClientPlayer p : level.players()) {
            if (p != me && p.getGameProfile().getName().equalsIgnoreCase(targetName)) { target = p; break; }
        }
        if (target != null) {
            record(level, target);
            show(mc, Component.literal(describe(me, targetName, target.position()))
                    .withStyle(ChatFormatting.GREEN));
            return;
        }

        boolean online = false;
        for (String n : onlineNames()) if (n.equalsIgnoreCase(targetName)) { online = true; break; }

        LastSeen seen = getLastSeen(targetName);
        if (!online) {
            String extra = seen == null ? "" : " (last seen " + fmt(seen.pos()) + ")";
            show(mc, Component.literal(targetName + " is offline" + extra).withStyle(ChatFormatting.RED));
        } else if (seen == null) {
            show(mc, Component.literal(targetName + " is online but out of range (no position known)")
                    .withStyle(ChatFormatting.YELLOW));
        } else if (!seen.dimension().equals(level.dimension())) {
            show(mc, Component.literal(targetName + " was last seen in "
                    + seen.dimension().location() + " " + fmt(seen.pos())).withStyle(ChatFormatting.YELLOW));
        } else {
            long secs = Math.max(0, (t - seen.gameTime()) / 20);
            show(mc, Component.literal("out of range, last seen " + secs + "s ago: "
                    + describe(me, targetName, seen.pos())).withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void show(Minecraft mc, Component c) {
        mc.gui.setOverlayMessage(c, false);
    }

    private static String fmt(Vec3 p) {
        return String.format("[%d, %d, %d]", (int) p.x, (int) p.y, (int) p.z);
    }

    private static String describe(LocalPlayer me, String name, Vec3 tp) {
        Vec3 mp = me.position();
        double dx = tp.x - mp.x, dz = tp.z - mp.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double dy = tp.y - mp.y;
        // Minecraft yaw: 0 = south (+Z), increases clockwise
        float targetYaw = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
        float rel = Mth.wrapDegrees(targetYaw - me.getYRot());
        int idx = Math.floorMod(Math.round(rel / 45f), 8);
        String vertical = dy > 3 ? " ▲" : dy < -3 ? " ▼" : "";
        return String.format("%s  %s  %.0fm%s  %s", ARROWS[idx], name, dist, vertical, fmt(tp));
    }
}
