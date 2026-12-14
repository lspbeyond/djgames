# 掼蛋 AI 的 JVM 模拟记录

本文记录策略迭代的可复现实验。模拟使用 Kotlin/JVM 单元测试，不启动 Android 应用。有限样本的胜率用于比较策略版本，不作为绝对水平认证。

## 当前策略与实现

- 真人提示和机器人共用 `GuanDanGameEngine` 的合法牌型与策略评分。
- Android ViewModel 以无参数方式创建 `GuanDanGameEngine()`，运行时使用 `GuanDanPolicyDefaults` 集中的生产参数；JVM 对照可以按队伍覆盖参数，不改变 Android 默认配置。
- 固化参数为：剩余手数权重 100、炸弹保留比例 3.0、炸弹接一手奖励 110、逢人配替牌消耗 18（牌面单张不计替牌）、控制牌代价比例 1.0、搭档牌型领出奖励 9、下一家威胁权重 3、未知手牌抽样 48、末家接管惩罚 35、近出拦截低／高点数惩罚 70／12。
- 策略通过有界组合搜索估算剩余手数，并根据公开牌、过牌记录、搭档行为和未知牌池采样来衡量风险，不读取他人暗手。
- 下一家威胁概率惩罚默认权重为 3。参数结果见下文，仍是实验选择。
- 炸弹保留代价按 JVM 成对模拟结果从原比例 1.0 提高到 3.0。人手提示和三家机器人共用该策略。
- 利用敌方领出后的公开过牌记录修正未知手牌样本的实验功能默认关闭，尚未测出稳定收益。
- 威胁权重、抽样深度、过牌软证据和控制牌权重的早期实验是在炸弹保留比例 1.0 下完成。其参数结论需在当前 3.0 策略版本上复验后再调整。
- 手数搜索会在每个候选剩牌状态重新检查逢人配组合的限制。当前特别覆盖手牌从 11 张变为 10 张后，逢人配炸弹可用性的变化。
- 进贡还牌的分组估值同样按搜索子状态动态校验逢人配规则，避免整手过滤后漏掉拆到 10 张以内才可用的组合。
- 每轮评分前，已知的候选剩牌状态会按固定顺序预估，确保共享 6,000 状态搜索预算不会让最先询问的候选独占精确搜索。
- 启用动态逢人配规则的搜索状态上限为 6,000，超出后使用确定性贪心估算。该上限维持每步决策的计算边界，可能影响复杂手牌下的估值精度。
- 候选查询顺序回归测试对 512 个固定随机起手分别按正序和逆序估算所有合法领出后的剩牌，所有估值一致。复杂牌局会用满 6,000 个状态，单次最多记录 23 次贪心回退。预算耗尽后估值仍为有界近似值，状态按固定顺序分配。
- 新增独立子集穷举 oracle，对 60 手牌样本（每手 6–10 张）逐个枚举可打组合，并按每个剩余子手牌重新校验逢人配合法性。生产手数估值与 oracle 在全部 60 例中一致，覆盖 10 张逢人配炸弹门槛。
- 未知牌池抽样使用部分 Fisher-Yates 无放回抽取，只随机交换每个样本所需的牌张，不再为每个样本完整洗牌未抽到的牌。抽样数仍为 48。
- 提示区的牌型倾向只由重复行为形成。主动领出才计入正向迹象，并降低临近走完时的权重；跟牌不直接证明偏好。队友领出后的过牌不计负向迹象。对手领出时，按过牌当时的公开未知牌池抽样，估计是否可能以同牌型压牌，且至少需要多次有效机会。最终由同一净证据分类为偏好、常放过或证据不足，避免同一牌型同时落入两栏。推断仅是公开信息下的近似迹象，不读取机器人暗手，也不代表真实心理偏好。

### 炸弹保留比例 3.0 下的参数复验

