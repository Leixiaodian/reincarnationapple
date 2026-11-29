package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.ReincarnationApple;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 战斗状态记录：最近一次“受到伤害或造成伤害”的服务器 tick。
 */
public final class CombatTracker {

    private static final Map<UUID, Long> LAST_COMBAT_TICK = new HashMap<>();
    private static long currentTick = 0L;

    private CombatTracker() {
    }

    public static void tickServer() {
        currentTick++;
    }

    /** 当前服务器 tick，用于「前后 N tick」这类时间窗判定。 */
    public static long now() {
        return currentTick;
    }

    public static void mark(ServerPlayer player) {
        LAST_COMBAT_TICK.put(player.getUUID(), currentTick);
    }

    public static void clear(UUID playerId) {
        LAST_COMBAT_TICK.remove(playerId);
    }

    public static long ticksSinceCombat(ServerPlayer player) {
        Long last = LAST_COMBAT_TICK.get(player.getUUID());
        return last == null ? Long.MAX_VALUE : currentTick - last;
    }

    public static boolean outOfCombat(ServerPlayer player) {
        return ticksSinceCombat(player) >= ReincarnationApple.config().combatCooldownTicks;
    }

    /** 受伤方与攻击方（若是玩家）都记为进入战斗。 */
    public static void afterDamage(LivingEntity entity, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
        if (entity instanceof ServerPlayer hurt) {
            mark(hurt);
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer striker) {
            mark(striker);
        }
    }
}
