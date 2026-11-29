package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.ReincarnationApple;
import com.example.reincarnationapple.logic.classes.AinavolClass;
import com.example.reincarnationapple.world.ModDimensions;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * ainavol：主副手同时为空、且只穿胸甲时，挂上抗性提升 III / 力量 III / 生命恢复 II，
 * 血量上限 +100%（20 → 40），并把这一拳原本的「玩家攻击」伤害换成魔法伤害（无视护甲与盾牌）。
 */
public final class AinavolRuntime {

    private static final Identifier BONUS_HEALTH_ID =
            Identifier.fromNamespaceAndPath(ReincarnationApple.MOD_ID, "ainavol_bonus_health");

    /** 当前由本模组挂上了空手增益的玩家，换职业/收手时要按这个摘干净。 */
    private static final Set<UUID> BUFFED = new HashSet<>();

    private AinavolRuntime() {
    }

    public static boolean hasEmptyHands(ServerPlayer player) {
        return player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
    }

    /** 默认只有转生维度内才生效；配置里可以关掉这个限制。 */
    private static boolean activeHere(ServerPlayer player) {
        return !ReincarnationApple.config().ainavolOnlyInDimension
                || player.level().dimension().equals(ModDimensions.APPLE_DIMENSION);
    }

    /** 只能穿胸甲：头盔 / 护腿 / 靴子必须空着。 */
    public static boolean hasAllowedArmor(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                && player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                && player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
    }

    /** 空手 + 只穿胸甲 + 在允许的维度里，三个条件同时满足才算生效。 */
    public static boolean isKitActive(ServerPlayer player) {
        return hasEmptyHands(player) && hasAllowedArmor(player) && activeHere(player);
    }

    /** 每 tick 调用：条件满足就挂增益，否则摘掉。 */
    public static void tick(ServerPlayer player) {
        if (!isKitActive(player)) {
            clear(player);
            return;
        }
        apply(player, MobEffects.RESISTANCE, 2);   // 抗性提升 III
        apply(player, MobEffects.STRENGTH, 2);     // 力量 III
        apply(player, MobEffects.REGENERATION, 1); // 生命恢复 II
        applyBonusHealth(player);
        AttackCooldown.disable(player, AttackCooldown.AINAVOL);
        BUFFED.add(player.getUUID());
    }

    /** 血量上限 +100%（20 → 40；摘增益时一起删掉并把当前血量夹回上限）。 */
    private static void applyBonusHealth(ServerPlayer player) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null || maxHealth.getModifier(BONUS_HEALTH_ID) != null) {
            return;
        }
        maxHealth.addOrUpdateTransientModifier(new AttributeModifier(
                BONUS_HEALTH_ID, 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void apply(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.isInfiniteDuration() && current.getAmplifier() >= amplifier) {
            return;
        }
        player.addEffect(new MobEffectInstance(
                effect, MobEffectInstance.INFINITE_DURATION, amplifier, true, false, true));
    }

    /** 摘掉本模组挂上的空手增益（不动玩家自己喝的有限时长的药水）。 */
    public static void clear(ServerPlayer player) {
        if (!BUFFED.remove(player.getUUID())) {
            return;
        }
        AttackCooldown.restore(player, AttackCooldown.AINAVOL);
        removeInfinite(player, MobEffects.RESISTANCE);
        removeInfinite(player, MobEffects.STRENGTH);
        removeInfinite(player, MobEffects.REGENERATION);
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.removeModifier(BONUS_HEALTH_ID);
            player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
        }
    }

    private static void removeInfinite(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.isInfiniteDuration()) {
            player.removeEffect(effect);
        }
    }

    /**
     * 把 ainavol 空手打出的一拳换成魔法伤害。
     *
     * <p>没有 Mixin，只能在这一拳即将结算时取消原伤害，再用带击杀归属的
     * {@code indirect_magic} 伤害重新打一次；击退按原版空手攻击补上。</p>
     *
     * @return false 表示原伤害已被取消（改由魔法伤害结算）
     */
    public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.IS_PLAYER_ATTACK)) {
            return true;
        }
        Entity attacker = source.getEntity();
        if (!(attacker instanceof ServerPlayer puncher) || puncher == victim) {
            return true;
        }
        if (!AinavolClass.ID.equals(ClassService.selectedId(puncher))) {
            return true;
        }
        if (!isKitActive(puncher)) {
            return true;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return true;
        }

        // indirect_magic：伤害类型是魔法（无视护甲/盾牌），且击杀归属记在拳手身上
        DamageSource magic = level.damageSources().indirectMagic(puncher, puncher);
        boolean hit = victim.hurtServer(level, magic, amount);
        if (hit) {
            // 原版 player_attack 的结算被取消了，补上击退/前冲减速
            double strength = 0.4D + (puncher.isSprinting() ? 0.5D : 0.0D);
            double radians = Math.toRadians(puncher.getYRot());
            victim.knockback(strength, Math.sin(radians), -Math.cos(radians));
            puncher.setDeltaMovement(puncher.getDeltaMovement().multiply(0.6D, 1.0D, 0.6D));
            puncher.setSprinting(false);
        }
        return false;
    }
}
