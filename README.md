# 转生苹果 (Reincarnation Apple)

Minecraft **1.21.11** / Fabric **1.19.4** / Java **21** 的**服务端玩法**模组。

> 名字和口吻取自 ピノキオピー『転生林檎』feat. 初音ミク。非官方、非联动，只是借个名字——游戏内提示语是原创的中文短句，没有抄歌词。

玩家食用「转生苹果」进入一个自定义维度，身上只带走快捷栏；在那个维度里死亡或使用 `/getout` 返回主世界时，背包按快照机制还原，维度内击杀玩家可以获得积分（积分只提供接口，不含具体用途）。

- 客户端**不需要**安装本模组，装不装都能进服。
- 不添加任何渲染、GUI、按键、客户端资源——所有逻辑都在服务端跑。
- 单人游戏里也能直接装来测试（`environment` 是 `*`）。

| 项 | 值 |
| --- | --- |
| 模组 ID | `reincarnationapple` |
| 维度 ID | `reincarnationapple:apple_dimension` |
| 维度数据目录 | `<存档>/dimensions/reincarnationapple/apple_dimension/` |
| 模组环境 | `*`（服务端为主；单人游戏也能加载，方便测试） |

---

## 1. 安装

1. 把 `reincarnationapple-<version>.jar` 放进服务器的 `mods/` 目录。
2. 服务端需要 **Fabric Loader >= 0.19.0** 和 **Fabric API**。
3. 首次启动后会自动生成配置文件 `config/reincarnationapple.json`。
4. 客户端什么都不用装。

> 为什么是 `environment: "*"` 而不是 `"server"`：写成 `server` 时 Fabric 在**单人游戏里会完全跳过这个模组**
> （单人 = 客户端环境），没法本地验证。`*` 对专用服务端行为没有任何影响，
> 只是"如果玩家客户端里也有这个 jar，它也会加载"（本模组没有客户端代码，加载了也只是空转）。

### 1.1 单人游戏里测试

1. 把 jar 放进 `.minecraft/mods/`（同样需要 Fabric Loader + Fabric API）。
2. 进存档后开作弊，`/getapple` 拿苹果。
3. 单人存档的维度数据在 `saves/<存档名>/dimensions/reincarnationapple/apple_dimension/`，
   地图文件夹（如果要导入）放在 `.minecraft/reincarnation_map/`，和 `saves/` 同级。

---

## 2. 配置文件

`config/reincarnationapple.json`（首次启动自动生成；改完重启生效，或用 `/reincarnationapple reload` 热重载）：

```json
{
  "mapFolderName": "reincarnation_map",
  "scorePerKill": 1,
  "scorePerEliteKill": 5,
  "scorePerWardenKill": 10,
  "combatCooldownTicks": 200,
  "invulnerabilityTicks": 100,
  "snapshotEnabled": true,
  "defaultDimensionSeed": "",
  "entryAreaSize": 200,
  "eliteSpawnEnabled": true,
  "eliteMinCount": 1,
  "eliteMaxCount": 10,
  "eliteWorldAreaSize": 500,
  "eliteSpawnCheckIntervalTicks": 400,
  "eliteSpawnChancePercent": 40,
  "eliteSpawnDistanceFromPlayer": 96,
  "eliteHealth": 120.0,
  "wardenChancePercent": 15,
  "ainavolOnlyInDimension": true,
  "danmakuParryWindowTicks": 3,
  "danmakuDisarmWindowTicks": 1,
  "messages": { "...": "见 2.1" }
}
```

