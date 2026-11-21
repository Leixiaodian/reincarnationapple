package com.example.reincarnationapple.world;

import com.example.reincarnationapple.ReincarnationApple;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * 自定义维度常量。
 * <ul>
 *     <li>维度 ID：{@code reincarnationapple:apple_dimension}</li>
 *     <li>数据目录：{@code world/dimensions/reincarnationapple/apple_dimension/}</li>
 * </ul>
 */
public final class ModDimensions {

    public static final Identifier APPLE_DIMENSION_ID =
            Identifier.fromNamespaceAndPath(ReincarnationApple.MOD_ID, "apple_dimension");

    public static final ResourceKey<Level> APPLE_DIMENSION =
            ResourceKey.create(Registries.DIMENSION, APPLE_DIMENSION_ID);

    private ModDimensions() {
    }
}
