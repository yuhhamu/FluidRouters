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

mc-moddevのtoolchainカタログに `NEOFORGE 1.21.1 / loaderVersion 21.1.169(推奨・最新)、requiredJavaVersion 21` が登録済み。現行Forge 1.20.1(Java 17)から Java 21 への引き上げが必要。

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

- [ ] `build_run`でコンパイル成功
- [ ] サーバー起動確認(Mixin適用ログにInvalidInjectionException等が出ていないこと)
- [ ] FluidRouterの設置・GUI操作・タンク直接注入/汲出
- [ ] 各モジュール(Puller/Sender Mk1〜3、Distributor、Void)の動作
- [ ] Camouflage Upgrade(自己カモフラージュ防止Mixinの再検証を含む)
- [ ] JEIドラッグ&ドロップでのフィルター設定
- [ ] Router GUI内その場設定ショートカット(MFLocatorMixin/ModuleSettingsMessageMixin)
- [ ] クロスディメンション転送(Sender Mk3)

## 7. 未解決の調査事項(次セッション以降に持ち越し)

- ModularRouters NeoForge 1.21.1版の実際のjarを未入手・未解析(§3.4の事前検証フェーズで実施予定)。
- NeoForgeの新Capability APIの正確なシグネチャ(1.21.1時点)は本書ではWeb検索の一次情報のみで未検証、実装時に公式ドキュメント/実jarで再確認する。
- Target用テンプレート(templateId)をAE2CraftPriorityのNeoForge Targetと共有できるか、専用テンプレートが必要かは未確認。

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