| 键 | 默认值 | 说明 |
| --- | --- | --- |
| `mapFolderName` | `reincarnation_map` | 服务器根目录下用于导入地图的文件夹名 |
| `scorePerKill` | `1` | 在自定义维度里击杀**玩家**获得的积分 |
| `scorePerEliteKill` | `5` | 击杀**精英怪**获得的积分 |
| `scorePerWardenKill` | `10` | 击杀**坚守者**获得的积分 |
| `combatCooldownTicks` | `200` | `/getout` 需要的脱战时长（20 tick = 1 秒） |
| `invulnerabilityTicks` | `100` | 维度切换后的无敌时长（100 tick = 5 秒） |
| `snapshotEnabled` | `true` | 是否启用进入维度时的背包快照机制 |
| `entryAreaSize` | `200` | 进入维度时的随机出生范围边长（格），200 = ±100 的方框内随机 |
| `eliteSpawnEnabled` | `true` | 是否刷新精英怪 |
| `eliteMinCount` | `1` | 维度内精英怪最小保有数量 |
| `eliteMaxCount` | `10` | 维度内精英怪最大保有数量 |
| `eliteWorldAreaSize` | `500` | 刷新范围边长（格），500 = ±250 的方框内 |
| `eliteSpawnCheckIntervalTicks` | `400` | 刷新检查间隔（tick），400 = 20 秒 |
| `eliteSpawnChancePercent` | `60` | 已满足最小数量后，每次检查再补一只的概率 |
| `eliteSpawnDistanceFromPlayer` | `96` | 刷新点与随机玩家的最大距离 |
| `eliteHealth` | `120.0` | 精英怪最大生命值 |
| `wardenChancePercent` | `40` | 随机刷怪时命中坚守者的概率，其余为普通精英怪 |
| `wardenMinAlive` | `1` | 保证场上存活的坚守者数量；设为 0 则完全随机 |
| `ainavolOnlyInDimension` | `true` | ainavol 的空手增益 / 加血上限 / 魔法拳是否只在转生维度内生效 |
| `danmakuParryWindowTicks` | `3` | 弹幕疾行的招架窗口：对方攻击前后多少 tick 内打中对方算招架 |
| `danmakuDisarmWindowTicks` | `1` | 弹幕疾行的缴械窗口：招架发生在前后多少 tick 内时额外缴械（会被钳制到不超过招架窗口） |
| `defaultDimensionSeed` | `""` | 见「已知限制」；留空表示跟随主世界种子 |
| `messages` | 见下 | 游戏内全部提示语，可自由改写 |

---

## 3. 「转生苹果」物品

「转生苹果」**不是一个新的物品 ID**，而是**原版苹果 + 组件标记**：

```
minecraft:apple
  ├── minecraft:item_name = "转生苹果"
  └── minecraft:custom_data = { reincarnation_apple: 1b }
```

这样做是因为：自定义物品 ID 需要客户端也装模组才能显示，
而「原版物品 + 组件」对**原版客户端完全可用**——看得到、拿得到、吃得掉。

- 显示名称：**转生苹果**（`item_name` 组件，非斜体）
- 贴图：原版苹果，无需任何客户端资源
- 出现在**创造模式「食物与饮品」标签页**
- **没有配方**，生存模式无法合成
- 和普通苹果不会堆叠在一起（组件不同就是不同的物品堆）

### 3.1 获取方式（只有这两种）

**方式一：指令**

```
/getapple
```

给自己 1 个转生苹果（仅玩家可用，背包满时掉在脚下）。

**方式二：创造模式物品栏**的「食物与饮品」页里直接拿。

管理员也可以手写一条 `/give`：

```
/give <玩家> minecraft:apple[minecraft:item_name={text:"转生苹果"},minecraft:custom_data={reincarnation_apple:1b}]
```

### 3.2 食用判定怎么做的

原版苹果没有专属 Item 类可以覆写，本模组**没有使用 Mixin**（避免正式服里 refmap
和映射带来的不确定性），而是在服务端每 tick 观察一次：

1. 玩家正在使用、且手上的物品是「转生苹果」→ 记下此刻背包里转生苹果的总数；
2. 玩家停止使用 → 再看一次总数；
3. 只有**数量真的减少了 1 个**才判定为「吃完了」，触发进入维度。

中途松手、换物品、丢物品都不会误触发。

## 4. 自定义维度与地图

### 4.1 默认行为（不提供地图）

服务器根目录下没有 `reincarnation_map/`（或该文件夹为空、缺少有效地图数据）时：

