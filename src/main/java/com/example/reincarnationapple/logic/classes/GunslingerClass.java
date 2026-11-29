package com.example.reincarnationapple.logic.classes;

import com.example.reincarnationapple.api.PlayerClass;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** 神枪手：弩几乎零蓄力，箭矢速度翻倍。 */
public final class GunslingerClass implements PlayerClass {

    public static final String ID = "gunslinger";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "§b神枪手";
    }

    @Override
    public List<String> description() {
        return List.of(
                "弩的蓄力时间压到最低（几乎瞬发）",
                "自己射出的箭矢和烟花速度 ×3");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(Items.CROSSBOW);
    }

    @Override
    public int price() {
        return 15;
    }
}
