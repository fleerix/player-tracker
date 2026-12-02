package com.example.playertracker;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

/** Client-only mod: nothing is needed on the server and no operator permissions are required. */
@Mod(value = PlayerTrackerMod.MOD_ID, dist = Dist.CLIENT)
public class PlayerTrackerMod {
    public static final String MOD_ID = "playertracker";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PlayerTrackerMod(IEventBus modBus) {
        LOGGER.info("[PlayerTracker] loaded (client)");
        // slash commands (client-side)
        NeoForge.EVENT_BUS.addListener(TrackCommand::register);
        NeoForge.EVENT_BUS.addListener(FindCommand::register);
        // dot-prefixed chat fallback
        NeoForge.EVENT_BUS.addListener(ChatFallback::onChat);
        // logic
        NeoForge.EVENT_BUS.addListener(TrackManager::onClientTick);
        NeoForge.EVENT_BUS.addListener(TrackManager::onLogout);
        NeoForge.EVENT_BUS.addListener(BlockFinder::onClientTick);
        NeoForge.EVENT_BUS.addListener(BlockFinder::onLogout);
        // join confirmation so you can see in-game that the mod is active
        NeoForge.EVENT_BUS.addListener(PlayerTrackerMod::onLogin);
    }

    private static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        event.getPlayer().displayClientMessage(Component.literal(
                "[PlayerTracker] active. /find, /track (or .find, .track). Client-side, no op needed."), false);
    }
}