更改炸弹保留默认值后，重跑了几项旧参数实验。威胁权重扫描在 80 个种子上比较候选 0、3、6、9、12 与权重 20，分别为 94:66、93:67、91:69、100:60、94:66。权重 9 在筛选集领先，但对 128 个全新种子直接比较 9 与 3 时，9 以 116:140 落后；按座位交换配对，9 全胜 9 组、3 全胜 21 组、98 组各赢一局。权重 3 对 6 的另一个 160 种子复验为 165:155，差距小。保持默认 3，不采用权重 9 的初筛优势。

在同一新默认值下，临近出完时的拦截惩罚 50/10、70/12、150/40 各为 64:64，与当前 70/12 打平。末家接管惩罚 70 和 120 分别为 63:65、59:69，低于当前 35。以上说明这些早期参数不应在新基准下直接复用，仍需逐项复验。

### 按样本概率估算对手能否一手走完

当前固定拦截规则只按对手剩牌数是否等于候选牌张数增加惩罚。本次增加实验分支，对每个 1–3 张的未出完对手抽样其未知手牌，估计其能否用整手牌压过候选牌并走完，再按该概率缩放现有拦截惩罚。对照在 64 个种子上的结果为概率版 66:62，动作轨迹仅 4/64 组变化；128 个独立留出种子上概率版 125:131，轨迹变化 15/128 组。合并后概率版 191:193，没有显示提升，因此保留实验代码但 Android 默认继续使用固定惩罚。

### 手数优先级复验

炸弹保留比例提高后，重新扫描剩余手数单位权重 75、100、125、150。64 个固定种子换位后，75 为 65:63，100 为 64:64，125 为 64:64，150 为 60:68。75 在筛选集略占优，但在 128 个新种子留出集以 100:156 落后 100；配对全胜为 4 组对 32 组，109/128 组轨迹不同。保留手数权重 100，不采用较低值。

### 炸弹出手后剩一手的奖励

当出炸弹后剩余牌可估为一手，策略当前减 110 分鼓励拆用控制牌抢节奏。初筛比较奖励 0、55、110、165，64 个种子各换位两局，结果分别为 67:61、66:62、64:64、64:64；0 分仅改变 7/64 组逐手轨迹。独立 128 种子留出集，0 分以 124:132 落后 110，配对全胜为 0 组对 4 组，轨迹变化 14/128 组。筛选集的小幅优势未复现，保留默认 110。

### 逢人配保留代价跨级牌复验

比较逢人配单张消耗代价 9 与当前 18。低级牌初筛中不同代价的差异很小。随后以 256 个种子均匀分层比较级牌 2、6、10、A，每档 64 个种子，双方交换策略各跑一局。9 分合计 254/512，18 分为 258/512；四档候选方胜局分别为 63/128、64/128、63/128、64/128。结果接近持平，保留 18 分。

### 红桃级牌单张的替代牌成本

策略评分曾把所有红桃级牌都计作消耗一张逢人配，即便它以单张牌面点数打出。规则允许红桃级牌作为单张按本身点数出牌，所以现已排除这类单张的替代牌消耗成本，仅对组合中作为替代使用的红桃级牌计 18 分。用级牌 2、6、10、A 各 64 个固定种子比较修正前后并交换双方，共 512 局，修正版 127 胜、旧评分 129 胜，各档修正版胜局为 32/64、32/64、31/64、32/64。修正是对计分语义的纠错，未观察到胜率提升。

### 领出时跟随搭档历史牌型的奖励

当前在领出阶段，如果搭档手牌剩余 1–10 张，且候选牌型与搭档此前打过的牌型相同，奖励 9 分。初筛对比奖励 0、4、9、14、20，结果分别为 62:66、63:65、64:64、65:63、65:63。奖励 20 在独立 128 个种子留出集为 130:126，轨迹变化 19/128 组。合并筛选与留出结果为 195:189，差距较小，没有足够证据证明提高奖励稳定获益，Android 保留 9 分。

### 领牌后隔着搭档的对手风险

