package com.example.reincarnationapple.logic;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import com.example.reincarnationapple.world.EliteManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;

/**
 * 统一注册本模组用到的服务端事件。
 */
public final class PlayerStateTracker {

    private PlayerStateTracker() {
    }

    public static void registerEvents() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(InvulnerabilityTracker::allowDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(CombatTracker::afterDamage);
        ServerLivingEntityEvents.AFTER_DEATH.register(TeleportService::handleDeath);
        ServerLivingEntityEvents.AFTER_DEATH.register(EliteManager::onDeath);
        ServerPlayerEvents.AFTER_RESPAWN.register(TeleportService::handleRespawn);
        ServerPlayerEvents.JOIN.register(ClassService::reapply);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> ClassService.reapply(newPlayer));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                ClassRuntime.onAttack(serverPlayer, entity);
            }
            return InteractionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayer serverPlayer && !world.isClientSide()) {
                ClassRuntime.onUseItem(serverPlayer, hand);
            }
            return InteractionResult.PASS;
        });
        ServerPlayerEvents.LEAVE.register(player -> {
            InvulnerabilityTracker.clear(player.getUUID());
            CombatTracker.clear(player.getUUID());
            AppleEatWatcher.clear(player);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            CombatTracker.tickServer();
            InvulnerabilityTracker.tick(server);
            AppleEatWatcher.tick(server);
            EliteManager.tick(server);
            ClassService.tick(server);
            ClassRuntime.tickServer(server);
        });
    }
}
