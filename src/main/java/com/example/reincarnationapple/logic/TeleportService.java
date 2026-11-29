package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.ReincarnationApple;
import com.example.reincarnationapple.api.ScoreApiProvider;
import com.example.reincarnationapple.config.Messages;
import com.example.reincarnationapple.logic.classes.AinavolClass;
import com.example.reincarnationapple.logic.classes.DanmakuDashClass;
import com.example.reincarnationapple.data.PlayerSnapshot;
import com.example.reincarnationapple.data.SnapshotData;
import com.example.reincarnationapple.world.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 维度传送与背包快照的核心逻辑。
 */
public final class TeleportService {

    private static final int HOTBAR_SLOTS = 9;
    private static final int MAIN_SLOT_START = 9;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private TeleportService() {
    }

    // ---------------------------------------------------------------- 进入维度

    public static void enterAppleDimension(ServerPlayer player) {
        MinecraftServer server = serverOf(player);
        if (server == null) {
            return;
        }
        if (player.level().dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            return;
        }
        ServerLevel target = server.getLevel(ModDimensions.APPLE_DIMENSION);
        if (target == null) {
            message(player, ReincarnationApple.config().messages.onDimensionMissing);
            ReincarnationApple.LOGGER.error("[转生苹果] 找不到维度 {}，传送取消", ModDimensions.APPLE_DIMENSION_ID);
            return;
        }

        if (ReincarnationApple.config().snapshotEnabled) {
            SnapshotData snapshots = SnapshotData.get(server);
            // 已有快照时保留最早那份，避免重复吃苹果把返回点覆盖掉
            if (!snapshots.has(player.getUUID())) {
                snapshots.put(player.getUUID(), capture(player));
            }
            stripCarriedExtras(player);
        }

        BlockPos entry = entryPoint(target);
        Vec3 position = findSafeSpot(target, entry.getX() + 0.5D, entry.getY(), entry.getZ() + 0.5D);
        teleport(player, target, position, player.getYRot(), player.getXRot());
        InvulnerabilityTracker.grant(player);
        CombatTracker.clear(player.getUUID());
        DanmakuRuntime.onEnterDimension(player);
        messageLines(player, ReincarnationApple.config().messages.onEnterDimension);
        // 落地后下一 tick 再开职业界面，避免在传送过程中打开 GUI
        ClassService.scheduleMenu(player);
    }

    // ---------------------------------------------------------------- 离开维度

    /**
     * 处理 /getout：回到吃苹果时记录的那个维度与坐标（主世界 / 下界 / 末地都有可能）。
     * 返回是否真的传走了。
     */
    public static boolean exitDimension(ServerPlayer player) {
        MinecraftServer server = serverOf(player);
        if (server == null) {
            return false;
        }
        if (!player.level().dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            message(player, ReincarnationApple.config().messages.onNotInDimension);
            return false;
        }
        if (!CombatTracker.outOfCombat(player)) {
            long secondsLeft = Math.max(1L, (ReincarnationApple.config().combatCooldownTicks - CombatTracker.ticksSinceCombat(player)) / 20L);
            message(player, withArg(ReincarnationApple.config().messages.onCombatBlocked, secondsLeft));
            return false;
        }

        SnapshotData snapshots = SnapshotData.get(server);
        PlayerSnapshot snapshot = snapshots.get(player.getUUID());

        ServerLevel target;
        Vec3 returnPoint;
        float yaw;
        float pitch;
        if (snapshot != null) {
            // 吃苹果时记的是哪个维度，就回哪个维度
            target = resolveLevel(server, snapshot.dimension());
            returnPoint = new Vec3(snapshot.x(), snapshot.y(), snapshot.z());
            yaw = snapshot.yaw();
            pitch = snapshot.pitch();
            if (target == null) {
                // 记录的那个维度已经不存在（或被移除），只能退回主世界出生点
                target = server.overworld();
                BlockPos spawn = target.getRespawnData().pos();
                returnPoint = new Vec3(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
                yaw = player.getYRot();
                pitch = player.getXRot();
                message(player, ReincarnationApple.config().messages.onReturnPointUnavailable);
            }
        } else {
            target = server.overworld();
            BlockPos spawn = target.getRespawnData().pos();
            returnPoint = new Vec3(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
            yaw = player.getYRot();
            pitch = player.getXRot();
        }

        Vec3 safe = findSafeSpot(target, returnPoint.x, returnPoint.y, returnPoint.z);
        // 先落地（会加载目标区块），再掉落、再恢复背包，顺序保证掉落物不会和恢复后的物品挤在一起
        teleport(player, target, safe, yaw, pitch);
        dropNonHotbar(target, safe, player, false);
        dropEnderChest(target, safe, player);
        if (snapshot != null) {
            restoreSnapshot(player, snapshot);
        }
        snapshots.remove(player.getUUID());

        InvulnerabilityTracker.grant(player);
        CombatTracker.clear(player.getUUID());
        DanmakuRuntime.onLeaveDimension(player);
        messageLines(player, ReincarnationApple.config().messages.onExitSuccess);
        return true;
    }

    /** 把快照里记的维度 ID 还原成 ServerLevel；找不到、或指回转生维度本身时返回 null。 */
    private static ServerLevel resolveLevel(MinecraftServer server, String dimensionId) {
        if (dimensionId == null || dimensionId.isEmpty()) {
            return null;
        }
        Identifier id = Identifier.tryParse(dimensionId);
        if (id == null) {
            return null;
        }
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null || level.dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            return null;
        }
        return level;
    }

    // ---------------------------------------------------------------- 死亡 / 重生

    public static void handleDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = serverOf(player);
        if (server == null) {
            return;
        }
        ServerLevel level = player.level();
        if (!level.dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            return;
        }

        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer killer
                && !killer.getUUID().equals(player.getUUID())
                && killer.level().dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            ScoreApiProvider.get().addScore(killer, ReincarnationApple.config().scorePerKill);
            message(killer, withArg(ReincarnationApple.config().messages.onKillScore,
                    ReincarnationApple.config().scorePerKill));
            announceClassKill(server, killer, player);
        }

