package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.ReincarnationApple;
import com.example.reincarnationapple.logic.classes.AssassinClass;
import com.example.reincarnationapple.logic.classes.GunslingerClass;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 内置职业的实际效果实现。 */
public final class ClassRuntime {

    private static final String QC_MARK = "reincarnationapple_qc_orig";
    private static final String BOOST_TAG = "reincarnationapple_boosted_arrow";
    private static final Identifier ASSASSIN_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ReincarnationApple.MOD_ID, "assassin_strike");

    private static final Set<UUID> PENDING_MODIFIER_REMOVE = new HashSet<>();

    private ClassRuntime() {
    }

    public static void tickServer(MinecraftServer server) {
        // 破隐一击的属性修饰符只保留一 tick
        if (!PENDING_MODIFIER_REMOVE.isEmpty()) {
            for (UUID id : List.copyOf(PENDING_MODIFIER_REMOVE)) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    AttributeInstance attribute = player.getAttribute(Attributes.ATTACK_DAMAGE);
                    if (attribute != null) {
                        attribute.removeModifier(ASSASSIN_MODIFIER_ID);
                    }
                }
            }
            PENDING_MODIFIER_REMOVE.clear();
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String classId = ClassService.selectedId(player);
            if (AssassinClass.ID.equals(classId)) {
                tickAssassin(player);
            } else {
                clearStealth(player);
            }
            if (GunslingerClass.ID.equals(classId)) {
                restoreChargeIfIdle(player);
            }
        }

        boostArrows(server);
    }

    // ---------------------------------------------------------------- 神枪手

    public static void onUseItem(ServerPlayer player, InteractionHand hand) {
        if (!GunslingerClass.ID.equals(ClassService.selectedId(player))) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof CrossbowItem)) {
            return;
        }
        Holder<Enchantment> quickCharge = quickCharge(player);
        if (quickCharge == null) {
            return;
        }

        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        if (!tag.contains(QC_MARK)) {
            tag.putInt(QC_MARK, EnchantmentHelper.getItemEnchantmentLevel(quickCharge, stack));
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        // 原版快速装填是每级 -0.25 秒，5 级刚好把 1.25 秒压到 0
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(quickCharge, 5));
    }

    private static void restoreChargeIfIdle(ServerPlayer player) {
        if (player.isUsingItem()) {
            return;
        }
        restoreCharge(player, player.getMainHandItem());
        restoreCharge(player, player.getOffhandItem());
    }

    private static void restoreCharge(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(QC_MARK)) {
            return;
        }
        int original = tag.getIntOr(QC_MARK, 0);
        Holder<Enchantment> quickCharge = quickCharge(player);
        if (quickCharge != null) {
            EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(quickCharge, Math.max(0, original)));
        }
        tag.remove(QC_MARK);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static Holder<Enchantment> quickCharge(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return null;
        }
        return server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.QUICK_CHARGE);
    }

    private static void boostArrows(MinecraftServer server) {
        Set<ServerLevel> levels = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (GunslingerClass.ID.equals(ClassService.selectedId(player)) && player.level() instanceof ServerLevel level) {
                levels.add(level);
            }
        }
        for (ServerLevel level : levels) {
            List<? extends AbstractArrow> arrows = level.getEntities(
                    EntityTypeTest.forClass(AbstractArrow.class),
                    arrow -> arrow.tickCount <= 1
                            && !arrow.getTags().contains(BOOST_TAG)
                            && arrow.getOwner() instanceof ServerPlayer shooter
                            && GunslingerClass.ID.equals(ClassService.selectedId(shooter)));
            for (AbstractArrow arrow : arrows) {
                arrow.setDeltaMovement(arrow.getDeltaMovement().scale(2.0D));
                arrow.addTag(BOOST_TAG);
            }
        }
    }

    // ---------------------------------------------------------------- 刺客

    private static void tickAssassin(ServerPlayer player) {
        boolean stealthed = player.hasEffect(MobEffects.INVISIBILITY);
        boolean outOfCombat = CombatTracker.ticksSinceCombat(player) >= AssassinClass.STEALTH_AFTER_TICKS;
        if (outOfCombat && !stealthed) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, true, false, false));
        } else if (!outOfCombat && stealthed) {
            player.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    private static void clearStealth(ServerPlayer player) {
        if (player.hasEffect(MobEffects.INVISIBILITY)) {
            player.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    public static void onAttack(ServerPlayer player, Entity target) {
        if (!AssassinClass.ID.equals(ClassService.selectedId(player))) {
            return;
        }
        if (!player.hasEffect(MobEffects.INVISIBILITY)) {
            return;
        }
        player.removeEffect(MobEffects.INVISIBILITY);
        AttributeInstance attribute = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attribute != null) {
            attribute.addTransientModifier(new AttributeModifier(
                    ASSASSIN_MODIFIER_ID, 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            PENDING_MODIFIER_REMOVE.add(player.getUUID());
        }
    }
}
