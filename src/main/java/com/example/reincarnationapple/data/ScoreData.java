package com.example.reincarnationapple.data;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 击杀积分的持久化存储。按玩家 UUID 记录，重启不丢失。
 */
public final class ScoreData extends SavedData {

    public static final String FILE_ID = "reincarnationapple_scores";

    private static final Codec<ScoreData> CODEC =
            Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(ScoreData::new, ScoreData::asMap);

    public static final SavedDataType<ScoreData> TYPE =
            new SavedDataType<>(FILE_ID, ScoreData::new, CODEC, DataFixTypes.SAVED_DATA_SCOREBOARD);

    private final Map<String, Integer> scores = new HashMap<>();

    public ScoreData() {
    }

    private ScoreData(Map<String, Integer> loaded) {
        this.scores.putAll(loaded);
    }

    private Map<String, Integer> asMap() {
        return new HashMap<>(this.scores);
    }

    public static ScoreData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public int get(UUID playerId) {
        Integer value = this.scores.get(playerId.toString());
        return value == null ? 0 : value;
    }

    public void set(UUID playerId, int amount) {
        this.scores.put(playerId.toString(), Math.max(0, amount));
        this.setDirty();
    }

    public void add(UUID playerId, int amount) {
        this.set(playerId, this.get(playerId) + amount);
    }

    public boolean trySpend(UUID playerId, int amount) {
        if (amount <= 0) {
            return true;
        }
        int current = this.get(playerId);
        if (current < amount) {
            return false;
        }
        this.set(playerId, current - amount);
        return true;
    }
}
