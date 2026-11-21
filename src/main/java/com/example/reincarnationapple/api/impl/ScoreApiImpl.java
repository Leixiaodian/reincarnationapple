package com.example.reincarnationapple.api.impl;

import com.example.reincarnationapple.api.ScoreApi;
import com.example.reincarnationapple.data.ScoreData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ScoreApiImpl implements ScoreApi {

    private static ScoreData data(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            throw new IllegalStateException("玩家没有关联的服务端实例");
        }
        return ScoreData.get(server);
    }

    @Override
    public int getScore(ServerPlayer player) {
        return data(player).get(player.getUUID());
    }

    @Override
    public void addScore(ServerPlayer player, int amount) {
        data(player).add(player.getUUID(), amount);
    }

    @Override
    public boolean trySpendScore(ServerPlayer player, int amount) {
        return data(player).trySpend(player.getUUID(), amount);
    }

    @Override
    public void setScore(ServerPlayer player, int amount) {
        data(player).set(player.getUUID(), amount);
    }
}
