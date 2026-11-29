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

    /** 击杀普通精英怪获得的积分（默认高于击杀玩家）。 */
    public int scorePerEliteKill = 5;

    /** 击杀坚守者获得的积分。 */
    public int scorePerWardenKill = 10;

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

    /** 进入维度时随机出生范围的边长（格），默认 200 表示 ±100 的方块范围内随机。 */
    public int entryAreaSize = 200;

    /** 是否启用自定义维度里的精英怪刷新。 */
    public boolean eliteSpawnEnabled = true;

    /** 维度内精英怪的最小保有数量。 */
    public int eliteMinCount = 1;

    /** 维度内精英怪的最大保有数量（含坚守者）。 */
    public int eliteMaxCount = 10;

    /** 精英怪刷新范围边长（格），默认 500 表示 ±250 的范围内。 */
    public int eliteWorldAreaSize = 500;

    /** 刷新检查间隔（tick），默认 400 = 20 秒。 */
    public int eliteSpawnCheckIntervalTicks = 400;

    /** 达到最小数量后，每次检查额外刷新一只的概率（百分比）。 */
    public int eliteSpawnChancePercent = 60;

    /**
     * 刷新点与随机玩家的最大距离（格）。
     * 只在玩家附近已加载的区块里刷，避免为了刷怪去强制生成远处的区块。
     */
    public int eliteSpawnDistanceFromPlayer = 96;

    /** 普通精英怪的最大生命值。 */
    public double eliteHealth = 120.0D;

    /** 随机刷新时刷出坚守者的概率（百分比），其余为普通精英怪。 */
    public int wardenChancePercent = 40;

    /**
     * 维度里要保证存活的坚守者数量。
     * 设为 1（默认）时，只要精英怪没达到上限且场上没有坚守者，下一次检查会**必定**补一只；
     * 设为 0 则完全靠 {@code wardenChancePercent} 随机。
     */
    public int wardenMinAlive = 1;

    /**
     * ainavol 的空手增益（含血量上限翻倍）和魔法拳是否只在转生维度内生效。
     * 默认 true：主世界/下界/末地都是普通空手，避免把 40 血带出维度。
     */
    public boolean ainavolOnlyInDimension = true;

    /** 弹幕疾行的招架窗口（tick）：对方攻击前后这么多 tick 内打中对方就免除伤害。 */
    public int danmakuParryWindowTicks = 3;

    /** 弹幕疾行的缴械窗口（tick）：招架发生在前后这么多 tick 内时额外缴械。 */
    public int danmakuDisarmWindowTicks = 1;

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
        if (scorePerKill < 0) {
            scorePerKill = 0;
        }
        if (scorePerEliteKill < 0) {
            scorePerEliteKill = 0;
        }
        if (scorePerWardenKill < 0) {
            scorePerWardenKill = 0;
        }
        if (entryAreaSize < 1) {
            entryAreaSize = 1;
        }
        if (eliteWorldAreaSize < 1) {
            eliteWorldAreaSize = 1;
        }
        if (eliteMinCount < 0) {
            eliteMinCount = 0;
        }
        if (eliteMaxCount < eliteMinCount) {
            eliteMaxCount = eliteMinCount;
        }
        if (eliteSpawnCheckIntervalTicks < 20) {
            eliteSpawnCheckIntervalTicks = 20;
        }
        if (eliteSpawnChancePercent < 0) {
            eliteSpawnChancePercent = 0;
        }
        if (eliteSpawnChancePercent > 100) {
            eliteSpawnChancePercent = 100;
        }
        if (wardenChancePercent < 0) {
            wardenChancePercent = 0;
        }
        if (wardenChancePercent > 100) {
            wardenChancePercent = 100;
        }
        if (eliteSpawnDistanceFromPlayer < 8) {
            eliteSpawnDistanceFromPlayer = 8;
        }
        if (eliteHealth < 1.0D) {
            eliteHealth = 1.0D;
        }
        if (wardenMinAlive < 0) {
            wardenMinAlive = 0;
        }
        if (wardenMinAlive > eliteMaxCount) {
            wardenMinAlive = eliteMaxCount;
        }
        if (danmakuParryWindowTicks < 0) {
            danmakuParryWindowTicks = 0;
        }
        if (danmakuDisarmWindowTicks < 0) {
            danmakuDisarmWindowTicks = 0;
        }
        if (danmakuDisarmWindowTicks > danmakuParryWindowTicks) {
            danmakuDisarmWindowTicks = danmakuParryWindowTicks;
        }
        return this;
    }
}