- 不复制任何外部地图；
- 维度使用与**主世界完全相同**的地形生成：`minecraft:noise` 生成器 + `minecraft:overworld` 的 noise settings 与 `multi_noise` biome source；
- 种子跟随服务器主世界种子；
- 只保证「地形形状和生物群系一样」，**不会**复制主世界已经建好的建筑。

### 4.2 导入自己的地图（提供 reincarnation_map/）

1. 在**服务器根目录**（和 `server.properties`、`mods/` 同级）准备一个文件夹，默认名 `reincarnation_map/`。
   名字可以在配置里改（`mapFolderName`）。
2. 文件夹结构类似一个 world 存档：

   ```
   reincarnation_map/
   ├── region/           ← 必需（至少要有一份 region 数据）
   ├── entities/         ← 可选
   ├── poi/              ← 可选
   ├── data/             ← 可选
   └── level.dat         ← 可选
   ```

   只要存在 `region/` **或** `level.dat` 之一，就算「有效地图数据」。
3. **启动服务器**。模组在 `SERVER_STARTING`（世界加载之前）把整个文件夹复制到：

   ```
   <存档>/dimensions/reincarnationapple/apple_dimension/
   ```

   `<存档>` 用的是服务端真实存档路径（`MinecraftServer.getWorldPath(ROOT)`），所以：

   | 运行方式 | 地图文件夹放在 | 复制到 |
   | --- | --- | --- |
   | 专用服务端 | `<游戏目录>/reincarnation_map/` | `<游戏目录>/<level-name>/dimensions/...` |
   | 单人游戏 | `<.minecraft>/reincarnation_map/` | `<.minecraft>/saves/<存档名>/dimensions/...` |

   复制时跳过 `session.lock`。

4. **已存在的维度目录不会被覆盖**。如果 `.../apple_dimension/` 已经存在，模组只记一条日志然后跳过，
   避免把服务器运行后产生的改动冲掉。

### 4.3 替换 / 更新地图

维度一旦生成过，目录就存在了，模组不会再去动它。要换地图：

```
1. 停服
2. 删除 <存档名>/dimensions/reincarnationapple/apple_dimension/
3. 用新地图替换 reincarnation_map/ 里的内容
4. 启动服务器  → 重新导入
```

或者不删目录、直接手工替换 `.../apple_dimension/region/` 里的 `.mca` 文件（停服状态下操作）。

### 4.4 维度特性

- 没有传送门，**只能**通过转生苹果进入、`/getout` 离开。
- 床无法使用、也无法设置重生点（维度定义里 `bed_rule` 为 never/explodes），因此玩家死亡后必定回到主世界。

---

### 4.5 精英怪

维度里会维持一批「转生眷属」，偶尔夹杂坚守者。

**刷新规则**

- 只在维度里有玩家时才工作；没玩家时完全不刷，也不会为了刷怪去加载远处区块。
- 刷新点必须落在 `eliteWorldAreaSize` 的方框内（默认 500×500，以 0,0 为中心），
  并且只选**玩家附近已加载的区块**（默认距随机玩家 96 格内）。
- 数量低于 `eliteMinCount` 时优先补齐；
- 如果场上没有坚守者、且精英怪还没到上限，**必定**补一只坚守者（`wardenMinAlive`，设 0 关闭）；
- 之后每次检查（默认 20 秒）按 `eliteSpawnChancePercent`（默认 60%）的概率再补一只，直到 `eliteMaxCount`。
- 精英怪带 `PersistenceRequired`，不会自然消失；实体标签为 `reincarnationapple_elite`，
  坚守者额外带 `reincarnationapple_warden`，**重启后仍然被正确统计**。

**普通精英怪**（僵尸 / 骷髅，占比 `100 - wardenChancePercent`）

| 项目 | 值 |
| --- | --- |
| 名称 | `§c转生眷属` |
| 生命 | `eliteHealth`（默认 120） |
| 护甲 | 全套钻石四件 |
| 效果 | 力量 II、抗性 II、速度 I、抗火，全部永久 |
| 其他 | 不可拾取、锁定最近的玩家 |

