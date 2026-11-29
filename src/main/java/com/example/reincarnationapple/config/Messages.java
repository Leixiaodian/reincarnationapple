package com.example.reincarnationapple.config;

import java.util.ArrayList;
import java.util.List;

/**
 * 游戏内提示语。全部可以在配置文件里改，改完重启生效。
 *
 * <p>占位符：</p>
 * <ul>
 *     <li>{@code onCombatBlocked} 里的 {@code %s} = 还需等待的秒数</li>
 *     <li>{@code onKillScore} 里的 {@code %s} = 获得的积分</li>
 * </ul>
 *
 * <p>颜色用原版格式符，例如 {@code §d} 是淡紫、{@code §c} 是红、{@code §a} 是绿。</p>
 */
public final class Messages {

    public String onGetApple = "§d♪ 喏，苹果。反正你早就想重来一次了吧。";

    public List<String> onEnterDimension = new ArrayList<>(List.of(
            "§d♪ 咬下去的那一刻，身后的世界就跟你没关系了。",
            "§d♪ 行囊留在那边。这边只认你手上那九个格子。"));

    public String onNotInDimension = "§e♪ 别找了，这儿连苹果味儿都没有。";

    /** 快照里记录的维度已经不存在时的兜底提示。 */
    public String onReturnPointUnavailable = "§e♪ 来时的那个地方不见了，先把你放回主世界。";

    public String onCombatBlocked = "§c♪ 血还没干呢——安静下来再说，还剩 %s 秒。";

    public List<String> onExitSuccess = new ArrayList<>(List.of(
            "§a♪ 重来一次结束了，回去过你的日子吧。",
            "§a♪ 掉在原点的那几样，反正你总会去捡的。"));

    public String onDeathInDimension = "§c♪ 苹果吃完了，人也留在这边了。就这样吧。";

    public String onRespawn = "§a♪ 回来了？东西一样没少，原地给你放着呢。";

    public String onKillScore = "§6♪ 又一个想重来的被送走了。积分 +%s";

    /**
     * 弹幕疾行触发不死图腾时的全服公告。
     * 占位符：{player} = 触发者。
     */
    public String onDanmakuTriggerBroadcast = "§d* {player} 的最后一口气又回来了。§7「弹幕疾行」开始，血量上限减半";

    /** 弹幕疾行招架成功时，发给招架者自己的行动栏提示。 */
    public String onDanmakuParry = "§d* 擦弹";

    /** 弹幕疾行缴械成功时，发给被缴械者的行动栏提示。 */
    public String onDanmakuDisarm = "§c* 弹幕掀飞了你的武器";

    /**
     * ainavol 击杀玩家时的全服公告。
     * 占位符：{killer} = 击杀者，{victim} = 被击杀者。
     */
    public String onAinavolKillBroadcast = "§b* {killer} 空着手，把 {victim} 送回了坟里。§7冢归者不需要武器";

    /**
     * 弹幕疾行击杀玩家时的全服公告。
     * 占位符：{killer} = 击杀者，{victim} = 被击杀者。
     */
    public String onDanmakuKillBroadcast = "§d* {victim} 的决心碎了。§7{killer} 的最后一口气还没用完";

    /**
     * 击杀精英怪/坚守者时的全服广播。
     * 占位符：{player} = 击杀者，{score} = 获得的积分。
     */
    public String onEliteKilledBroadcast = "§c♪ {player} 把一颗咬过的苹果彻底踩碎了。全服积分 +{score}";

    /** 维度没注册成功时的技术提示。 */
    public String onDimensionMissing = "§c[转生苹果] 自定义维度没有注册成功，请检查数据包是否被禁用。";

    /** 把模板里的 {@code {key}} 占位符依次替换掉（成对传入 key, value）。 */
    public static String fill(String template, String... replacements) {
        if (template == null) {
            return "";
        }
        String result = template;
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            result = result.replace(replacements[i], replacements[i + 1]);
        }
        return result;
    }
}
