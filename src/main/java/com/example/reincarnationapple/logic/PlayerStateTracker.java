package com.example.reincarnationapple.logic;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import com.example.reincarnationapple.world.EliteManager;
import com.example.reincarnationapple.world.ModDimensions;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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
        // 顺序有讲究：先让无敌短路，再让 ainavol 把伤害改写成魔法，最后才轮到弹幕疾行读招
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(AinavolRuntime::allowDamage);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(DanmakuRuntime::allowDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(CombatTracker::afterDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(DanmakuRuntime::afterDamage);
        ServerLivingEntityEvents.ALLOW_DEATH.register(DanmakuRuntime::allowDeath);
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) -> DanmakuRuntime.onChangeWorld(player, destination));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            if (!destination.dimension().equals(ModDimensions.APPLE_DIMENSION)) {
                ClassRuntime.onLeaveDimension(player);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(TeleportService::handleDeath);
        ServerLivingEntityEvents.AFTER_DEATH.register(EliteManager::onDeath);
        ServerPlayerEvents.AFTER_RESPAWN.register(TeleportService::handleRespawn);
        ServerPlayerEvents.JOIN.register(player -> {
            ClassService.reapply(player);
            ClassRuntime.onJoin(player);
        });
        ServerPlayerEvents.ALLOW_DEATH.register((player, source, amount) -> {
            ClassRuntime.onPlayerDeath(player);
            return true;
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(ClassRuntime::onServerStopping);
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
            ClassRuntime.onLeave(player);
            DanmakuRuntime.onLeave(player);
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
