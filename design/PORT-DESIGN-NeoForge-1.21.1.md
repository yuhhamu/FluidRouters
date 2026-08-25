# FluidRouters — Minecraft 1.21.1(NeoForge)版 移植計画書

## 0. この文書の位置づけ

本ドキュメントは複数バージョン・複数ModLoader対応ポリシーに基づく「移植前の設計」。**現時点では調査・計画のみであり、実装(Target作成・ブランチ作成・コーディング)には着手していない。** 実装着手はユーザーの承認を得てから行う。

対象: Minecraft 1.21.1 / NeoForge。移植元: 現行の唯一の既存版である Forge 1.20.1(`main`ブランチ)。

## 1. 前提条件の確認結果(ブロッカーの有無)

FluidRoutersはModularRoutersの正規アドオンであり、ModularRoutersを必須依存とする。そのため「ModularRoutersがNeoForge 1.21.1に対応しているか」が最初の絶対的なブロッカー候補だった。調査の結果、以下を確認した。

### 1.1 ModularRouters(必須依存)— ブロッカーなし

Modrinth上でNeoForgeプラットフォームが提供されており、Minecraft 1.21–1.21.1向けのビルドが存在することを確認した(最新: 13.2.7系列)。Forge版は12.x系列(現行FluidRoutersが依存する12.1.1)。バージョン番号の系列が異なるのは主にMinecraft 1.21系対応に伴うもので、Forge/NeoForgeそれぞれの独立シリーズと見られる。**ただし内部実装がForge 1.20.1版と同一である保証はない**(詳細は§3.4)。

### 1.2 JEI(推奨依存)— ブロッカーなし

同じくNeoForge・1.21.1向けビルドが存在することを確認した(19.x系列)。

### 1.3 ツールチェイン — 利用可能

mc-moddevのtoolchainカタログに `NEOFORGE 1.21.1 / loaderVersion 21.1.169(推奨・最新)、requiredJavaVersion 21` が登録済み。現行Forge 1.20.1(Java 17)から Java 21 への引き上げが必要。**2026-08-25追記: この時点の「推奨・最新」は後にactive配布と食い違っていることが判明し、21.1.248へ更新済み。詳細は§11。**

### 1.4 参照可能な先行事例

姉妹プロジェクトAE2CraftPriorityが既にForge 1.20.1→NeoForge 1.21.1の移植を完了しており(`design/PORT-DESIGN-1.21.1.md`、templateId `ccde8380-...`、ブランチ`neoforge/1.21.1`)、Gradle/toolchain/Mixin連携方式のテンプレートとして流用できる。ただしAE2CraftPriority側はサードパーティMod(AE2)への依存はあるが**Mixin対象はAE2ではなく自MOD/vanilla側が中心**であるのに対し、FluidRoutersは**全Mixinの対象がModularRouters(サードパーティ)側のクラス**という点で性質が異なり、リスクは本移植の方が高いと評価する。

**結論: 依存Mod・ツールチェインの両面でブロッカーは無く、移植は着手可能。ただし§3・§4のリスクを実装前に個別検証する必要がある。**

## 2. 移植方針

- 複数バージョン・複数ModLoader対応ポリシーに従い、Forge 1.20.1(`main`)を機能パリティの基準とする。意図的に省く機能があればREADME/DEVELOPMENT.mdに明記する。
- フォルダ: `Z:\Claude\Projects\MinecraftMods\FluidRouters\NeoForge\1.21.1`(新規作成)。
- ブランチ: `neoforge/1.21.1`(`main`から独立した新規ブランチ。ビルドツールチェイン自体が別物になるため、`main`からのマージではなく、ソース資産を個別に移植する形になる)。
- Target: `project.addTarget`でNEOFORGE/1.21.1/loaderVersion 21.1.169を新規登録(templateはAE2CraftPriorityのNeoForge Targetと同じtemplateId `ccde8380-ef8b-4fab-8e31-12ddf24e9669` を流用できるか要確認、専用テンプレートが必要な場合は新規作成)。
- コメント除去・コピー元明記ポリシーに従い、移植後のコードにも新規コメントを追加しない(既存コードと同じくコメントレスで実装し、設計判断はDEVELOPMENT.mdに記載する)。

## 3. 想定される主要な破壊的変更(実装前に個別検証が必要)