**坚守者**（`wardenMinAlive` 保底 1 只 + `wardenChancePercent` 40% 随机追加）

- 名称 `§4坚守者·转生`，额外给抗性 I；
- 本身的血量/攻击保留原版，不削弱；
- 生成时走完整的 `finalizeSpawn`，所以它会正常站在地表，
  **不会**像没初始化那样一落地就钻回地下（那样只剩心跳声和黑暗效果）；
- 落点会挑「脚上方 3 格都是空气」的位置，避免高个子生物卡进方块。

**击杀结算**

- 普通精英怪给 `scorePerEliteKill`（默认 5），坚守者给 `scorePerWardenKill`（默认 10），
  都**高于**击杀玩家的 `scorePerKill`（默认 1）。
- 击杀会触发**全服广播**，文案在 `messages.onEliteKilledBroadcast`，
  支持 `{player}`（击杀者）与 `{score}`（积分）两个占位符。

---

## 5. 进入维度：背包快照

食用转生苹果进入维度时，落地位置在 `entryAreaSize` 的方框内**随机**（默认 200×200，±100 格），
不再固定刷在 (0, 0)，避免每次都从同一点进来被蹲。

背包处理（`snapshotEnabled: true`）：

| 区域 | 处理 |
| --- | --- |
| 快捷栏 9 格 | **保留**，带进维度 |
| 主背包 9~35 槽 | 快照保存 → 清空 |
| 护甲 4 格 | 快照保存 → 清空 |
| 副手 | 快照保存 → 清空 |
| 末影箱 27 格 | 快照保存 → 清空（防止用末影箱绕过携带限制） |

快照按玩家 UUID 存在主世界的 `SavedData` 里
（`world/data/reincarnationapple_player_snapshots.dat`），**重启不丢失**。

重复吃苹果不会覆盖已经存在的快照，返回点始终是最早那次的位置。

---

## 6. 返回主世界：/getout

```
/getout
```

- 只有玩家能用（控制台执行会报 `A player is required…`）。
- 必须在自定义维度里。
- 必须已经**脱战**：最近一次受到伤害或造成伤害之后满 `combatCooldownTicks`（默认 200 tick = 10 秒）。
- 传送回「吃苹果时记录的那个维度和坐标」（x, y, z, 维度）。
  **在主世界吃就回主世界，在下界吃就回下界，在末地吃就回末地**——不会一律送回主世界。
  如果那个维度后来被删掉了，才退回主世界出生点并提示一句。
- 如果目标位置被方块堵住，会向上找到安全落点并在传送后提示。
- `/getout` 本身不消耗物品，只做快照还原。

返回时的处理顺序：

1. 传送到记录点；
2. 维度内新获得的**非快捷栏**物品（主背包 / 护甲 / 副手 / 末影箱）作为掉落物丢在该位置
   （带 1 秒拾取延迟，避免和恢复后的背包物品挤在一起）；
3. 把快照恢复到主背包、护甲、副手、末影箱；
4. 给 5 秒无敌。

---

## 7. 维度内死亡

玩家在自定义维度里死亡时：

- **快捷栏物品必定掉落**在死亡地点。无论 `keepInventory` 是多少：
  - `keepInventory=false`：原版已经掉落，模组不重复处理；
  - `keepInventory=true`：原版不掉落，模组在 `AFTER_DEATH` 里手动掉落并清空。
- 维度内新获得的非快捷栏物品（含末影箱内容）同样掉落在死亡地点。
- 玩家按原版逻辑重生回**主世界**（注意：死亡重生固定回主世界，与 `/getout` 不同——
  这是需求书里写明的行为，不跟着吃苹果时所在的维度走）。
- 重生后把进入维度时的快照恢复到主背包、护甲、副手、末影箱，并给 5 秒无敌。

**主世界、下界、末地的 `keepInventory` 完全不受影响**：模组从不修改任何游戏规则，
只在「玩家死在自定义维度」这一个条件成立时按维度判断处理。

