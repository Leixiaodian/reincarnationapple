package com.example.reincarnationapple.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/** 单个玩家的职业状态。 */
public record ClassState(List<String> owned, String selected, boolean freeUsed) {

    public static final ClassState EMPTY = new ClassState(List.of(), "", false);

    public static final Codec<ClassState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("owned", List.of()).forGetter(ClassState::owned),
            Codec.STRING.optionalFieldOf("selected", "").forGetter(ClassState::selected),
            Codec.BOOL.optionalFieldOf("free_used", false).forGetter(ClassState::freeUsed)
    ).apply(instance, ClassState::new));
}
