package com.example.reincarnationapple.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 一个「职业」。其他模组实现这个接口并注册到 {@link PlayerClassRegistry} 就能加新职业。
 *
 * <p>注册示例（在你的 ModInitializer 里）：</p>
 * <pre>{@code
 * PlayerClassRegistry.register(new PlayerClass() {
 *     public String id() { return "myclass"; }
 *     public String displayName() { return "§b我的职业"; }
 *     public List<String> description() { return List.of("说明一行", "说明两行"); }
 *     public ItemStack icon() { return new ItemStack(Items.BLAZE_ROD); }
 *     public int price() { return 20; }
 *     public void onSelect(ServerPlayer player) { ... }
 *     public void onUnselect(ServerPlayer player) { ... }
 *     public void tick(ServerPlayer player) { ... }
 * });
 * }</pre>
 */
public interface PlayerClass {

    /** 唯一 ID，小写字母/数字/下划线，例如 {@code gunslinger}。 */
    String id();

    /** 显示名，可以带 § 颜色符。 */
    String displayName();

    /** 说明文本，每行一条，会显示在 GUI 的物品 lore 里。 */
    List<String> description();

    /** GUI 里的图标。 */
    ItemStack icon();

    /** 解锁需要的积分（第一次免费选的那个不扣分）。 */
    int price();

    /**
     * 首次免费的那一次能不能选这个职业。
     *
     * <p>返回 {@code false} 时，这个职业永远按 {@link #price()} 扣分，
     * 不会消耗玩家的「首次免费」名额（没积分就是选不了）。</p>
     */
    default boolean freeSelectable() {
        return true;
    }

    /** 被选中时调用。 */
    default void onSelect(ServerPlayer player) {
    }

    /** 被换成别的职业时调用。 */
    default void onUnselect(ServerPlayer player) {
    }

    /** 每 20 tick 调用一次（只在服务端、只对当前选中该职业的玩家）。 */
    default void tick(ServerPlayer player) {
    }
}
