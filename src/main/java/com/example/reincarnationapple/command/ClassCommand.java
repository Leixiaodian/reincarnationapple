package com.example.reincarnationapple.command;

import com.example.reincarnationapple.gui.ClassMenu;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** /class：重新打开职业选择界面。 */
public final class ClassCommand {

    private ClassCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerAll(dispatcher));
    }

    private static void registerAll(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("class").executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            ClassMenu.open(player);
            return 1;
        }));
    }
}