试验分支在己方领牌且搭档是下一家时，也估算搭档后面的对手能否压过领牌，试图补足策略只分析直接下一家的风险盲点。64 个初筛种子的 128 局换位对照候选与基准各胜 64 局，逐手轨迹 0/64 组不同。128 个独立种子留出集候选与基准各胜 128/256 局，配对均各赢一局，仅 2/128 组轨迹不同。该分支未改变有效决策，已从引擎删除，避免留下无效计算路径。

## 固定牌局策略对照

测试 `compareTacticalPolicyWithBaselineOnIdenticalDeals` 对 160 个固定种子进行单副对照。每个种子固定相同发牌与首领位置，交换两队策略运行两次。候选策略使用炸弹保留比例 3.0、启用实验战术并使用威胁权重 3。对照策略使用原比例 1.0、关闭实验战术并使用权重 20。每个首领位置有 40 个种子。

| 指标 | 结果 |
| --- | ---: |
| 固定牌局种子 | 160 |
| 候选策略获胜 | 231 / 320（72.2%） |
| 对照策略获胜 | 89 / 320（27.8%） |
| 候选策略按首领位置获胜 | 0 号位 54，1 号位 58，2 号位 59，3 号位 60 |

结果支持候选策略在该测试集上优于当前基础对照，但两者差异同时包含战术层、威胁权重和炸弹保留比例，不能据此归因到某个单项规则。真人位置和固定队伍映射也仍可能影响结果。

### 当前策略对阵不同参数风格

测试 `crossPlayCurrentPolicyAgainstDistinctBotStyles` 用 96 个固定种子，每种对手均交换双方位置进行 192 局。当前策略统一使用炸弹保留 3、威胁权重 3、控制牌比例 1、手数权重 100、近出拦截 70/12、末家惩罚 35。保守留炸型使用炸弹保留 5；积极抢牌型使用炸弹保留 1、威胁权重 12、控制牌比例 0.75、拦截 150/40、末家惩罚 120；牌型优先型使用炸弹保留 1、控制牌比例 1.5、手数权重 125。当前策略对三种风格分别为 109:83、132:60、109:83。该结果是有限种子的风格压力测试，不是与独立人工强手或正式竞赛策略的比较，也不能据此认证绝对水平。

## 威胁权重对照

参数实验让双方都启用同一战术层，在相同发牌及首领位置下交换权重候选与权重 20。最新手数估值修正后的细扫使用 80 个种子，每项总计 160 局。

| 候选权重 | 候选胜局 | 权重 20 胜局 |
| ---: | ---: | ---: |
| 0 | 92 / 160 | 68 / 160 |
| 3 | 93 / 160 | 67 / 160 |
| 6 | 91 / 160 | 69 / 160 |
| 9 | 91 / 160 | 69 / 160 |
| 12 | 87 / 160 | 73 / 160 |

另用 160 个新种子直接交换权重 3 与 6，权重 3 获胜 163/320，权重 6 获胜 157/320，结果接近持平。暂时没有足够证据确定稳定最优值，程序默认保留 3，后续需要用新种子和不同对手再测。

## 未知手牌抽样深度

测试 `compareThreatSamplingDepthOnPairedDeals` 在 64 个固定牌局种子上比较候选队抽样 24、48、96 手牌与对照队固定 48 手牌，每个设置交换队伍各运行一次。抽样 24 和 48 时，候选与对照各胜 64/128 局；抽样 96 时候选 65 胜、对照 63 胜。胜负差异很小，Android 默认仍为 48。当前实验只统计胜负，没有逐步比较决策差异，不能说明不同抽样数产生完全相同的出牌。

在 96 初筛略占优后，新增 `validateThreatSamplingDepthNinetySixOnFreshHoldout`，用 128 个未参与初筛的固定种子做成对换位验证。96 抽样方赢 130/256 局，48 抽样方赢 126/256 局；额外逐手对比其中一侧的 128 组轨迹，有 15 组出现不同动作。合并初筛和留出集，96 为 195/384，48 为 189/384，仍只有小幅优势。考虑样本差距有限，而抽样翻倍会增加对手威胁分析的计算量，Android 默认保持 48，暂不将轻微胜差当作稳定改进。

