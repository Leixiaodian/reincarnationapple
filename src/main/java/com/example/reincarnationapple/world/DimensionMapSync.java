package com.example.reincarnationapple.world;

import com.example.reincarnationapple.ReincarnationApple;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

/**
 * 服务器启动时把「游戏根目录」下的地图文件夹导入自定义维度目录。
 *
 * <p>优先级：</p>
 * <ol>
 *     <li>根目录存在 {@code reincarnation_map/} 且含 {@code region/} 或 {@code level.dat}：
 *         复制到 {@code <存档>/dimensions/reincarnationapple/apple_dimension/}；
 *         目标已存在则跳过，绝不覆盖。</li>
 *     <li>否则不复制，维度使用数据包里定义的“主世界地形”生成器。</li>
 * </ol>
 *
 * <p>在 {@code SERVER_STARTING} 里执行：这个事件在 {@code initServer()} 之前触发，
 * 此时存档目录已经确定、世界还没创建，拷贝进去的 region 会被正常读取。
 * 存档根目录取自 {@code server.getWorldPath(LevelResource.ROOT)}，
 * 所以专用服务端（{@code <游戏目录>/<level-name>}）和单人存档（{@code <游戏目录>/saves/<存档名>}）
 * 都能正确定位。</p>
 */
public final class DimensionMapSync {

    private static boolean done = false;

    private DimensionMapSync() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(DimensionMapSync::syncOnServerStart);
    }

    private static void syncOnServerStart(MinecraftServer server) {
        if (done) {
            return;
        }
        done = true;

        Path gameDir = FabricLoader.getInstance().getGameDir();
        Path source = gameDir.resolve(ReincarnationApple.config().mapFolderName);

        if (!Files.isDirectory(source)) {
            ReincarnationApple.LOGGER.info("[转生苹果] 未找到地图文件夹 {}，维度将使用主世界地形（默认回退）", source);
            return;
        }
        boolean hasRegion = Files.isDirectory(source.resolve("region"));
        boolean hasLevelDat = Files.exists(source.resolve("level.dat"));
        if (!hasRegion && !hasLevelDat) {
            ReincarnationApple.LOGGER.warn("[转生苹果] 地图文件夹 {} 里既没有 region/ 也没有 level.dat，已忽略（默认回退）", source);
            return;
        }

        Path saveRoot;
        try {
            saveRoot = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        } catch (Exception e) {
            ReincarnationApple.LOGGER.error("[转生苹果] 无法获取存档目录，跳过地图导入", e);
            return;
        }
        Path target = saveRoot
                .resolve("dimensions")
                .resolve(ReincarnationApple.MOD_ID)
                .resolve("apple_dimension");

        if (Files.exists(target)) {
            ReincarnationApple.LOGGER.info("[转生苹果] 维度目录已存在，跳过导入：{}（要重新导入请先删除该目录）", target);
            return;
        }

        try {
            copyRecursively(source, target);
            ReincarnationApple.LOGGER.info("[转生苹果] 已导入地图：{} -> {}", source, target);
        } catch (IOException e) {
            ReincarnationApple.LOGGER.error("[转生苹果] 导入地图失败，维度将使用主世界地形（默认回退）", e);
        }
    }

    private static void copyRecursively(Path source, Path target) throws IOException {
        try (Stream<Path> stream = Files.walk(source)) {
            for (Path path : (Iterable<Path>) stream::iterator) {
                Path relative = source.relativize(path);
                if (relative.toString().isEmpty()) {
                    continue;
                }
                if (relative.getFileName().toString().equals("session.lock")) {
                    continue;
                }
                Path destination = target.resolve(relative.toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.createDirectories(destination.getParent());
                    Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
