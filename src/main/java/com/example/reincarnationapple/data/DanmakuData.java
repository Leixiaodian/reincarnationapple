package com.example.reincarnationapple.data;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 「弹幕疾行」状态持久化（按玩家 UUID），重启/重新登录不丢。 */
public final class DanmakuData extends SavedData {

    public static final String FILE_ID = "reincarnationapple_danmaku";

    private static final Codec<DanmakuData> CODEC =
            Codec.unboundedMap(Codec.STRING, DanmakuState.CODEC).xmap(DanmakuData::new, DanmakuData::asMap);

    public static final SavedDataType<DanmakuData> TYPE =
            new SavedDataType<>(FILE_ID, DanmakuData::new, CODEC, DataFixTypes.LEVEL);

    private final Map<String, DanmakuState> states = new HashMap<>();

    public DanmakuData() {
    }

    private DanmakuData(Map<String, DanmakuState> loaded) {
        this.states.putAll(loaded);
    }

    private Map<String, DanmakuState> asMap() {
        return new HashMap<>(this.states);
    }

    public static DanmakuData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public DanmakuState get(UUID playerId) {
        return this.states.getOrDefault(playerId.toString(), DanmakuState.EMPTY);
    }

    public void put(UUID playerId, DanmakuState state) {
        if (state.equals(DanmakuState.EMPTY)) {
            this.states.remove(playerId.toString());
        } else {
            this.states.put(playerId.toString(), state);
        }
        this.setDirty();
    }
}