---

## 8. 维度切换无敌

在下列时机给 `invulnerabilityTicks`（默认 100 tick = 5 秒）无敌：

- 吃苹果进入自定义维度后；
- `/getout` 返回主世界后；
- 在自定义维度死亡、重生回主世界后。

无敌期间：

- 免疫一切伤害，包括虚空伤害；
- **不能**免疫 `/kill`（`generic_kill` 伤害类型直接放行）；
- 不影响攻击别人——无敌只作用于自身受伤；
- 用 tick 计数管理，玩家下线即清除。

实现方式是 Fabric 的 `ServerLivingEntityEvents.ALLOW_DAMAGE`，**没有为此写 Mixin**。

---

## 9. 职业系统

每次进入转生维度后约 1 秒，会弹出一个**箱子界面**（原版客户端看到的就是普通箱子，不用装模组）：

- **第一次选免费**；之后每解锁一个新职业要花对应积分，**解锁后永久拥有**，可以随时免费切换；
- 已选中的职业打勾，已解锁未选中的写「点击切换」，没解锁的显示价格；
- 界面里的图标**拿不走**，点击只会触发选择；
- `/class` 可以随时重新打开这个界面。

| 职业 | 图标 | 价格 | 效果 |
| --- | --- | --- | --- |
| 神枪手 | 弩 | 15 | 弩的蓄力时间压到最低（原版「快速装填」五级，1.25 秒 → 0）；自己射出的箭矢和烟花速度 ×3 |
| 刺客 | 铁剑 | 20 | **仅转生维度内生效**：脱战 20 秒后获得永久隐身；**隐身时连盔甲一起收起来**（原版隐身不隐藏盔甲）；主动攻击立刻破隐，且**那一击伤害 ×3**；离开维度时隐身、盔甲、伤害加成一并清除 |
| ainavol | 骨头 | 5,000,000 | **仅转生维度内**、主副手同时为空、且**只穿胸甲**时：抗性提升 III + 力量 III + 生命恢复 II，**血量上限 40**，每一拳都是**魔法伤害**，且**没有攻击冷却** |
| 弹幕疾行 | 烟花火箭 | 5,000,000 | 维度内死亡触发一次不死图腾，血量上限减半；**阶段期间伤害翻倍、没有攻击冷却、受伤后 2 秒无敌、不会被一击打死**；被打前后 3 tick 内打中对方可免伤，前后 1 tick 内额外缴械 |

职业状态存在 `<存档>/data/reincarnationapple_classes.dat`，重启不丢；死亡重生、重新登录会自动重新挂上效果。

> `ainavol` / `弹幕疾行` 价格 5,000,000，**不吃首次免费**：没积分就是选不了，
> 首免名额会留着给别的职业，界面里也直接显示价格而不是「免费解锁」。

> 关于「1 tick 上弩」：原版蓄力时长 = 基础 1.25 秒 + 每级快速装填 -0.25 秒。
> 五级刚好归零，所以实际是 **0 tick（瞬发）**，比 1 tick 还快一点点——
> 这是在不写 Mixin、不动客户端的前提下能做到的最小值。

### 9.1 ainavol 与 弹幕疾行

这两个职业的代码在 `logic/classes/AinavolClass.java`、`logic/classes/DanmakuDashClass.java`，
实际逻辑在 `logic/AinavolRuntime.java`、`logic/DanmakuRuntime.java`。

> 这两个是联动性质的职业，文案故意不用本模组的 `♪` 旁观语气，改用《Undertale》的 `*` 旁白体：
> ainavol 的梗是「αinαvol / 冢归者 / 倒放的 MEGALOVANIA」，弹幕疾行的梗是 ULB 的「最后一口气」、擦弹和决心。
> 默认文案都能在 `messages` 里换回别的语气。

**ainavol（空手魔法拳）**

- 只在**转生维度内**生效：主世界 / 下界 / 末地都是普通空手（20 血、正常物理伤害），不会把 40 血带出维度。
  配置 `ainavolOnlyInDimension` 改成 `false` 可以解除这个限制。
