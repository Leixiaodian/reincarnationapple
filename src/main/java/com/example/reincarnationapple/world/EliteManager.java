package com.example.reincarnationapple.world;

import com.example.reincarnationapple.ReincarnationApple;
import com.example.reincarnationapple.api.ScoreApiProvider;
import com.example.reincarnationapple.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.Optional;

/**
 * 自定义维度里的精英怪：定时在地表刷新，维持在 [min, max] 之间。
 *
 * <p>刷新规则：</p>
 * <ul>
 *     <li>只在维度里有玩家时才工作，避免空跑；</li>
 *     <li>坐标必须落在 {@code eliteWorldAreaSize} 的方框内（默认 500×500，以 0,0 为中心）；</li>
 *     <li>并且只选玩家附近的<strong>已加载区块</strong>，绝不为了刷怪去强制生成远处区块；</li>
 *     <li>数量低于 {@code eliteMinCount} 优先补齐，之后按概率补到 {@code eliteMaxCount}。</li>
 * </ul>
 */
public final class EliteManager {

    /** 所有精英怪（含坚守者）都带这个标签。 */
    public static final String ELITE_TAG = "reincarnationapple_elite";

    /** 坚守者额外带这个标签。 */
    public static final String WARDEN_TAG = "reincarnationapple_warden";

    private static int ticksSinceCheck = 0;

    private EliteManager() {
    }

    public static void tick(MinecraftServer server) {
        ModConfig cfg = ReincarnationApple.config();
        if (!cfg.eliteSpawnEnabled) {
            return;
        }
        ServerLevel level = server.getLevel(ModDimensions.APPLE_DIMENSION);
        if (level == null) {
            return;
        }
        List<ServerPlayer> players = level.getPlayers(player -> true);
        if (players.isEmpty()) {
            ticksSinceCheck = 0;
            return;
        }
        if (++ticksSinceCheck < cfg.eliteSpawnCheckIntervalTicks) {
            return;
        }
        ticksSinceCheck = 0;

        RandomSource random = level.getRandom();
        int alive = countElites(level);

        // 先把数量补到下限
        int guard = 0;
        while (alive < cfg.eliteMinCount && alive < cfg.eliteMaxCount && guard++ < 8) {
            if (!spawnOne(level, players, random, false)) {
                break;
            }
            alive++;
        }

        // 保证场上至少有一只坚守者（没到上限时）
        if (alive < cfg.eliteMaxCount
                && cfg.wardenMinAlive > 0
                && countWardens(level) < cfg.wardenMinAlive) {
            if (spawnOne(level, players, random, true)) {
                alive++;
            }
        }

        // 再按概率往上加
        if (alive < cfg.eliteMaxCount && random.nextInt(100) < cfg.eliteSpawnChancePercent) {
            spawnOne(level, players, random, false);
        }
    }

    /** 统计维度内还活着的精英怪数量。 */
    public static int countElites(ServerLevel level) {
        List<? extends Mob> mobs = level.getEntities(
                EntityTypeTest.forClass(Mob.class),
                mob -> !mob.isDeadOrDying()
                        && !mob.isRemoved()
                        && (mob.getTags().contains(ELITE_TAG) || mob.getTags().contains(WARDEN_TAG)));
        return mobs.size();
    }

    /** 统计维度内还活着的坚守者数量。 */
    public static int countWardens(ServerLevel level) {
        List<? extends Mob> mobs = level.getEntities(
                EntityTypeTest.forClass(Mob.class),
                mob -> !mob.isDeadOrDying() && !mob.isRemoved() && mob.getTags().contains(WARDEN_TAG));
        return mobs.size();
    }

