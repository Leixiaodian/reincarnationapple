package com.example.reincarnationapple.api;

import com.example.reincarnationapple.api.impl.ScoreApiImpl;

import java.util.concurrent.atomic.AtomicReference;

/**
 * 积分实现的静态注册表。模组启动时注册自己的实现，其他模组读取。
 */
public final class ScoreApiProvider {

    private static final AtomicReference<ScoreApi> INSTANCE = new AtomicReference<>();

    private ScoreApiProvider() {
    }

    /** 由模组入口调用。 */
    public static void bootstrap() {
        INSTANCE.compareAndSet(null, new ScoreApiImpl());
    }

    /** 其他模组调用此方法取得积分接口。 */
    public static ScoreApi get() {
        ScoreApi api = INSTANCE.get();
        if (api == null) {
            throw new IllegalStateException("ScoreApi 尚未注册：请确认转生苹果模组已加载");
        }
        return api;
    }
}
