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