    private static boolean spawnOne(ServerLevel level, List<ServerPlayer> players, RandomSource random, boolean forceWarden) {
        ModConfig cfg = ReincarnationApple.config();
        ServerChunkCache chunks = level.getChunkSource();
        int halfArea = Math.max(1, cfg.eliteWorldAreaSize / 2);
        int radius = Math.max(8, cfg.eliteSpawnDistanceFromPlayer);

        for (int attempt = 0; attempt < 24; attempt++) {
            ServerPlayer anchor = players.get(random.nextInt(players.size()));
            int x = (int) Math.floor(anchor.getX()) + random.nextInt(radius * 2 + 1) - radius;
            int z = (int) Math.floor(anchor.getZ()) + random.nextInt(radius * 2 + 1) - radius;

            // 必须落在 500×500（可配置）范围内
            if (Math.abs(x) > halfArea || Math.abs(z) > halfArea) {
                continue;
            }
            // 只在已加载的区块里刷，避免强制生成区块造成卡顿
            if (!chunks.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            if (spawnAt(level, x, z, forceWarden, random)) {
                return true;
            }
        }
        return false;
    }

    /** 按正式流程在指定坐标生成一只精英怪（测试/探针也走这里）。 */
    public static boolean spawnAt(ServerLevel level, int x, int z, boolean forceWarden, RandomSource random) {
        ModConfig cfg = ReincarnationApple.config();
        int y = surfaceY(level, x, z);
        if (y < 0) {
            return false;
        }

        boolean warden = forceWarden || random.nextInt(100) < cfg.wardenChancePercent;
        EntityType<? extends Mob> type = warden
                ? EntityType.WARDEN
                : (random.nextBoolean() ? EntityType.ZOMBIE : EntityType.SKELETON);
        Mob mob = type.create(level, EntitySpawnReason.EVENT);
        if (mob == null) {
            return false;
        }
        mob.setPos(x + 0.5D, y, z + 0.5D);
        // 必须调用：坚守者靠这里拿到 DIG_COOLDOWN，否则一出生就会钻进地里消失
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)),
                EntitySpawnReason.EVENT, null);
        decorate(mob, level, cfg, warden);
        if (!level.addFreshEntity(mob)) {
            return false;
        }
        if (warden) {
            ReincarnationApple.LOGGER.info("[转生苹果] 刷出坚守者于 {}, {}, {}", x, y, z);
        }
        return true;
    }

    /** 找到能站住脚的地表高度（要求脚上方 3 格都是空气，够高个子生物站立）。 */
    private static int surfaceY(ServerLevel level, int x, int z) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (top <= level.getMinY() + 1) {
            return -1;
        }
        for (int dy = 0; dy <= 4; dy++) {
            BlockPos feet = BlockPos.containing(x, top + dy, z);
            if (level.getBlockState(feet).isAir()
                    && level.getBlockState(feet.above()).isAir()
                    && level.getBlockState(feet.above(2)).isAir()) {
                return top + dy;
            }
        }
        return -1;
    }

    private static void decorate(Mob mob, ServerLevel level, ModConfig cfg, boolean warden) {
        mob.addTag(ELITE_TAG);
        if (warden) {
            mob.addTag(WARDEN_TAG);
        }
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        mob.setCustomName(Component.literal(warden ? "§4坚守者·转生" : "§c转生眷属"));
        mob.setCustomNameVisible(true);

        if (warden) {
            mob.addEffect(infinite(MobEffects.RESISTANCE, 0));
        } else {
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));

            AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(cfg.eliteHealth);
            }
            mob.setHealth((float) cfg.eliteHealth);

            giveWeapon(mob, level, level.getRandom());

            mob.addEffect(infinite(MobEffects.STRENGTH, 1));    // 力量 II
            mob.addEffect(infinite(MobEffects.RESISTANCE, 1));  // 抗性 II
            mob.addEffect(infinite(MobEffects.SPEED, 1));       // 速度 II
            mob.addEffect(infinite(MobEffects.FIRE_RESISTANCE, 0));
            mob.addEffect(infinite(MobEffects.HEALTH_BOOST, 1)); // 生命提升 II（亡灵不吃生命恢复）
            mob.addEffect(infinite(MobEffects.ABSORPTION, 1));    // 吸收 II
            mob.addEffect(infinite(MobEffects.GLOWING, 0));      // 发光：隔着墙也能看见
        }

        // 让最近的玩家成为目标，别让它站着发呆
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : level.getPlayers(player -> true)) {
            double distance = player.distanceToSqr(mob);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        if (nearest != null) {
            mob.setTarget(nearest);
        }
    }

    /**
     * 给转生眷属发武器：僵尸拿附魔钻石剑 / 斧，骷髅保留弓并给它上随机附魔。
     *
     * <p>附魔走 {@link EnchantmentHelper#enchantItem}，等于用附魔台随机附魔，
     * 同一只怪每局都不一样。</p>
     */
    private static void giveWeapon(Mob mob, ServerLevel level, RandomSource random) {
        if (mob.getType() == EntityType.SKELETON) {
            ItemStack bow = mob.getMainHandItem();
            if (bow.isEmpty() || !bow.is(Items.BOW)) {
                bow = new ItemStack(Items.BOW);
            }
            bow = EnchantmentHelper.enchantItem(random, bow, 25 + random.nextInt(6),
                    level.registryAccess(), Optional.empty());
            mob.setItemSlot(EquipmentSlot.MAINHAND, bow);
            return;
        }
        ItemStack weapon = random.nextBoolean() ? new ItemStack(Items.DIAMOND_SWORD) : new ItemStack(Items.DIAMOND_AXE);
        weapon = EnchantmentHelper.enchantItem(random, weapon, 25 + random.nextInt(6),
                level.registryAccess(), Optional.empty());
        mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
    }

    /** 测试用：对已经生成的生物套用转生眷属的装备/命名/buff（不负责找地面、不入世界）。 */
    public static void decorateForTesting(Mob mob, ServerLevel level, boolean warden) {
        decorate(mob, level, ReincarnationApple.config(), warden);
    }

    private static MobEffectInstance infinite(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amplifier) {
        return new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, amplifier, false, false, true);
    }

    // ---------------------------------------------------------------- 击杀结算

    public static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof Mob mob)) {
            return;
        }
        boolean warden = mob.getTags().contains(WARDEN_TAG);
        if (!warden && !mob.getTags().contains(ELITE_TAG)) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }

        ModConfig cfg = ReincarnationApple.config();
        int score = warden ? cfg.scorePerWardenKill : cfg.scorePerEliteKill;
        String killerName = "§7某人";

        if (source.getEntity() instanceof ServerPlayer killer) {
            killerName = killer.getName().getString();
            if (score > 0) {
                ScoreApiProvider.get().addScore(killer, score);
            }
        }

        String text = cfg.messages.onEliteKilledBroadcast
                .replace("{player}", killerName)
                .replace("{score}", String.valueOf(score));
        server.getPlayerList().broadcastSystemMessage(Component.literal(text), false);
    }
}