再以 128 个独立种子比较中间档 72 与 48，双方轮换座位各跑一局。两种设置各胜 128/256 局，逐手对比 128 组单侧轨迹有 12 组动作不同。72 没有观察到胜率提升，默认 48 继续保留。

## 利用公开过牌信息估计对手手牌

试验实现会记录玩家对敌方领出牌的过牌，并对仍持有非逢人配牌型、能够压过那次领出的未知手牌样本降低权重。过队友的牌不作为负面证据，避免把配合性放过误判成缺少控制牌。样本权重在每次决策开始时统一计算，不在每个候选出牌里重复扫描。

64 个固定种子上对照证据权重 0.05、0.15、0.35、0.7 与均匀抽样，各按双方交换队伍跑两局。结果分别为 64:64、64:64、63:65、64:64。随后对 128 个独立留出种子验证权重 0.15，证据版赢 126/256，均匀抽样赢 130/256，128 组逐手轨迹里有 17 组发生变化。当前证据未显示胜率收益，因此 Android 策略默认关闭该权重，设为 0；实验参数仍可用于后续模拟复验。

## 保留控制牌的评分权重

`controlValue` 会在整手手数相同时惩罚打出大王、小王、级牌、A、K、Q。该项默认比例为 1.0。64 个固定种子的初筛结果如下，每个种子都交换两队权重，共 128 局。

| 候选比例 | 候选胜局 | 当前比例 1.0 胜局 |
| ---: | ---: | ---: |
| 0.0 | 47 / 128 | 81 / 128 |
| 0.5 | 63 / 128 | 65 / 128 |
| 1.0 | 64 / 128 | 64 / 128 |
| 1.5 | 73 / 128 | 55 / 128 |
| 2.0 | 63 / 128 | 65 / 128 |

1.5 在初筛中领先，但 128 个新种子的留出集为 126:130，逐手对照的 128 组轨迹有 65 组不同。合并两批，1.5 为 199/384，当前值为 185/384，整体差距仍小。1.25 在另一组 128 个新种子的留出集为 131:125，轨迹有 44 组不同。结合结果没有稳定超过当前参数的证据，保留 1.0，避免按单批模拟胜差调高大牌保留偏好。

## 保留炸弹的代价

炸弹、同花顺和王炸目前分别有 24、28 起以及 40 的保留代价，较长炸弹另加每张 5 分。新增模拟比例只缩放这部分代价，不改牌型威力和终局冲刺奖励。64 个种子的初筛中，比例 0、0.5、1.0、1.5、2.0 对当前比例 1.0 分别为 64:64、62:66、64:64、67:61、70:58。

比例 2.0 的多个独立留出集均领先比例 1.0。128 个种子为 132:124，256 个种子为 271:241，另 256 个种子为 268:244；512 个种子的独立配对样本为 543/1,024 比 481/1,024，配对内候选全胜 75 组、当前值全胜 44 组、393 组各赢一局。汇总这些与 1.0 的批次，2.0 共赢 1,284/2,432 局，1.0 赢 1,148 局。直接比较 1.5 与 2.0 的 256 个种子中，2.0 以 260:252 小幅领先。

随后筛选更高比例。初筛的 64 个种子中，2.5 对2.0为 69:59，3.0 为 71:57；3.5 为 62:66，4.0 为 63:65。独立的 256 个种子验证 3.0 对2.0为 276:236，其中 3.0 全胜 49 组、2.0 全胜 29 组、178 组各赢一局。初筛与留出集合并为 3.0 赢 347/640 局，2.0 赢 293/640 局，成对全胜组数为 61 比 34。基于这组独立复验，Android 共用出牌策略现将炸弹保留比例设为 3.0。结果仍来自同策略模拟，之后继续检验其他对手风格和更大样本。

## 对手临近出完时的拦截力度

