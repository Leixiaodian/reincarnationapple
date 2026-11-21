package com.example.reincarnationapple.command;

import com.example.reincarnationapple.logic.TeleportService;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * /getout：从转生之地回到主世界。
 */
public final class GetOutCommand {

    private GetOutCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerAll(dispatcher));
    }

    private static void registerAll(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("getout")
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    return TeleportService.exitDimension(player) ? 1 : 0;
                }));
    }
}
