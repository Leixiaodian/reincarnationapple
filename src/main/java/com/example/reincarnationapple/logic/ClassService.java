package com.example.reincarnationapple.logic;

import com.example.reincarnationapple.api.PlayerClass;
import com.example.reincarnationapple.api.PlayerClassRegistry;
import com.example.reincarnationapple.api.SelectionResult;
import com.example.reincarnationapple.api.ScoreApiProvider;
import com.example.reincarnationapple.data.ClassData;
import com.example.reincarnationapple.data.ClassState;
import com.example.reincarnationapple.gui.ClassMenu;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 职业选择、持久化与统一调度。 */
public final class ClassService {

    /** 待打开的职业界面：UUID -> 剩余延迟 tick（传送后等一会再开，避免被客户端加载打断）。 */
    private static final Map<UUID, Integer> PENDING_MENU = new HashMap<>();
    private static int apiTickCounter = 0;

    private ClassService() {
    }

    private static MinecraftServer serverOf(ServerPlayer player) {
        return player.level().getServer();
    }

    public static ClassState state(ServerPlayer player) {
        MinecraftServer server = serverOf(player);
        return server == null ? ClassState.EMPTY : ClassData.get(server).get(player.getUUID());
    }

    public static String selectedId(ServerPlayer player) {
        return state(player).selected();
    }

    public static PlayerClass selected(ServerPlayer player) {
        String id = selectedId(player);
        return id.isEmpty() ? null : PlayerClassRegistry.byId(id).orElse(null);
    }

    public static SelectionResult select(ServerPlayer player, String classId) {
        PlayerClass target = PlayerClassRegistry.byId(classId).orElse(null);
        if (target == null) {
            return SelectionResult.UNKNOWN_CLASS;
        }
        MinecraftServer server = serverOf(player);
        if (server == null) {
            return SelectionResult.UNKNOWN_CLASS;
        }
        ClassData data = ClassData.get(server);
        ClassState current = data.get(player.getUUID());

        if (classId.equals(current.selected())) {
            return SelectionResult.ALREADY_SELECTED;
        }

        List<String> owned = new ArrayList<>(current.owned());
        boolean freeUsed = current.freeUsed();
        SelectionResult result;

        if (owned.contains(classId)) {
            result = SelectionResult.SWITCHED_OWNED;
        } else if (!freeUsed && target.freeSelectable()) {
            owned.add(classId);
            freeUsed = true;
            result = SelectionResult.SELECTED_FREE;
        } else {
            int price = Math.max(0, target.price());
            if (price > 0 && !ScoreApiProvider.get().trySpendScore(player, price)) {
                return SelectionResult.INSUFFICIENT_SCORE;
            }
            owned.add(classId);
            result = SelectionResult.SELECTED_PAID;
        }

        PlayerClass previous = current.selected().isEmpty()
                ? null
                : PlayerClassRegistry.byId(current.selected()).orElse(null);
        if (previous != null && !previous.id().equals(classId)) {
            previous.onUnselect(player);
        }

        data.put(player.getUUID(), new ClassState(List.copyOf(owned), classId, freeUsed));
        target.onSelect(player);
        return result;
    }

    /** 登录 / 重生后把当前职业的被动重新挂上。 */
    public static void reapply(ServerPlayer player) {
        PlayerClass cls = selected(player);
        if (cls != null) {
            cls.onSelect(player);
        }
    }

    /** 下一 tick 打开职业选择界面（避免在传送过程中开 GUI）。 */
    public static void scheduleMenu(ServerPlayer player) {
        PENDING_MENU.put(player.getUUID(), 20);
    }

    public static void tick(MinecraftServer server) {
        if (!PENDING_MENU.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> iterator = PENDING_MENU.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Integer> entry = iterator.next();
                int left = entry.getValue() - 1;
                if (left > 0) {
                    entry.setValue(left);
                    continue;
                }
                iterator.remove();
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player != null) {
                    ClassMenu.open(player);
                }
            }
        }

        // 每 20 tick 派发一次第三方职业的 tick 回调
        if (++apiTickCounter < 20) {
            return;
        }
        apiTickCounter = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerClass cls = selected(player);
            if (cls != null) {
                cls.tick(player);
            }
        }
    }
}