策略会在对手剩余 1–3 张且候选牌型张数相同时增加拦截代价。默认低点数牌加 70，高点数牌加 12。测试 `compareNearOutBlockingAggressionOnPairedDeals` 用 64 个固定牌局种子交换两队比较了以下力度：

| 低点数／高点数代价 | 候选胜局 | 当前 70／12 胜局 |
| ---: | ---: | ---: |
| 50／10 | 64 / 128 | 64 / 128 |
| 70／12 | 64 / 128 | 64 / 128 |
| 150／40 | 62 / 128 | 66 / 128 |

另对 32 个种子、两种队伍映射逐手比较 150／40 与 70／12。两方各胜 63 和 65 局，64 组轨迹中只有 3 组在比赛中途出现不同动作。现有条件和样本下，加强拦截代价没有表现出收益，默认保留 70／12。

## 最后一家过牌的接管代价

技巧 37 提醒，若自己是最后一个表态者，过牌会让对手保留下一轮领出权。引擎原先仅在这种情形给过牌代价增加 35。为评估是否应更积极接管，新增可注入的 JVM 实验参数，对比 70 和 120 与当前 35。每个种子使用相同发牌和先手，候选队伍轮换到双方，另一队使用当前策略。

| 样本 | 惩罚 | 候选胜局 | 当前策略胜局 | 动作轨迹不同 |
| --- | ---: | ---: | ---: | ---: |
| 32 个初筛种子 | 35 | 64 | 64 | 0 / 64 |
| 32 个初筛种子 | 70 | 65 | 63 | 7 / 64 |
| 32 个初筛种子 | 120 | 66 | 62 | 19 / 64 |
| 64 个独立留出种子 | 70 | 129 | 127 | 8 / 128 |
| 64 个独立留出种子 | 120 | 132 | 124 | 31 / 128 |
| 256 个独立复验种子 | 120 | 509 | 515 | 118 / 512 |

120 在三批数据合并后为 707 比 701，接近持平。70 的两批合计为 194 比 190，差距也很小。更高惩罚确实改变了部分决策，但在较大复验中没有稳定胜率收益，Android 默认仍保留 35。该实验也不能代表所有对手风格或正式比赛水平。

## 进贡还牌估值修正的整场对照

进贡还牌启用子状态动态合法性后，单独跑 100 场整场模拟的己方胜局从旧记录的 60/100 变为 55/100。自对局会受到后续发牌和先手变化影响，不能直接归因于该修正，因此增加了旧静态估值与新动态估值的整场配对测试。

在 128 个新固定种子上，各让动态估值方占据两队位置，合计运行 256 场整场。动态版胜 130 场，旧版胜 126 场。另一个独立的 64 种子初测为动态版 61 胜、旧版 67 胜。合并两批为动态版 191 胜、旧版 193 胜，整体持平。当前保留动态估值是因为它按当前剩牌合法性估价，模拟尚未显示稳定胜率优势，也未显示明确退步。

另用 64 个固定种子、两种双下接收方座位，按双下名次顺序启动进贡流程，并保留规则规定的双大王抗贡分支。动态和旧式估值各跑一副牌，共 128 组对局配对。动态版胜 125 局，旧版胜 131 局；128 组中有 12 组出现不同的贡牌消息和出牌轨迹。这个小幅负差距同样不能证明因果，但说明估值更符合当前合法性本身并未转化为可测的胜率提升。

## 整场从 2 到 A 的回归模拟

测试 `simulateMatchFromTwoUntilAAndPrintEveryRoundResult` 用最终默认参数运行 100 场固定种子整场模拟。级牌从 2 开始，按名次升级，直到一方在 A 级成功过 A。己方通过提示执行策略，机器人自动出牌。100 场全部结束，共 1,166 副，己方 62 场获胜、对方 38 场获胜；每场 5 至 20 副，合计 91,733 回合。四个首领位置各 25 场，己方分别获胜 15、16、18、13 场，对方分别获胜 10、9、7、12 场。

