package com.example.reincarnationapple.data;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 职业状态持久化（按玩家 UUID）。 */
public final class ClassData extends SavedData {

    public static final String FILE_ID = "reincarnationapple_classes";

    private static final Codec<ClassData> CODEC =
            Codec.unboundedMap(Codec.STRING, ClassState.CODEC).xmap(ClassData::new, ClassData::asMap);

    public static final SavedDataType<ClassData> TYPE =
            new SavedDataType<>(FILE_ID, ClassData::new, CODEC, DataFixTypes.LEVEL);

    private final Map<String, ClassState> states = new HashMap<>();

    public ClassData() {
    }

    private ClassData(Map<String, ClassState> loaded) {
        this.states.putAll(loaded);
    }

    private Map<String, ClassState> asMap() {
        return new HashMap<>(this.states);
    }

    public static ClassData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public ClassState get(UUID playerId) {
        return this.states.getOrDefault(playerId.toString(), ClassState.EMPTY);
    }

    public void put(UUID playerId, ClassState state) {
        this.states.put(playerId.toString(), state);
        this.setDirty();
    }
}
