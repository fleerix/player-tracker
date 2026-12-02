package com.example.playertracker;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientChatEvent;

import java.util.Locale;

/**
 * Fallback that doesn't depend on Minecraft's command system at all:
 * typing ".find diamond_ore 80" or ".track Steve" in chat is intercepted on the client
 * and never sent to the server. Works on any server, with or without op.
 */
public class ChatFallback {

    public static void onChat(ClientChatEvent event) {
        String msg = event.getMessage();
        if (msg == null || msg.length() < 2 || msg.charAt(0) != '.' || msg.charAt(1) == '.') return;

        String[] p = msg.substring(1).trim().split("\\s+");
        String cmd = p[0].toLowerCase(Locale.ROOT);
        if (!cmd.equals("find") && !cmd.equals("track") && !cmd.equals("ptrack") && !cmd.equals("pt")) return;

        event.setCanceled(true);
        Minecraft.getInstance().gui.getChat().addRecentChat(msg);

        try {
            switch (cmd) {
                case "find" -> {
                    if (p.length < 2) { Actions.say("Usage: .find <block> [radius]  |  .find stop"); return; }
                    if (p[1].equalsIgnoreCase("stop")) { Actions.findStop(); return; }
                    int radius = 64;
                    if (p.length >= 3) radius = Math.max(1, Math.min(128, Integer.parseInt(p[2])));
                    Actions.find(p[1], radius);
                }
                case "track", "ptrack" -> {
                    if (p.length < 2) { Actions.say("Usage: .track <player>  |  .track last <player>  |  .track stop"); return; }
                    if (p[1].equalsIgnoreCase("stop")) { Actions.trackStop(); return; }
                    if (p[1].equalsIgnoreCase("last")) {
                        if (p.length < 3) { Actions.say("Usage: .track last <player>"); return; }
                        Actions.trackLast(p[2]);
                        return;
                    }
                    Actions.track(p[1]);
                }
                default -> Actions.help();
            }
        } catch (NumberFormatException e) {
            Actions.say("Radius must be a number between 1 and 128.");
        }
    }
}
