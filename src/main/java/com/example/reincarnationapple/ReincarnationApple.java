package com.example.reincarnationapple;

import com.example.reincarnationapple.api.ScoreApiProvider;
import com.example.reincarnationapple.command.GetAppleCommand;
import com.example.reincarnationapple.command.GetOutCommand;
import com.example.reincarnationapple.config.ModConfig;
import com.example.reincarnationapple.logic.PlayerStateTracker;
import com.example.reincarnationapple.world.ModDimensions;
import com.example.reincarnationapple.world.DimensionMapSync;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ReincarnationApple implements ModInitializer {

    public static final String MOD_ID = "reincarnationapple";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ModConfig config = new ModConfig();

    public static ModConfig config() {
        return config;
    }

    @Override
    public void onInitialize() {
        config = ModConfig.load();
        ModItems.register();
        DimensionMapSync.register();
        PlayerStateTracker.registerEvents();
        GetOutCommand.register();
        GetAppleCommand.register();
        ScoreApiProvider.bootstrap();
        LOGGER.info("[转生苹果] 初始化完成：维度 {} / 地图文件夹 '{}' / 积分数值 {}",
                ModDimensions.APPLE_DIMENSION.identifier(), config.mapFolderName, config.scorePerKill);
    }
}
