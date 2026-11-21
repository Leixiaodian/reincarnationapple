package com.example.reincarnationapple.config;

import com.example.reincarnationapple.ReincarnationApple;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 模组配置，保存在 {@code config/reincarnationapple.json}。
 */
public final class ModConfig {

    /** 服务器根目录下用于导入自定义地图的文件夹名。 */
    public String mapFolderName = "reincarnation_map";

    /** 在自定义维度中击杀玩家获得的积分。 */
    public int scorePerKill = 1;

    /** /getout 需要的脱战时长（tick），默认 200 = 10 秒。 */
    public int combatCooldownTicks = 200;

    /** 维度切换后的无敌时长（tick），默认 100 = 5 秒。 */
    public int invulnerabilityTicks = 100;

    /** 是否启用进入维度时的背包快照机制。 */
    public boolean snapshotEnabled = true;

    /**
     * 自定义维度种子。留空表示跟随主世界种子。
     * 注意：原版所有维度共享同一个世界种子，纯数据包方式无法单独指定维度种子，
     * 因此当前版本只记录该值，详见 README 的“已知限制”。
     */
    public String defaultDimensionSeed = "";

    /** 游戏内提示语，可自由改写。 */
    public Messages messages = new Messages();

    public static ModConfig load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        Path path = FabricLoader.getInstance().getConfigDir().resolve(ReincarnationApple.MOD_ID + ".json");
        ModConfig result = new ModConfig();
        try {
            if (Files.exists(path)) {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                ModConfig loaded = gson.fromJson(json, ModConfig.class);
                if (loaded != null) {
                    result = loaded;
                }
            }
            result = result.sanitized();
            Files.createDirectories(path.getParent());
            Files.writeString(path, gson.toJson(result) + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            ReincarnationApple.LOGGER.error("[转生苹果] 配置文件读写失败，使用默认值", e);
            return new ModConfig();
        }
        return result;
    }

    private ModConfig sanitized() {
        if (mapFolderName == null || mapFolderName.isBlank()) {
            mapFolderName = "reincarnation_map";
        }
        if (combatCooldownTicks < 0) {
            combatCooldownTicks = 0;
        }
        if (invulnerabilityTicks < 0) {
            invulnerabilityTicks = 0;
        }
        if (defaultDimensionSeed == null) {
            defaultDimensionSeed = "";
        }
        if (messages == null) {
            messages = new Messages();
        }
        return this;
    }
}
