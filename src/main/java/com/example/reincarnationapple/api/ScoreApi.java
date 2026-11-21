package com.example.reincarnationapple.api;

import net.minecraft.server.level.ServerPlayer;

/**
 * 击杀积分对外接口，其他模组通过 {@link ScoreApiProvider#get()} 取得实现。
 */
public interface ScoreApi {

    /** 读取玩家当前积分，未记录时返回 0。 */
    int getScore(ServerPlayer player);

    /** 增加积分（可为负数，最低不会低于 0）。 */
    void addScore(ServerPlayer player, int amount);

    /** 尝试扣分；积分不足时返回 false 且不改动任何数据。 */
    boolean trySpendScore(ServerPlayer player, int amount);

    /** 直接设置积分。 */
    void setScore(ServerPlayer player, int amount);
}