        boolean keepInventory = Boolean.TRUE.equals(level.getGameRules().get(GameRules.KEEP_INVENTORY));
        Vec3 deathPoint = player.position();
        if (keepInventory) {
            // keepInventory=true 时原版不会掉落，这里手动把快捷栏 + 非快捷栏全部掉落
            dropNonHotbar(level, deathPoint, player, true);
        }
        // 末影箱原版永远不掉落，两种情况下都要单独处理
        dropEnderChest(level, deathPoint, player);

        CombatTracker.clear(player.getUUID());
        message(player, ReincarnationApple.config().messages.onDeathInDimension);
    }

    public static void handleRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive) {
        if (alive) {
            return;
        }
        MinecraftServer server = serverOf(newPlayer);
        if (server == null) {
            return;
        }
        SnapshotData snapshots = SnapshotData.get(server);
        PlayerSnapshot snapshot = snapshots.remove(newPlayer.getUUID());
        if (snapshot == null) {
            return;
        }
        if (!newPlayer.level().dimension().equals(Level.OVERWORLD)) {
            ServerLevel overworld = server.overworld();
            Vec3 safe = findSafeSpot(overworld, snapshot.x(), snapshot.y(), snapshot.z());
            teleport(newPlayer, overworld, safe, snapshot.yaw(), snapshot.pitch());
        }
        restoreSnapshot(newPlayer, snapshot);
        InvulnerabilityTracker.grant(newPlayer);
        DanmakuRuntime.onLeaveDimension(newPlayer);
        message(newPlayer, ReincarnationApple.config().messages.onRespawn);
    }

    /** 两个新职业击杀玩家时的全服公告（和积分一样只在转生维度内触发）。 */
    private static void announceClassKill(MinecraftServer server, ServerPlayer killer, ServerPlayer victim) {
        String classId = ClassService.selectedId(killer);
        String template = null;
        if (AinavolClass.ID.equals(classId)) {
            template = ReincarnationApple.config().messages.onAinavolKillBroadcast;
        } else if (DanmakuDashClass.ID.equals(classId)) {
            template = ReincarnationApple.config().messages.onDanmakuKillBroadcast;
        }
        if (template == null || template.isEmpty()) {
            return;
        }
        String text = Messages.fill(template,
                "{killer}", killer.getName().getString(),
                "{victim}", victim.getName().getString());
        server.getPlayerList().broadcastSystemMessage(Component.literal(text), false);
    }

    // ---------------------------------------------------------------- 快照

    private static PlayerSnapshot capture(ServerPlayer player) {
        Inventory inventory = player.getInventory();

        List<ItemStack> main = new ArrayList<>(PlayerSnapshot.MAIN_SLOTS);
        for (int i = 0; i < PlayerSnapshot.MAIN_SLOTS; i++) {
            main.add(inventory.getItem(MAIN_SLOT_START + i).copy());
        }

        List<ItemStack> armor = new ArrayList<>(PlayerSnapshot.ARMOR_SLOTS);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            armor.add(player.getItemBySlot(slot).copy());
        }

        ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND).copy();

        PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
        List<ItemStack> enderChestItems = new ArrayList<>(PlayerSnapshot.ENDER_CHEST_SLOTS);
        for (int i = 0; i < PlayerSnapshot.ENDER_CHEST_SLOTS; i++) {
            enderChestItems.add(enderChest.getItem(i).copy());
        }

        Vec3 position = player.position();
        return new PlayerSnapshot(
                player.level().dimension().identifier().toString(),
                position.x, position.y, position.z,
                player.getYRot(), player.getXRot(),
                List.copyOf(main),
                List.copyOf(armor),
                offhand,
                List.copyOf(enderChestItems));
    }

    /** 清空主背包、护甲、副手、末影箱，只留快捷栏。 */
    private static void stripCarriedExtras(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < PlayerSnapshot.MAIN_SLOTS; i++) {
            inventory.setItem(MAIN_SLOT_START + i, ItemStack.EMPTY);
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        player.getEnderChestInventory().clearContent();
    }

    private static void restoreSnapshot(ServerPlayer player, PlayerSnapshot snapshot) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < PlayerSnapshot.MAIN_SLOTS; i++) {
            ItemStack stack = i < snapshot.main().size() ? snapshot.main().get(i) : ItemStack.EMPTY;
            inventory.setItem(MAIN_SLOT_START + i, stack.copy());
        }
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            ItemStack stack = i < snapshot.armor().size() ? snapshot.armor().get(i) : ItemStack.EMPTY;
            player.setItemSlot(ARMOR_SLOTS[i], stack.copy());
        }
        player.setItemSlot(EquipmentSlot.OFFHAND, snapshot.offhand().copy());

        PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
        for (int i = 0; i < PlayerSnapshot.ENDER_CHEST_SLOTS; i++) {
            ItemStack stack = i < snapshot.enderChest().size() ? snapshot.enderChest().get(i) : ItemStack.EMPTY;
            enderChest.setItem(i, stack.copy());
        }
    }

    // ---------------------------------------------------------------- 掉落

    private static void dropNonHotbar(ServerLevel level, Vec3 point, ServerPlayer player, boolean includeHotbar) {
        Inventory inventory = player.getInventory();
        if (includeHotbar) {
            for (int slot = 0; slot < HOTBAR_SLOTS; slot++) {
                dropInventorySlot(level, point, inventory, slot);
            }
        }
        for (int slot = MAIN_SLOT_START; slot < MAIN_SLOT_START + PlayerSnapshot.MAIN_SLOTS; slot++) {
            dropInventorySlot(level, point, inventory, slot);
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            dropEquipmentSlot(level, point, player, slot);
        }
        dropEquipmentSlot(level, point, player, EquipmentSlot.OFFHAND);
    }

    private static void dropInventorySlot(ServerLevel level, Vec3 point, Inventory inventory, int slot) {
        ItemStack stack = inventory.getItem(slot);
        if (stack.isEmpty()) {
            return;
        }
        inventory.setItem(slot, ItemStack.EMPTY);
        spawnDrop(level, point, stack);
    }

    private static void dropEquipmentSlot(ServerLevel level, Vec3 point, ServerPlayer player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (stack.isEmpty()) {
            return;
        }
        player.setItemSlot(slot, ItemStack.EMPTY);
        spawnDrop(level, point, stack);
    }

    private static void dropEnderChest(ServerLevel level, Vec3 point, ServerPlayer player) {
        PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
        for (int slot = 0; slot < PlayerSnapshot.ENDER_CHEST_SLOTS; slot++) {
            ItemStack stack = enderChest.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            enderChest.setItem(slot, ItemStack.EMPTY);
            spawnDrop(level, point, stack);
        }
    }

    private static void spawnDrop(ServerLevel level, Vec3 point, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, point.x, point.y + 0.25D, point.z, stack.copy());
        item.setPickUpDelay(20);
        level.addFreshEntity(item);
    }

    // ---------------------------------------------------------------- 坐标

    /** 进入点在 ±entryAreaSize/2 的方框内随机（默认 200×200）。 */
    private static BlockPos entryPoint(ServerLevel level) {
        int areaSize = Math.max(1, ReincarnationApple.config().entryAreaSize);
        int half = areaSize / 2;
        RandomSource random = level.getRandom();
        int x = half <= 0 ? 0 : random.nextInt(half * 2 + 1) - half;
        int z = half <= 0 ? 0 : random.nextInt(half * 2 + 1) - half;

        int minY = level.getMinY();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= minY + 1) {
            y = Math.max(minY + 2, 64);
        }
        return new BlockPos(x, y, z);
    }

    /** 找到脚上方至少两格空气的位置；实在找不到就放到地表。 */
    private static Vec3 findSafeSpot(ServerLevel level, double x, double y, double z) {
        int minY = level.getMinY();
        BlockPos base = BlockPos.containing(x, y, z);
        if (base.getY() < minY) {
            base = new BlockPos(base.getX(), minY, base.getZ());
        }
        for (int dy = 0; dy <= 24; dy++) {
            BlockPos candidate = base.above(dy);
            if (isFree(level, candidate) && isFree(level, candidate.above())) {
                return new Vec3(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D);
            }
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, base.getX(), base.getZ());
        return new Vec3(base.getX() + 0.5D, Math.max(top, minY + 1), base.getZ() + 0.5D);
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isAir();
    }

    private static void teleport(ServerPlayer player, ServerLevel target, Vec3 position, float yaw, float pitch) {
        TeleportTransition transition = new TeleportTransition(
                target, position, Vec3.ZERO, yaw, pitch, TeleportTransition.DO_NOTHING);
        player.teleport(transition);
    }

    private static void message(ServerPlayer player, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        player.sendSystemMessage(Component.literal(text));
    }

    private static void messageLines(ServerPlayer player, List<String> lines) {
        if (lines == null) {
            return;
        }
        for (String line : lines) {
            message(player, line);
        }
    }

    /** 把模板里的 %s 换成实际值。 */
    private static String withArg(String template, Object value) {
        if (template == null) {
            return "";
        }
        return template.replace("%s", String.valueOf(value));
    }

    private static MinecraftServer serverOf(ServerPlayer player) {
        return player.level().getServer();
    }
}
