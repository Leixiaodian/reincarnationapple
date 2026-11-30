package com.example.reincarnationapple.gametest;

import com.example.reincarnationapple.world.EliteManager;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;

/** 转生眷属的武器 / buff 验收。 */
public final class EliteGameTests {

    @GameTest
    public void elitesSpawnWithWeaponsAndBuffs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // 僵尸：附魔钻石剑 / 斧 + 全套 buff
        Mob zombie = helper.spawn(EntityType.ZOMBIE, 2, 2, 2);
        EliteManager.decorateForTesting(zombie, level, false);
        helper.assertTrue(!zombie.getMainHandItem().isEmpty(), "转生眷属应该持有武器");
        helper.assertTrue(zombie.getMainHandItem().is(Items.DIAMOND_SWORD)
                || zombie.getMainHandItem().is(Items.DIAMOND_AXE), "僵尸应该拿钻石剑 / 斧");
        helper.assertTrue(zombie.getMainHandItem().isEnchanted(), "武器应该带附魔");
        helper.assertTrue(zombie.hasEffect(MobEffects.STRENGTH), "应该有力量");
        MobEffectInstance speed = zombie.getEffect(MobEffects.SPEED);
        helper.assertTrue(speed != null && speed.getAmplifier() >= 1, "速度至少 II");
        helper.assertTrue(zombie.hasEffect(MobEffects.RESISTANCE), "应该有抗性");
        helper.assertTrue(zombie.hasEffect(MobEffects.FIRE_RESISTANCE), "应该有抗火");
        helper.assertTrue(zombie.hasEffect(MobEffects.HEALTH_BOOST), "应该有生命提升");
        helper.assertTrue(zombie.hasEffect(MobEffects.ABSORPTION), "应该有吸收");
        helper.assertTrue(zombie.hasEffect(MobEffects.GLOWING), "应该有发光");
        helper.assertTrue(zombie.getAttributeValue(Attributes.MAX_HEALTH) > 100.0D,
                "血量应该按 eliteHealth 设置");
        zombie.discard();

        // 骷髅：保留弓并附魔
        Mob skeleton = helper.spawn(EntityType.SKELETON, 4, 2, 2);
        EliteManager.decorateForTesting(skeleton, level, false);
        helper.assertTrue(skeleton.getMainHandItem().is(Items.BOW), "骷髅应该拿弓");
        helper.assertTrue(skeleton.getMainHandItem().isEnchanted(), "弓应该带附魔");
        skeleton.discard();

        helper.succeed();
    }
}
