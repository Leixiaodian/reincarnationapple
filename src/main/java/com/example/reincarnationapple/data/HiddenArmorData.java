package com.example.reincarnationapple.data;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 刺客隐身期间被临时收起来的盔甲。
 * 单独持久化，避免服务器崩溃/重启把玩家盔甲弄丢。
 */
public final class HiddenArmorData extends SavedData {

    public static final String FILE_ID = "reincarnationapple_hidden_armor";

    private static final Codec<HiddenArmorData> CODEC = Codec
            .unboundedMap(Codec.STRING, ItemStack.OPTIONAL_CODEC.listOf())
            .xmap(HiddenArmorData::new, HiddenArmorData::asMap);

    public static final SavedDataType<HiddenArmorData> TYPE =
            new SavedDataType<>(FILE_ID, HiddenArmorData::new, CODEC, DataFixTypes.LEVEL);

    private final Map<String, List<ItemStack>> armor = new HashMap<>();

    public HiddenArmorData() {
    }

    private HiddenArmorData(Map<String, List<ItemStack>> loaded) {
        this.armor.putAll(loaded);
    }

    private Map<String, List<ItemStack>> asMap() {
        return new HashMap<>(this.armor);
    }

    public static HiddenArmorData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean has(UUID playerId) {
        return this.armor.containsKey(playerId.toString());
    }

    public void put(UUID playerId, List<ItemStack> items) {
        this.armor.put(playerId.toString(), items);
        this.setDirty();
    }

    public List<ItemStack> remove(UUID playerId) {
        List<ItemStack> removed = this.armor.remove(playerId.toString());
        if (removed != null) {
            this.setDirty();
        }
        return removed;
    }
}
