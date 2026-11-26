package com.example.reincarnationapple.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 职业注册表。其他模组在初始化阶段调用 {@link #register(PlayerClass)}。
 */
public final class PlayerClassRegistry {

    private static final Map<String, PlayerClass> CLASSES = new LinkedHashMap<>();

    private PlayerClassRegistry() {
    }

    public static void register(PlayerClass playerClass) {
        if (playerClass == null || playerClass.id() == null || playerClass.id().isBlank()) {
            throw new IllegalArgumentException("职业必须有非空 id");
        }
        CLASSES.put(playerClass.id(), playerClass);
    }

    public static Optional<PlayerClass> byId(String id) {
        return Optional.ofNullable(CLASSES.get(id));
    }

    public static boolean isRegistered(String id) {
        return CLASSES.containsKey(id);
    }

    /** 按注册顺序返回全部职业（GUI 用这个顺序）。 */
    public static List<PlayerClass> all() {
        return new ArrayList<>(CLASSES.values());
    }
}
