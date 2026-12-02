package com.example.playertracker;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/** /track <player>, /track last <player>, /track stop (client-side; no op needed). */
public class TrackCommand {

    private static final SuggestionProvider<CommandSourceStack> NAMES =
            (ctx, builder) -> SharedSuggestionProvider.suggest(TrackManager.onlineNames(), builder);

    public static void register(RegisterClientCommandsEvent event) {
        LiteralCommandNode<CommandSourceStack> node = event.getDispatcher().register(
                Commands.literal("track")
                        .then(Commands.literal("stop").executes(ctx -> Actions.trackStop()))
                        .then(Commands.literal("last")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests(NAMES)
                                        .executes(ctx -> Actions.trackLast(
                                                StringArgumentType.getString(ctx, "name")))))
                        .then(Commands.argument("target", StringArgumentType.word())
                                .suggests(NAMES)
                                .executes(ctx -> Actions.track(
                                        StringArgumentType.getString(ctx, "target")))));
        event.getDispatcher().register(Commands.literal("ptrack").redirect(node));
        PlayerTrackerMod.LOGGER.info("[PlayerTracker] registered client commands /track and /ptrack");
    }
}
