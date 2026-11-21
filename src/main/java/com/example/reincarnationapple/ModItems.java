package com.example.reincarnationapple;

import com.example.reincarnationapple.command.GetAppleCommand;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/**
 * 「转生苹果」= 原版苹果 + minecraft:custom_data 标记 + minecraft:item_name。
 *
 * <p>之所以不用自定义物品 ID：原版客户端的物品表是内置的，服务端新增的物品 ID
 * 下发到未安装模组的客户端会变成空槽。用「原版物品 + 组件」的方式，
 * 客户端装不装都能正常看到、拿到、吃掉。</p>
 */
public final class ModItems {

    /** custom_data 里的标记键，值固定为 true。 */
    public static final String MARKER_KEY = "reincarnation_apple";

    /** 显示名称。 */
    public static final String DISPLAY_NAME = "转生苹果";

    private ModItems() {
    }

    /** 造一个「转生苹果」物品堆。 */
    public static ItemStack createApple() {
        ItemStack stack = new ItemStack(Items.APPLE);
        stack.set(DataComponents.ITEM_NAME, Component.literal(DISPLAY_NAME));
        CompoundTag marker = new CompoundTag();
        marker.putBoolean(MARKER_KEY, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        return stack;
    }

    /** 判断某个物品堆是不是「转生苹果」。 */
    public static boolean isReincarnationApple(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.APPLE)) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return false;
        }
        return data.copyTag().getBooleanOr(MARKER_KEY, false);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS)
                .register(entries -> entries.accept(createApple()));
    }
}