Forge 1.20.1→NeoForge 1.21.1は、ModLoaderの変更に加えてMinecraft自体も約1年分(1.20.1→1.21.1)進むため、以下の複数のAPI刷新が同時に発生する。**いずれも「たぶんこう変わっているはず」という推測実装をせず、実際にNeoForge 1.21.1 jar・ModularRouters NeoForge版jarをjavap/デコンパイルで検証してから実装する**(本プロジェクト群の既存の教訓、minecraft-mod-debugスキル§3・known-issue #22と同じ方針)。

### 3.1 ネットワークAPI刷新(影響: 高)

FluidRouters独自のパケット5種(`FluidItemBeamMessage`、`FluidRouterSettingsMessage`、`FluidRouterTankInteractMessage`、`FluidRouterTankSyncMessage`、`PacketHandler`)は現在Forgeの`SimpleChannel`(`net.minecraftforge.network.*`)ベース。NeoForgeは`CustomPacketPayload`+`RegisterPayloadHandlersEvent`/`IPayloadHandler`ベースの別APIに刷新されている(要:実際のNeoForge 1.21.1 API定義を実装時に確認)。5パケット全てで実装し直しが必要になる可能性が高い。

さらに`ModuleSettingsMessageMixin`が**ModularRouters側の**`net.minecraftforge.network.NetworkEvent`を使うメッセージクラス(`ModuleSettingsMessage`)にMixinで割り込んでいるため、ModularRoutersのNeoForge版がこのメッセージ処理をどう実装しているか(同じ`NetworkEvent`ベースなのか、NeoForgeのPayload方式に移行しているのか)によって、このMixin自体の設計を作り直す必要がある(§3.4参照)。

### 3.2 Capability API刷新(影響: 高)

現行コードは`net.minecraftforge.common.util.LazyOptional`・`net.minecraftforge.fluids.capability.IFluidHandler`・`net.minecraftforge.fluids.capability.templates.FluidTank`・`net.minecraftforge.fluids.FluidUtil`を多用(`RouterTankFluidHandlerItem`、`FluidRouterBlockEntity`、`CompiledFluidDistributorModule`、`CompiledFluidTransferModule1/2`、`CompiledFluidVoidModule`、`FluidTransferUpgradeLogic`が該当)。NeoForgeは`LazyOptional`を廃止し、`BlockCapability<T,C>`/`ItemCapability<T,C>`+`RegisterCapabilitiesEvent`による直接返却方式に刷新済み(パッケージも`net.neoforged.neoforge.*`へ移動)。FluidRouters自身がFluidRouterBlockEntity用のIFluidHandlerを提供している箇所は全て書き直しが必要。

参考ドキュメント(要実装時に最新版で再確認): [NeoForged Capabilities docs](https://docs.neoforged.net/docs/1.21.8/inventories/capabilities/)、[NeoForge Fluid and Energy APIs (DeepWiki)](https://deepwiki.com/neoforged/NeoForge/9.2-fluid-and-energy-apis)。なお[Transfer Rework](https://neoforged.net/news/21.9-transfer-rework/)という記事も見つかったが、バージョン番号(21.9系)から見て1.21.1(21.1系)より後のNeoForgeバージョンでの変更の可能性が高く、1.21.1時点でこの記事の内容が適用されるかは未確認(実装時に要確認、誤って将来バージョン向けの情報で実装しないよう注意)。

### 3.3 NBT直列化シグネチャ変更(影響: 中)

姉妹プロジェクトの実例(known-issue #26)で確認済み: Minecraft 1.20.5以降、NBT読み書き系のシグネチャに`HolderLookup.Provider`引数が追加されている。FluidRouterBlockEntityの`saveAdditional`/`load`相当のメソッド、各種NetworkMessageのエンコード/デコード処理のシグネチャを個別に確認・対応する必要がある。

### 3.4 サードパーティMod(ModularRouters)対象Mixinの解決問題(影響: 最高・未解決の既知課題あり)

FluidRoutersの4個のMixin(`MFLocatorMixin`、`ModuleSettingsMessageMixin`、`CamouflageUpgradeMixin`、`CamouflageableBlockMixin`)は**全て**ModularRouters側のクラスを対象にしている。姉妹プロジェクトResearchLibのNeoForge 1.20.1移植で発生したknown-issue #31(OPEN、未解決)では、サードパーティMod(AE2)を経由して間接参照されるvanillaクラスが、NeoForgeのModDevGradleマッピング解決パイプライン上でSRG/intermediate系の名前(`class_1703`等)のまま解決に失敗するという、原因未特定の不具合が報告されている。FluidRoutersのMixinは全てremap=falseを明示済みだが(known-issue #21の対処は既に反映済み)、それでもこの#31と同種の問題に遭遇する可能性がある。

加えて、`ModuleSettingsMessageMixin`は`method = "lambda$handle$1"`という**コンパイラ生成のラムダ合成名**をターゲットにしている。これはModularRouters側のソースコードが1行でも変わればズレる可能性がある極めて脆い実装であり、ModularRoutersのNeoForge 1.21.1版が同じ実装(同じ数・同じ順序のラムダ)を持っている保証は全くない。**実装着手前に、ModularRouters NeoForge 1.21.1版の実jarをjavap/CFRデコンパイルし、以下を個別に確認する必要がある**:

1. `MFLocator`クラスが存在し、`getRouter`メソッドが同じシグネチャで存在するか
2. `ModuleSettingsMessage`クラスの`handle`相当の処理が、Forge版と同じラムダ構造を持つか(持たない場合、Mixin自体の設計をやり直す必要がある)
3. `CamouflageUpgrade#isBlockOKForCamo`、`CamouflageableBlock#getCamoState`が同じシグネチャで存在するか

この検証が最も時間を要する不確実要素であり、**着手前に必ず行う「事前検証」フェーズ**として計画に組み込む(minecraft-mod-debugスキル§3の手順に準拠)。

### 3.5 Mixin宣言方式の変更(影響: 中)

現行のForge版は`gradle.properties`/`build.gradle`側で`mixin.env.remapRefMap`・`refMapRemappingFile`・`annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'`・jarマニフェストの`MixinConfigs`属性という、Forge MixinGradleプラグイン方式を採用している。NeoForgeは`neoforge.mods.toml`内で`[[mixins]] config="fluidrouters.mixins.json"`のように宣言する方式に変わっており、Mixin Gradleプラグイン自体は不要になる(AE2CraftPriorityのNeoForge移植設計書 §4.3/4.4を踏襲できる)。

### 3.6 JEI依存jarの指定(影響: 低・対処法確定済み)

known-issue #31で確認済みの通り、NeoForgeでは`mezz.jei:jei-<mcVersion>-neoforge-api`のようなAPI限定jarではなく、Forge版と同様に完全実装jarを指定する必要がある。

## 4. 対象ソースファイルの個別リスク評価(55ファイル中、抜粋)

| ファイル | リスク | 理由 |
|---|---|---|
| `mixin/ModuleSettingsMessageMixin.java` | 最高 | ラムダ合成名依存(§3.4)、NetworkEvent依存(§3.1連動) |
| `mixin/MFLocatorMixin.java` / `CamouflageUpgradeMixin.java` / `CamouflageableBlockMixin.java` | 高 | サードパーティMod対象Mixin(§3.4) |
| `network/*.java`、`network/PacketHandler.java` | 高 | ネットワークAPI全面刷新(§3.1) |
| `block/entity/FluidRouterBlockEntity.java`、`block/entity/RouterTankFluidHandlerItem.java` | 高 | Capability APIの全面刷新(§3.2)、NBTシグネチャ変更(§3.3) |
| `logic/compiled/*.java`、`logic/compiled/FluidTransferUpgradeLogic.java` | 中〜高 | IFluidHandler/FluidUtil依存(§3.2)。ただしリフレクション部分(`Field#setAccessible`等)は実クラス名ベースのため相対的に安定 |
| `integration/jei/*.java` | 中 | JEI API自体の変更有無を要確認、依存jar指定の変更(§3.6) |
| `item/module/*.java`、`item/upgrade/*.java`、`item/augment/*.java` | 低〜中 | 主にModularRoutersの公開APIクラスを継承。継承元クラスの構造がNeoForge版で変わっていないか要確認 |
| `client/screen/*.java`、`client/render/*.java` | 低〜中 | 描画系API(RenderType等)の細かな変更は都度確認 |
| `registry/*.java`、`config/FluidRoutersConfig.java` | 低 | DeferredRegister/ForgeConfigSpec相当のAPIはNeoForgeでも近い形で存在するはずだが、パッケージ名変更は必須 |

## 5. 実装順序案

1. **事前検証フェーズ**(§3.4の3項目を含む、コード変更なし): ModularRouters NeoForge 1.21.1版・JEI NeoForge 1.21.1版の実jarを取得し、Mixin対象クラス4個+継承元クラス群のシグネチャをjavap/デコンパイルで確認。ここで致命的な非互換が見つかった場合は移植方針(Mixin設計)自体を見直す。
2. Target登録・フォルダ/ブランチ作成、テンプレートからのGradleスケルトン展開(§2)。
3. Mod本体・登録系(`FluidRoutersMod`、`registry/*`、`config/*`)の移植。
4. ネットワーク層(§3.1)の作り直し。
5. Capability層(§3.2)・NBT(§3.3)を含むBlockEntity/Item類の移植。
6. Mixin層(§3.4)の移植(検証フェーズの結果次第で設計変更あり)。
7. クライアント側(GUI/描画/JEI連携)の移植。
8. レシピ・言語ファイル等リソースの移植(コピーで済む部分が多いと想定)。
9. ビルド確認→テストサーバー起動確認→実機動作確認(minecraft-mod-test-loopスキルに従う)。

## 6. 検証チェックリスト(実装完了後)

- [x] `build_run`でコンパイル成功(2026-08-25、BUILD SUCCESSFUL確認済み。§10・§11参照)
- [x] サーバー起動確認・クライアント自動参加(2026-08-25、`JOINED`確認済み。§11参照)
- [ ] FluidRouterの設置・GUI操作・タンク直接注入/汲出
- [ ] 各モジュール(Puller/Sender Mk1〜3、Distributor、Void)の動作
- [ ] Camouflage Upgrade(自己カモフラージュ防止Mixinの再検証を含む)
- [ ] JEIドラッグ&ドロップでのフィルター設定
- [ ] Router GUI内その場設定ショートカット(MFLocatorMixin/ModuleSettingsMessageMixin — 後者は§8.4/§10の通り削除済み、MFLocatorMixinのみで解消)
- [ ] クロスディメンション転送(Sender Mk3)
- [x] アイテムアイコンのテクスチャ表示(2026-08-25、§12.1・§12.4・§13参照。Forge 1.20.1版の実テクスチャをそのまま流用する方式に確定し、さらにitem色ハンドラのアルファチャンネル欠落バグ(§13)を修正。ビルド確認済み、実機での見た目最終確認はユーザー待ち)
- [x] Iキー(ModularRouters本家のモジュール情報キー)での説明文表示(2026-08-25、§12.2でlang追加・ビルド確認済み。実機での表示最終確認はユーザー待ち)
- [x] Mekanism併用時の起動・接続(2026-08-25、§12.3でJOINED確認済み)

## 7. 未解決の調査事項(次セッション以降に持ち越し)

- ~~ModularRouters NeoForge 1.21.1版の実際のjarを未入手・未解析~~ → §8・§10で解消済み。
- NeoForgeの新Capability APIの正確なシグネチャ(1.21.1時点)は本書ではWeb検索の一次情報のみで未検証、実装時に公式ドキュメント/実jarで再確認する。→ §8.5・§10で実測済み。
- Target用テンプレート(templateId)をAE2CraftPriorityのNeoForge Targetと共有できるか、専用テンプレートが必要かは未確認。→ 実際に`ccde8380-ef8b-4fab-8e31-12ddf24e9669`を流用してTarget作成済み(§9)。

---

*本ドキュメントは複数バージョン・複数ModLoader対応ポリシーに基づく移植前設計書として作成。実装着手はユーザーの承認後に行う。*

## 8. 事前検証結果(2026-08-24、Task #23実施)

ModularRouters NeoForge 1.21.1版(Modrinth version 13.2.7、modular-routers-13.2.7+mc1.21.1.jar、
javap/CFRデコンパイルで実際に確認、Z:\Claude\Tools\_stage\mr_extract / mr_decompiled に成果物保存済み)
を実際に検証した結果、当初の想定より大きなAPI変更が判明した。以下は全て実際のjarから確認した事実であり、推測は含まない。

### 8.1 MFLocatorがRecordに変更(重要)

Forge版では通常クラスでrouterPos等がpublicフィールドだったが、NeoForge版では
「public record MFLocator(InteractionHand hand, BlockPos routerPos, int routerSlot, int filterSlot, ItemType itemType)」
というJava Recordに変更されている。

- self.routerPos のような直接フィールドアクセスは不可能になり、self.routerPos() (アクセサ経由)に書き換える必要がある。
- コンストラクタ引数の構成も変わっている(hand/routerPos/routerSlot/filterSlot/itemTypeの5つ)。
- Recordはimplicitにfinalだが、Mixinのバイトコード注入自体はfinalクラスに対して問題なく機能する(サブクラス化ではなく直接注入のため)。

### 8.2 MFLocator#getRouter()のバグはNeoForge版でも再現することを確認(MFLocatorMixinは引き続き必要)

CFRデコンパイル結果、getRouter(Level level)の実装の要旨:
  routerPosがnullならOptional.emptyを返す、そうでなければ
  level.getBlockEntity(routerPos, ModBlockEntities.MODULAR_ROUTER.get()) の結果を返す(改行・セミコロンは省略して記載)

Level#getBlockEntity(BlockPos, BlockEntityType)はvanilla標準の厳密型一致ヘルパーであり、
FluidRouterBlockEntity(独自のBlockEntityType ModBlockEntities.FLUID_ROUTER で登録)には一致しないため、
Forge版と同じ「FluidRouter上でモジュール設定のその場反映が効かない」問題がNeoForge版でも再現する。
MFLocatorMixinの存在意義(instanceof直接チェックによる回避)はNeoForgeでも変わらず有効。
移植時はself.routerPos から self.routerPos() への書き換えのみで済む見込み。

### 8.3 CamouflageUpgradeMixin / CamouflageableBlockMixinはシグネチャ変更なし(低リスク確定)

javapで実際に確認した結果、次の2メソッドはForge版と完全に同一のシグネチャだった:
  CamouflageUpgrade.isBlockOKForCamo(BlockState) - private static、戻り値boolean
  CamouflageableBlock.getCamoState(BlockGetter, BlockPos) - パッケージprivate、戻り値ICamouflageable

この2つのMixinは@Mixin対象クラスのimportパス変更が無ければ、ロジック変更ゼロで移植できる見込み
(CamouflageableBlockが内部でnet.neoforged.neoforge.client.model.data.ModelPropertyを使うようになった等の
内部実装変更はあるが、Mixinが触る公開/パッケージprivateメソッドのシグネチャには影響しない)。

### 8.4 ModuleSettingsMessageは全面刷新(要再設計、最大の変更点)

Forge版: me.desht.modularrouters.network.ModuleSettingsMessage(CompoundTag payloadを保持する通常クラス、
  SimpleChannelのlambda$handle$1という合成メソッドにMixin注入)

NeoForge版: パッケージ自体が me.desht.modularrouters.network.messages.ModuleSettingsMessage に変更され、
  さらに構造が一新されている。CFRデコンパイルで確認した実装の要旨:

  public record ModuleSettingsMessage(MFLocator locator, DataComponentPatch patch) implements CustomPacketPayload
  ハンドラは静的メソッド handleData(ModuleSettingsMessage message, IPayloadContext context) (lambdaではない)
  handleData内部では moduleStack.getComponents()をPatchedDataComponentMapへキャストし、
  pdcm.applyPatch(message.patch)でコンポーネントパッチを直接適用している(CompoundTagのマージではない)

背景: MC1.20.5以降、アイテムの可変データがNBT(CompoundTag)からDataComponent方式へ全面移行しており、
ModularRouters自身のモジュール設定保存方式もそれに合わせてDataComponentPatchベースに刷新された。
このためFluidRoutersのModuleSettingsMessageMixin(旧: CompoundTagのキーをマージするロジック)は
そのまま移植できず、以下の方針で再設計が必要:
  1. Inject対象を handleData(ModuleSettingsMessage, IPayloadContext) のHEADへ変更(staticメソッド)
  2. locator.getRouter()の厳密型一致バグ(8.2節)を避けるため、instanceofでFluidRouterBlockEntityを
     直接探すロジックはそのまま流用可能
  3. NBTマージ相当の処理は不要になる可能性が高い(本家がPatchedDataComponentMap.applyPatchで
     既に処理を完結させているため、FluidRouters側で追加するのはrecompileNeeded呼び出しのみで足りるか要確認)
  4. 「モジュール設定がその場反映されない」バグ(task #9、Forge版でも未修正)の根本原因が
     このMFLocator#getRouter()の厳密型一致にあることがここで判明した。NeoForge移植と合わせて
     task #9もこのMixinの再設計で解消できる可能性が高い

**→ §10.2の通り、最終的にこのMixin自体を削除する方針で解決した(MFLocatorMixinの修正で根本原因が
解消されるため、ModuleSettingsMessage側への個別対応が不要になった)。**

### 8.5 ModularRouterBlockEntity - NBT/Capability APIの変更(javap実測)

javapで確認した実際のシグネチャ:
  public void loadAdditional(CompoundTag, HolderLookup.Provider)  (旧: load(CompoundTag))
  public void saveAdditional(CompoundTag, HolderLookup.Provider)  (旧も同名だがProvider引数が追加)
  public CompoundTag getUpdateTag(HolderLookup.Provider)          (旧: getUpdateTag() 引数無し)
  public void handleUpdateTag(CompoundTag, HolderLookup.Provider) (旧はProvider引数無し)

FluidRouterBlockEntity側のoverrideは全てこのシグネチャに合わせて引数追加が必要(設計doc内の
既知変更点(3)NBT直列化シグネチャ変更の予想が実測で裏付けられた、known-issue #26と同一パターン)。

getCapability(Capability<T>, Direction)というoverrideメソッド自体がModularRouterBlockEntityから
消滅していることを確認。NeoForge側はRegisterCapabilitiesEventでの外部登録方式に完全移行しており、
FluidRouterBlockEntity側のgetCapabilityオーバーライドは丸ごと削除し、RegisterCapabilitiesEventで
BlockCapability.get(...)を使ってFLUID_ROUTERブロックエンティティタイプに対して登録する形に書き換える。

getCurrentFluidTransferAllowance/transferredFluidの引数型が変更されている:
  旧(Forge): FluidModule1.FluidDirection
  新(NeoForge実測): me.desht.modularrouters.logic.settings.TransferDirection
このクラス名変更もFluidRouterBlockEntity側のoverride引数型を追随させる必要がある。

参考: ModularRouterBlockEntity自身がgetFluidHandler()やgetBufferCapability(ItemCapability<T,Void>)
という新規publicメソッドを持つようになっており、NeoForgeのCapability登録方式の実装例として
FluidRouterBlockEntity側の書き換え時に参照できる。

## 9. Gradleスケルトン移植状況(2026-08-24、Task #25実施中)

Z:\Claude\Projects\MinecraftMods\FluidRouters\NeoForge\1.21.1 に以下を新規作成済み(git未コミット):
  settings.gradle / build.gradle / gradle.properties (AE2CraftPriorityのNeoForge 1.21.1版build.gradle群を
    参考にしつつ、ModularRouters+JEI依存とMixin annotationProcessorを追加)
  src/main/resources/META-INF/neoforge.mods.toml (旧mods.tomlは削除、[[mixins]] config宣言を追加)
  src/main/resources/fluidrouters.mixins.json (compatibilityLevelをJAVA_17→JAVA_21に変更)

注意点: template.applyは「対象フォルダに既存ファイルがある場合は上書きしない」という挙動のようで、
git cloneで持ち込まれた旧Forge版のGradleファイル群が実際には一切更新されなかった(run/mods/への
コンパニオンMod配置のみ実行された)。このため上記ファイル群は全て手動で新規作成し直した。
Set-ContentのデフォルトエンコーディングがUTF-8 BOM付きになり、Groovy/TOMLパーサーがBOMを
不正文字としてエラーにしたため、[System.IO.File]::WriteAllTextでBOM無しUTF-8として書き直して解消。

依存バージョンはmc-moddevのdependency_searchModVersions/Modrinth APIで実在確認済み:
  modularrouters_version=13.2.7 (Modrinth versionId wcfqOJTo、loaders:["neoforge"]、確認済み)
  jei_version=19.43.0.394 (jei-1.21.1-neoforge-19.43.0.394.jarとしてテンプレート経由で既にrun/mods/に取得済み)

初回build_run実行中(neoForge 21.1.169のNeoFormRuntimeによるMinecraft本体のダウンロード・
decompileが進行中、Vineflowerでのdecompileは初回のみで数分~十数分かかる見込み、以降はキャッシュされる)。

## 10. 移植完了・ビルド成功(2026-08-25)

前回セッション(§8・§9)からの継続で、残る全レイヤー(item/module、logic/compiled、mixin、client/GUI、
JEI連携)を実装し、`build_run`でBUILD SUCCESSFULを確認、git commit、PrismLauncherテストインスタンス
セットアップまで完了した。§8の事前検証だけでは捕捉しきれなかった追加のAPI変更が多数あり、実際の
javap検証とビルドの両方を通して初めて全容が判明した。以下に主要な発見を記録する(全て実jar/実ソース
から確認した事実、推測は含まない)。

### 10.1 ModularRouters内部設計は「Forgeの単純移植」ではなく相当の再設計を伴っていた

§8時点の想定より広範囲でAPIが変わっていた。主なもの:

- `FluidModule1.FluidDirection`(IN/OUT)→ `me.desht.modularrouters.logic.settings.TransferDirection`
  (TO_ROUTER/FROM_ROUTER)。§8.5で発見済みだったが、影響範囲は`CompiledFluidModule`系全体に及ぶ。
- `CompiledFluidModule1`/`CompiledFluidModule2`の2クラス分割 → `CompiledFluidModule`単一クラスに統合。
  `getFluidDirection()`(`TransferDirection`を返す)、`getMaxTransfer()`、`isForceEmpty()`、
  `isRegulateAbsolute()`を提供。設定値は`CompiledFluidModule.FluidModuleSettings`という
  DataComponent用recordで保持(`maxTransfer/direction/forceEmpty/regulateAbsolute`の4フィールド)。
- `TargetedModule`(クラス)→ `ITargetedModule`(インターフェース、`getTargets`/`setTargets`が
  `static`メソッドとして提供される点に注意。`getMaxTargets()`は`public default`)。
- `logic.filter.matchers.IItemMatcher` → `api.matching.IItemMatcher`に移動(ただし具象実装クラス
  `FluidMatcher`自体は`logic.filter.matchers`パッケージに残留していることをjavapで確認済み。
  「IItemMatcherだけ新パッケージに移動、実装クラスは旧パッケージのまま」という非対称な移動なので
  推測でパッケージを揃えないこと)。
- `ModuleHelper`ユーティリティクラスが完全に削除(NBTタグ操作ヘルパー自体が丸ごと不要になった)。
- `me.desht.modularrouters.core.ModDataComponents`にFLUID_SETTINGS/DISTRIBUTOR_SETTINGS等の
  DataComponentType定義が集約。`stack.getOrDefault(type, DEFAULT)`/`stack.set(type, value)`で読み書き。
- `CompiledDistributorModule`基底クラスが`isPulling()`/`getDistributionStrategy()`
  (`DistributorSettings`というDataComponent recordで裏付け、`DistributionStrategy`enumは
  ROUND_ROBIN/RANDOM/NEAREST_FIRST/FURTHEST_FIRSTでFluidRouters独自enumと完全に同一)を提供する
  ようになっており、FluidRouters側で独自に持っていた同名ロジックは丸ごと不要(削除して基底に委譲)。
- `SenderModule2`のprotectedコンストラクタが`(Item.Properties, BiFunction<...>)`の2引数に変更
  (旧: 1引数)。`ModItems.moduleProps()`(public static、`me.desht.modularrouters.core.ModItems`)
  でItem.Propertiesを取得できる。
- `ITargetedModule.getMaxTargets()`が`public default`のため、オーバーライドは`public`必須
  (`protected`にすると「弱いアクセス権限」エラー)。同様に`ITargetedModule.isRangeLimited()`
  (`public default boolean`)、`canOperateInDimension(ResourceKey<Level>)`
  (`public default boolean`、デフォルトtrue)も同様。旧Forge版の`badDimension(ResourceLocation)`
  というメソッド自体がNeoForge版には**存在しない**(全クラス・全インターフェースを横断的にgrepしても
  ゼロ件)。同じ用途は`canOperateInDimension(ResourceKey<Level>)`(戻り値の意味が逆: badDimensionは
  「ダメならtrue」、canOperateInDimensionは「使えるならtrue」)に置き換わっている。実例として
  `SenderModule3.canOperateInDimension`はディメンションブラックリストに対する`!blacklist.test(...)`
  を返す実装だった。
- `BeamData`が直接コンストラクタ(旧: `duration, targetPos, color`のような単純な3引数)から
  `BeamData.Builder`という別クラス経由のビルダーパターンに刷新。
  `new BeamData.Builder(BlockPos src, BlockPos dest, int duration, int color)`
  `.reversed(boolean)` `.withItemStack(ItemStack)` `.fade(boolean)` `.build()`という流れ。
  旧`.reverseItems()`という後からの可変メソッドは存在しない(Builder段階でreversedを確定させる)。
- `me.desht.modularrouters.client.ClientSetup` → `me.desht.modularrouters.client.ModularRoutersClient`
  にクラス名ごと変更(`keybindConfigure`/`keybindModuleInfo`という`public static KeyMapping`
  フィールドは変わらず存在)。
- `me.desht.modularrouters.network.OpenGuiMessage` → `me.desht.modularrouters.network.messages.OpenGuiMessage`
  にパッケージ移動(同様に`ModuleFilterMessage`も`network.messages`配下に移動)。
  `NetworkHandler`(旧`PacketHandler`相当)は`register(RegisterPayloadHandlersEvent)`という
  静的メソッドのみを持つシンプルなクラスになっており、送信はMod側もModularRouters側も一貫して
  `net.neoforged.neoforge.network.PacketDistributor`の静的メソッド
  (`sendToServer(payload, payload...)`/`sendToPlayer(...)`/`sendToPlayersTrackingChunk(...)`)経由。
- `client.gui.module.AbstractModuleScreen`という旧クラス名は存在せず、実際は
  `me.desht.modularrouters.client.gui.module.ModuleScreen`。`buildRegulationTextField()`は
  **引数無し**(旧: `TextFieldManager`を受け取る想定だったが、`IntegerTextField`自体のコンストラクタも
  `(Font, x, y, width, height, Range<Integer>)`に変わっており`TextFieldManager`という概念自体が
  消滅している)。`DistributorModuleScreen`(`ModuleScreen`のサブクラス)も実在確認済み。

### 10.2 `ModuleSettingsMessageMixin`は最終的に削除(§8.4で予告した通り)

`MFLocatorMixin`の`self.routerPos` → `self.routerPos()`修正だけで、`ModuleSettingsMessage.handleData`が
内部で呼ぶ`locator.getRouter(player.level())`のバグも連鎖的に解消されることをバイトコード解析で確認した
(`ModuleSettingsMessage.handleData`が`MFLocator#getRouter`を直接呼んでいるため)。そのため
`ModuleSettingsMessageMixin.java`は本体・`fluidrouters.mixins.json`の両方から削除して問題ない
(§8.4で立てた「再設計」方針よりさらにシンプルな結論になった)。同様に`RouterTankFluidHandlerItem.java`も
削除(`FluidRouterBlockEntity.getTank()`が既に`IFluidHandler`を実装しているタンク実体を返すため、
自己参照用の別ラッパークラスが元々不要だった)。

### 10.3 `build_run`実行で初めて判明した、javap検証だけでは拾いきれなかった破壊的変更群

事前のjavap/CFR検証はModularRouters側のAPIには効果的だったが、**vanilla/NeoForge本体側**の
細かいAPI変更(ModularRoutersが直接使っていないためjavap対象に含めていなかった箇所)は、
実際に`compileJava`を走らせて初めて発覚した。今後の同種移植作業では「ModularRouters側だけでなく
vanilla/NeoForge本体側のAPIも、使用箇所ごとに実際にビルドしてエラーから拾う」姿勢が必要。
2回のビルド(1回目28件のコンパイルエラー→全修正→2回目BUILD SUCCESSFUL)で確定した変更点:

- `net.neoforged.neoforge.fluids.capability.templates.FluidTank`の`writeToNBT`/`readFromNBT`が
  `(HolderLookup.Provider, CompoundTag)`の2引数に変更(旧: `CompoundTag`のみの1引数)。
  §3.3/§8.5で確認したBlockEntity本体のNBTメソッドと同じ「Provider引数追加」パターンが
  FluidTank自身にも及んでいた。
- `net.minecraft.resources.ResourceLocation`の`(String, String)`2引数コンストラクタが
  **private**に変更(旧: `@Deprecated`だが呼び出し自体は可能だった)。呼び出し側は例外なく
  `ResourceLocation.fromNamespaceAndPath(namespace, path)`への置き換えが必須(コンパイルエラーで
  検出、警告では済まなくなっている)。
- `net.minecraft.world.item.ItemStack.isSameItemSameTags(ItemStack, ItemStack)`が削除され、
  `isSameItemSameComponents(ItemStack, ItemStack)`に置き換わっている(1.20.5以降のNBT→
  DataComponent移行の一環)。
- `net.minecraft.client.gui.screens.MenuScreens.register(...)`が**private**になり、
  クライアントセットアップ内で直接呼び出せなくなった。代わりに
  `net.neoforged.neoforge.client.event.RegisterMenuScreensEvent`(MODイベントバス)を購読し、
  `event.register(menuType, screenConstructor)`で登録する方式に変更。
- `com.mojang.blaze3d.vertex.VertexConsumer`の頂点API刷新: `.color(int,int,int,int)`→
  `.setColor(int,int,int,int)`、`.normal(Matrix3f, float,float,float)`→
  `.setNormal(float,float,float)`(Matrix3f引数無しの素の法線ベクトル版)、
  `.endVertex()`は完全に削除(`addVertex(...)`呼び出し自体で頂点が確定するAPIに変更されており、
  明示的なコミット呼び出しは不要になった)。
- `net.neoforged.neoforge.client.event.RenderLevelStageEvent#getPartialTick()`の戻り値型が
  `float`から`net.minecraft.client.DeltaTracker`に変更。`float`が必要な箇所では
  `.getGameTimeDeltaPartialTick(true)`で取得する。
- `me.desht.modularrouters.client.util.ClientUtil`に`theClientWorld()`のようなワールド取得
  ヘルパーは存在しない(そもそも無かった、旧Forge版コードの側の誤り、または旧バージョンのMR API
  という可能性がある)。`Minecraft.getInstance().level`を直接使えばよい。
- 同様に`me.desht.modularrouters.client.util.GuiUtil`から`xlateAndSplit(String, Object...)`
  ヘルパーが削除されている(現行の`GuiUtil`は`drawFrame(...)`のみを持つ極小クラスになっている)。
  翻訳文字列の複数行分割が必要な箇所は`Component.translatable(key, args).getString()`を
  自前で`"\n"`split する形に置き換える。
- `net.minecraft.core.DefaultedRegistry<T>`(例: `BuiltInRegistries.FLUID`)に`getValue(ResourceLocation)`
  というメソッドは無く、`Registry`インターフェース由来の`get(ResourceLocation)`を使う
  (`getKey(T)`の逆引きに相当するメソッド名の対称性が取れていない点に注意)。
- `me.desht.modularrouters.block.ModularRouterBlock`(FluidRouterBlockの直接の親)がオーバーライド
  している`useWithoutItem`/`onRemove`/`getAnalogOutputSignal`/`getSignal`/`getDirectSignal`/
  `neighborChanged`は全て`public`(vanillaの`Block`クラス自体は`protected`で宣言している
  メソッド群だが、ModularRouterBlock側で`public`に強めているため、FluidRouterBlock側の
  オーバーライドも`public`に合わせる必要がある。「protectedのまま」では「より弱いアクセス権限への
  変更」としてコンパイルエラーになる)。
- `me.desht.modularrouters.item.upgrade.UpgradeItem`を要求する`getUpgradeCount(UpgradeItem)`
  に対し、DeferredRegisterで`DeferredHolder<Item, Item>`という素の`Item`型で登録していると
  `.get()`が`Item`型を返してしまい引数として渡せない(コンパイルエラー)。該当アイテムの登録は
  `DeferredHolder<Item, TankUpgrade>`のように具象型を型引数に明示する必要がある
  (`DeferredRegister<Item>.register(String, Supplier<? extends I>)`の型推論を効かせるため)。

### 10.4 最終状態(§10時点)

- ビルド: `build_run`(targetId `fb716bbb-92ad-47a8-a57c-2d6ada319dea`)で **BUILD SUCCESSFUL**
  (compileJava/processResources/jar/assembleまで全て成功、警告のみ3件・エラー0件)。
- Git: ブランチ`neoforge/1.21.1`にコミット済み(50ファイル変更、コミットメッセージに
  変更概要を記載)。
- PrismLauncher: `project.generatePrismInstance`でインスタンス`FluidRouters-NeoForge-1.21.1`を
  新規生成し、`project.setTargetPrismInstanceId`でTargetに紐付け、`project.syncPrismInstanceMods`で
  直近成功ビルドのFluidRouters本体jar・ModularRouters(必須依存)・テンプレート同梱Mod
  (Mekanism/AE2/JEI/JourneyMap等)を同期済み(未解決・非互換依存は0件)。実機起動・GUI操作等の
  §6チェックリスト後半は、この文書の更新時点ではユーザー自身による実機確認待ち。
- 未検証のまま残った項目(ビルドは通るが動作未確認、次回の実機テストで要確認):
  - resource側(lang/models/textures/recipes)は今回一切手を入れていない
    (Forge版からのコピーのままだが、ローダー非依存のJSON形式のため低リスクと判断し後回しにした)。
  - JEIのゴーストイングリディエント処理(`FluidModuleGhostIngredientHandler`/
    `FluidModuleGhostTarget`)はJEI NeoForge版の実jarでの`ITypedIngredient`/`IGhostIngredientHandler`
    API検証をこのセッションでは行っていない(JEI jar未取得のため、コンパイルは通ったがAPI互換性は
    未検証)。
  - `@EventBusSubscriber`(`net.neoforged.fml.common.EventBusSubscriber`)の具体的な使用パターンは
    姉妹プロジェクトAE2CraftPriorityでの使用実績が無く未検証のまま採用しているが、実際に
    `BUILD SUCCESSFUL`になっていることからコンパイル・アノテーション処理レベルでは正しいことが
    確認できた(実行時の登録動作自体は実機起動時に要確認)。

## 11. 実機自動起動・自動参加の完全成功(2026-08-25、ユーザー指示「そちらから自動参加で起動してください」への対応)

§10完了直後、`project_launchServerAndAutoJoin`による自動起動を試みたところ、複数の独立した障害が
直列していることが判明した。全て実機ログ・実ファイルから確認した事実であり、推測は含まない。
最終的に**`JOINED`(クライアントのサーバー参加成功)を実機で確認済み**。

### 11.1 障害1: NeoForge loaderVersionの不整合(mc-moddevレジストリが古いまま)

**症状**: `project_launchServerAndAutoJoin`が`SERVER_START_TIMEOUT`。サーバーログに
`net.neoforged.fml.ModLoadingException`。`jei`が要求する`neoforge [21.1.238,)`、`modularrouters`が
要求する`neoforge [21.1.181,)`に対し、Target設定のloaderVersionは`21.1.169`で両方とも満たしていなかった。

**原因**: mc-moddevのtoolchainレジストリ(`toolchain_listLoaderVersions`)に登録された
NEOFORGE/1.21.1の「最新・推奨」版が`21.1.169`のまま(登録日2026-07-29から更新されておらず、
実際のNeoForge配布(`maven.neoforged.net`)は`21.1.248`まで進んでいた)。

**対処**:
1. `maven.neoforged.net`の実配布を確認し、1.21.1向け最新が`21.1.248`であることを確認。
2. `toolchain_registerLoaderVersion`で`21.1.248`(isLatest=true)を新規登録。
3. リポジトリの`gradle.properties`の`neoforge_version`を`21.1.169`→`21.1.248`に変更
   (`neoforge_version_range`の下限は`21.1.169`のまま維持、エンドユーザー向けの互換範囲は
   広く保つのが適切なため)。
4. 対応するPrismLauncherインスタンス(`FluidRouters-NeoForge-1.21.1`)の`mmc-pack.json`内の
   NeoForgeコンポーネントバージョンも同じく`21.1.248`へ直接編集(`project_generatePrismInstance`は
   既存ファイルを上書きしない仕様のため、既生成済みインスタンスの手動編集が必要だった)。
5. 検証ビルド実行→BUILD SUCCESSFUL(21.1.248でも新規コンパイルエラーは発生しなかった)。

**教訓**: mc-moddevのtoolchainレジストリの「最新・推奨」フラグは自動更新されない。長期間
(今回は約1ヶ月)経過したプロジェクトを再開する際は、実際の配布状況と突き合わせて確認すること。

### 11.2 障害2: mc-moddevのTarget自体が持つloaderVersionフィールドは、上記手動編集の対象外

**症状**: 障害1の対処後、DEVRUN方式では正常にJOINEDまで到達できたが、その後serverKind=PACKAGEDへ
切り替えて再検証したところ、新規プロビジョニングされたPACKAGEDサーバーが再び`21.1.169`で起動し、
同じ`ModLoadingException`(今回は`mekanism`が要求する`[21.1.194,)`も追加で不足)が発生した。

**原因**: PACKAGEDサーバーの新規プロビジョニングは、mc-moddevの`toolchain`レジストリの
`isRecommended`フラグや、リポジトリの`gradle.properties`(これはGradleビルド/DEVRUN方式にしか
効かない)ではなく、**Target自体のDBレコードが持つ`loaderVersion`フィールド**(`project_listTargets`
で確認できる値、今回は`21.1.169`のまま)を直接参照して専用サーバーをインストールしていた。

このTarget.loaderVersionフィールドを直接更新する専用ツールは調査した範囲で見当たらなかった
(`project_setTargets`は`project_addTarget`のエラー条件から見て`(loader, mcVersion, loaderVersion)`の
組み合わせをTargetの同一性キーとして扱っている可能性が高く、loaderVersionだけを変更する目的で
使うと既存Targetの削除→新規Target作成という扱いになり、`sourceSetPath`/`gitBranch`/
`prismInstanceId`/依存Mod紐付け等のTarget紐付け情報が全て失われるリスクがあるため、この検証では
未使用のまま据え置いた)。

**教訓**: NeoForgeバージョンを変更する際は、(1)リポジトリの`gradle.properties`、(2)対応
PrismLauncherインスタンスの`mmc-pack.json`、(3)`toolchain`レジストリの`isRecommended`/`isLatest`、
(4)**Target自体のDBレコードのloaderVersion**、という最低4箇所の一貫性を意識する必要がある。
今回は(4)を変更する安全な手段が無かったため、後述の通りPACKAGED方式は諦めDEVRUN方式に回帰した。

### 11.3 障害3: マルチプレイヤー初回警告ダイアログがクライアントの自動接続を無言でブロック

**症状**: 障害1対処後、クライアントは正常に起動しMod読み込みも成功、メインメニュー相当の状態
まで到達した後、`ConnectScreen`のログ(`Connecting to ...`)が一切出力されないまま数分間フリーズした
ように見えた(プロセス自体は生存・CPU消費もありハングではなかった)。

**原因**: 新規PrismLauncherインスタンス(このセッションで初めて実際に起動された)には`options.txt`
自体が存在せず、Minecraft本体の「マルチプレイヤー初回利用時の注意書き」ダイアログ
(`joinedFirstServer`フラグで制御)が一度も承諾されていない状態だった。このダイアログは
`--quickPlayMultiplayer`等の自動接続フローの手前で表示され、人間がクリックするまで進行がブロックされる
(ダイアログ表示自体はログに出力されないため、ログだけを見ると「何もせず固まっている」ように見える)。

**対処**: PrismLauncherインスタンスの`minecraft/options.txt`に`joinedFirstServer:true`を追加(ファイル
自体が存在しなかったため新規作成)。これにより次回起動時にダイアログがスキップされ、実際に
`ConnectScreen: Connecting to localhost, 40001`のログが出力されるようになった。

**教訓**: 新規作成したPrismLauncherインスタンスで自動参加(quickplay系)を使う場合、初回起動前に
`options.txt`へ`joinedFirstServer:true`を仕込んでおくと、この種の「ログに何も残らない停止」を
未然に回避できる。

### 11.4 障害4: クライアントがlocalhostをIPv6解決しConnection refused(既知障害・known-issue 459d740f)

**症状**: 障害3対処後、クライアントは実際に接続を試行するようになったが、
`io.netty.channel.AbstractChannel$AnnotatedConnectException: Connection refused: getsockopt:
localhost/[0:0:0:0:0:0:0:1]:40001`で失敗(`CLIENT_JOIN_FAILED`)。

**原因**: known-issue(issueNumber 14、id 459d740f、既にRESOLVED登録済み)と完全に同一のパターン。
Windows側のJavaクライアントが`localhost`をIPv6(`[::1]`)優先で解決するが、mc-moddevのポート転送は
IPv4のみ受け付けているため拒否される。

**対処**: 既存known-issueの対処法通り、PrismLauncherインスタンスの`instance.cfg`に
`OverrideJavaArgs=true`・`JvmArgs=-Djava.net.preferIPv4Stack=true`を追加。

**教訓**: `known-issue_search`は本文検索(title/symptom/rootCause/fix)なので、遭遇したエラー文言
(今回は"Connection refused"や"IPv6")そのままで検索すればヒットする。今回のように新しい障害を
2つ発見・記録した後でも、必ず先に`known-issue_search`で過去事例を確認する価値があることを再確認した。

### 11.5 障害5: DEVRUNサーバーとPrismLauncherクライアントのMod構成不一致

**症状**: 障害4対処後、クライアントは実際にサーバーへ接続したが直後に切断。
`Channel [mekanism:batch_security] failed to connect`、`Incompatible client! Please use NeoForge 21.1.248`
というエラー。

**原因**: DEVRUN方式のサーバー(Gradle経由、実体は`build.gradle`のcompileOnly/implementation依存のみ)は
FluidRouters本体+JEI+ModularRoutersの3Modしか読み込んでいないのに対し、PrismLauncherクライアント側は
Projectテンプレート(`ccde8380-...`)由来のMekanism/AE2/Curios/JourneyMap/FunctionalStorage/Jade/
MouseTweaks/GuideME/Titaniumも全て同期済みだったため、FMLのMod構成ネゴシエーションで拒否された。
これは姉妹プロジェクトでの既知パターン(known-issue #29/#37/#47/9c78ee7bと同系統)。

**検討した2つの解決策**:
- (A) serverKind=PACKAGED(本番相当・クライアントと同じMod一式を含むサーバー)へ切り替える
  → §11.2の通りloaderVersion不整合で頓挫(Target.loaderVersionを安全に更新する手段が無い)。
  加えてPACKAGED方式は既知障害(issueNumber 47/9c78ee7b)により、Target自身のビルド成果物jar
  (fluidrouters-0.1.0.jar)がmodsフォルダへ自動配置されないため、追加の手動コピー対応も必要になる。
- (B) PrismLauncherクライアント側からテンプレート付随の重量級companionMod(AE2/Mekanism等)を
  外し、DEVRUNサーバーの実際のMod構成(FluidRouters+JEI+ModularRoutersのみ)に合わせる。

FluidRouters自体はAE2/Mekanism等への統合機能を一切持たない(ModularRoutersの正規アドオンとして
液体転送機能のみを提供)ため、これらのcompanionModはFluidRoutersの実機デバッグに必須ではないと
判断し、**(B)を採用した**。**ただし2026-08-25、ユーザーからMekanism再導入の要望があり、§12.3の通り
方針を修正している。**

**対処**: PrismLauncherインスタンスの`minecraft/mods/`から、AE2/Curios/FunctionalStorage/GuideME/
Jade/JourneyMap/Mekanism/MouseTweaks/Titaniumの9jarを`_disabled_companion_mods/`サブフォルダへ
退避(削除ではなく移動、いつでも復元可能)。これによりクライアントのMod構成が
FluidRouters+ModularRouters+JEIの3つのみとなり、DEVRUNサーバーと完全に一致した。

**教訓**: PrismLauncherクライアントとDEVRUNサーバーのMod構成は必ず一致させる必要がある。
Projectテンプレートの付随Mod(他の姉妹プロジェクトとの共用目的)は、対象Mod自体がそれらに
依存/統合していない限り、DEVRUNでの実機テストにおいてはむしろ障害要因になる。将来AE2やMekanism
との連携機能をFluidRoutersに追加する場合は、その時点でPACKAGED方式への切り替え
(§11.2の課題を解決した上で)を検討する。

### 11.6 最終確認

上記5つの障害を全て解消した状態で`project_launchServerAndAutoJoin`(serverKind=DEVRUN、既存の
サーバーインスタンス`c2149378-0ff1-4dad-ac7e-69b7647561e0`を再利用)を再実行した結果:

```
status: JOINED
message: クライアントがサーバーへの接続に成功しました:
  [25Aug2026 12:39:54.432] [Render thread/INFO] [net.minecraft.advancements.AdvancementTree/]:
  Loaded 2 advancements
```

実機でのデバッグが可能な状態になったことを確認した。§6チェックリストの残り項目
(FluidRouter設置・各モジュール動作・Camouflage・JEIフィルター・その場設定・クロスディメンション転送)
は、この時点ではユーザー自身による実機操作での確認待ち。

### 11.7 未解決のまま残った課題(将来の参考用)

- Target自体のDBレコードが持つ`loaderVersion`フィールドを、既存の紐付け(sourceSetPath/gitBranch/
  prismInstanceId/依存Mod等)を維持したまま安全に更新する専用ツールが無い(§11.2)。将来
  PACKAGED方式でのテストが必要になった場合、この制約を先に解決する必要がある。
- PACKAGEDサーバーはTarget自身のビルド成果物jarをmodsフォルダへ自動配置しない
  (issueNumber 47/9c78ee7b、既知障害として登録済み、本プロジェクトでは実際に踏んではいないが
  §11.2解決後に再度PACKAGED方式を試す際は必ず該当する)。
- companionMod(AE2/Mekanism等)を退避した状態のPrismLauncherインスタンスは、今後
  `project_syncPrismInstanceMods`を再実行するとテンプレート経由でこれらのMod jarが
  mods/フォルダに復元される可能性がある。再度DEVRUNでの実機テストを行う際は、
  syncPrismInstanceMods実行後に`_disabled_companion_mods/`への再退避が必要になる場合がある。
  **→ §12.3の通り、実際にこの想定通りの事象が発生し対処した。**

## 12. テクスチャ修正・Iキー説明文実装・Mekanism再導入(2026-08-25)

ユーザーから実機スクリーンショット(クリエイティブインベントリタブ)を添えて3件の指摘・要望があり、
全て対応しビルド成功・実機起動確認(JOINED)まで完了した。以下、全て実ファイル・実jarのデコンパイル
結果から確認した事実に基づく(推測実装なし)。

### 12.1 アイテムテクスチャの表示不良(初回対応、§12.4で方針変更)

**症状**: スクリーンショットで、Puller/Senderモジュール類のアイコンが「詳細を欠いた単色の円」のように
見えていた。

**調査**: `models/item/*.json`を確認したところ、登録済みアイテムID(`ModItems.java`)と1:1で対応する
正規のモデルファイル群とは別に、アンダースコアの有無だけが異なる紛らわしい名前のオーファンな
モデルファイル(`fluid_puller_module2.json`等、登録アイテムのIDと一致しないため実際には一切
参照されていない)が混在していたが、これは表示不良の直接原因ではなかった(削除はしたが実害はない
クリーンアップ)。

実際の原因は、`fluid_puller_module_1/2.png`・`fluid_sender_module_1/2/3.png`の5枚のテクスチャ自体に
あった。FluidRoutersのアイテムモデルはModularRouters本家と同じ3レイヤー合成方式
(`layer0=modularrouters:item/module/module_layer0`(角の装飾)、
`layer1=modularrouters:item/module/module_layer1`(本家の灰色フレーム)、
`layer2=fluidrouters:item/<アイコン>`(独自グリフ))を採用しているが、この5枚のlayer2テクスチャは
**本家の灰色フレームとは異なる青色の枠を独自に描き込んだ状態**で作られていた。3レイヤーを実際に
合成してみると(Python/PILで本家jarから抽出したmodule_layer0/1と実際に合成し画像として確認)、
本家の灰色フレームの上に色の違う青枠が二重に重なり、内側の小さな矢印状グリフがほとんど視認できない
「にじんだ色の塊」に見えることを画像として確認した。一方、同じ3レイヤー方式を使う
`fluid_void_module.png`・`fluid_distributor_module(_pull).png`は透過背景のみでグリフを描いており、
合成しても本家フレームと綺麗に重なることも確認した(=本来あるべき正しい作り方)。

**初回対処(その後§12.4で撤回)**: 問題の5枚(`fluid_puller_module_1/2.png`、`fluid_sender_module_1/2/3.png`)
を、`fluid_void_module.png`等と同じ「透過背景+グリフのみ」の方式で、水滴+漏斗形矢印モチーフの新規デザイン
として描き直した。実際に本家frame(module_layer0/1)と合成した画像で透過・視認性を確認し、`build_run`で
BUILD SUCCESSFULも確認したが、**ユーザーから「本Mod(FluidRouters)自身のForge 1.20.1版が既に持っている
テクスチャをそのまま使ってほしい」という指示があり、新規デザインは採用せず§12.4の対応に切り替えた**。

あわせて、実害のなかったオーファンモデルファイル3件(`fluid_puller_module2.json`、
`fluid_sender_module2.json`、`fluid_sender_module3.json`、いずれもアンダースコア無し版)を削除した
(この削除自体は§12.4以降も有効なクリーンアップとして維持)。

### 12.2 「I」キー説明文(ModularRouters本家の機能)の実装

**調査**: ModularRouters本家jarをjavap/CFRで解析し、実装の全容を確認した。「Iキーで見れる説明」は
専用の画面や特別な仕組みではなく、**アイテムのツールチップ(ホバー説明文)の一部**として実装されている:

- `me.desht.modularrouters.item.MRBaseItem.appendHoverText`が全モジュール/アップグレード/オーグメント
  アイテムの共通基底として存在し、`ModularRoutersClient.keybindModuleInfo`というKeyMapping
  (デフォルトキー: bipush 73 = ASCIIコード73 = 'I'、バイトコードで実際に確認済み)を
  ホールド中かどうかで表示内容を切り替える:
  - **Iキーを押している間**: `addUsageInformation`(そのアイテムの使い方の一般説明、
    lang key `<namespace>.itemText.usage.item.<path>`から取得)を表示
  - **Shiftキーを押している間(Iキーは押していない)**: `addExtraInformation`(サブクラスごとの
    個別実装、現在の設定値等)+「Iキーで使い方説明」のヒント行
  - **どちらも押していない**: 「Shift+Iキーでもっと詳しく」のヒント行のみ
- FluidRoutersの各アイテムクラス(`FluidPullerModule`等)は、ModularRouters本家の実クラス
  (`FluidModule1`/`FluidModule2`/`SenderModule2`/`VoidModule`/`UpgradeItem`/`AugmentItem`、
  いずれも継承チェーンの末端は`MRBaseItem`)を直接継承しているため、上記の仕組み自体は
  **コード変更ゼロで既に完全に動作している**ことをクラス階層のjavapで確認済み(全継承チェーンを
  実際に検証: `AugmentItem`/`UpgradeItem`は`MRBaseItem`を直接継承、`ModuleItem`(`FluidModule1`等の
  親)も`MRBaseItem`を直接継承)。

**本当の原因**: 「Iキー説明」用のlang key(`fluidrouters.itemText.usage.item.<path>`、
`ResourceLocation.getNamespace()+".itemText.usage.item."+getPath()`という本家のキー生成ロジックを
実測して特定)が、FluidRoutersのlangファイルに一件も存在していなかった。このため、Iキーを押しても
未翻訳の生キー文字列がそのまま表示される(実質「説明が実装されていない」ように見える)状態だった。
なお`tooltip.fluidrouters.*`という既存のlang keyは、ソースコード全文検索の結果どこからも参照
されていない**オーファンな未使用キー**であることも判明した(実装時の下書きが本来のShiftツールチップ
[`addExtraInformation`]に接続されないまま残っていたと見られる)。

**対処**: `en_us.json`/`ja_jp.json`双方に、Puller/Sender(Mk1〜3)/Distributor/Void/TankUpgrade/
BalancerAugmentの各アイテムについて`fluidrouters.itemText.usage.item.<path>`キーを追加した。
内容は本家のFluidModule系アイコン説明文と同じ簡潔な機能説明調とし、既存の(未使用だった)
`tooltip.fluidrouters.*`で既に検証済みだった正確な仕様情報(内蔵タンク容量1000mB/最大56個、
Distributorの最大8ターゲット、Sender Mk3のディメンション無制限、等)を転記して不整合を避けた。

`build_run`でBUILD SUCCESSFUL確認済み。実機での最終的な表示確認はユーザー待ち。

### 12.3 Mekanism再導入

**背景**: §11.5でMekanismを含む9個の同梱Modを「DEVRUNサーバー(FluidRouters+JEI+ModularRoutersのみ)
とクライアントのMod構成を一致させる」ためにクライアント側で無効化していた。ユーザーから
Mekanismの再導入を求められたため、無効化とは逆に「サーバー側にもMekanismを追加してMod構成を
一致させる」方針を採用した(AE2等の他8個については、FluidRoutersが統合機能を持たないため
今回は対象外とし、無効化を維持)。

**対処**:
1. `dependency_searchModVersions`(Modrinth、mcVersion=1.21.1)でMekanismの実在バージョンを確認し、
   クライアントに既に導入されていた`10.7.19.85`がそのままMinecraft 1.21.1向けに存在することを確認。
2. `gradle.properties`に`mekanism_version=10.7.19.85`を追加、`build.gradle`の`dependencies`ブロックに
   `runtimeOnly "maven.modrinth:mekanism:${mekanism_version}"`を追加(FluidRouters側にMekanism APIへの
   コンパイル時依存は無いため`runtimeOnly`のみで足りる)。
3. `build_run`でBUILD SUCCESSFUL確認(ただし`runtimeOnly`はcompileJava/jarタスクの入力に影響しないため、
   この時点では実際に依存解決されたかまでは検証できていない点に注意。後述の通り実際のサーバー起動で
   初めて検証された)。

**新たに発覚した問題(§11.7で事前に警告していた事象が実際に発生)**: `project_launchServerAndAutoJoin`は
サーバーが既に稼働中の場合、既存プロセスをそのまま使い回す(Gradleビルド成果物の再反映は行われない)
一方で、クライアント側は起動前に`project_syncPrismInstanceMods`相当の同期処理を自動的に行うらしく、
これによって§11.5で`_disabled_companion_mods/`へ退避していた9個のcompanionMod(Mekanism含む)が
Projectテンプレート経由で**全て**クライアントのアクティブな`mods/`フォルダへ復元されてしまった
(`Get-ChildItem`で実機確認)。結果、クライアントは9個の同梱Modを持つ一方、サーバー(まだ古いプロセスの
まま)はMekanism抜きの4Mod構成のままとなり、`Channel [mekanism:batch_security] failed to connect`
という新たなMod構成不一致で`CLIENT_JOIN_TIMEOUT`になった。

**最終対処**:
1. Mekanism以外の8個(AE2/Curios/FunctionalStorage/GuideME/Jade/JourneyMap/MouseTweaks/Titanium)を
   クライアントの`mods/`から再度削除(`_disabled_companion_mods/`に同名ファイルが既にあるため実質的に
   重複削除、Mekanismのみアクティブな状態に整理)。
2. `instance_stop`で稼働中の古いDEVRUNサーバープロセスを明示的に停止(`project_launchServerAndAutoJoin`
   はサーバーが稼働中だと既存プロセスを再利用し、新しいGradle依存を反映しないため)。
3. `project_launchServerAndAutoJoin`(DEVRUN)を再実行し、新規に起動したサーバーのMod Listに
   `Mekanism 10.7.19 (mekanism)`が実際に含まれていることをログで確認、クライアントのMod Listとも
   一致することを確認。
4. 結果: `status: JOINED`(2026-08-25 13:23実機時刻、advancements読み込みログで到達確認)。

**教訓(§11.7の予言の裏付けと追加の教訓)**:
- §11.7で予告した「companionMod退避後にsyncPrismInstanceModsを再実行すると復元される」という
  リスクは、`project_launchServerAndAutoJoin`呼び出し自体の内部処理としても発生することが実証された。
  同様の再無効化が必要になる操作は、このツール呼び出し一回でも起こりうると想定すること。
- `project_launchServerAndAutoJoin`は既存の稼働中サーバーインスタンスを自動的には再起動しない
  (`onAlreadyRunningClient`パラメータはクライアント側の挙動のみを制御し、サーバー側の
  「既存プロセスの扱い」を明示的に制御するオプションは無い)。Gradle依存やコードを変更した後に
  再検証する場合は、`instance_checkStatus`で稼働状況を確認し、稼働中であれば`instance_stop`
  (だめなら`instance_kill`)で明示的に停止してから`project_launchServerAndAutoJoin`を呼ぶこと。
- `runtimeOnly`依存の追加は`compileJava`/`jar`/`assemble`タスクの入力(UP-TO-DATE判定)に影響しない
  ため、`build_run`(`gradle build`相当)がBUILD SUCCESSFULになったことは「依存が実際に解決できる」
  ことの証明にはならない。ランタイム依存を実際に検証するには、サーバー/クライアントの実起動
  (`project_launchServerAndAutoJoin`)まで行う必要がある。

### 12.4 テクスチャ方針の最終変更: Forge 1.20.1版の実テクスチャをそのまま流用

**経緯**: §12.1で新規デザインの droplet+arrow アイコンに差し替えたが、ユーザーから
「アイテムのテクスチャは本Modの1.20.1のテクスチャを利用してください」という指示があった。
つまり新規デザインではなく、**FluidRouters自身のForge 1.20.1版が既に持っている実テクスチャを
そのままNeoForge 1.21.1版に移植する**方針が正しい対応だった。

**確認**: Forge 1.20.1版
(`Z:\Claude\Projects\MinecraftMods\FluidRouters\Forge\1.20.1\src\main\resources\assets\fluidrouters\
textures\item\`)の`fluid_puller_module_1.png`(324バイト)/`fluid_puller_module_2.png`(349バイト)/
`fluid_sender_module_1.png`(313バイト)/`fluid_sender_module_2.png`(338バイト)/
`fluid_sender_module_3.png`(362バイト)の5ファイルを対象と特定した。1.20.1版のモデルJSON
(`models/item/fluid_puller_module.json`等)を確認したところ、NeoForge 1.21.1版と全く同じ
3レイヤー合成方式(`layer0=modularrouters:item/module/module_layer0`、
`layer1=modularrouters:item/module/module_layer1`、`layer2=fluidrouters:item/<同名ファイル>`)を
採用していることを確認した(レイヤー構成に差異が無く、単純なファイルコピーで意図通りの表示になる
ことが確認できた)。

**対処**: 上記5ファイルを、Forge 1.20.1版のパスからNeoForge 1.21.1版の対応するテクスチャパス
(`Z:\Claude\Projects\MinecraftMods\FluidRouters\NeoForge\1.21.1\src\main\resources\assets\fluidrouters\
textures\item\`、同名5ファイル)へそのままコピーして上書きした(§12.1で作成した新規デザインの
droplet+arrowアイコンを完全に置き換え)。ファイルサイズ・更新日時が1.20.1版の原本と一致していることを
コピー後に確認済み。`build_run`でBUILD SUCCESSFUL確認、`project_launchServerAndAutoJoin`で
サーバー再起動・クライアント再接続まで実施し、実機反映を確認した(詳細な起動結果は本節末尾を参照)。

**教訓**: 「移植」作業では、既存の1.20.1版アセットをそのまま使うのがデフォルトの正解であり、
新規デザインを作るのは既存アセットに実害のある不具合があると確認できた場合のみに限るべきだった。
§12.1の時点で「本家フレームとの色不整合」という不具合自体は正しく特定できていたが、その修正手段として
「新規デザインする」のではなく「1.20.1版オリジナルの実テクスチャ自体に同じ問題があるかどうかを先に
確認する」べきだった。今回は問い合わせの結果、1.20.1版オリジナルはそのまま正しく機能する前提のもの
だった(§12.1の視認性問題の分析自体は、恐らく1.20.1版オリジナルではなくその後の編集版のテクスチャを
対象にしていた可能性が高いが、この点はコピー元ファイルの履歴までは確認していない)。

## 13. テクスチャ表示不良の真因判明・修正: ItemColorフォールバック値のアルファチャンネル欠落(2026-08-25)

§12.4でForge 1.20.1版の実テクスチャへ差し替えた後も、ユーザーから「textureが適用されていません」
「まだ単色の塊に見える」という報告が続いた。実機スクリーンショット(クリエイティブタブ、FluidRouters側
とModularRouters本家側の両方)を提供してもらい、javap/CFRによるバイトコード検証を積み重ねて根本原因を
特定した。以下は全て実際のバイトコード・実ソースから確認した事実であり、推測は含まない。

### 13.1 誤った仮説(棄却済み): 名前空間を跨いだテクスチャ参照の失敗

最初に立てた仮説は「FluidRoutersのアイテムモデルが`modularrouters:item/module/module_layer0/1`という
**他Mod(ModularRouters)の名前空間のテクスチャ**を`layer0`/`layer1`として参照しており、NeoForge 1.21.1の
リソース/モデル読み込みパイプライン上でこの名前空間跨ぎの参照が何らかの理由で静かに失敗している」という
ものだった。この仮説は以下の検証により**明確に棄却**した:

- サーバーログで`mod/modularrouters`が`mod/fluidrouters`より前にロードされていることを確認し、
  ロード順序起因の問題ではないことを確認。
- ModularRouters本家自身の`models/item/puller_module_1.json`・`fluid_module.json`をjavap/実ファイル
  確認したところ、本家自身も全く同じ`item/generated`+`layer0/1/2`の3レイヤー合成方式を採用しており、
  かつ本家のクリエイティブタブでは正しく詳細なアイコンが表示されている(ユーザー提供スクリーンショットで
  確認)。モデル構造自体に名前空間跨ぎ由来の欠陥があるなら本家側も同様に破綻するはずだが、実際には
  本家側だけが正常に見えていたため、モデル構造そのものは無関係と判断した。
- PIL(`alpha_composite`)で実際のテクスチャファイル(本家jarから抽出した`module_layer0/1.png`+
  FluidRoutersの各`layer2`テクスチャ)をlayer0→layer1→layer2の順で静的合成したところ、完全に正常な
  詳細アイコンが再現された。これは「テクスチャファイル自体・モデルJSON構造自体には問題がない」ことを
  示す一方、静的なPIL合成はゲームエンジンのランタイムtint処理(ARGB乗算)を再現しないため、
  「実機でだけ再現する何らかのランタイム処理」が真因である可能性を示唆していた。

### 13.2 真因の特定: `ClientModEvents.onRegisterItemColors`のフォールバック値がアルファ0

ユーザー提供の2枚のスクリーンショットを比較したところ、FluidRouters側の7アイテム(Puller/Sender
Mk1〜3・Distributor・Void)は、**内側のグリフも角の装飾も一切見えず、ModularRouters本家のグレーの
フレーム(layer1)だけが単色でべったり見えている**状態だった。この「フレームだけが見えて中身が
見えない」という現象を手掛かりに、FluidRoutersのソース全体を`"render"`でgrepしたところ、
`client/ClientModEvents.java`の`onRegisterItemColors`メソッドに到達した。

このメソッドはFluidRoutersの3レイヤーアイテム7種に対し`ItemColor`ハンドラを登録しており、
実装は次の通りだった(修正前):

```java
event.register((stack, tintIndex) -> {
    if (tintIndex == 1) {
        if (stack.getItem() instanceof me.desht.modularrouters.core.ModItems.ITintable t) {
            return t.getItemTint().getRGB();
        }
    }
    return 0xFFFFFF;
}, items);
```

`tintIndex == 1`(layer1、本家フレーム)のときはModularRouters本家の`ITintable#getItemTint()`で
正しく色付けしているが、`tintIndex`が0(layer0、角の装飾)または2(layer2、FluidRouters独自の
グリフ)のときは無条件に`0xFFFFFF`を返していた。

Minecraftの`item/generated`レイヤー合成は、`ItemColor`が返すARGB int値のアルファチャンネル
(最上位バイト)を**そのレイヤーの描画アルファに直接乗算する**。`0xFFFFFF`はJavaのint literalとして
解釈すると上位バイトが`0x00`(アルファ0=完全透明)になるため、layer0とlayer2が**完全に透明として
描画され、layer1(本家フレーム、正しくtintされ不透明)だけが見える**という、まさに報告された症状と
一致する結果になる。

比較のため、ModularRouters本家の`ColorHandlers.class`(javap/CFRで実際に確認)・`TintColor.class`
(同)を検証したところ、本家は同じフォールバック用途に`TintColor.WHITE.getRGB()`(`= 0xFFFFFFFF`、
アルファ0xFF=完全不透明の白)を使っており、`0xFFFFFF`(アルファ省略形)ではなく明示的に不透明な
白を返していることを確認した。また`FluidDistributorModule.java`の`TINT_COLOR = new TintColor(240,
240, 60)`(黄系)が、ユーザースクリーンショットで見えていたDistributorモジュールの黄色い塊と
正確に一致することも確認し、診断の正しさを裏付けた。

### 13.3 修正

`ClientModEvents.java`の`onRegisterItemColors`内、フォールバック値`return 0xFFFFFF;`を
`return 0xFFFFFFFF;`(アルファ0xFF、完全不透明の白)に変更した。これによりtintIndex 0/2は
「見た目上の色変化なし(元テクスチャそのまま)」で不透明に描画されるようになり、tintIndex 1
(本家フレーム)は従来通り`ITintable`による色付けが適用される。

なお`onRegisterBlockColors`メソッド内の別の`return 0xFFFFFF;`(FLUID_ROUTERブロックのカモフラージュ
tint用フォールバック)は、ブロックのtintはアイテムのレイヤー合成と異なりアルファチャンネルの扱いが
同じ意味を持たないため、意図的に変更せず据え置いた。

`git diff`でこの1行のみの変更であることを確認済み(コメント追加なし)。`build_run`でBUILD SUCCESSFUL
確認、`instance_stop`→`project_launchServerAndAutoJoin`でサーバー再起動・クライアント再接続を実施し、
`JOINED`を実機で確認済み。実機での最終的な見た目確認(グリフ・角の装飾が正しく表示されるか)は
ユーザー待ち。

### 13.4 教訓

- 「フレームだけ見えて中身が見えない」「単色の塊に見える」というスクリーンショット上の症状は、
  テクスチャファイルやモデルJSON構造の欠陥よりも先に、`ItemColor`ハンドラのアルファチャンネルを
  疑うべき兆候だった。特に3レイヤー以上の`item/generated`合成モデルで、一部レイヤーだけが
  正常に見え他が消えている場合は、まずこのパターンを疑う。
- `0xFFFFFF`(6桁の16進数リテラル)は「不透明な白」の意図で書かれることが多いが、Javaの`int`
  literalとしては上位バイト(アルファ)が`0x00`になるため、`ItemColor`/`ItemTintHandler`のような
  ARGBを直接返すAPIの文脈では**意図と正反対の「完全透明」**になる。不透明白を意図する場合は必ず
  `0xFFFFFFFF`(8桁、またはJavaの`-1`)と明示的に書く。
- 静的な画像合成(PIL等)によるシミュレーションは「テクスチャ・モデル構造自体」の検証には有効だが、
  ゲームエンジンのランタイムtint処理(ARGB乗算)を再現しないため、「実機だけで起きる表示不良」の
  切り分けには限界がある。今回のように、症状の再現条件を絞り込めない場合は、ソース全体を挙動に
  関連しそうなキーワード(今回は`"render"`)でgrepし、実際にランタイムでtint/color処理を行っている
  コード自体をjavap/デコンパイルと突き合わせて確認するアプローチが有効だった。
- 誤った仮説(名前空間跨ぎのテクスチャ参照失敗)を検証するために費やした調査(ログのロード順序確認、
  本家モデルJSONとの比較)も、結果的に「モデル構造自体は正常」という消去法の材料として無駄には
  ならなかった。ただし、より早い段階で「フレームだけ見えている」という症状の特異性(全レイヤーが
  等しく破綻しているのではなく、特定のtintIndexだけが破綻している)に着目していれば、ItemColor
  ハンドラの検証にもっと早く到達できた可能性がある。

## 14. Jade再導入・吸引/送出モジュールの流体転送不具合の根本原因判明と修正(2026-08-25)

ユーザーから「Jadeを入れてください」「吸引moduleが機能していません」という2件の要望・報告があり、
両方に対応した。後者は§13のテクスチャ問題とは全く別系統の、Puller/Sender全モジュール(Mk1〜3)に
共通する重大な機能バグだった。以下は全て実際のバイトコード(javap)・実ソースから確認した事実であり、
推測は含まない。

### 14.1 Jade再導入

§12.3のMekanism再導入と同じ方針で対応した。`dependency_searchMods`(Modrinth、mcVersion=1.21.1、
loader=neoforge)でJadeのスラッグ`jade`を確認し、`dependency_searchModVersions`でクライアントに
既に導入されていた`Jade-1.21.1-NeoForge-15.10.5.jar`と同じバージョン系列を確認した。
`gradle.properties`に`jade_version`、`build.gradle`の`dependencies`ブロックに
`runtimeOnly "maven.modrinth:jade:${jade_version}"`を追加(FluidRouters側にJade APIへの
コンパイル時依存は無いため`runtimeOnly`のみ)。

**新たな教訓**: 初回は`jade_version=15.10.5`(Modrinthのバージョン番号表記そのまま)で設定したが、
DEVRUNサーバーの実起動時(`:runServer`タスクの依存解決)で
`Could not find maven.modrinth:jade:15.10.5.`により`SERVER_LAUNCH_FAILED`になった。
`dependency_searchModVersions`の結果を再確認したところ、Jadeの実際のバージョン文字列は
`15.10.5+neoforge`(ローダー名がバージョン文字列自体に含まれる、Modrinthの`maven.modrinth`座標は
公開されているバージョン文字列と完全一致が必要)だった。Mekanism(`10.7.19.85`、ローダー名無しで
成功した実績)と異なり、Mod配布者ごとにバージョン文字列へローダー名を含めるかどうかの慣習が
異なるため、`maven.modrinth`依存を追加する際は`dependency_searchModVersions`が返す`versionLabel`
文字列を(たとえ一見冗長に見えても)そのまま`_version`プロパティに使うべきで、見た目で
「ローダー名部分は除去してよい」と判断してはならない。`jade_version=15.10.5+neoforge`に修正して
再ビルド・再起動し、`JOINED`を確認した。

### 14.2 吸引/送出モジュールが同一ディメンション内で機能しない不具合(重大、根本原因判明)

**症状**: ユーザー報告「吸引moduleが機能していません」。サーバー・クライアントいずれのログにも
例外・エラーは一切出力されておらず、静かに何も転送されない(モジュールが正常に稼働しているように
見えて実際には液体が一切動かない)という症状だった。

**調査**: `FluidPullerModule`/`FluidPullerModule2`が使う`CompiledFluidTransferModule1`/
`CompiledFluidTransferModule2`の`execute()`は、いずれも
`FluidTransferUpgradeLogic.executeFluidTransfer(router, target, this, getFluidDirection(),
() -> super.execute(router))`という共通ヘルパーに処理を委譲する設計だった。この
`executeFluidTransfer`の実装(同一ディメンション内転送の分岐)を確認したところ、
`FluidUtil.getFluidHandler(routerLevel, pos, side)`で対象ブロックの容量が存在することだけを
確認した後、実際の転送処理は`superExecute.getAsBoolean()`(=ModularRouters本家の
`CompiledFluidModule.execute(router)`)にそのまま委譲していた。

ModularRouters本家の`CompiledFluidModule.execute()`をjavapで実際に確認したところ、この実装は
`router.getFluidHandler()`(`ModularRouterBlockEntity`の`public IFluidHandlerItem getFluidHandler()`、
実体は`bufferHandler.getFluidHandler()`)という**アイテムベースのバッファスロット**
(ルーター内蔵インベントリの特定スロットに置かれたバケツ等のアイテムを液体コンテナとして扱う、
本家自身のFluidModuleが前提とする設計)を相手にfluid transferを行う実装であることが判明した。
`FluidRouterBlockEntity`(本Mod独自のブロックエンティティ)は、`getTank()`という独自メソッドで
ブロック自体が保持する`FluidTank`を公開しているが、**`ModularRouterBlockEntity.getFluidHandler()`
自体はオーバーライドしておらず**、本家のバッファスロット実装のままだった。つまり同一ディメンション内
転送では、`FluidPullerModule`が実際に読み書きしようとしていたのは本Modのタンクではなく、常に空の
(GUI上にも存在しない)本家バッファスロットであり、`getFluidHandler()`が空スタック相当のハンドラを
返すため、転送量が常に0になり、例外も出ずに黙って失敗し続けていた。

一方、クロスディメンション転送(§8.4以降で個別実装していた経路)は、この問題を最初から回避していた:
`fluidRouter.getTank()`を直接取得し、reflectionで本家の`private boolean doTransfer(...)`メソッドを
直接呼び出す実装になっており、本家の`execute()`(＝バッファスロット依存)を一切経由していなかった
ため、こちらは当初から正しく動作していたと考えられる。

**修正**: `FluidTransferUpgradeLogic.executeFluidTransfer`を、同一ディメンション・異ディメンションを
問わず常にクロスディメンション経路と同じロジック(`fluidRouter.getTank()`を自己側ハンドラとして
reflection経由の`doTransfer`を直接呼び出す)に統一した。これにより`superExecute`
(本家`execute()`への委譲)のBooleanSupplier引数自体が不要になったため、
`FluidTransferUpgradeLogic.executeFluidTransfer`のシグネチャから削除し、
`CompiledFluidTransferModule1`/`CompiledFluidTransferModule2`の呼び出し側2箇所も
`() -> super.execute(router)`引数を削除する形で追随させた。`git diff --stat`で
3ファイル・15行追加26行削除の小さな差分であることを確認済み(コメント追加なし)。

この`executeFluidTransfer`はPuller Mk1/Mk2(`TO_ROUTER`方向)・Sender Mk1/Mk2/Mk3
(`FROM_ROUTER`方向、Sender Mk3は`CompiledFluidDistributorModule`経由で別実装のため対象外)の
全てが共有する経路であるため、今回の修正はPullerだけでなくSender系にも同時に適用される。

`build_run`でBUILD SUCCESSFUL確認、`instance_stop`→`project_launchServerAndAutoJoin`で
サーバー再起動・クライアント再接続を実施し、`JOINED`を実機で確認済み。実機での最終的な動作確認
(タンクへの液体の吸引・送出が実際に発生するか)はユーザー待ち。

### 14.3 OP権限の付与

ユーザーから「OPがありません」という報告があり、`instance_getOperators`で確認したところOPリストが
空だった。サーバーログから直近の接続プレイヤー名`yuhhamu8686`を特定し、`instance_addOperator`で
レベル4のOPを付与した(`instance_addOperator`の引数名は`username`であり、`playerName`ではない
ことに注意)。

### 14.4 教訓

- 「例外もエラーも出ないのに機能しない」という症状は、今回のようにModularRouters本家の
  設計前提(アイテムベースのバッファスロット)と、本Modが実際に持つ設計(ブロック内蔵タンク)が
  暗黙に食い違っているケースを疑うべき兆候だった。本家クラスを継承・委譲する形で機能を実装する際は、
  委譲先メソッドが「どのデータソースを操作するか」まで実際にjavap/デコンパイルで確認しないと、
  コンパイルは通り実行時エラーも出ないまま機能だけが欠落する不具合を生みやすい。
- 同じロジックを「クロスディメンションのときだけ自前実装、同一ディメンションのときは本家に委譲」
  という非対称な設計にしたことが今回の不具合の温床だった。本家APIの挙動を完全に把握していない
  段階では、片方の経路だけを自前実装で確実な形にし、もう片方を「動くはず」で本家委譲にする
  近道は避け、両経路を同じ検証済みロジックに統一しておく方が安全だった。
- `maven.modrinth`のGradle依存追加時は、`dependency_searchModVersions`が返す`versionLabel`を
  そのまま(ローダー名サフィックスの有無を含めて)使うこと。Mod配布者によって表記慣習が異なるため、
  一見冗長に見える文字列でも削ってはならない。

## 15. OP権限問題の真因判明と解決・GUIバッファ表示問題の調査状況(2026-08-25)

### 15.1 OP権限が実際には効いていなかった真因

§14.3で`instance_addOperator`によりOPを付与したはずだったが、ユーザーから繰り返し
「OPがありません」という報告があった。`run/server/ops.json`を生ファイルとして直接確認したところ、
`instance_addOperator`が書き込んだ内容は`{"uuid":"f2ad017ea9624864944a36951e52a3fc","name":"yuhhamu8686"}`
のみで、`level`・`bypassesPlayerLimit`フィールドが完全に欠落していた。vanillaの`ServerOpListEntry`は
`level`未指定時0(無権限)として扱うため、ファイル上は「OP登録されているように見えて」実際には
無権限のプレイヤーとして扱われていたことが真因だった(`instance_getOperators` APIは同じファイルに
対して`level:4`等のデフォルト補完済みの値を返すため、API出力だけを見ると正しく付与されたように
誤認してしまう罠があった)。またUUIDもハイフン無し形式で書き込まれており、vanilla標準のハイフン
区切り形式と異なっていた。

この問題はmc-moddev開発チーム側のknown-issue(issueNumber=49)として既に2026-08-21に
BuildingGadgetsAE2Requestプロジェクトで一度確認・記録されていたが未解決(OPEN)のままだった。
2026-08-25、FluidRoutersで再度遭遇したことを機に、known-issueへ追記の上RESOLVEDへ更新した。

**確実な回避策(vanilla `/op` コマンドをRCON経由で実行):**

1. `instance_updateServerProperties`で`enable-rcon=true`・`rcon.password=<任意のパスワード>`を設定。
2. `instance_stop`→`project_launchServerAndAutoJoin`でサーバーを再起動(RCON設定の反映に必要)。
3. サーバーログに`RCON running on 0.0.0.0:25575`が出た後、windows-cli(PowerShell)から
   `System.Net.Sockets.TcpClient`でSource RCONプロトコル(パケット構造: 長さInt32LE+
   リクエストIDInt32LE+タイプInt32LE+ペイロード+null終端2バイト、認証type=3、コマンド実行type=2)を
   素朴に実装したインラインスクリプトを実行し、`op <username>`コマンドを送信する。
4. mc-moddevのDocker実行環境ではrcon.port(既定25575)がホスト側にも自動でポートマッピングされて
   おり(`docker ps`で確認可能、例: `127.0.0.1:40011->25575/tcp`)、追加のトンネル設定は不要だった。
5. サーバーログに`[Rcon: Made <username> a server operator]`が出力され、`ops.json`が
   `level`・`bypassesPlayerLimit`を含む完全なスキーマで正しく書き換わることを確認した
   (vanilla本来の`/op`コマンド実装経由のため、`instance_addOperator`のバグを一度に回避できる)。

この方法でOP権限の実機付与が確認できた。詳細はmc-moddev known-issue #49を参照。

### 15.2 GUIの「バッファ」タンクゲージが液体を表示しない問題(調査中・未解決)

ユーザーから「Jadeでは液体が入っていると表示されているが、GUIのバッファ欄(タンクゲージ)には
反映されていない」との報告が複数回(再現性あり)。さらに「サーバー再起動を行うと、再起動以前に
設置されていたルーターのみ液体が表示される」という重要な追加情報を得た。

**静的コードレビューで確認した範囲(バグは発見できず):**

- `FluidRouterScreen.renderTankGauge()`は`menu.getRouter().getTank().getFluid()`を毎フレーム
  直接参照しており、メニュー側のキャッシュ等はない。
- `FluidRouterMenu`はサーバー・クライアント双方とも`level.getBlockEntity(pos)`による都度解決で、
  専用のバッファ用アイテムスロットは存在しない(意図通り、タンクゲージ表示のみ)。
- `FluidRouterBlockEntity`の`tank`フィールド(匿名`FluidTank`サブクラス)は`onContentsChanged()`を
  正しくオーバーライドしており、`setChanged()`・`level.sendBlockUpdated(...)`・カスタム同期パケット
  `FluidRouterTankSyncMessage`(`PacketDistributor.sendToPlayersTrackingChunk`経由)の送信を行っている。
- `getUpdateTag`/`handleUpdateTag`・`saveAdditional`/`loadAdditional`もタンクNBTを正しく含めている。
- `FluidRouterTankSyncMessage`は`PacketHandler`に`playBidirectional`で正しく登録されており、
  `handle()`は`level.getBlockEntity(payload.pos())`の都度解決から`readFromNBT`している。
- サーバーログ(DEVRUNインスタンス)を実際の吸引テスト区間について確認したが、例外・警告は
  一切記録されていなかった(何らかの例外が握りつぶされて症状が起きている可能性は低い)。

**ユーザー報告から導かれる仮説(未検証):**

「再起動前に設置されていたルーターだけ再起動後に表示が直る」という事実は、チャンクの
初回読み込み時に働く`getUpdateTag`/`handleUpdateTag`経由の完全同期は正しく機能している一方、
プレイ中の`onContentsChanged()`起点のライブな差分同期(カスタムパケット、または
`sendBlockUpdated`が誘発する標準BlockEntityDataパケット)がプレイ中には実際にクライアントへ
届いていない(または反映されていない)ことを強く示唆する。ただし送信側・受信側とも静的レビューでは
実装上の欠陥を特定できていない。次の一手としては、jdb-mcp等によるクライアント側ライブデバッグで
`onContentsChanged()`および`FluidRouterTankSyncMessage.handle()`に実際にヒットするか(呼び出し
回数・タイミング)を直接観測することが必要(`minecraft-mod-debug`スキル §2 参照)。ユーザーには
「再起動後、新規に設置したルーターでも同じ症状が再現するか」の追加確認を依頼中。

**次のアクション(未着手):**

1. jdb-mcpをサーバーまたはクライアントにアタッチし、`onContentsChanged()`・
   `FluidRouterTankSyncMessage.handle()`双方にメソッドブレークポイントを張り、実際の呼び出しの
   有無・タイミングを観測する。
2. 上記で呼び出しが確認できた場合、パケットの中身(`tankNbt`)が正しいかを`debug_get_var`等で確認する。
3. 呼び出し自体が起きていない場合、`onContentsChanged()`を誘発する`fill()`/`drain()`呼び出しが
   本当に`fluidRouter.getTank()`(同一インスタンス)に対して行われているかを再確認する
   (§14.2のリフレクション経由の`doTransfer`呼び出し周辺)。

## 16. 適正ツール(採掘ツール)未設定の修正(2026-08-25)

### 16.1 症状と原因

ユーザーから「適正ツールが設定されていません」との報告。`FluidRouterBlock`の登録
(`ModBlocks.java`)では`BlockBehaviour.Properties`に`.requiresCorrectToolForDrops()`は
設定済みだったが、実際に「どのツール(種別・ティア)が適正か」を定義するvanillaのタグ
(`minecraft:mineable/pickaxe`・`minecraft:needs_iron_tool`)への追加が完全に欠落していた
(`src/main/resources/data/minecraft/`ディレクトリ自体が存在しなかった)。`requiresCorrectToolForDrops()`
が有効な状態でどのツールタグにも該当しないブロックは、どんな採掘ツールを使ってもドロップが
発生しない(=適正ツールが存在しない状態)になる。

ModularRouters本家の`modular_router`ブロックが同じ`minecraft:mineable/pickaxe`・
`minecraft:needs_iron_tool`タグ構成(鉄ツルハシ以上)を採用していることを実際の
ModularRoutersビルド済みjar(`data/minecraft/tags/block/`配下)を展開して確認した上で、
同じ構成をFluidRouterブロックにも追加した。

### 16.2 修正内容

NeoForge 1.21.1(タグフォルダ名が`tags/blocks`から`tags/block`に単数形へ変更された後のバージョン):
- `src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json`(新規)
- `src/main/resources/data/minecraft/tags/block/needs_iron_tool.json`(新規)

Forge 1.20.1(タグフォルダ名は旧来の複数形`tags/blocks`):
- `src/main/resources/data/minecraft/tags/blocks/mineable/pickaxe.json`(新規)
- `src/main/resources/data/minecraft/tags/blocks/needs_iron_tool.json`(新規)

いずれも内容は`{"values": ["fluidrouters:fluid_router"]}`。両Targetとも`build_run`で
BUILD SUCCESSFUL確認済み。1.20.1向けはユーザーからの「1.20.1でも発生している可能性がある」
という指摘を受けて同時に修正したが、実機起動確認は1.21.1側でのみ実施(1.20.1はビルド確認のみ)。

### 16.3 教訓

- `.requiresCorrectToolForDrops()`はJavaのBlock.Propertiesだけで完結する設定ではなく、
  実際の採掘ツール判定はvanillaのブロックタグ(データ側)に依存する。Java側の実装だけを見て
  「設定済み」と判断せず、`src/main/resources/data/minecraft/tags/`配下の実ファイルの有無を
  必ず確認すること。
- 複数バージョンに同一Modを移植している場合、この種の「データ側の設定漏れ」は移植時に
  機械的にコピーされないため、新バージョンのTargetだけでなく既存バージョンのTargetも
  合わせて確認する価値がある(今回は1.20.1側も同じ欠落があった)。
- MC 1.21以降はブロックタグのフォルダ名が`tags/blocks`(複数形)から`tags/block`(単数形)に
  変更されている。バージョンをまたいで同じ内容をコピーする際はこの点に注意する。

### 16.4 訂正: 本家ModularRoutersのブロックプロパティに完全一致させる修正(2026-08-25)

上記16.1〜16.2の初回修正は「独自に`.strength(3.5F)`+`.requiresCorrectToolForDrops()`」という
FluidRouters独自の値のまま、タグだけを追加する内容だった。しかしユーザーから「本家ModularRoutersの
コードを調査し、同等の硬度・適正ツールに設定してほしい」との訂正指示があったため、
`me.desht.modularrouters.core.ModBlocks`をjavapで逆アセンブルして`modular_router`ブロックの
実際の`BlockBehaviour.Properties`構築コードを直接確認した。

**本家ModularRoutersの実際のProperties(javap実測)**:
```java
BlockBehaviour.Properties.of()
    .mapColor(MapColor.METAL)
    .strength(1.5F, 6.0F)   // strength(硬度, 爆発耐性) の2引数オーバーロード
    .sound(SoundType.METAL)
    .noOcclusion()
```
`requiresCorrectToolForDrops()`は本家では**呼ばれていない**(`ModularRouterBlock`クラス自体も
このメソッドをオーバーライドしていない)ことをjavapのメソッド一覧で確認した。つまり本家は
「鉄ツルハシ以上だとブロックタグにより採掘速度が上がるが、素手や木/石ツルハシでもドロップ自体は
発生する」設計であり、§16.1で追加した`.requiresCorrectToolForDrops()`(既存コード、今回のセッション
より前から存在)は本家と異なる、より厳しい挙動になっていた。

これに合わせ、FluidRouters側の`ModBlocks.java`(NeoForge 1.21.1・Forge 1.20.1の両方)を
本家と完全に同じ値へ修正した:
```java
BlockBehaviour.Properties.of()
    .mapColor(MapColor.METAL)
    .strength(1.5F, 6.0F)
    .sound(SoundType.METAL)
    .noOcclusion()
```
(`.requiresCorrectToolForDrops()`は削除、硬度3.5F→1.5F/6.0Fに変更、`SoundType.METAL`を新規追加)。
§16.2で追加した`mineable/pickaxe`・`needs_iron_tool`タグは本家と同一構成のため据え置き
(採掘速度ボーナスの対象ツールとしては引き続き機能する)。両Targetとも`build_run`で
BUILD SUCCESSFUL確認済み。

### 16.5 検証中に再遭遇した既知の問題(PrismLauncherクライアントのmodsフォルダ復元)

このビルド確認のためのサーバー再起動時、既知の"PrismLauncherクライアントのmodsフォルダが
起動のたびにテンプレートから復元され、無効化していたコンパニオンMod(AE2/Curios/
FunctionalStorage/GuideME/JourneyMap/MouseTweaks/Titanium)が復活する"現象に再度遭遇し、
`Incompatible client! Please use NeoForge 21.1.248`(AE2のチャンネルがサーバー側に無いことが
原因)でクライアント接続に失敗した。`D:\Program Files\PrismLauncher\instances\
FluidRouters-NeoForge-1.21.1\minecraft\mods\`を直接確認し、該当7つのjarを
`_disabled_companion_mods`サブフォルダへ再度退避することで解消した。

## 17. 素手ドロップ不具合の根本原因判明と修正: loot_tableフォルダ名(MC1.21+)とDataComponent保存の欠落(2026-08-25)

ユーザーから「素手で壊した時にドロップしません。ドロップの仕様は通常のブロックと違うので、
本家ModularRoutersを参考にしてください」との報告があった。これは§16の適正ツール修正(採掘*速度*の
問題)とは別系統の、ドロップ自体が一切発生しない不具合だった。javap/CFRデコンパイルとjar展開により、
2つの独立した原因を特定・修正した。以下は全て実際のjar・実ソースから確認した事実であり、推測は含まない。

### 17.1 原因1: loot_tableのフォルダ名がMC1.21+の命名規則に対応していなかった(ドロップ皆無の直接原因)

FluidRoutersのNeoForge 1.21.1版loot tableは`data/fluidrouters/loot_tables/blocks/fluid_router.json`
(複数形`loot_tables`、MC1.20.x以前の命名規則)に置かれていたが、MC1.21以降はvanillaの参照パスが
単数形`loot_table`に変更されている。§16.2で確認済みだったブロックタグの`tags/blocks`→`tags/block`
リネームと全く同じパターンの、もう一つの1.21+フォルダ名変更だった。

ModularRouters本家の実jar(`modular-routers-13.2.7+mc1.21.1.jar`)を展開して確認したところ、
`data/modularrouters/loot_table/blocks/modular_router.json`(単数形)に正しく配置されていた。
FluidRouters側は誤った(存在しない)パスにファイルを置いていたため、vanillaのloot table
参照は常に「該当なし」となり、`.requiresCorrectToolForDrops()`削除後もsurvives_explosion条件は
満たしているにもかかわらず、**どんなツール・どんな状況で壊してもアイテムが一切ドロップしない**
状態になっていた(§16の適正ツール修正はドロップの有無ではなく採掘*速度*ボーナスの対象ツールを
制御するタグの話であり、この問題とは独立している)。

### 17.2 原因2: モジュール/アップグレード/レッドストーン設定・タンク内容がドロップ時に保持されない設計になっていた

原因1を修正しただけではvanillaのデフォルト動作(ブロック→対応アイテム1個をドロップ)にはなるが、
本家ModularRoutersはそれ以上のことをしている。本家のloot table(`modular_router.json`)の内容を
確認したところ、単純な`minecraft:item`エントリではなく、以下の2つの`functions`を持つ構成だった:

```json
{
  "function": "minecraft:copy_name",
  "source": "block_entity"
},
{
  "function": "minecraft:copy_components",
  "include": [
    "modularrouters:saved_redstone",
    "modularrouters:saved_modules",
    "modularrouters:saved_upgrades"
  ],
  "source": "block_entity"
}
```

`copy_components`は、破壊されたブロックエンティティが`collectImplicitComponents`
(MC1.20.5以降のDataComponent方式によるアイテム受け渡しAPI)で公開しているDataComponentのうち、
`include`で指定したものだけをドロップされたアイテムのDataComponentへコピーする機能。
`me.desht.modularrouters.core.ModDataComponents`をjavapで確認し、`saved_redstone`
(`REDSTONE_BEHAVIOUR`、enum codec)・`saved_modules`/`saved_upgrades`
(`ItemContainerContents.CODEC`)の3つが`DeferredRegister.createDataComponents`経由で
`persistent`かつ`networkSynchronized`として登録されていることを確認した。さらに
`me.desht.modularrouters.block.tile.ModularRouterBlockEntity`が`collectImplicitComponents`/
`applyImplicitComponents`をオーバーライドしてこれら3コンポーネントの読み書きを行っていることを
javapのメソッド一覧で確認した。

`FluidRouterBlockEntity`は`ModularRouterBlockEntity`を継承しているが、この2メソッドを
オーバーライドしていなかった(継承元のロジックがそのまま有効なため、モジュール/アップグレード/
レッドストーン設定自体は原因1の修正だけで自動的に保持されるようになる見込み)。ただし
FluidRoutersが独自に持つ**タンク(液体)の内容**は、本家に対応するDataComponentが存在しないため、
原因1の修正だけでは保持されない(壊すと中身が消える)ことが判明した。

### 17.3 修正

**(1) loot tableの配置修正**: `data/fluidrouters/loot_tables/blocks/fluid_router.json`
(誤った複数形パス)を削除し、`data/fluidrouters/loot_table/blocks/fluid_router.json`
(単数形、正しいパス)へ新規作成した。内容は本家と同じ`copy_name`+`copy_components`構成とし、
`include`にFluidRouters独自の新規コンポーネント`fluidrouters:saved_tank`(後述(2))を追加した
4コンポーネント構成にした:

```json
{
  "type": "minecraft:block",
  "pools": [
    {
      "bonus_rolls": 0.0,
      "conditions": [{"condition": "minecraft:survives_explosion"}],
      "entries": [{
        "type": "minecraft:item",
        "functions": [
          {"function": "minecraft:copy_name", "source": "block_entity"},
          {"function": "minecraft:copy_components", "include": [
            "modularrouters:saved_redstone",
            "modularrouters:saved_modules",
            "modularrouters:saved_upgrades",
            "fluidrouters:saved_tank"
          ], "source": "block_entity"}
        ],
        "name": "fluidrouters:fluid_router"
      }],
      "rolls": 1.0
    }
  ],
  "random_sequence": "fluidrouters:blocks/fluid_router"
}
```

**(2) タンク内容保持用の新規DataComponentType追加**: 本家の`ModDataComponents`と同じ
登録パターン(`DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, modid)`
→ `registerComponentType(name, builder -> builder.persistent(codec).networkSynchronized(streamCodec))`)
に倣い、`com.yuuhamu.fluidrouters.registry.ModDataComponents`を新規作成した。タンクの内容
(液体の種類・量)と容量をまとめて`CompoundTag`として保持する構成とし、既存の`FluidTank`の
`writeToNBT`/`readFromNBT`をそのまま流用できる`CompoundTag.CODEC`/`ByteBufCodecs.COMPOUND_TAG`を
使用した(本家のような専用recordコーデックを新規に書く必要がなく、既存コードの改変が最小で済む)。

`FluidRouterBlockEntity`に`collectImplicitComponents(DataComponentMap.Builder)`/
`applyImplicitComponents(BlockEntity.DataComponentInput)`をオーバーライド追加し、
それぞれ`super`呼び出し(継承元の`saved_redstone`/`saved_modules`/`saved_upgrades`処理を維持)の後に
タンクのNBT(液体内容+容量)を`fluidrouters:saved_tank`コンポーネントとして読み書きする処理を追加した。

`FluidRoutersMod.java`のコンストラクタに`ModDataComponents.REGISTRY.register(modEventBus);`を
追加し、他の`DeferredRegister`(`ModBlocks`/`ModItems`/`ModBlockEntities`等)と同じパターンで
MODイベントバスへ登録した。

**ビルド時に発覚した追加の問題**: 初回ビルドで`FluidRouterBlockEntity.java`に
`package BlockEntity does not exist`というコンパイルエラーが発生した。
`applyImplicitComponents`の引数型`BlockEntity.DataComponentInput`は`BlockEntity`自身の
staticネストインターフェースだが、既存importには`BlockEntityType`のみがあり`BlockEntity`本体の
importが欠落していたため。`import net.minecraft.world.level.block.entity.BlockEntity;`を追加して解消。

修正後、`build_run`(targetId `fb716bbb-92ad-47a8-a57c-2d6ada319dea`)でBUILD SUCCESSFUL確認済み。
`instance_stop`は不要(既存DEVRUNサーバープロセスへ`project_launchServerAndAutoJoin`が反映されない
問題は§12.3で確認済みのため、`project_launchServerAndAutoJoin`実行前に明示的な再起動が必要な点は
今回も踏襲したが、実際にはサーバー再起動を経て新しいjarが読み込まれていることをMod Listログで
確認)、`project_launchServerAndAutoJoin`でサーバー再起動・クライアント再接続を実施し、`JOINED`を
実機で確認済み。実機での最終的な動作確認(素手・各種ツールでの破壊時にアイテムがドロップし、
かつモジュール/アップグレード/レッドストーン設定・タンク内容が保持されるか)はユーザー待ち。

### 17.4 デバッグ時に遭遇した副次的な既知問題: 起動を助けるPrismLauncherプロセスが停止済み判定でも実際には旧インスタンスロックを保持し続けるケース

このセッションの実機検証中、`project_launchServerAndAutoJoin`を複数回呼び出しても
`CLIENT_JOIN_TIMEOUT`が繰り返し発生し(1回目はcompanionMod復元による`Incompatible client`、
2回目・3回目はエラーメッセージも無く単純にタイムアウト)、`project_checkPrismInstanceStatus`は
`alive:false`を返すため「クライアントは起動していない」と見えるにもかかわらず、実機ログ
(`minecraft/logs/latest.log`)が全く更新されないという矛盾した状態に遭遇した。

Windows側のプロセス一覧(`Get-Process`)を直接確認したところ、`project_checkPrismInstanceStatus`が
追跡しているpid(このツール呼び出しの都度、新しいpidを報告していた)とは別に、**約8分前に開始された
別のprismlauncher.exe+javaw.exeプロセスペア**が実際にはまだ生存しており、これがPrismLauncher
インスタンスのロックファイルを保持し続けていたため、以降の新規launch呼び出しは(呼び出し自体は
成功扱いになるものの)実質的に無効化されていたと考えられる。`Stop-Process -Force`でこの古い
プロセスペアを直接終了させたところ、次の`project_launchServerAndAutoJoin`呼び出しで初めて正常に
`JOINED`まで到達した。

**教訓**: `project_checkPrismInstanceStatus`の`tracked`/`alive`はmc-moddevの起動ヘルパー自身が
起動・追跡したプロセスに関する情報であり、**同じインスタンスに対して起動ヘルパーの管理外で
生き残っている別プロセスの存在までは保証しない**(ツール自身の説明文にある「ヘルパーが自分自身で
起動したプロセスのみを対象にする」という注記の実例)。`CLIENT_JOIN_TIMEOUT`がエラーメッセージも
無く繰り返し発生し、かつクライアント側ログファイルの更新日時が全く進んでいない場合は、
`Get-Process -Name javaw,prismlauncher`でOS上の実プロセス一覧を直接確認し、mc-moddevの追跡pidと
無関係な古いプロセスが残っていないか疑うべきである。

## 18. 進行中セッションの継続についての注意(このドキュメント運用上のメモ)

§17までの内容は複数セッションにまたがる継続的な調査・実装記録である。次セッション以降で本ドキュメントを
更新する際は、`Projects.project_write`は対象パスの内容を**全体上書き**する(差分パッチではない)ため、
必ず直前に`project_read`で最新の全文を取得し、その全文に新セクションを追記した完全な内容を
書き戻すこと。空文字列やプレースホルダで誤って上書きした場合は、直後にこの手順(read→追記→write)で
即座に復旧すること。
