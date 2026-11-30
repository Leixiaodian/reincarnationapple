package com.example.reincarnationapple.gametest;

import com.example.reincarnationapple.logic.ClassRuntime;
import com.example.reincarnationapple.logic.ClassService;
import com.example.reincarnationapple.logic.classes.AssassinClass;
import com.example.reincarnationapple.logic.classes.GunslingerClass;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.phys.Vec3;

/** 本体内置职业的服务端验收（S1 的 Undertale 职业在附属模组 reincarnationapple_s1 里测试）。 */
public final class ClassGameTests {

    @GameTest
    public void gunslingerBoostsArrowsAndFireworks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ClassService.select(player, GunslingerClass.ID);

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
        ClassService.select(player, AssassinClass.ID);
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

    private static void cleanup(GameTestHelper helper, ServerPlayer... players) {
        MinecraftServer server = helper.getLevel().getServer();
        for (ServerPlayer player : players) {
            if (player != null) {
                server.getPlayerList().remove(player);
            }
        }
    }
}