- 还要求**主手和副手同时为空**；拿起任何东西（哪怕是一根木棍）效果立刻消失。
- 护甲也有限制：**只能穿胸甲**，头盔 / 护腿 / 靴子必须空着；戴了其它部位就失去全部加成（胸甲可以穿，空着也行）。
- 增益：抗性提升 III（60% 减伤）+ 力量 III（+9 攻击力）+ 生命恢复 II，
  并给**血量上限 +100%**（默认 20 → 40）。全部是无限时长，用牛奶能洗掉，但下一 tick 会重新挂上；
  收起手/换职业时一起摘掉，当前血量会夹回恢复后的上限。
- 效果期间**没有攻击冷却**：攻击速度属性 ×100，每次出手都按满蓄力结算，不用等冷却条。
- 每一拳的伤害类型会被改写成**魔法伤害**（`minecraft:indirect_magic`）：
  无视护甲、无视盾牌、击杀归属仍然记在拳手身上（积分和死亡消息都对）。
- 实现上没有使用 Mixin：在 `ALLOW_DAMAGE` 里取消原本的 `player_attack`，
  再用带拳手归属的魔法伤害重新结算一次，并补上击退/前冲减速。
  代价是**暴击粒子/音效**这类表现不会跟着出现（伤害本身照常计算，包括暴击 1.5 倍）。

**弹幕疾行（ULB 衍生阶段）**

- 只在**转生维度内**、且本轮还没用过时触发：致死伤害被拦下，回 1 点血 + 原版图腾的三件套
  （生命恢复 II 45 秒 / 吸收 II 5 秒 / 抗火 40 秒），并把**血量上限压到一半**（属性修饰符 -50%）。
- 「仅一次」= **每次进入转生维度后一次**；`/getout`、死亡重生、重新进维度都会重置。
  换职业会提前结束阶段（但本轮仍然算已经用过，不能反复切换刷图腾）。
- 离开转生维度（`/getout`、死亡重生、管理员传送）时自动恢复原本的血量上限。
- 阶段期间**没有攻击冷却**（攻击速度 ×100），按点击频率出招，每次都是满蓄力。
- 阶段期间**伤害 ×2**（攻击力属性 +100%）。
- **每次受伤后 2 秒无敌**（`DanmakuDashClass.IMMUNITY_TICKS = 40`）；`/kill`、虚空这类无视无敌的伤害照常生效。
- **不会被一击打死**：阶段中挨打前血池大于 1 时，致命伤只会把你压到 1 点血（并触发 2 秒无敌）；
  已经只剩 1 点血时仍会被正常打死。
- 招架：对方 B 打你的**前 3 tick 内**你打中过 B → 这一下伤害直接免除；
  B 打你之后 **3 tick 内**你打中 B → 把这次掉的伤害补回来。
  前后 **1 tick** 内还会额外**缴械 B 的主手**（整组掉落在地上，1 秒拾取延迟）。
- 手上拿着原版不死图腾时优先让原版图腾生效，本职业不触发、也不消耗图腾。
- 触发时全服公告；两个职业在转生维度内击杀玩家时都会额外全服广播一句。
- 状态存在 `<存档>/data/reincarnationapple_danmaku.dat`，闪退/重启不会丢半血上限。

> 招架是**双向**判定，但如果 B 那一下直接把你打死了，后手（补回）来不及救你——只有先手能救命。

### 9.2 给其他模组加职业

实现 `com.example.reincarnationapple.api.PlayerClass` 并注册：

```java
PlayerClassRegistry.register(new PlayerClass() {
    public String id() { return "myclass"; }
    public String displayName() { return "§b我的职业"; }
    public List<String> description() { return List.of("一行说明", "两行说明"); }
    public ItemStack icon() { return new ItemStack(Items.BLAZE_ROD); }
    public int price() { return 20; }

    public void onSelect(ServerPlayer player) { /* 选中时挂效果 */ }
    public void onUnselect(ServerPlayer player) { /* 换掉时清效果 */ }
    public void tick(ServerPlayer player) { /* 每 20 tick 一次 */ }
});
```

