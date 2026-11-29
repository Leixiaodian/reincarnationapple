package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.ReincarnationApple;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 把攻击冷却压到 0：攻击速度 ×100，每次出手都按满蓄力结算（不用等冷却条）。
 *
 * <p>两个新职业各用各的修饰符 ID，换职业/切状态时只摘自己那个，互不影响。</p>
 */
public final class AttackCooldown {

    public static final Identifier AINAVOL =
            Identifier.fromNamespaceAndPath(ReincarnationApple.MOD_ID, "ainavol_no_attack_cooldown");

    public static final Identifier DANMAKU =
            Identifier.fromNamespaceAndPath(ReincarnationApple.MOD_ID, "danmaku_no_attack_cooldown");

    private AttackCooldown() {
    }

    /** 取消攻击冷却（幂等）。 */
    public static void disable(ServerPlayer player, Identifier id) {
        AttributeInstance attackSpeed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeed == null || attackSpeed.getModifier(id) != null) {
            return;
        }
        attackSpeed.addOrUpdateTransientModifier(new AttributeModifier(
                id, 99.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** 恢复原来的攻击冷却（幂等）。 */
    public static void restore(ServerPlayer player, Identifier id) {
        AttributeInstance attackSpeed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeed != null && attackSpeed.getModifier(id) != null) {
            attackSpeed.removeModifier(id);
        }
    }
}
