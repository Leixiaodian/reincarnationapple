package com.example.reincarnationapple.logic.classes;

import com.example.reincarnationapple.api.PlayerClass;
import com.example.reincarnationapple.logic.DanmakuRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** 弹幕疾行（ULB 衍生阶段）：维度内死亡时触发一次不死图腾，之后靠读招免伤、缴械。 */
public final class DanmakuDashClass implements PlayerClass {

    public static final String ID = "danmaku_dash";
    public static final int PRICE = 5_000_000;

    /** 受伤后的无敌时长（tick）：2 秒。 */
    public static final int IMMUNITY_TICKS = 40;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "§d弹幕疾行";
    }

    @Override
    public List<String> description() {
        return List.of(
                "ULB 衍生阶段 · 最后一口气",
                "在转生维度内死亡时触发一次不死图腾",
                "触发后血量上限减半，离开维度恢复",
                "阶段期间：伤害翻倍、没有攻击冷却",
                "受到伤害后 2 秒无敌，且不会被一击打死",
                "被打前后 3 tick 内打中对方免伤；前后 1 tick 内缴械");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(Items.FIREWORK_ROCKET);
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
        DanmakuRuntime.onSelect(player);
    }

    @Override
    public void onUnselect(ServerPlayer player) {
        DanmakuRuntime.onUnselect(player);
    }
}