整场模拟用于验证升级、接风和结束流程。不同策略会改变整场后续发牌和首领，不能把这些自博弈胜负直接当作独立策略对照。

## 运行方式

```bash
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanGameEngineTest --offline --quiet
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareTacticalPolicyWithBaselineOnIdenticalDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.crossPlayCurrentPolicyAgainstDistinctBotStyles --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.refineLowThreatWeightsAgainstCurrentPolicyOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareThreatWeightsThreeAndSixOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareThreatWeightsNineAndThreeOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareThreatSamplingDepthOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateThreatSamplingDepthNinetySixOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareThreatSamplingDepthSeventyTwoOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.comparePublicPassEvidenceStrengthOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validatePublicPassEvidenceOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareControlCardPreservationWeightsOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateControlCardPreservationWeightOnePointFiveOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateControlCardPreservationWeightOnePointTwoFiveOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareBombPreservationWeightsOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateBombPreservationWeightTwoOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.replicateBombPreservationWeightTwoOnLargerHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.confirmBombPreservationWeightTwoOnIndependentDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.confirmBombPreservationWeightTwoOnLargePairedSample --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareBombPreservationWeightsOnePointFiveAndTwoOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareStrongerBombPreservationWeightsAgainstCurrentTwo --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.screenVeryStrongBombPreservationWeights --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateBombPreservationWeightThreeOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareTacticalPolicyWithBaselineOnIdenticalDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareNearOutBlockingAggressionOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareSampledNearOutFinishRiskWithFixedBlockPenalty --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateSampledNearOutFinishRiskOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareHandCountPriorityWeightsOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateHandCountPriorityWeightSeventyFiveOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareBombFinishBonusesOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateBombFinishBonusCandidateOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareWildCardConservationCostsOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareWildCardCostNineAndEighteenAcrossLevelRanks --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.comparePrintedWildSingleCostFixAcrossLevelRanks --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.comparePartnerShapeLeadBonusesOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validatePartnerShapeLeadBonusTwentyOnFreshHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.measureNearOutPenaltyDecisionChangesAgainstCurrentPolicy --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareFinalPassControlPenaltyOnPairedDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.validateFinalPassControlPenaltyOnHoldoutDeals --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.replicateFinalPassControlPenaltyOnLargerHoldout --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareDynamicAndLegacyTributeEstimatorsAcrossPairedMatches --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.compareDynamicAndLegacyEstimatorsOnDoubleDownTributeScenarios --offline --info
./gradlew :fling-eggs-game:testDebugUnitTest --tests com.gamecollection.flingeggs.GuanDanPolicySimulationTest.simulateMatchFromTwoUntilAAndPrintEveryRoundResult --offline --info
```

## 当前验证状态

- 最新 Android 共用引擎与测试源码使用缓存的 Kotlin 1.9.20 编译器独立编译成功，引擎 JVM 测试 24 项全部通过。
- 手数估值经过两类校验：512 个固定起手的查询顺序回归全部一致，另有 60 个 6–10 张手牌与独立合法组合穷举 oracle 全部一致。
- 最新整场 2 到 A 模拟 100 场全部结束，共 1,166 副、91,733 回合，己方胜 62 场、对方胜 38 场；整场自博弈结果不作为策略强度证明。
- 当前策略对三个参数风格对手，各用 96 个种子并交换座位，胜局分别为 109:83、132:60、109:83。固定牌局基线对照为 231:89。
- Android `FlingEggsGameViewModel` 直接创建 `GuanDanGameEngine()`，提示与机器人均走此共用策略。生产默认权重已集中在 `GuanDanPolicyDefaults`。
- 最近一轮通过定向 `GuanDanGameEngineTest` 和 `:app:assembleDebug` 验证 Android Debug 包构建。引擎测试 24 项全部通过，APK 已安装到 Android 14 真机并启动。该真机安装验证仅确认构建、安装和应用进程启动，未替代完整 UI 手工验收。

继续迭代时保留失败对照，避免只按单批自我对弈胜局选择参数。
