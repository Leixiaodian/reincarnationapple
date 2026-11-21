package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.ModItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 观测“吃苹果”这个动作。
 *
 * <p>转生苹果是原版苹果 + 组件，没有专属 Item 类可以覆写方法，
 * 也不使用 Mixin（避免正式服里 refmap/映射带来的不确定性），
 * 而是每 tick 观察玩家从“正在吃转生苹果”到“停止使用”的转变，
 * 并比较背包里转生苹果的数量：真的吃掉了才会减少，中途松手不会。</p>
 */
public final class AppleEatWatcher {

    /** 玩家开始吃的时候，背包里转生苹果的数量。 */
    private static final Map<UUID, Integer> EATING_START_COUNT = new HashMap<>();

    private AppleEatWatcher() {
    }

    public static void tick(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        for (ServerPlayer player : players) {
            UUID id = player.getUUID();
            boolean eatingApple = player.isUsingItem() && ModItems.isReincarnationApple(player.getUseItem());
            Integer startCount = EATING_START_COUNT.get(id);

            if (eatingApple) {
                if (startCount == null) {
                    EATING_START_COUNT.put(id, countApples(player));
                }
                continue;
            }
            if (startCount != null) {
                EATING_START_COUNT.remove(id);
                // 数量真的少了 1，说明吃完了（中途松手/换物品都不会减少）
                if (countApples(player) < startCount) {
                    TeleportService.enterAppleDimension(player);
                }
            }
        }
    }

    public static void clear(ServerPlayer player) {
        EATING_START_COUNT.remove(player.getUUID());
    }

    private static int countApples(ServerPlayer player) {
        int count = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (ModItems.isReincarnationApple(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }
}
