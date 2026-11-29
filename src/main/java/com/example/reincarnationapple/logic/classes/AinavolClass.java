package com.example.reincarnationapple.logic.classes;

import com.example.reincarnationapple.api.PlayerClass;
import com.example.reincarnationapple.logic.AinavolRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** ainavol（传说之下同人）：主副手都空着时获得抗性 II / 力量 I，且每一拳都是魔法伤害。 */
public final class AinavolClass implements PlayerClass {

    public static final String ID = "ainavol";
    public static final int PRICE = 5_000_000;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "§bainavol";
    }

    @Override
    public List<String> description() {
        return List.of(
                "αinαvol · 冢归者，倒放的 MEGALOVANIA",
                "转生维度内空手、且只穿胸甲时：",
                "抗性 III / 力量 III / 生命恢复 II / 血量上限 40",
                "每一拳都是魔法伤害（无视护甲与盾牌）",
                "空手连打没有攻击冷却",
                "拿东西 / 戴头盔护腿靴子 / 离开维度都会失效");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(Items.BONE);
    }

    @Override
    public int price() {
        return PRICE;
    }

    @Override
    public boolean freeSelectable() {
        return false;
    }

    @Override
    public void onSelect(ServerPlayer player) {
        AinavolRuntime.tick(player);
    }

    @Override
    public void onUnselect(ServerPlayer player) {
        AinavolRuntime.clear(player);
    }

    @Override
    public void tick(ServerPlayer player) {
        AinavolRuntime.tick(player);
    }
}
