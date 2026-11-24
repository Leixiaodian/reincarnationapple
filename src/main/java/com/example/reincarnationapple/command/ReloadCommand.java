package com.example.reincarnationapple.command;

import com.example.reincarnationapple.ReincarnationApple;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * /reincarnationapple reload —— 重新读取配置文件，不用重启服务器。
 */
public final class ReloadCommand {

    private ReloadCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerAll(dispatcher));
    }

    private static void registerAll(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("reincarnationapple")
                .then(Commands.literal("reload")
                        .executes(context -> {
                            ReincarnationApple.reloadConfig();
                            context.getSource().sendSuccess(
                                    () -> Component.literal("§a♪ 配置已重新读取，改动立即生效。"), false);
                            ReincarnationApple.LOGGER.info("[转生苹果] 配置已热重载");
                            return 1;
                        })));
    }
}