注册后会自动出现在 GUI 里，不需要改本模组任何代码。完整说明见 DSH 全局 `AGENTS.md`。

想让自己的职业也**不吃首次免费**：覆写 `freeSelectable()` 返回 `false`（默认 `true`），
这样它永远按 `price()` 扣分，也不会消耗玩家的首免名额。

---

## 10. 击杀积分 + 对外接口

在自定义维度中，玩家 A 击杀玩家 B（击杀者也在该维度）时，A 获得 `scorePerKill` 分。

击杀**精英怪/坚守者**同样给分，且数值更高，见 [4.5 精英怪](#45-精英怪)。
积分存在 `world/data/reincarnationapple_scores.dat`，重启不丢失。

### 10.1 接口

```java
package com.example.reincarnationapple.api;

public interface ScoreApi {
    int getScore(ServerPlayer player);
    void addScore(ServerPlayer player, int amount);
    boolean trySpendScore(ServerPlayer player, int amount);
    void setScore(ServerPlayer player, int amount);
}
```

通过静态注册表取得实现：

```java
ScoreApi api = ScoreApiProvider.get();
```

### 10.2 其他模组调用示例

```java
import com.example.reincarnationapple.api.ScoreApi;
import com.example.reincarnationapple.api.ScoreApiProvider;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

public void buySomething(ServerPlayer player) {
    if (!FabricLoader.getInstance().isModLoaded("reincarnationapple")) {
        return; // 没装本模组就跳过
    }
    ScoreApi api = ScoreApiProvider.get();

    int score = api.getScore(player);            // 读取
    if (api.trySpendScore(player, 10)) {         // 够 10 分就扣，不够返回 false 且不改数据
        giveReward(player);
    }
    api.addScore(player, 5);                     // 加分
    api.setScore(player, 0);                     // 直接设置
}
```

积分低于 0 会被钳制到 0；`trySpendScore` 传 0 或负数视为成功且不扣分。

---

### 2.1 自定义提示语

`messages` 里的每一条都能改，不需要重新编译；改完用 `/reincarnationapple reload` 即可生效（不重启也行）。两处支持占位符 `%s`：

- `onCombatBlocked`：还需等待的秒数
- `onKillScore`：获得的积分

`onEliteKilledBroadcast` 用的是另一套占位符（更易读）：`{player}` = 击杀者，`{score}` = 积分。
新增的几个公告用 `{player}` / `{killer}` / `{victim}` 占位符（见附录）。

颜色用原版格式符（`§d` 淡紫、`§c` 红、`§a` 绿、`§e` 黄、`§6` 金）。
`onEnterDimension` 和 `onExitSuccess` 是数组，可以写多行。

留空字符串表示不发送该条提示。

> 模组的名字与语气致敬 ピノキオピー『転生林檎』feat. 初音ミク，但**仓库内不含该曲歌词**。
> 如果你想在自己的服务器上放歌词，那是你在自己环境里的选择；
> 但请注意：把歌词提交到公开仓库属于公开传播，可能招致下架处理，
> 而且你项目的开源许可证覆盖不到第三方内容。公开场合建议只写歌名和链接。

## 11. 已知限制

### 10.1 `defaultDimensionSeed` 目前不生效

原版**所有维度共享同一个世界种子**，纯数据包方式（`data/<ns>/dimension/*.json`）里没有「维度种子」这个字段。
所以：

- 默认行为就是「跟随主世界种子」；
- `defaultDimensionSeed` 这个配置项保留了，但当前版本只记录、不改变实际生成；
- 想要一个和主世界不一样的随机地形，只能通过 `reincarnation_map/` 提供一份现成的地图。

### 10.2 为什么物品是「原版苹果 + 组件」

原版客户端的物品表是**内置**的：服务端新增的物品 ID 下发到没装模组的客户端会变成空槽。
所以「服务端新增物品 ID + 玩家不装客户端」这个组合，物品是显示不出来的。

因此第 3 节的方案是：物品本身用原版 `minecraft:apple`，
用 `item_name` 和 `custom_data` 两个组件把它标记成「转生苹果」。
这样无论客户端装没装，都能正常看到、拿到、吃掉。

副作用（都是可接受的）：

- 它和普通苹果是不同的物品堆，不会互相堆叠；
- 用 `/clear` 或数据包按物品 ID 批量处理时会一起匹配到普通苹果，
  需要区分时请带上 `custom_data` 筛选条件。

---

## 12. 构建

```
C:\Users\admin\.gradle\wrapper\dists\gradle-9.8.0-bin\bkdd5hwc5oz7i154n8clhoww3\gradle-9.8.0\bin\gradle.bat build --offline
```

产物：`build/libs/reincarnationapple-<version>.jar`。
测试服：`... gradle.bat runServer --offline`（运行目录 `run/`）。

### 12.1 服务端游戏测试（GameTest）

`src/gametest/` 下有一套不依赖客户端的 GameTest，覆盖两个新职业：

- ainavol：空手增益的挂上/摘除、魔法伤害是否无视护甲；
- 弹幕疾行：不死图腾触发、半血上限与恢复、「仅一次」、先手招架 + 缴械、后手命中把伤害补回。

```
... gradle.bat runGameTest --offline
```

测试世界是原版 flat preset，**没有数据包维度**，所以「只在转生维度内触发」这一条只测了反例
（主世界死亡不触发），正向触发通过 `DanmakuRuntime.activateForTesting` 直接调用。
日常 `build` 不会自动跑它（`check` 已经解除依赖），产物也不会打进正式 jar。

> 项目目录改过名，如果以后再次改名或改 mod id，记得先删掉 `.gradle/`、`build/`、`run/` 再构建，
> 因为 Loom 的缓存里存了绝对路径。
---

## 附录：游戏内提示语

全部提示带 `♪` 前缀，语气照着『転生林檎』那种"旁观者陈述"的感觉写：口语、短句、带点自嘲，不煽情。

| 触发时机 | 提示语 |
| --- | --- |
| `/getapple` 拿到苹果 | ♪ 喏，苹果。反正你早就想重来一次了吧。 |
| 咬下苹果、进入维度 | ♪ 咬下去的那一刻，身后的世界就跟你没关系了。<br>♪ 行囊留在那边。这边只认你手上那九个格子。 |
| `/getout` 但不在维度里 | ♪ 别找了，这儿连苹果味儿都没有。 |
| `/getout` 还在战斗中 | ♪ 血还没干呢——安静下来再说，还剩 N 秒。 |
| `/getout` 成功返回 | ♪ 重来一次结束了，回去过你的日子吧。<br>♪ 掉在原点的那几样，反正你总会去捡的。 |
| 维度内击杀玩家 | ♪ 又一个想重来的被送走了。积分 +N |
| 在维度内死亡 | ♪ 苹果吃完了，人也留在这边了。就这样吧。 |
| 死亡后重生回主世界 | ♪ 回来了？东西一样没少，原地给你放着呢。 |
| 弹幕疾行触发 | * {player} 的最后一口气又回来了。「弹幕疾行」开始，血量上限减半 |
| 弹幕疾行招架（行动栏） | * 擦弹 |
| 弹幕疾行缴械（行动栏） | * 弹幕掀飞了你的武器 |
| ainavol 在维度内击杀玩家 | * {killer} 空着手，把 {victim} 送回了坟里。冢归者不需要武器 |
| 弹幕疾行在维度内击杀玩家 | * {victim} 的决心碎了。{killer} 的最后一口气还没用完 |

控制台日志（导入地图、回退提示等）保持技术写法，方便管理员排查。
---

## 许可证

MIT，见 [LICENSE.txt](LICENSE.txt)。

模组名字与提示语语气致敬 ピノキオピー『転生林檎』feat. 初音ミク；
仓库内**不包含**该曲歌词，MIT 许可也不覆盖任何第三方作品。