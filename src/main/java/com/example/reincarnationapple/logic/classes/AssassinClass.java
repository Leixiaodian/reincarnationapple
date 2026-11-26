package com.example.reincarnationapple.logic.classes;

import com.example.reincarnationapple.api.PlayerClass;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** 刺客：脱战 60 秒后完全隐身，破隐一击伤害翻倍。 */
public final class AssassinClass implements PlayerClass {

    public static final String ID = "assassin";

    /** 脱战多少 tick 后进入隐身（60 秒）。 */
    public static final int STEALTH_AFTER_TICKS = 1200;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "§5刺客";
    }

    @Override
    public List<String> description() {
        return List.of(
                "脱离战斗 60 秒后完全隐身",
                "主动攻击会立刻破隐",
                "破隐的那一次攻击伤害翻倍");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(Items.IRON_SWORD);
    }

    @Override
    public int price() {
        return 20;
    }
}
