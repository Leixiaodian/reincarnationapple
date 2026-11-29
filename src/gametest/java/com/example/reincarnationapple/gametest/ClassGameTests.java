package com.example.reincarnationapple.gametest;

import com.example.reincarnationapple.ReincarnationApple;
import com.example.reincarnationapple.api.ScoreApiProvider;
import com.example.reincarnationapple.api.SelectionResult;
import com.example.reincarnationapple.logic.AinavolRuntime;
import com.example.reincarnationapple.logic.ClassService;
import com.example.reincarnationapple.logic.ClassRuntime;
import com.example.reincarnationapple.logic.CombatTracker;
import com.example.reincarnationapple.logic.DanmakuRuntime;
import com.example.reincarnationapple.logic.classes.AinavolClass;
import com.example.reincarnationapple.logic.classes.AssassinClass;
import com.example.reincarnationapple.logic.classes.DanmakuDashClass;
import com.example.reincarnationapple.logic.classes.GunslingerClass;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * 两个新职业的服务端验收：空手增益 / 魔法伤害、不死图腾、招架 / 缴械 / 补回。
 *
 * <p>GameTest 的测试世界用的是原版 flat preset，只包含主世界 / 下界 / 末地，
 * 没有数据包维度，所以「转生维度内才会触发」这一条只能测反例（主世界不触发），
 * 正向触发通过 {@link DanmakuRuntime#activateForTesting(ServerPlayer)} 直接调用。</p>
 */
public final class ClassGameTests {

    // ------------------------------------------------------------ ainavol

    @GameTest
    public void ainavolBuffsFollowEmptyHands(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();

        // 5,000,000 的职业不能吃首次免费
        SelectionResult freeAttempt = ClassService.select(player, AinavolClass.ID);
        helper.assertTrue(freeAttempt == SelectionResult.INSUFFICIENT_SCORE,
                "没积分时不应该能免费选 ainavol，实际 " + freeAttempt);
        helper.assertTrue(ClassService.selectedId(player).isEmpty(), "没积分时不应该选中");

        ScoreApiProvider.get().addScore(player, AinavolClass.PRICE);
        SelectionResult paid = ClassService.select(player, AinavolClass.ID);
        helper.assertTrue(paid == SelectionResult.SELECTED_PAID, "有积分时应该扣分解锁，实际 " + paid);
        helper.assertTrue(!ClassService.state(player).freeUsed(), "首免名额不应该被消耗");
        helper.assertTrue(AinavolClass.ID.equals(ClassService.selectedId(player)), "应该选中 ainavol");

        // 测试世界没有转生维度，先把「只在维度内生效」关掉才能验数值
        ReincarnationApple.config().ainavolOnlyInDimension = false;
        AinavolRuntime.tick(player);
        MobEffectInstance resistance = player.getEffect(MobEffects.RESISTANCE);
        helper.assertTrue(resistance != null && resistance.getAmplifier() == 2, "抗性提升应该是 III");
        MobEffectInstance strength = player.getEffect(MobEffects.STRENGTH);
        helper.assertTrue(strength != null && strength.getAmplifier() == 2, "力量应该是 III");
        MobEffectInstance regeneration = player.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regeneration != null && regeneration.getAmplifier() == 1, "生命恢复应该是 II");
        helper.assertTrue(Math.abs(player.getMaxHealth() - 40.0F) < 0.01F,
                "空手时血量上限应该是 40，实际 " + player.getMaxHealth());
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_SPEED) > 40.0D,
                "生效期间应该取消攻击冷却，实际 " + player.getAttributeValue(Attributes.ATTACK_SPEED));

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        AinavolRuntime.tick(player);
        helper.assertTrue(!player.hasEffect(MobEffects.RESISTANCE), "拿起东西后抗性应该消失");
        helper.assertTrue(!player.hasEffect(MobEffects.STRENGTH), "拿起东西后力量应该消失");
        helper.assertTrue(!player.hasEffect(MobEffects.REGENERATION), "拿起东西后生命恢复应该消失");
        helper.assertTrue(Math.abs(player.getMaxHealth() - 20.0F) < 0.01F,
                "拿起东西后血量上限应该恢复，实际 " + player.getMaxHealth());
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_SPEED) < 10.0D,
                "拿起东西后攻击冷却应该恢复，实际 " + player.getAttributeValue(Attributes.ATTACK_SPEED));

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        AinavolRuntime.tick(player);
        helper.assertTrue(player.hasEffect(MobEffects.RESISTANCE), "再次空手应该恢复抗性");
        helper.assertTrue(Math.abs(player.getMaxHealth() - 40.0F) < 0.01F, "再次空手应该恢复 40 血量上限");

        // 只能穿胸甲：戴头盔就失效，只穿胸甲没问题
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        AinavolRuntime.tick(player);
        helper.assertTrue(!player.hasEffect(MobEffects.RESISTANCE), "戴头盔后空手增益应该消失");
        helper.assertTrue(Math.abs(player.getMaxHealth() - 20.0F) < 0.01F, "戴头盔后不应该翻倍血量");

        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        AinavolRuntime.tick(player);
        helper.assertTrue(player.hasEffect(MobEffects.RESISTANCE), "只穿胸甲时应该恢复增益");
        helper.assertTrue(Math.abs(player.getMaxHealth() - 40.0F) < 0.01F, "只穿胸甲时血量上限应该是 40");

        // 恢复默认：主世界空手不应该再有增益，也不应该带出翻倍血量
        ReincarnationApple.config().ainavolOnlyInDimension = true;
        AinavolRuntime.tick(player);
        helper.assertTrue(!player.hasEffect(MobEffects.RESISTANCE), "主世界不应该有空手增益");
        helper.assertTrue(!player.hasEffect(MobEffects.STRENGTH), "主世界不应该有力量");
        helper.assertTrue(Math.abs(player.getMaxHealth() - 20.0F) < 0.01F,
                "主世界不应该翻倍血量，实际 " + player.getMaxHealth());
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_SPEED) < 10.0D,
                "主世界不应该取消攻击冷却，实际 " + player.getAttributeValue(Attributes.ATTACK_SPEED));

        cleanup(helper, player);
        helper.succeed();
    }

    @GameTest
    public void ainavolPunchIsMagicDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        buyClass(player, AinavolClass.ID);
        ReincarnationApple.config().ainavolOnlyInDimension = false;
        AinavolRuntime.tick(player);

        // 用护甲属性模拟一身钻石甲（直接给实体设装备要等一个 tick 才会结算护甲）
        Zombie armored = helper.spawn(EntityType.ZOMBIE, 2, 2, 2);
        armored.getAttribute(Attributes.ARMOR).setBaseValue(8.0D);
        armored.setHealth(armored.getMaxHealth());
        float before = armored.getHealth();
        armored.hurtServer(level, level.damageSources().playerAttack(player), 6.0F);
        float magicLost = before - armored.getHealth();
        helper.assertTrue(magicLost > 5.9F, "魔法伤害应该无视护甲，实际掉血 " + magicLost);

        // 主世界（默认配置）里同样一拳应该变回物理伤害
        ReincarnationApple.config().ainavolOnlyInDimension = true;
        AinavolRuntime.tick(player);
        Zombie armored2 = helper.spawn(EntityType.ZOMBIE, 4, 2, 2);
        armored2.getAttribute(Attributes.ARMOR).setBaseValue(8.0D);
        armored2.setHealth(armored2.getMaxHealth());
        float before2 = armored2.getHealth();
        armored2.hurtServer(level, level.damageSources().playerAttack(player), 6.0F);
        float physicalLost = before2 - armored2.getHealth();
        helper.assertTrue(physicalLost < 5.5F, "主世界里不应该无视护甲，实际掉血 " + physicalLost);

        // 拿起东西以后，即使在转生维度里也是普通物理伤害
        ReincarnationApple.config().ainavolOnlyInDimension = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        AinavolRuntime.tick(player);
        Zombie armored3 = helper.spawn(EntityType.ZOMBIE, 6, 2, 2);
        armored3.getAttribute(Attributes.ARMOR).setBaseValue(8.0D);
        armored3.setHealth(armored3.getMaxHealth());
        float before3 = armored3.getHealth();
        armored3.hurtServer(level, level.damageSources().playerAttack(player), 6.0F);
        float heldLost = before3 - armored3.getHealth();
        helper.assertTrue(heldLost < 5.5F, "拿东西时应该回到普通物理伤害，实际掉血 " + heldLost);
        ReincarnationApple.config().ainavolOnlyInDimension = true;

        cleanup(helper, player);
        helper.succeed();
    }

    // ------------------------------------------------------------ 神枪手 / 刺客

    @GameTest
    public void gunslingerBoostsArrowsAndFireworks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        buyClass(player, GunslingerClass.ID);

        Arrow arrow = helper.spawn(EntityType.ARROW, 2, 2, 2);
        arrow.setOwner(player);
        arrow.setDeltaMovement(new Vec3(0.1D, 0.1D, 0.1D));

        FireworkRocketEntity rocket = helper.spawn(EntityType.FIREWORK_ROCKET, 4, 2, 2);
        rocket.setOwner(player);
        rocket.setDeltaMovement(new Vec3(0.1D, 0.1D, 0.1D));

        ClassRuntime.tickServer(level.getServer());

        helper.assertTrue(Math.abs(arrow.getDeltaMovement().x - 0.3D) < 0.0001D,
                "箭矢速度应该 ×3，实际 " + arrow.getDeltaMovement());
        helper.assertTrue(Math.abs(rocket.getDeltaMovement().x - 0.3D) < 0.0001D,
                "烟花速度应该 ×3，实际 " + rocket.getDeltaMovement());

        arrow.discard();
        rocket.discard();
        cleanup(helper, player);
        helper.succeed();
    }

    @GameTest
    public void assassinBreachHitIsTripleDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        buyClass(player, AssassinClass.ID);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, true, false, false));
        Zombie target = helper.spawn(EntityType.ZOMBIE, 2, 2, 2);

        ClassRuntime.onAttack(player, target);
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) > 2.9D,
                "破隐一击应该 ×3，实际 " + player.getAttributeValue(Attributes.ATTACK_DAMAGE));

        ClassRuntime.tickServer(level.getServer());
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) < 1.1D,
                "破隐加成只应该保留一 tick，实际 " + player.getAttributeValue(Attributes.ATTACK_DAMAGE));

        target.discard();
        cleanup(helper, player);
        helper.succeed();
    }

    // ------------------------------------------------------------ 弹幕疾行

    @GameTest
    public void danmakuSavesFromDeathOncePerRun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        buyClass(player, DanmakuDashClass.ID);

        // 主世界死亡不受保护
        helper.assertTrue(DanmakuRuntime.allowDeath(player, level.damageSources().generic(), 100.0F),
                "主世界死亡不应该触发弹幕疾行");

        // 触发一次（真实流程里是转生维度内的 ALLOW_DEATH 调用）
        DanmakuRuntime.activateForTesting(player);
        helper.assertTrue(Math.abs(player.getMaxHealth() - 10.0F) < 0.01F,
                "触发后血量上限应该减半，实际 " + player.getMaxHealth());
        helper.assertTrue(player.getHealth() <= 1.01F, "触发后应该只剩 1 点血");
        helper.assertTrue(DanmakuRuntime.isActive(player), "应该进入弹幕疾行阶段");
        helper.assertTrue(player.hasEffect(MobEffects.ABSORPTION), "应该获得图腾的吸收效果");
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_SPEED) > 40.0D,
                "阶段期间应该取消攻击冷却，实际 " + player.getAttributeValue(Attributes.ATTACK_SPEED));
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) > 1.9D,
                "阶段期间伤害应该翻倍，实际 " + player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        helper.assertTrue(!DanmakuRuntime.allowDamage(player, level.damageSources().generic(), 5.0F),
                "受伤后 2 秒内应该无敌");
        helper.assertTrue(DanmakuRuntime.allowDamage(player, level.damageSources().genericKill(), 5.0F),
                "/kill 这类伤害不应该被无敌挡下");

        // 阶段中：不会被一击打死
        helper.assertTrue(!DanmakuRuntime.allowDeath(player, level.damageSources().generic(), 100.0F),
                "阶段中不应该被一击打死");

        // 主动结束阶段（本轮已用过图腾）：再死就不保护了
        DanmakuRuntime.onUnselect(player);
        helper.assertTrue(DanmakuRuntime.allowDeath(player, level.damageSources().generic(), 100.0F),
                "本轮已经用过图腾，阶段结束后应该正常死亡");

        DanmakuRuntime.onLeaveDimension(player);
        helper.assertTrue(Math.abs(player.getMaxHealth() - 20.0F) < 0.01F,
                "离开维度应该恢复血量上限，实际 " + player.getMaxHealth());
        helper.assertTrue(!DanmakuRuntime.isActive(player), "离开维度后不该还在阶段里");
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_SPEED) < 10.0D,
                "离开维度后攻击冷却应该恢复，实际 " + player.getAttributeValue(Attributes.ATTACK_SPEED));
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) < 1.1D,
                "离开维度后伤害加成应该恢复，实际 " + player.getAttributeValue(Attributes.ATTACK_DAMAGE));

        cleanup(helper, player);
        helper.succeed();
    }

    @GameTest(maxTicks = 120)
    public void danmakuCannotBeOneShot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        buyClass(player, DanmakuDashClass.ID);
        DanmakuRuntime.activateForTesting(player);
        makeVulnerable(player);
        player.setHealth(10.0F);

        // 等 2 秒无敌过去，再吃一发本该必死的伤害
        helper.runAfterDelay(45, () -> {
            player.hurtServer(level, level.damageSources().generic(), 100.0F);
            helper.assertTrue(!player.isDeadOrDying(), "阶段中不应该被一击打死");
            helper.assertTrue(player.getHealth() <= 1.01F, "应该被压在 1 点血，实际 " + player.getHealth());
            cleanup(helper, player);
            helper.succeed();
        });
    }

    @GameTest
    public void danmakuParriesBeforeAttackAndDisarms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer defender = helper.makeMockServerPlayerInLevel();
        ServerPlayer attacker = helper.makeMockServerPlayerInLevel();
        buyClass(defender, DanmakuDashClass.ID);
        DanmakuRuntime.activateForTesting(defender);
        expireDanmakuImmunity();
        enablePvp(helper);
        makeVulnerable(defender, attacker);

        defender.removeEffect(MobEffects.REGENERATION);
        defender.removeEffect(MobEffects.ABSORPTION);
        defender.setHealth(8.0F);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));

        // 先手：防御方在 3 tick 内先命中攻击方，紧接着挨打 -> 免伤 + 缴械
        attacker.hurtServer(level, level.damageSources().playerAttack(defender), 3.0F);
        boolean prevented = !defender.hurtServer(level, level.damageSources().playerAttack(attacker), 5.0F);
        helper.assertTrue(prevented, "3 tick 内先手命中应该免伤");
        helper.assertTrue(Math.abs(defender.getHealth() - 8.0F) < 0.01F,
                "招架应该完全免伤，实际血量 " + defender.getHealth());
        helper.assertTrue(attacker.getMainHandItem().isEmpty(), "1 tick 内招架应该缴械");

        cleanup(helper, defender, attacker);
        helper.succeed();
    }

    @GameTest
    public void danmakuRefundsDamageAfterAttack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer defender = helper.makeMockServerPlayerInLevel();
        ServerPlayer attacker = helper.makeMockServerPlayerInLevel();
        buyClass(defender, DanmakuDashClass.ID);
        DanmakuRuntime.activateForTesting(defender);
        expireDanmakuImmunity();
        enablePvp(helper);
        makeVulnerable(defender, attacker);

        defender.removeEffect(MobEffects.REGENERATION);
        defender.removeEffect(MobEffects.ABSORPTION);
        defender.setHealth(10.0F);

        boolean hit = defender.hurtServer(level, level.damageSources().playerAttack(attacker), 3.0F);
        helper.assertTrue(hit, "hurtServer 应该命中");
        helper.assertTrue(defender.getHealth() < 10.0F, "先挨一下应该掉血，实际 " + defender.getHealth());

        attacker.hurtServer(level, level.damageSources().playerAttack(defender), 1.0F);
        helper.assertTrue(Math.abs(defender.getHealth() - 10.0F) < 0.01F,
                "后手命中应该把伤害补回，实际血量 " + defender.getHealth());

        cleanup(helper, defender, attacker);
        helper.succeed();
    }

    // ------------------------------------------------------------ 工具

    /**
     * GameTest 的假玩家默认是创造模式（{@code GameTestHelper$2#gameMode()} 写死 CREATIVE），
     * 受伤前要切回生存并清掉 invulnerable，否则玩家互殴的伤害会被原版直接吞掉。
     */
    private static void makeVulnerable(ServerPlayer... players) {
        for (ServerPlayer player : players) {
            player.setGameMode(GameType.SURVIVAL);
            player.getAbilities().invulnerable = false;
            // 假玩家的连接没发过「客户端加载完成」包，ServerPlayer#isInvulnerableTo 会一直返回 true
            if (player.connection != null && !player.connection.hasClientLoaded()) {
                player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            }
        }
    }

    /** GameTest 世界里 PvP 默认是关的（1.21.11 起是游戏规则），玩家互殴要先打开。 */
    private static void enablePvp(GameTestHelper helper) {
        helper.getLevel().getGameRules().set(GameRules.PVP, true, helper.getLevel().getServer());
        helper.assertTrue(helper.getLevel().isPvpAllowed(), "PvP 应该已经打开");
    }

    /** 触发时给了 2 秒无敌；推进 tick 计数让它过期（测试都跑在同一个服务器 tick 里）。 */
    private static void expireDanmakuImmunity() {
        for (int i = 0; i <= DanmakuDashClass.IMMUNITY_TICKS; i++) {
            CombatTracker.tickServer();
        }
    }

    /** 5,000,000 的职业不吃首免：先给够积分再按付费解锁。 */
    private static void buyClass(ServerPlayer player, String classId) {
        ScoreApiProvider.get().addScore(player, 5_000_000);
        ClassService.select(player, classId);
    }

    private static void cleanup(GameTestHelper helper, ServerPlayer... players) {
        MinecraftServer server = helper.getLevel().getServer();
        for (ServerPlayer player : players) {
            if (player != null) {
                server.getPlayerList().remove(player);
            }
        }
    }
}
