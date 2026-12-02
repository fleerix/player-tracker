package com.example.playertracker;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/** /find <block> [radius]  and  /find stop  (client-side; runs locally, never sent to the server). */
public class FindCommand {

    private static final SuggestionProvider<CommandSourceStack> BLOCKS =
            (ctx, builder) -> SharedSuggestionProvider.suggestResource(BuiltInRegistries.BLOCK.keySet(), builder);

    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("find")
                .then(Commands.literal("stop").executes(ctx -> Actions.findStop()))
                .then(Commands.argument("block", ResourceLocationArgument.id())
                        .suggests(BLOCKS)
                        .executes(ctx -> Actions.find(
                                ResourceLocationArgument.getId(ctx, "block").toString(), 64))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 128))
                                .executes(ctx -> Actions.find(
                                        ResourceLocationArgument.getId(ctx, "block").toString(),
                                        IntegerArgumentType.getInteger(ctx, "radius"))))));
        PlayerTrackerMod.LOGGER.info("[PlayerTracker] registered client command /find");
    }
}
