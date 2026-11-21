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
 * 背包快照的持久化存储（保存在主世界的 data 目录下，随存档保存）。
 */
public final class SnapshotData extends SavedData {

    public static final String FILE_ID = "reincarnationapple_player_snapshots";

    private static final Codec<SnapshotData> CODEC =
            Codec.unboundedMap(Codec.STRING, PlayerSnapshot.CODEC).xmap(SnapshotData::new, SnapshotData::asMap);

    public static final SavedDataType<SnapshotData> TYPE =
            new SavedDataType<>(FILE_ID, SnapshotData::new, CODEC, DataFixTypes.LEVEL);

    private final Map<String, PlayerSnapshot> snapshots = new HashMap<>();

    public SnapshotData() {
    }

    private SnapshotData(Map<String, PlayerSnapshot> loaded) {
        this.snapshots.putAll(loaded);
    }

    private Map<String, PlayerSnapshot> asMap() {
        return new HashMap<>(this.snapshots);
    }

    public static SnapshotData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public PlayerSnapshot get(UUID playerId) {
        return this.snapshots.get(playerId.toString());
    }

    public boolean has(UUID playerId) {
        return this.snapshots.containsKey(playerId.toString());
    }

    public void put(UUID playerId, PlayerSnapshot snapshot) {
        this.snapshots.put(playerId.toString(), snapshot);
        this.setDirty();
    }

    public PlayerSnapshot remove(UUID playerId) {
        PlayerSnapshot removed = this.snapshots.remove(playerId.toString());
        if (removed != null) {
            this.setDirty();
        }
        return removed;
    }
}
