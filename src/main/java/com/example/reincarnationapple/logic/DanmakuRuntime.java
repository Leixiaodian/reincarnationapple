package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.ReincarnationApple;
import com.example.reincarnationapple.config.Messages;
import com.example.reincarnationapple.data.DanmakuData;
import com.example.reincarnationapple.data.DanmakuState;
import com.example.reincarnationapple.logic.classes.DanmakuDashClass;
import com.example.reincarnationapple.world.ModDimensions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 弹幕疾行（ULB 衍生阶段）。
 *
 * <ul>
 *     <li>在转生维度内死亡时触发一次不死图腾，并把血量上限压到一半；</li>
 *     <li>之后被打的前后 3 tick 内打中对方，可以免除这次伤害；</li>
 *     <li>前后 1 tick 内还会额外缴械对方主手。</li>
 * </ul>
 */
public final class DanmakuRuntime {

    private static final Identifier HALF_HEALTH_ID =
            Identifier.fromNamespaceAndPath(ReincarnationApple.MOD_ID, "danmaku_half_health");

    private static final Identifier DOUBLE_DAMAGE_ID =
            Identifier.fromNamespaceAndPath(ReincarnationApple.MOD_ID, "danmaku_double_damage");

    /** A 最近一次打中 B 的 tick：A -> (B -> tick)。 */
    private static final Map<UUID, Map<UUID, Long>> LAST_HIT = new HashMap<>();

    /** 挨打前的血量，用来算真正掉了多少血（护甲减伤之后）。 */
    private static final Map<UUID, Float> PRE_HIT_HEALTH = new HashMap<>();

    /** 已经挨了 B 一下、还在等 A 后手反打的时间窗。 */
    private static final Map<UUID, PendingHit> PENDING = new HashMap<>();

    /** 刚刚触发不死图腾的那一下不要记成「后手可补回」。 */
    private static final Set<UUID> SUPPRESS_PENDING = new HashSet<>();

    /** 受伤后的无敌截止 tick（2 秒）。 */
    private static final Map<UUID, Long> IMMUNE_UNTIL = new HashMap<>();

    private record PendingHit(UUID attacker, long tick, float damage) {
    }

    private DanmakuRuntime() {
    }

    // ------------------------------------------------------------ 状态

    private static DanmakuState state(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        return server == null ? DanmakuState.EMPTY : DanmakuData.get(server).get(player.getUUID());
    }

