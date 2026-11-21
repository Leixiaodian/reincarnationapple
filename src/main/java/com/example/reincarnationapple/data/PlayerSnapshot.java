package com.example.reincarnationapple.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 玩家进入自定义维度时的背包快照。
 *
 * @param dimension  吃苹果时所在的维度 ID（通常是主世界）
 * @param x          返回坐标 X
 * @param y          返回坐标 Y
 * @param z          返回坐标 Z
 * @param yaw        朝向
 * @param pitch      俯仰
 * @param main       主背包 27 格（快捷栏之后的 9~35 槽）
 * @param armor      护甲 4 件，顺序 [头, 胸, 腿, 脚]
 * @param offhand    副手
 * @param enderChest 末影箱 27 格
 */
public record PlayerSnapshot(
        String dimension,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        List<ItemStack> main,
        List<ItemStack> armor,
        ItemStack offhand,
        List<ItemStack> enderChest
) {

    public static final int MAIN_SLOTS = 27;
    public static final int ARMOR_SLOTS = 4;
    public static final int ENDER_CHEST_SLOTS = 27;

    public static final Codec<PlayerSnapshot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(PlayerSnapshot::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(PlayerSnapshot::x),
            Codec.DOUBLE.fieldOf("y").forGetter(PlayerSnapshot::y),
            Codec.DOUBLE.fieldOf("z").forGetter(PlayerSnapshot::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(PlayerSnapshot::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(PlayerSnapshot::pitch),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("main").forGetter(PlayerSnapshot::main),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("armor").forGetter(PlayerSnapshot::armor),
            ItemStack.OPTIONAL_CODEC.fieldOf("offhand").forGetter(PlayerSnapshot::offhand),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("ender_chest").forGetter(PlayerSnapshot::enderChest)
    ).apply(instance, PlayerSnapshot::new));
}
