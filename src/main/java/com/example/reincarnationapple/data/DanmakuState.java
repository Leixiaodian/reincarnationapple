package com.example.reincarnationapple.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** 单个玩家的「弹幕疾行」状态：是否处于阶段中、本轮是否已经用过不死图腾。 */
public record DanmakuState(boolean active, boolean used) {

    public static final DanmakuState EMPTY = new DanmakuState(false, false);

    public static final Codec<DanmakuState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("active", false).forGetter(DanmakuState::active),
            Codec.BOOL.optionalFieldOf("used", false).forGetter(DanmakuState::used)
    ).apply(instance, DanmakuState::new));
}
