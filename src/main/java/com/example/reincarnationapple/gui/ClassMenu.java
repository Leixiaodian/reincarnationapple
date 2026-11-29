package com.example.reincarnationapple.gui;

import com.example.reincarnationapple.api.PlayerClass;
import com.example.reincarnationapple.api.PlayerClassRegistry;
import com.example.reincarnationapple.api.SelectionResult;
import com.example.reincarnationapple.data.ClassState;
import com.example.reincarnationapple.logic.ClassService;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 职业选择界面：借用一个 3 行箱子 GUI，只在服务端构造，
 * 原版客户端看到的就是普通箱子界面。
 */
public final class ClassMenu extends ChestMenu {

    private static final int[] SLOTS = {10, 12, 14, 16, 19, 21, 23, 25};

    private final SimpleContainer icons;
    private final ServerPlayer owner;
    private final Map<Integer, String> slotToClass = new HashMap<>();

    private ClassMenu(int syncId, Inventory inventory, SimpleContainer icons, ServerPlayer owner) {
        super(MenuType.GENERIC_9x3, syncId, inventory, icons, 3);
        this.icons = icons;
        this.owner = owner;
        this.refresh();
    }

    public static void open(ServerPlayer player) {
        SimpleContainer icons = new SimpleContainer(27);
        player.openMenu(new SimpleMenuProvider(
                (syncId, inventory, p) -> new ClassMenu(syncId, inventory, icons, player),
                Component.literal("§5转生职业")));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        String classId = this.slotToClass.get(slotId);
        if (classId != null) {
            SelectionResult result = ClassService.select(this.owner, classId);
            this.owner.sendSystemMessage(Component.literal(describe(result)));
            this.refresh();
        }
        // 其它格子一律吞掉：不允许把界面里的图标拿走
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    private void refresh() {
        this.slotToClass.clear();
        ClassState state = ClassService.state(this.owner);
        List<PlayerClass> classes = PlayerClassRegistry.all();

        for (int i = 0; i < this.icons.getContainerSize(); i++) {
            this.icons.setItem(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < classes.size() && i < SLOTS.length; i++) {
            PlayerClass cls = classes.get(i);
            int slot = SLOTS[i];
            this.slotToClass.put(slot, cls.id());
            this.icons.setItem(slot, buildIcon(cls, state));
        }
        this.broadcastChanges();
    }

    private static ItemStack buildIcon(PlayerClass cls, ClassState state) {
        ItemStack icon = cls.icon().copy();
        boolean owned = state.owned().contains(cls.id());
        boolean selected = cls.id().equals(state.selected());

        icon.set(DataComponents.ITEM_NAME,
                Component.literal((selected ? "§a✔ " : "") + cls.displayName()));

        List<Component> lore = new ArrayList<>();
        for (String line : cls.description()) {
            lore.add(Component.literal("§7" + line));
        }
        lore.add(Component.literal(""));
        if (selected) {
            lore.add(Component.literal("§a当前职业"));
        } else if (owned) {
            lore.add(Component.literal("§e已解锁 · 点击切换"));
        } else if (!state.freeUsed() && cls.freeSelectable()) {
            lore.add(Component.literal("§b点击免费解锁（首次免费）"));
        } else {
            lore.add(Component.literal("§6解锁价格：" + cls.price() + " 积分"));
        }
        icon.set(DataComponents.LORE, new ItemLore(List.copyOf(lore)));
        return icon;
    }

    private static String describe(SelectionResult result) {
        return switch (result) {
            case SELECTED_FREE -> "§a♪ 免费的那一次用掉了，就当是见面礼。";
            case SELECTED_PAID -> "§6♪ 积分扣掉了，从现在起这个职业归你。";
            case SWITCHED_OWNED -> "§e♪ 换回你已经解锁的那个。";
            case ALREADY_SELECTED -> "§7♪ 你现在就是这个。";
            case INSUFFICIENT_SCORE -> "§c♪ 积分不够，先多送走几个吧。";
            case UNKNOWN_CLASS -> "§c♪ 没有这个职业。";
        };
    }
}
