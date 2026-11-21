package com.example.reincarnationapple.command;

import com.example.reincarnationapple.ModItems;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * /getapple：给自己一个转生苹果（仅指令获取，无配方）。
 */
public final class GetAppleCommand {

    private GetAppleCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerAll(dispatcher));
    }

    private static void registerAll(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("getapple")
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    ItemStack apple = ModItems.createApple();
                    if (!player.getInventory().add(apple)) {
                        player.drop(apple, false);
                    }
                    context.getSource().sendSuccess(
                            () -> Component.literal(com.example.reincarnationapple.ReincarnationApple.config()
                                    .messages.onGetApple), false);
                    return 1;
                }));
    }
}