    private static void save(ServerPlayer player, DanmakuState state) {
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            DanmakuData.get(server).put(player.getUUID(), state);
        }
    }

    public static boolean isActive(ServerPlayer player) {
        return DanmakuDashClass.ID.equals(ClassService.selectedId(player)) && state(player).active();
    }

    /** 每 tick 派发：阶段中维持「无冷却 + 伤害翻倍」，阶段结束就摘掉。 */
    public static void tick(ServerPlayer player) {
        if (isActive(player)) {
            AttackCooldown.disable(player, AttackCooldown.DANMAKU);
            applyDoubleDamage(player);
        } else {
            AttackCooldown.restore(player, AttackCooldown.DANMAKU);
            removeDoubleDamage(player);
        }
    }

    /** 选中 / 登录 / 重生时把半血上限重新挂上；如果人已经不在维度里就把状态收掉。 */
    public static void onSelect(ServerPlayer player) {
        if (!state(player).active()) {
            removeHalfHealth(player);
            AttackCooldown.restore(player, AttackCooldown.DANMAKU);
            removeDoubleDamage(player);
            return;
        }
        if (player.level().dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            applyHalfHealth(player);
            AttackCooldown.disable(player, AttackCooldown.DANMAKU);
            applyDoubleDamage(player);
        } else {
            end(player);
        }
    }

    /** 换掉职业：阶段结束，但「本轮已经用过」保留，防止反复切换刷图腾。 */
    public static void onUnselect(ServerPlayer player) {
        end(player);
    }

    /** 进入转生维度：新的一轮，重置「用过」标记。 */
    public static void onEnterDimension(ServerPlayer player) {
        resetRun(player);
    }

    /** 离开转生维度 / 死亡重生：阶段结束，血量上限恢复。 */
    public static void onLeaveDimension(ServerPlayer player) {
        resetRun(player);
    }

    /** 跨维度之后兜底：只要落点不是转生维度就把半血上限恢复。 */
    public static void onChangeWorld(ServerPlayer player, ServerLevel destination) {
        if (!destination.dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            resetRun(player);
        }
    }

    /** 玩家下线：只清运行时缓存，阶段状态留在存档里。 */
    public static void onLeave(ServerPlayer player) {
        clearRuntime(player.getUUID());
    }

    private static void end(ServerPlayer player) {
        removeHalfHealth(player);
        AttackCooldown.restore(player, AttackCooldown.DANMAKU);
        removeDoubleDamage(player);
        IMMUNE_UNTIL.remove(player.getUUID());
        DanmakuState current = state(player);
        if (current.active()) {
            save(player, new DanmakuState(false, current.used()));
        }
        clearRuntime(player.getUUID());
    }

    private static void resetRun(ServerPlayer player) {
        removeHalfHealth(player);
        AttackCooldown.restore(player, AttackCooldown.DANMAKU);
        removeDoubleDamage(player);
        IMMUNE_UNTIL.remove(player.getUUID());
        save(player, DanmakuState.EMPTY);
        clearRuntime(player.getUUID());
    }

    private static void clearRuntime(UUID playerId) {
        LAST_HIT.remove(playerId);
        PRE_HIT_HEALTH.remove(playerId);
        PENDING.remove(playerId);
        SUPPRESS_PENDING.remove(playerId);
        IMMUNE_UNTIL.remove(playerId);
        for (Map<UUID, Long> inner : LAST_HIT.values()) {
            inner.remove(playerId);
        }
        PENDING.entrySet().removeIf(entry -> entry.getValue().attacker().equals(playerId));
    }

    // ------------------------------------------------------------ 血量上限

    private static void applyHalfHealth(ServerPlayer player) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        maxHealth.addOrUpdateTransientModifier(new AttributeModifier(
                HALF_HEALTH_ID, -0.5D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
    }

    private static void removeHalfHealth(ServerPlayer player) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.removeModifier(HALF_HEALTH_ID);
        }
    }

    // ------------------------------------------------------------ 伤害 / 无敌

    /** 阶段期间伤害 ×2（属性修饰符，摘阶段时一起删掉）。 */
    private static void applyDoubleDamage(ServerPlayer player) {
        AttributeInstance attackDamage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage == null || attackDamage.getModifier(DOUBLE_DAMAGE_ID) != null) {
            return;
        }
        attackDamage.addOrUpdateTransientModifier(new AttributeModifier(
                DOUBLE_DAMAGE_ID, 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void removeDoubleDamage(ServerPlayer player) {
        AttributeInstance attackDamage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage != null && attackDamage.getModifier(DOUBLE_DAMAGE_ID) != null) {
            attackDamage.removeModifier(DOUBLE_DAMAGE_ID);
        }
    }

    /** 每次受伤后 2 秒无敌（时长见 DanmakuDashClass.IMMUNITY_TICKS）。 */
    private static void grantImmunity(ServerPlayer player, long now) {
        IMMUNE_UNTIL.put(player.getUUID(), now + DanmakuDashClass.IMMUNITY_TICKS);
    }

    private static boolean isImmune(ServerPlayer player, long now) {
        Long until = IMMUNE_UNTIL.get(player.getUUID());
        return until != null && now < until;
    }

    // ------------------------------------------------------------ 不死图腾

    /** 死亡结算被拦下来了（只在转生维度内、且本轮还没用过）。 */
    public static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) {
            return true;
        }
        if (!DanmakuDashClass.ID.equals(ClassService.selectedId(player))) {
            return true;
        }
        // /kill、虚空这种保不住的伤害照常致死
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }

        DanmakuState current = state(player);
        if (current.active()) {
            // 阶段中：无法一击被杀死。挨打前血量大于 1 就留 1 点，之后照样能被打死
            Float before = PRE_HIT_HEALTH.get(player.getUUID());
            if (before != null && before > 1.0F) {
                player.setHealth(1.0F);
                grantImmunity(player, CombatTracker.now());
                return false;
            }
            return true;
        }

        // 本轮已经用过一次：之后照常死
        if (current.used()) {
            return true;
        }
        if (!player.level().dimension().equals(ModDimensions.APPLE_DIMENSION)) {
            return true;
        }
        // 手上真有原版图腾就交给原版处理，本职业不背这个锅
        if (holdsTotem(player)) {
            return true;
        }
        trigger(player);
        return false;
    }

    private static boolean holdsTotem(ServerPlayer player) {
        return player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)
                || player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }

    private static void trigger(ServerPlayer player) {
        player.setHealth(1.0F);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        player.level().broadcastEntityEvent(player, (byte) 35);
        applyHalfHealth(player);
        AttackCooldown.disable(player, AttackCooldown.DANMAKU);
        applyDoubleDamage(player);
        grantImmunity(player, CombatTracker.now());
        save(player, new DanmakuState(true, true));
        SUPPRESS_PENDING.add(player.getUUID());
        broadcast(player, Messages.fill(messages().onDanmakuTriggerBroadcast,
                "{player}", player.getName().getString()));
    }

    // ------------------------------------------------------------ 招架

    /** 挨打时先看 A 之前 3 tick 内有没有打到过 B。 */
    public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayer player)) {
            return true;
        }
        if (!isActive(player)) {
            return true;
        }

        // 记下挨打前的血池（含吸收），配合 allowDeath 判断「是不是一击秒杀」
        PRE_HIT_HEALTH.put(player.getUUID(), player.getHealth() + player.getAbsorptionAmount());

        long now = CombatTracker.now();
        if (isImmune(player, now) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }

        Entity attacker = source.getEntity();
        if (!(attacker instanceof ServerPlayer enemy) || enemy == player) {
            return true;
        }

        Long last = lastHit(player.getUUID(), enemy.getUUID());
        if (last != null && now - last <= parryWindow()) {
            clearLastHit(player.getUUID(), enemy.getUUID());
            PENDING.remove(player.getUUID());
            PRE_HIT_HEALTH.remove(player.getUUID());
            boolean disarmed = now - last <= disarmWindow() && disarm(enemy);
            sendActionBar(player, messages().onDanmakuParry);
            if (disarmed) {
                sendActionBar(enemy, messages().onDanmakuDisarm);
            }
            return false;
        }

        return true;
    }

    /** 记录双方的命中时间；如果 A 是后手，在这里把伤害补回去。 */
    public static void afterDamage(LivingEntity entity, DamageSource source,
                                   float baseDamage, float damageTaken, boolean blocked) {
        // 触发不死图腾的那一下不算「后手可补回」
        if (entity instanceof ServerPlayer suppressed && SUPPRESS_PENDING.remove(suppressed.getUUID())) {
            PRE_HIT_HEALTH.remove(suppressed.getUUID());
            return;
        }
        long now = CombatTracker.now();
        if (entity instanceof ServerPlayer victim && isActive(victim) && damageTaken > 0.0F) {
            grantImmunity(victim, now);
        }

        Entity attacker = source.getEntity();
        if (!(attacker instanceof ServerPlayer attackerPlayer)) {
            return;
        }

        // A 打到了 B：记录时间点，顺便结算 A 的后手招架
        if (isActive(attackerPlayer) && entity instanceof ServerPlayer target && target != attackerPlayer) {
            recordLastHit(attackerPlayer.getUUID(), target.getUUID(), now);
            PendingHit pending = PENDING.get(attackerPlayer.getUUID());
            if (pending != null && pending.attacker().equals(target.getUUID())) {
                long delta = now - pending.tick();
                if (delta <= parryWindow()) {
                    PENDING.remove(attackerPlayer.getUUID());
                    heal(attackerPlayer, pending.damage());
                    boolean disarmed = delta <= disarmWindow() && disarm(target);
                    sendActionBar(attackerPlayer, messages().onDanmakuParry);
                    if (disarmed) {
                        sendActionBar(target, messages().onDanmakuDisarm);
                    }
                } else {
                    PENDING.remove(attackerPlayer.getUUID());
                }
            }
        }

        // B 打到了 A：先记着，等 A 在 3 tick 内反打
        if (entity instanceof ServerPlayer victim && victim != attackerPlayer && isActive(victim)) {
            Float before = PRE_HIT_HEALTH.remove(victim.getUUID());
            float after = victim.getHealth() + victim.getAbsorptionAmount();
            float lost = before == null ? damageTaken : Math.max(0.0F, before - after);
            if (lost > 0.0F) {
                PENDING.put(victim.getUUID(), new PendingHit(attackerPlayer.getUUID(), now, lost));
            }
        }
    }

    /** 把这次掉的血补回去：先补真实血量，剩下的补回被吸收掉的那部分。 */
    private static void heal(ServerPlayer player, float amount) {
        if (amount <= 0.0F) {
            return;
        }
        float healthGain = Math.min(amount, Math.max(0.0F, player.getMaxHealth() - player.getHealth()));
        player.setHealth(player.getHealth() + healthGain);
        float rest = amount - healthGain;
        if (rest > 0.0F) {
            player.setAbsorptionAmount(player.getAbsorptionAmount() + rest);
        }
    }

    private static Long lastHit(UUID attacker, UUID target) {
        Map<UUID, Long> inner = LAST_HIT.get(attacker);
        return inner == null ? null : inner.get(target);
    }

    private static void recordLastHit(UUID attacker, UUID target, long tick) {
        LAST_HIT.computeIfAbsent(attacker, key -> new HashMap<>()).put(target, tick);
    }

    private static void clearLastHit(UUID attacker, UUID target) {
        Map<UUID, Long> inner = LAST_HIT.get(attacker);
        if (inner != null) {
            inner.remove(target);
            if (inner.isEmpty()) {
                LAST_HIT.remove(attacker);
            }
        }
    }

    private static boolean disarm(ServerPlayer player) {
        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) {
            return false;
        }
        ItemStack dropped = weapon.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ItemEntity item = new ItemEntity(
                player.level(), player.getX(), player.getY() + 1.0D, player.getZ(), dropped);
        item.setPickUpDelay(40);
        player.level().addFreshEntity(item);
        return true;
    }

    // ------------------------------------------------------------ 杂项

    private static Messages messages() {
        return ReincarnationApple.config().messages;
    }

    private static long parryWindow() {
        return Math.max(0, ReincarnationApple.config().danmakuParryWindowTicks);
    }

    private static long disarmWindow() {
        return Math.max(0, ReincarnationApple.config().danmakuDisarmWindowTicks);
    }

    private static void sendActionBar(ServerPlayer player, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        player.displayClientMessage(Component.literal(text), true);
    }

    private static void broadcast(ServerPlayer source, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        MinecraftServer server = source.level().getServer();
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(Component.literal(text), false);
        }
    }

    /** 供测试：跳过维度与次数判定，直接触发一次不死图腾。 */
    public static void activateForTesting(ServerPlayer player) {
        trigger(player);
        // 真实流程里 trigger 之后紧跟着同一个 hurtServer 的 AFTER_DAMAGE，
        // 这里直接调用没有那一下，要把「别记后手」的标记清掉。
        SUPPRESS_PENDING.remove(player.getUUID());
    }
}
