# FluidRouters Minecraft 1.19.2 (Forge) 移植設計書

作成日: 2026-08-27
土台: `Z:\Claude\Projects\MinecraftMods\FluidRouters\design\PORT-DESIGN-multi-version-expansion-2026-08-27.md` の「2.3 Minecraft 1.19.2 (Forge)」節をベースに、実装しながら判明した差分を追記したもの。
複数バージョン・複数ModLoader対応ポリシーに従い、本ファイルは`design/PORT-DESIGN-<version>.md`としてForge/1.19.2の作業コピー(Gitリポジトリ)側に置く。

## 1. 基本方針

移植元は`Forge/1.20.1`(mainブランチ)。ModularRoutersの内部構造は「第3世代」(1.19.2〜1.21.8、`ModularRouterBlockEntity`/`CamouflageableBlock`/`ModuleMenu`命名)に属し、1.20.1は同じ第3世代の完成形にあたるため、クラス名レベルでほぼ1対1対応する。5移植対象バージョンの中で最も移植負荷が低いと事前評価されていた。

## 2. 実機検証で確定した事項(2026-08-27)

### 2.1 ModularRoutersクラス一覧の1:1一致(実測確認済み)

`Forge/1.20.1`のJavaソース全体から`me.desht.modularrouters`配下のimportを網羅的に抽出し(45クラス/インターフェース)、`Z:\Claude\Tools\tmp_mrdecomp_1192\all_classes.txt`(`modular-routers-1.19.2-10.2.19.jar`の全クラス一覧、CFRデコンパイル済み)と1件ずつ突き合わせた。

**結果: 45クラス全てが完全に同一のパッケージパス・クラス名で1.19.2側に実在することを確認済み。** リネーム・パッケージ移動は1件も無かった。内訳(抜粋、確認した主要クラス):

- `block.CamouflageableBlock` / `block.ModularRouterBlock` / `block.tile.ICamouflageable` / `block.tile.ModularRouterBlockEntity`(内部クラス`UpgradeHandler`/`ModuleHandler`/`RouterItemHandler`/`CompiledIndexedModule`等含む)
- `client.ClientSetup` / `client.gui.module.AbstractModuleScreen` / `client.gui.module.DistributorModuleScreen` / `client.render.ModRenderTypes` / `client.render.blockentity.ModularRouterBER` / `client.util.ClientUtil` / `client.util.GuiUtil` / `client.util.TintColor`
- `config.ConfigHolder` / `container.FilterSlot` / `container.ModuleMenu` / `core.ModItems`
- `item.augment.AugmentItem` / `item.module.FluidModule1`(内部`FluidDirection`含む) / `item.module.FluidModule2` / `item.module.ModuleItem` / `item.module.SenderModule2` / `item.module.TargetedModule` / `item.module.VoidModule`
- `item.smartfilter.SmartFilterItem` / `item.upgrade.CamouflageUpgrade` / `item.upgrade.UpgradeItem`
- `logic.ModuleTarget` / `logic.RouterRedstoneBehaviour` / `logic.compiled.CompiledDistributorModule` / `logic.compiled.CompiledFluidModule1` / `logic.compiled.CompiledFluidModule2` / `logic.compiled.CompiledModule` / `logic.compiled.CompiledVoidModule` / `logic.filter.Filter` / `logic.filter.matchers.FluidMatcher` / `logic.filter.matchers.IItemMatcher`
- `network.ModuleFilterMessage` / `network.ModuleSettingsMessage` / `network.OpenGuiMessage` / `network.PacketHandler`
- `util.BeamData` / `util.InventoryUtils` / `util.MFLocator` / `util.MiscUtil` / `util.ModuleHelper`

これにより、当初の事前評価どおり**Javaソースファイル自体はクラス名の置き換え作業が一切不要**と判断した。既存の45ファイルはそのままコピーして使う。ただし個々のメソッドシグネチャ・フィールドの完全一致まではクラス名一致だけでは保証されないため、`build_run`でのコンパイルエラーを最終確認とする(design書の「未確認」項目)。

### 2.2 ForgeGradleバージョン(実測確認済み)

Forge公式1.19.xブランチのMDKテンプレート(`MinecraftForge/MinecraftForge`リポジトリの`mdk/build.gradle`)を直接確認したところ、ForgeGradleプラグイン指定は`id 'net.minecraftforge.gradle' version '[6.0,6.2)'`であり、**1.20.1版のbuild.gradleと完全に同一のバージョン範囲**だった。build.gradle冒頭のplugins節・`java.toolchain.languageVersion`(17)・`minecraft { mappings channel: mapping_channel, version: mapping_version }`パターンはいずれも無変更で使える。

### 2.3 ForgeCapabilities(旧式Capability API)の実在確認

1.20.1版の`FluidRouterBlockEntity`は`net.minecraftforge.common.capabilities.ForgeCapabilities`(静的Capabilityホルダークラス)を使用している。このクラスが1.19.2時点のForgeにも存在するかは設計書時点で未検証だったが、MinecraftForge公式リポジトリの`1.19.x`ブランチに`ForgeCapabilities.java`が実在することをGitHub上で確認した。旧式`Capability<T>` + `LazyOptional<T>`パターンは1.20.1と1.19.2で完全に同一のAPIが使える。

### 2.4 依存Modバージョンの確定

ユーザーへの確認(依存Mod構成は1.20.1版を踏襲する方針で承認済み)を経て、以下のバージョンで`gradle.properties`を設定した。

| 依存Mod | 用途 | 設定値 | 根拠 |
|---|---|---|---|
| ModularRouters | 必須実行時依存(`fg.deobf`) | `modularrouters_version=1.19.2-10.2.1` | Modrinth版バージョンID`YjZfmiJU`のversion_number表記。**実体jarファイル名は`modular-routers-1.19.2-10.2.19.jar`**で、Modrinthのバージョン表記(`1.19.2-10.2.1`)と実ファイルのビルド番号(`10.2.19`)が食い違っている(ユーザー提供情報のとおり、SHA1一致確認は元の設計書側で実施済み)。Modrinthのmavenプロキシ経由取得(`maven.modrinth:modular-routers:${modularrouters_version}`)はバージョン表記の文字列をそのままURLに使うため、`1.19.2-10.2.1`を指定する必要がある。 |
| JEI (Just Enough Items) | コンパイル依存(`jei-1.19.2-common-api`/`jei-1.19.2-forge-api`) + 開発時ランタイム(`jei-1.19.2-forge`) | `jei_version=11.39.0.1068` | `maven.blamejared.com`の`mezz/jei/jei-1.19.2-forge/maven-metadata.xml`で実在確認済みの最新リリース。1.19.2はAPIがcommon-api/forge-apiに分割済み(1.20.1と同じ構成)。 |
| Mekanism | 開発時ランタイムのみ(コード内未参照、テスト利便性目的) | `mekanism_version=10.3.9.13` | Modrinthで1.19.2向けに存在する最新バージョン(1.20.1向けの`10.4.16.80`は1.19.2には存在しない)。 |

`mods.toml`のModularRouters依存宣言は`versionRange="[12.0,)"`(1.20.1向け)から`versionRange="[10.2,)"`に変更した。

### 2.5 Forgeバージョン・Java要件

- 必須Java: 17(design書記載どおり、変更なし)
- Forge: 43.5.0(recommended)を採用。43.5.2(latest)もmc-moddev側のtoolchainレジストリへ登録済みで、必要に応じて切り替え可能。
- ModularRouters側のmods.toml要求: `forge [41.0.94,)`(design書記載どおり、43.5.0はこれを満たす)

### 2.6 未確認のまま残る事項(設計書記載どおり、着手時点では解決せず)

- **Mixin互換レベル【2026-08-28実機確認済み・解消】**: FluidRouters独自の5 Mixin(`MFLocatorMixin`/`CamouflageUpgradeMixin`/`CamouflageableBlockMixin`/`ModuleSettingsMessageMixin`/`BeamLineThicknessMixin`)は`compatibilityLevel: JAVA_17`を使用しているが、Forge 43.5.0(1.19.2)同梱のMixinライブラリは`JAVA_13`までしかサポートしていないことが実機の`logs/debug.log`で判明した(`Compatibility level JAVA_17 specified by fluidrouters.mixins.json is higher than the maximum level supported by this version of mixin (JAVA_13)`という警告が出力される)。**ただしこれは警告に留まり致命的エラーにはならず**、実際に4/5 Mixin(`CamouflageableBlockMixin`/`CamouflageUpgradeMixin`/`ModuleSettingsMessageMixin`/`MFLocatorMixin`)がタイトル画面到達までに対象クラスへ正常にMixing(適用)されたことをログで確認した。残る`BeamLineThicknessMixin`はビーム描画クラスの遅延ロード特性上タイトル画面到達時点では未発火なだけで、ワールド内でのビーム描画テスト(ユーザーの視覚的テスト範囲)で最終確認する。詳細は4.3節参照。

### 2.7 実ビルドで判明したバニラMinecraft/Forge API差分(2026-08-27、初回build_run失敗の解析結果)

2.1節で確認した「ModularRouters自体の45クラスは1.19.2/1.20.1間で完全1:1」という前提は正しかったが、**FluidRouters独自コードが依存するバニラMinecraft/Forge側API**(ModularRoutersを経由しない、直接importしている側)には1.19.2/1.20.1間で複数の破壊的変更があり、初回`build_run`(buildId `370a25bd-1e33-4bce-943e-a9d8bf764004`)で20件のコンパイルエラーとして顕在化した。javap/デコンパイラが実機で利用不能だったため、実jarから`.class`を抽出し`strings`コマンドでコンスタントプールを直接読む手法(バイトコード・フォレンジック)で1.19.2側の正確なシグネチャを確認し、以下のとおり修正した。

1. **`GuiGraphics` → `PoseStack`直描画への回帰**: 1.20.1で導入された統合レンダリングコンテキスト`net.minecraft.client.gui.GuiGraphics`は1.19.2に存在しない。1.19.2では`Screen`/`AbstractContainerScreen`/`AbstractWidget`はいずれも`com.mojang.blaze3d.vertex.PoseStack`を直接受け取る旧来の描画方式(`GuiComponent`の静的メソッド`blit`/`fill`等を経由)を使う。影響ファイル: `FluidRouterScreen.java`、`TexturedButton.java`、`FluidDistributorModuleScreen.java`、`FluidFilterSlotRenderer.java`、`FluidRouterFluidModuleScreen.java`(いずれも修正済み)。
   - `AbstractWidget`のレンダリングオーバーライドメソッド名は1.19.2で`renderButton(PoseStack, int, int, float)`(1.19.4で`renderWidget(GuiGraphics, ...)`に改名)。
   - `AbstractWidget.x`/`.y`は1.19.2では直接publicフィールド(`getX()`/`getY()`アクセサはまだ無い)。
   - `graphics.drawString(...)` → `font.draw(poseStack, ...)`、`graphics.blit(TEXTURE, ...)` → `RenderSystem.setShaderTexture(0, TEXTURE); blit(poseStack, ...)`、`graphics.fill(...)` → `fill(poseStack, ...)`、`graphics.renderComponentTooltip(...)` → `renderComponentTooltip(poseStack, ...)`、単一Componentの`guiGraphics.renderTooltip(font, comp, x, y)` → `renderTooltip(poseStack, comp, x, y)`(Screen継承メソッド、内部で自身の`font`フィールドを使う)。
   - `TextureAtlasSprite`を渡す`blit`オーバーロード(`GuiComponent.blit(PoseStack, x, y, blitOffset, w, h, TextureAtlasSprite)`)は1.19.2側では**テクスチャの自動バインドを行わない**(1.20.1の`GuiGraphics`版は自動バインドする)。呼び出し前に明示的に`RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS)`を呼ぶ必要があり、`FluidFilterSlotRenderer.java`にこの1行を追加した。
2. **`Matrix4f`のパッケージ移動**: 1.20.1の`org.joml.Matrix4f`(Mojangが行ったJOML数学ライブラリ移行後)は1.19.2にはまだ無く、1.19.2では`com.mojang.math.Matrix4f`を使う。`matrixStack.last().pose()`の戻り値型・`ClientUtil.posF(VertexConsumer, Matrix4f, Vec3)`のシグネチャ自体は変わらないため、import文1行の差し替えのみで済んだ(`FluidBeamHaloRenderer.java`)。
3. **`MapColor` → `MaterialColor`のリネーム**: 1.20.1の`net.minecraft.world.level.material.MapColor`は1.19.2では`MaterialColor`という名前で存在する。`BlockBehaviour.Properties`側のビルダーメソッド名も`.mapColor(MapColor.X)`ではなく`.color(MaterialColor.X)`(Forge公式Javadoc `1.18.2`版で確認、1.19.2でも同一)。`ModBlocks.java`のimportとビルダー呼び出しを両方修正した。
4. **`ModelEvent.ModifyBakingResult` → `ModelEvent.BakingCompleted`**: 1.20.1の`net.minecraftforge.client.event.ModelEvent.ModifyBakingResult`イベントは1.19.2に存在しない。1.19.2時点での等価イベントは`ModelEvent.BakingCompleted`で、こちらも`Map<ModelResourceLocation, BakedModel> getModels()`を返す可変Mapを公開しており(ModularRoutersの実jar内`ModelBakeEventHandler.class`のバイトコードで確認)、内部ロジック(`event.getModels().get(loc)`/`.put(loc, ...)`)は無変更で流用できた。`ClientModEvents.java`のイベント型のみ差し替えた。
5. **`CreativeModeTab`登録方式の刷新前パターンへの回帰**: 1.20.1で使われる`DeferredRegister<CreativeModeTab>` + `Registries.CREATIVE_MODE_TAB` + `CreativeModeTab.builder().displayItems(...)`という登録方式(1.19.4以降)は1.19.2に存在しない(`net.minecraft.core.registries.Registries`自体が無い)。1.19.2では`new CreativeModeTab(int index, String label) { @Override public ItemStack makeIcon() {...} }`という匿名サブクラスをstatic finalフィールドとして直接生成する旧パターンを使う。アイテムのタブ所属は各アイテムの`Item.Properties().tab(instance)`で個別指定する。
   - `ModCreativeTabs.java`を全面書き換え。`REGISTRY`/`RegistryObject`は撤廃し、`FLUID_ROUTERS_TAB`を`CreativeModeTab`型のstatic finalフィールドとして直接定義。翻訳キーは既存の`lang/en_us.json`・`lang/ja_jp.json`に既にある`itemGroup.fluidrouters`と一致させるため、コンストラクタの`label`引数には`"fluidrouters"`を渡した(1.19.2の`CreativeModeTab`は`"itemGroup." + label`を自動的に翻訳キーとして使う仕様のため)。
   - `FluidRoutersMod.java`から`ModCreativeTabs.REGISTRY.register(modEventBus)`呼び出しと対応するimportを削除(1.19.2側にDeferredRegisterが存在しないため)。
   - **既知の挙動差異(意図的に許容、ワークアラウンド未実施)**: `ModItems.java`内、`FLUID_ROUTER`(BlockItem)以外の10アイテム(`FLUID_PULLER_MODULE`/`FLUID_SENDER_MODULE`/`FLUID_PULLER_MODULE_2`/`FLUID_SENDER_MODULE_2`/`FLUID_SENDER_MODULE_3`/`FLUID_DISTRIBUTOR_MODULE`/`TANK_UPGRADE`/`BALANCER_AUGMENT`/`FLUID_VOID_MODULE`)はModularRouters側基底クラス(`FluidModule1`/`FluidModule2`/`VoidModule`/`UpgradeItem`/`AugmentItem`/`SenderModule2`)の引数無しコンストラクタ経由でインスタンス化されており、これら基底クラスはMR自身の`ModItems.defaultProps()`を内部で使ってコンストラクタ内で`Item.Properties`を確定させてしまうため、外部から`.tab(...)`を注入できる公開コンストラクタが存在しない(実jar内`FluidModule1.class`のバイトコードで確認)。リフレクション等の脆弱な回避策は本プロジェクトの方針(プレーンJava解決を優先しMixin/リフレクションの多用を避ける)に反するため採用せず、**この10アイテムは1.19.2版では独自の「Fluid Routers」タブではなくModularRouters自身のクリエイティブタブに表示される**という1.19.2固有の仕様差異として受け入れる。`FLUID_ROUTER`(ブロックアイテム)のみ独自タブに明示登録した。

これにより、当初想定していた「Javaソース45ファイルは無変更でそのまま使える」という前提はModularRouters側APIに関しては成立したが、**FluidRouters独自コードが直接参照するバニラMinecraft/Forgeクライアント側APIについては1.19.2向けの修正が必要**という結論に修正する(影響ファイル計9件: 上記1〜5の合計)。

## 3. 移植手順(実施記録)

1. `Z:\Claude\Projects\MinecraftMods\FluidRouters\Forge\1.19.2`へ、既存リポジトリ(`https://github.com/yuhhamu/FluidRouters.git`)を新規clone。
2. `main`ブランチから`forge/1.19.2`ブランチを新規作成(Git運用ポリシーのブランチ命名規則に準拠)。
3. `gradle.properties`: `minecraft_version`/`minecraft_version_range`/`forge_version`/`forge_version_range`/`loader_version_range`/`mapping_version`/`modularrouters_version`/`jei_version`/`mekanism_version`を1.19.2向けに更新(`mod_version`はバージョン番号ごとに独立カウントするポリシーに従い`0.1.0`のまま)。
4. `src/main/resources/META-INF/mods.toml`: ModularRouters依存の`versionRange`を`[10.2,)`に更新。
5. `build.gradle`: バージョン更新なし(2.2節参照)。依存関係コメントの日付・根拠のみ1.19.2向けに更新。
6. Javaソース45ファイル(ModularRouters側API依存部分)はコピーしたまま無変更(2.1節参照)。ただしFluidRouters独自コードが直接参照するバニラMinecraft/Forge API側で9ファイルに差分が判明し、2.7節のとおり修正した。
7. README.md/CURSEFORGE.md/DEVELOPMENT.mdのバージョン表記(Minecraft/Forgeバージョン、依存Modバージョン、ビルド手順のパス)を1.19.2向けに更新。
8. mc-moddev側: `toolchain.registerMcVersion`(1.19.2)、`toolchain.registerLoaderVersion`(FORGE 1.19.2 43.5.0 recommended / 43.5.2 latest)、`project.addTarget`(FORGE, 1.19.2)、`project.setTargetSourcePath`、`project.setTargetGitBranch`、`dependency.add`(ModularRouters、Target固有)を実施。

## 4. ビルド・起動確認の結果

### 4.1 build_run結果

- 1回目(`370a25bd-1e33-4bce-943e-a9d8bf764004`、2026-08-27 20:44〜20:47、約3分21秒): FAILED。2.7節の1〜5(GuiGraphics/PoseStack、Matrix4f、MapColor/MaterialColor、ModelEvent、CreativeModeTab)に起因する20件のコンパイルエラー。
- 2回目(`d638741f-213f-4f5d-bb6c-d0d27510d3eb`、2026-08-27 21:10、6秒): FAILED。1回目の修正で新たに顕在化した13件のコンパイルエラー(下記4.2節)。
- 3回目(`abb82254-2962-480e-9db7-c351f57e4e8d`、2026-08-27 21:16〜21:16、約28秒): **SUCCESS**。

### 4.2 2回目のbuild_runで新たに顕在化した差分(2026-08-27)

1回目の修正が适用されたことで、それまで隠れていた別のバニラAPI差分・ModularRouters側API差分がコンパイラに到達し、以下6種13件のエラーとして顕在化した。

1. **`BlockBehaviour.Properties.of()`引数無し呼び出しが1.19.2に存在しない**: 1.20.1は`Material`廃止後で`of()`が引数無しだが、1.19.2は`of(Material)`系オーバーロードのみ。`ModBlocks.java`で`BlockBehaviour.Properties.of(Material.METAL)`に修正(`Material`のimportを追加)。
2. **`Entity.level`はフィールドであり`level()`メソッドではない**: 1.20.1で`Entity.level`フィールドが`level()`アクセサメソッドに変更される前段階が1.19.2。`FluidRouterMenu.java`(`invPlayer.player.level`)、`FluidRouterSettingsMessage.java`・`FluidRouterTankSyncMessage.java`(`ctx.get().getSender().level`)の計3箇所を`.level()`→`.level`(フィールドアクセス)に修正。
3. **ModularRouters側`ModuleHelper.validateNBTForWriting(ItemStack)`は1.19.2に存在しない**: 実jar内のデコンパイル済みソース(`Z:\Claude\Tools\tmp_mrdecomp_1192\decompiled\me\desht\modularrouters\util\ModuleHelper.java`)で確認したところ、1.19.2版は`validateNBT(ItemStack)`のみを公開しており、`validateNBTForWriting`という別名メソッドは存在しない(1.20.1側で追加された可能性がある)。`FluidPullerModule.java`/`FluidPullerModule2.java`/`FluidSenderModule.java`/`FluidSenderModule2.java`/`FluidSenderModule3.java`/`FluidTransferUpgradeLogic.java`(2箇所)/`ModuleSettingsMessageMixin.java`の計7箇所を`validateNBT`に置換。**2.1節で「ModularRouters 45クラスは1:1」と評価した際はクラス名レベルの一致のみを確認しており、個々のメソッドシグネチャまでは未検証だったことが実際にコンパイルエラーとして顕在化した一例**(2.1節末尾に記載していた懸念どおり)。
4. **JEI `IGhostIngredientHandler`のAPI形状が1.19.2(JEI 11.39.0.1068)では旧世代**: 1.20.1側で使われる`getTargetsTyped(S, ITypedIngredient<I>, boolean)`という型付き変種は1.19.2時点のJEI APIにはまだ存在せず、抽象メソッドは`getTargets(S, I, boolean)`(生の`I`型引数)のみ。コンパイラの診断メッセージ自体が要求シグネチャ`<I> List<Target<I>> getTargets(T, I, boolean)`を明示していたため、これに基づき`FluidModuleGhostIngredientHandler.java`の`getTargetsTyped`を`getTargets`に改名し、`ITypedIngredient<I>`引数を生の`I ingredient`に変更(元々ingredient引数の中身は未使用だったため、ロジック変更は不要)。

3回目の`build_run`はエラー無く成功し、`compileJava`を含む全タスクが完了した。

### 4.3 Prismインスタンス起動確認

1. `project_generatePrismInstance`でPrismLauncherインスタンス`FluidRouters-Forge-1.19.2`を新規生成(`D:\Program Files\PrismLauncher\instances\FluidRouters-Forge-1.19.2\`)。
2. ModularRoutersのModRelation(`9477a38f-ef81-484c-ab6e-a070cfca4cc0`)がpinnedFileId未設定だったため`dependency_acquireDirect`(Modrinth versionId `YjZfmiJU`)でピン留めし、`project_syncPrismInstanceMods`でmods/へ同期(自Mod`fluidrouters-0.1.0.jar`+ModularRouters `modular-routers-1.19.2-10.2.19.jar`)。
3. 1回目の`project_launchPrismInstance`実行後、`windows-cli`経由でホスト側の実ファイル(`D:\Program Files\PrismLauncher\instances\FluidRouters-Forge-1.19.2\minecraft\`、mc-moddev診断ツール[`diagnostics_getCrashReports`等]はUUID形式の`instanceId`を要求しPrismLauncher連携インスタンスには非対応のため、代わりにwindows-cli経由でホストファイルシステムを直接確認する方式を採った)を確認したところ、`crash-reports/crash-2026-08-27_21.21.52-fml.txt`にMod読み込みクラッシュが記録されていた。

   **原因**: `mods.toml`のModularRouters依存宣言`versionRange="[10.2,)"`に対し、実際にForgeへ報告されるModularRoutersのバージョン文字列が`1.19.2-10.2.19`(MCバージョンをプレフィックスに含む、1.19.2世代特有のバージョン表記)であったため、Forgeのバージョン範囲比較が`1.19.2-10.2.19 >= 10.2`を満たさないと判定し、`Mod fluidrouters requires modularrouters 10.2 or above, Currently, modularrouters is 1.19.2-10.2.19`で起動を拒否していた。

   **対処**: `versionRange`を実際の報告バージョン形式に合わせて`"[1.19.2-10.2,)"`へ修正。再ビルド(`build_run` buildId `7fb54cf4-3f0a-44bd-b81a-e7368fee5e13`、SUCCESS)・`project_syncPrismInstanceMods`再同期・`project_launchPrismInstance`再実行まで完了。
4. 再起動後の起動確認は、ユーザーが同時刻に別Target(BuildingGadgetsAE2Request-Forge-1.20.1)のPrismLauncherインスタンスを実機で使用中(常駐PrismLauncherプロセスが当該インスタンスの`-l`引数で起動しゲームプロセスも生存中)であったため、PrismLauncherのQt LocalPeer単一インスタンス機構により新規`-l FluidRouters-Forge-1.19.2`要求が正しく処理されず(`project_checkPrismInstanceStatus`は`alive:false`のまま、`logs/latest.log`のタイムスタンプも更新されず新規ゲームプロセスが起動していないことを確認)、**このセッション内では起動確認を完了できなかった**。ユーザーの実機占有状況が既知の問題(Decisions/2026-08-07-mc-moddev-mcp-server-prism-checkstatus-alive-false-bug.md)とは別の要因のため、常駐PrismLauncherを強制終了する対処はユーザーの実行中作業を妨げる可能性があり見送った。

5. ユーザーがBuildingGadgetsAE2Request側のPrismLauncherを終了したことを確認後、`project_launchPrismInstance`を再実行(pid 23968)。`project_checkPrismInstanceStatus`が`alive:true`に遷移し、`logs/latest.log`のタイムスタンプ更新(新規ゲームセッション開始)を確認した。

6. **正常起動を実機ログで確認済み**:
   - `crash-reports/`に新規クラッシュレポートは生成されず(2回目のクラッシュ以前の古い1件のみ残存)。
   - `logs/latest.log`全文を`ERROR`/`FATAL`/`Exception`/`Cowardly`で検索し、該当行ゼロを確認(1回目のクラッシュ時に大量発生していた`Cowardly refusing to send event ... to a broken mod state`が完全に解消)。
   - `logs/latest.log`にModularRoutersの`Modular Routers is loading!`、Forge Version Checkによる`[modularrouters] Found status: BETA Current: 1.19.2-10.2.19`(修正した`versionRange`が実際に受理されたことの直接証拠)、テクスチャアトラス生成・サウンドエンジン起動・レシピマネージャ読み込みまで、エラー無く一貫して進行していることを確認。
   - `logs/debug.log`でMixin適用ログを確認: `fluidrouters.mixins.json`が登録され(`Compatibility level JAVA_17 ... is higher than the maximum level supported by this version of mixin (JAVA_13)`という警告は出るが致命的ではない)、5 Mixinのうち4件(`CamouflageableBlockMixin`→`CamouflageableBlock`、`CamouflageUpgradeMixin`→`CamouflageUpgrade`、`ModuleSettingsMessageMixin`→`ModuleSettingsMessage`、`MFLocatorMixin`→`MFLocator`)がタイトル画面到達までに実際に対象クラスへMixing(適用)されたことを確認できた。残る`BeamLineThicknessMixin`はビーム描画クラスが実際にレンダリングされるまでロードされない(=ワールド内でFluidRouterのビームを表示させて初めて発火する)性質上、タイトル画面到達時点では未適用のままで正常(2.6節のMixin互換レベル懸念は、少なくとも起動時点では致命的な不整合が無いことが実証されたため解消)。
   - `project_checkPrismInstanceStatus`は`alive:true`を維持しており、クラッシュせず安定して起動し続けていることを確認した。

**結論**: 1.19.2版のビルド・実機起動確認(本タスクの範囲であるクラッシュ有無の確認)は完了。ワールド内でのビーム描画・実際のアイテム授受等の視覚的・機能的動作確認はユーザー本人が行う。

### 4.4 JEI・Mekanism導入(2026-08-28追記)

ユーザー依頼により、開発時ランタイム用としてJEI・Mekanismを実際にPrismLauncherインスタンスへ導入した。当初はgradle.properties側の依存宣言(コンパイル用)のみでmc-moddev側のModRelationとして未登録だったため、`project_syncPrismInstanceMods`の同期対象に含まれていなかった(1.20.1版はテンプレート`MainDev-1.20.1-Forge`経由でJEI/Mekanismが供給されていたが、1.19.2版はtemplateId未設定のため同様の経路が無かった)。

- `dependency_add`でTarget固有のModRelation(RECOMMENDED)としてJEI(Modrinth `jei`)・Mekanism(Modrinth `mekanism`)を追加。
- `dependency_acquireDirect`で、既存の`gradle.properties`記載バージョンと同一の実体ファイルをピン留め: JEI `11.39.0.1068`(`jei-1.19.2-forge-11.39.0.1068.jar`)、Mekanism `10.3.9.13`(`Mekanism-1.19.2-10.3.9.13.jar`)。
- `project_syncPrismInstanceMods`で両jarをmods/へ同期、`project_launchPrismInstance`(`onAlreadyRunning: restart`)で再起動。
- 実機ログで確認: `mekanism.common.Mekanism: Version 10.3.9 initializing... / Mod loaded.`、JEIが`Registering ingredients: jei:minecraft`/`mekanism:jei_plugin`を正常処理し2045アイテムを登録、`Starting JEI GUI`まで到達。`ERROR`/`FATAL`/`Exception`/`Cowardly`該当ゼロ、新規クラッシュレポート無し。
- JEI起動時に`GUI did not draw the dark background layer behind itself ... FluidRouterScreen`という警告が出るが、これは1.20.1版の`FluidRouterScreen.java`にも同一の未実装(背景描画呼び出し省略)があり、今回の1.19.2移植による新規の退行ではないことを1.20.1版のソースと比較して確認済み(対応する場合は別途Issue化する)。

### 4.5 ユーザー実機報告に基づく3件のバグ修正(2026-08-28)

ユーザーが実機スクリーンショット付きで「Bufferの表示がおかしい」「適正ツールが設定されていない」「ドロップが適切に実装されていない可能性がある」の3点を報告した。調査の結果、根本原因が異なる2種類の問題であることが判明した。

**原因調査1: ブランチ分岐タイミングのズレ(適正ツール・ドロップ問題)**

`Forge/1.20.1`(main)と`Forge/1.19.2`(forge/1.19.2)の`src/main/resources/data`配下を全件`diff`したところ、`data/minecraft/tags/blocks/mineable/pickaxe.json`と`data/minecraft/tags/blocks/needs_iron_tool.json`の2ファイルが1.19.2側にのみ欠落していることが判明した。mainリポジトリの`git log`で追跡すると、この2ファイルはコミット`a069b8a`(2026-08-25 16:11、「FluidRouterブロックに適正ツール(鉄ツルハシ以上)のタグを設定」)で追加され、直後のコミット`52c800c`(同日16:21、「FluidRouterブロックの硬度・サウンド・適正ツールを本家ModularRoutersのmodular_routerと完全一致させる」)で`ModBlocks.java`のブロックプロパティが`.strength(3.5F)` + `.requiresCorrectToolForDrops()`から`.strength(1.5F, 6.0F)` + `.sound(SoundType.METAL)`(タグ主導の判定に一本化)へ変更されていた。

一方`forge/1.19.2`ブランチの起点コミット`ff86a98`の親は`b8b0bb5`(2026-08-24 09:02)であり、これは上記2コミット(2026-08-25)より前のmain上の地点だった。**つまり`forge/1.19.2`ブランチが実際に作成された2026-08-27時点で、2日前にmainへ着地済みだった2コミットを取り込み損ねていた**(ブランチをmainの古い/キャッシュされた参照から切ってしまったことによる分岐タイミングのズレであり、手作業移植のミスではない)。これにより1.19.2版は「専用タグ無し」+「`requiresCorrectToolForDrops()`」という中間状態のまま残っており、適正ツール判定とドロップ挙動がModularRouters本家の`modular_router`ブロックと食い違っていた。

**対処1**: `data/minecraft/tags/blocks/mineable/pickaxe.json`・`data/minecraft/tags/blocks/needs_iron_tool.json`を1.20.1版と同一内容(`{"values": ["fluidrouters:fluid_router"]}`)で新規作成。`ModBlocks.java`のブロックプロパティを1.20.1版の現在のHEAD内容に合わせ、`.strength(3.5F)` + `.requiresCorrectToolForDrops()`を`.strength(1.5F, 6.0F)` + `.sound(SoundType.METAL)`(`SoundType`のimport追加)に変更した。ただし1.19.2の`BlockBehaviour.Properties.of()`は引数無しオーバーロードが存在しない(4.2節1参照)ため、1.19.2固有の`.of(Material.METAL)` + `.color(MaterialColor.METAL)`はそのまま維持し、1.20.1のHEAD内容とマージする形で反映した。

**原因調査2: Bufferゲージ(タンク表示)のテクスチャバインド漏れ(Buffer表示問題)**

`FluidRouterScreen.java`の`renderTankGauge`メソッドを1.20.1版と比較したところ、ロジック自体(座標計算・tint色計算・`fill`/`blit`呼び出し順序)は1:1で一致していたが、1.20.1版が使う`GuiGraphics.blit(x, y, blitOffset, w, h, TextureAtlasSprite)`はスプライトの所属アトラスへ**自動的にテクスチャバインドを行う**のに対し、1.19.2の移植先で使っている`GuiComponent`静的`blit(PoseStack, x, y, blitOffset, w, h, TextureAtlasSprite)`(blitOffset付き6引数版)は**バインドを一切行わず、呼び出し時点で既にバインドされているテクスチャをそのまま使う**という重要な差異があった(GuiGraphics導入に伴うレンダリング方式の根本的な違い)。

`renderBg`内では直前に`RenderSystem.setShaderTexture(0, TEXTURE)`でGUI背景テクスチャ(`router.png`)をバインドしたままタンクゲージの描画に入っていたため、**タンク内液体スプライトのUV座標を、GUI背景テクスチャの ピクセルに対して適用してしまっていた**(結果、液体の見た目ではなくGUIテクスチャの一部が誤って表示される)。これが「Bufferの表示がおかしい」の直接的な原因と判断した。同一クラス内の`FluidFilterSlotRenderer.java`(モジュール画面のフィルタスロット上の液体アイコン描画)では`RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS)`を明示的に呼んでから`GuiComponent.blit`している正しい実装が既に存在しており、この対比からも原因の妥当性を確認できた。

**対処2**: `renderTankGauge`内、`blit(poseStack, x, y, 0, TANK_WIDTH, TANK_HEIGHT, sprite)`の直前に`RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS)`を追加(なお`sprite.atlasLocation()`は1.19.2のマッピングには存在せず、`build_run`のコンパイルエラーで判明したため`TextureAtlas.LOCATION_BLOCKS`定数を使用)。

**検証**: 上記3ファイル(`ModBlocks.java`・`FluidRouterScreen.java`・タグ2件)の修正後、`build_run`(1回目は`sprite.atlasLocation()`のコンパイルエラーでFAILED、修正後の2回目`build_run`でSUCCESS)→`project_syncPrismInstanceMods`→`project_launchPrismInstance`(`onAlreadyRunning: restart`)を実行し、実機の`logs/latest.log`を`ERROR`/`FATAL`/`Exception`/`Cowardly`で検索して該当ゼロ、`crash-reports/`に新規クラッシュレポートが生成されていないことを確認した。サウンドエンジン起動ログまで到達しており、タイトル画面までの正常起動を確認済み。**ブロック設置後の見た目・実際のツール判定・ドロップ挙動そのものの視覚的確認はユーザー本人が行う範囲**(本タスクの制約どおり)。

### 4.6 追加報告分の2件の修正(2026-08-28)

4.5節の3件の修正後、ユーザーから続けて次の2件が報告された。

**④ ルーター破壊後にデータが保持されない**

原因は`FluidRouterBlock.java`側のコードではなく、ルーティングテーブル`data/fluidrouters/loot_tables/blocks/fluid_router.json`の内容不足だった。本家ModularRoutersの`modular_router`用ルーティングテーブル(jar内`data/modularrouters/loot_tables/blocks/modular_router.json`を実際に展開して確認)は`minecraft:copy_name`(表示名の引き継ぎ)と`minecraft:copy_nbt`(ブロックエンティティの`Modules`/`Upgrades`/`Redstone`を`BlockEntityTag`配下へコピー)の2ファンクションを持ち、`ModularRouterBlock.m_5871_`(=`appendHoverText`)がこの`BlockEntityTag`を読んでツールチップに表示する設計になっている。1.20.1版の`fluid_router.json`は同じ2ファンクションを備えていたが、**1.19.2版だけルーター名を落とすだけの最小限のルーティングテーブル(ファンクション無し)のままだった**ため、破壊してアイテム化した瞬間にモジュール・アップグレード・レッドストーン設定が失われていた。1.20.1版の`fluid_router.json`をそのまま1.19.2側へコピーして解消(1.19.2でも`copy_name`/`copy_nbt`ファンクションはvanillaの安定APIで互換性問題は無い)。

**この修正は4.5節と同じ「ブランチ分岐タイミングのズレ」問題の一部ではなく、`data/`配下ファイルの内容比較(`diff -rq`)まで踏み込んで初めて発見できた別の欠落**だった。4.5節時点ではファイル名一覧の突き合わせ(存在/欠落の確認)のみに留めていたため見逃していた。念のため`Forge/1.20.1`と`Forge/1.19.2`の`data/`配下全体を`diff -rq`で内容比較したところ、この`fluid_router.json`以外に実質的な差分は無いことを確認済み(適正ツールタグ2件はBOM・末尾改行のみの差分で内容は同一)。

**⑤ 液体ルーター以外のアイテムがModularRoutersのクリエイティブタブに追加される**

2.7節5番で「既知の許容差異」として文書化していた事項に対する追加対応。1.20.1版は`CreativeModeTab.builder().displayItems((params, output) -> {...})`(1.19.4以降の新API)で、各アイテム自身の`Item.Properties`側のタブ指定に関係なく、明示的に指定した10アイテムだけをFluid Routersタブに表示する。1.19.2にはこの`displayItems`コールバックが無いが、同等の仕組みとして**1.19.2時点の`CreativeModeTab`が持つ`fillItemList(NonNullList<ItemStack>)`(protectedメソッド、オーバーライドでデフォルトのレジストリ自動走査を完全に置き換えられる)を使えば同じことができる**と判断し、`ModCreativeTabs.java`にこのオーバーライドを追加、1.20.1版の`displayItems`と同じ10アイテム(`FLUID_ROUTER`+モジュール8種+アップグレード1種)を明示的に`items.add(new ItemStack(...))`で追加した。`build_run`で`fillItemList`のシグネチャが実在することを確認済み(コンパイル成功)。

**追加対応(2026-08-28、ユーザー指示により実施)**: 上記時点では9アイテムがModularRoutersタブ側にも重複表示される既知の限界を残していたが、ユーザーから「追加対応をしてください」との指示を受け、リフレクションを使わずに完全解消する方法を調査・適用した。

実機の`net.minecraft.world.item.Item`クラス(1.19.2公式マッピング版、mc-moddev-mcp-serverコンテナ内の`forge-1.19.2-43.5.0_mapped_official_1.19.2.jar`を`javap -c -p`で直接逆アセンブルして確認)には、`fillItemCategory(CreativeModeTab, NonNullList<ItemStack>)`が内部で呼ぶ`protected boolean allowedIn(CreativeModeTab)`という保護メソッドが存在する。デフォルト実装は「Forge拡張の`getCreativeTabs()`(既定では`getItemCategory()`を単一要素のリストとして返す)のいずれかに一致するか、`getItemCategory()`(コンストラクタで固定される`category`フィールド)が対象タブ自身または検索タブ(`TAB_SEARCH`)と一致するか」を判定している。このメソッドは`protected`(`private`ではない)ため、**通常のJavaのオーバーライドだけで完全に差し替えられる**ことが判明した(`getCreativeTabs()`だけをオーバーライドする案も検討したが、`allowedIn`側に旧来の`category`フィールドを使ったフォールバック判定が残っているため、`getCreativeTabs()`だけでは重複を防げないことをバイトコードで確認済み。`allowedIn`自体を丸ごと差し替える方が確実)。

これにより、9アイテム(`FluidPullerModule`/`FluidPullerModule2`/`FluidSenderModule`/`FluidSenderModule2`/`FluidSenderModule3`/`FluidDistributorModule`/`FluidVoidModule`/`TankUpgrade`/`BalancerAugment`)それぞれに次のオーバーライドを追加した(リフレクション・Mixin不使用、プロジェクト方針に完全準拠):

```java
@Override
protected boolean allowedIn(net.minecraft.world.item.CreativeModeTab tab) {
    return tab == com.yuuhamu.fluidrouters.registry.ModCreativeTabs.FLUID_ROUTERS_TAB
            || tab == net.minecraft.world.item.CreativeModeTab.TAB_SEARCH;
}
```

これにより、ModularRoutersタブ側の自動走査(`fillItemCategory`経由)がこれら9アイテムに対して`allowedIn(MR_CREATIVE_TAB)`を呼んでも常に`false`を返すため重複表示が完全に解消し、Fluid Routersタブへの表示(4.6節の`fillItemList`オーバーライドによる明示登録)とクリエイティブ検索タブでの検索可能性は維持される。`build_run`(SUCCESS)→`project_syncPrismInstanceMods`→`project_launchPrismInstance`(`onAlreadyRunning: restart`)を実行し、実機の`logs/latest.log`で`ERROR`/`FATAL`/`Exception`/`Cowardly`該当ゼロ、新規クラッシュレポート無し、サウンドエンジン起動までの正常起動を確認済み。**⑤の既知の限界は完全に解消した。**

上記2件の修正後、`build_run`(SUCCESS)→`project_syncPrismInstanceMods`→`project_launchPrismInstance`(`onAlreadyRunning: restart`)を実行し、実機の`logs/latest.log`で`ERROR`/`FATAL`/`Exception`/`Cowardly`該当ゼロ、新規クラッシュレポート無し、サウンドエンジン起動(タイトル画面到達)までの正常起動を確認した。

### 4.7 Mk3レーザー・液体色・太さ上限の3件修正(2026-08-28、`Forge/1.20.1`のローカル未コミット差分からの移植)

ユーザーから「Mk3のレーザーを本家と同じ仕様にしてください」「液体色レーザーの色が正しくありません」「レーザーの太さ上限がありません」の3点が報告され、あわせて「これらは直近で修正した1.20.1であった問題です。GitHubだけでなくローカルのデータも閲覧してください」との指示を受けた。

**発見プロセス(重要な運用上の教訓)**: `github_repo_push`の履歴・`Forge/1.20.1`の`git log`を確認しても該当の修正コミットは1件も見つからなかった。指示どおり`device_bash`で`Forge/1.20.1`のローカル作業ツリーを直接`git status`/`git diff`したところ、該当3件の修正一式が**GitHubへは一切push・commitされておらず、ローカルの未コミット変更としてのみ存在**していることが判明した(`build.gradle`/`gradle.properties`のmekanism_version・mod_version更新など無関係な変更も同じ作業ツリーに混在していたため、それらは意図的に移植対象から除外した)。**今後「1.20.1で直近修正済み」という報告を受けた場合は、pushされたコミットの確認だけで終わらせず、対象ブランチの作業ツリーの未コミット差分(`git status`/`git diff`)まで必ず確認すること**を今回の教訓として明記する。

**① Mk3レーザー(クロスディメンション送信)の仕様修正**

修正前は、Mk3送信モジュール(`FluidSenderModule3`)が生成するビームが、通常の送信/受信モジュールと同じ`CompiledFluidTransferModule2`をそのまま使っており、本家ModularRoutersのMk3(クロスディメンション送信)特有のビーム表現(ルーター前方1マス先へ向かう短い紫色のフェードするビーム)になっていなかった。

対処として、`CompiledFluidTransferModule3`(`CompiledFluidTransferModule2`を継承する空のマーカーサブクラス)を新設し、`FluidSenderModule3`のコンパイル済みモジュール生成をこのクラスに切り替えた。`FluidTransferUpgradeLogic.addFluidBeam`に`boolean crossDimensionSender`引数を追加し、呼び出し元で`compiledModule instanceof CompiledFluidTransferModule3`により判定。Mk3の場合は`SEND_MK3_BEAM_COLOR = 0x800080`(紫)を使い、ビームの終点をルーターの向いている方向(`router.getAbsoluteFacing(ModuleItem.RelativeDirection.FRONT)`)へ1マス分(`routerPos.relative(facing, 1)`)に固定し、`fade=true`(アイテムをフェードさせる)・`reversed=false`とした。通常モジュールの経路(`PULL_BASE_COLOR`/`SEND_BASE_COLOR`、`fade=false`)には影響しない。

**② 液体色レーザーの色計算修正**

修正前は`FluidItemBeamMessage`が流体の生のtint値(`IClientFluidTypeExtensions.getTintColor()`)をそのままビームの色として使っており、多くの流体で実際のテクスチャの見た目と乖離した色になっていた。

`FluidBeamHaloRenderer`に`getFluidRepresentativeColor(Fluid)`(`Map<Fluid,Integer>`によるキャッシュ付き)と`computeFluidRepresentativeColor(Fluid)`を新設し、流体のstillテクスチャ(`Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture())`)の全ピクセルを走査してRGB平均値を求め、tint色と乗算した「実際にゲーム内で見える色」を算出するよう変更した。`FluidItemBeamMessage`はこの値を使うよう修正(`fade`フィールド・コンストラクタ引数・buf読み書きも追加し、Mk3の`fade=true`をクライアント側の`BeamData`まで伝播させるようにした)。

1.20.1版の実装は`TextureAtlasSprite.contents()`(`SpriteContents`経由でのピクセル取得)と`FastColor.ABGR32`の静的ヘルパー(`alpha()`/`red()`/`green()`/`blue()`)を使用していたが、**1.19.2時点の`TextureAtlasSprite`にはこれらのメソッドが存在せず**(`javap`での事前確認により判明、`getWidth()`/`getHeight()`/`getPixelRGBA(frame, x, y)`という旧世代のAPI形状)、**`FastColor`クラス自体は1.19.2にも存在するが中身が空で`ABGR32`ネストクラスが無い**ため、1.19.2向けにはピクセル走査を`getPixelRGBA(0, x, y)`+手動ビットシフト(alpha: bit24-31、blue: bit16-23、green: bit8-15、red: bit0-7のABGR32パッキング)による抽出に置き換えて対応した。

**③ レーザー太さの上限修正**

修正前は、FluidRoutersが重ねて描画する液体色ハロー(`FluidRenderTypes.HALO_LINE_SHARD`)の線幅が固定`26.0`、かつModularRouters本家自身のビーム線(`ModRenderTypes`の`BEAM_LINE_THICK`/`BEAM_LINE_THIN`)の線幅定数(`10.0`/`3.0`)には一切手を加えていなかったため、アイテム数が多いビームほど視覚的に太く・目立ちすぎる状態だった。

対処として、`FluidRenderTypes.HALO_LINE_SHARD`の幅を`26.0`→`18.0`に縮小。加えてサードパーティ(ModularRouters本体)クラス`me.desht.modularrouters.client.render.ModRenderTypes`の`<clinit>`(静的初期化子)内の線幅定数`10.0`/`3.0`を、新設したMixin`BeamLineThicknessMixin`(`@ModifyConstant`+`@Constant(doubleValue=...)`)で`2.0/3.0`倍にスケールする形で縮小した(第三者クラスの定数書き換えのため、プレーンJavaでの解決ができずMixinを使用。プロジェクト方針のMixin抑制方針とは矛盾しないケースと判断: 対象が自ドメイン外のクラスであり、プレーンJavaでの代替手段が存在しないため)。`fluidrouters.mixins.json`の`client`配列へ`BeamLineThicknessMixin`を追加登録した。

**検証**: 上記変更後の`build_run`は初回で`SUCCESS`(`javap`による事前API検証が的中し、コンパイルエラー無しで一発成功)。`project_syncPrismInstanceMods`→`project_launchPrismInstance`(`onAlreadyRunning: restart`)を実行し、起動プロセスの生存確認(`project_checkPrismInstanceStatus`で`alive:true`)、`crash-reports/`に新規クラッシュレポートが生成されていないことを確認、実機の`logs/latest.log`を`ERROR`/`FATAL`/`Exception`/`Cowardly`で検索して該当ゼロ、`Sound engine started`ログの出現(タイトル画面到達)を確認済み。**ビームの色・太さ・Mk3の見た目が実際にユーザーの期待どおりかという視覚的な最終確認はユーザー本人が行う範囲**(本タスクの制約どおり)。


### 4.8 Puller/SenderモジュールでStack Upgradeが転送量に反映されない不具合の修正(2026-08-28)

ユーザーから「1.19.2のみ、Stack Upgradeを挿入しても転送量が増えない」との報告を受けた。1.20.1版では同一ロジックで正常に動作しており、当初は`CompiledFluidDistributorModule#executeBalanced`のプッシュ時バジェット計算(`Math.min(allowance, tank.getFluidInTank(0).getAmount())`、ルーター自身のタンク残量による頭打ち)が原因ではないかと仮説を立てて調査したが、これは設計どおりの正常動作であり無関係と判明した。ユーザーからの「正確にはPullerにStackが反映されていないようです」という指摘により、調査対象をPuller/Sender系モジュール自体のコンパイル処理に絞り込み、最終的に本家ModularRoutersのバンドルバージョン差異が根本原因であることを突き止めた。

**調査手法**: 一時的な`LOGGER.info`診断ログ(`LogManager.getLogger("FluidRouters/<Tag>")`、プロジェクト既存の規約に準拠)を`CompiledFluidDistributorModule`・`FluidRouterBlockEntity`に追加し、`build_run`→`project_syncPrismInstanceMods`→`project_launchPrismInstance`→実機ログ確認のサイクルを繰り返した上で、最終的に本家ModularRoutersのvendorライブラリそのものをCFR(`cfr-0.152.jar`、`--extraclasspath`指定でネストクラスまで解析)で1.19.2向け(10.2.1)・1.20.1向け(12.1.1)の両方を逆コンパイルし、`CompiledFluidModule1`クラスの実装差分を直接比較した(Gradleのvendor依存キャッシュ: `/app/.gradle/caches/forge_gradle/deobf_dependencies/maven/modrinth/modular-routers/<version-dir>/modular-routers-<version>.jar`)。

**根本原因**: ModularRoutersの`CompiledFluidModule1`は、モジュールアイテムのNBTタグ`"MaxTransfer"`から転送量上限を読み取り`private final int maxTransfer`フィールドにキャッシュするが、この値を実際に使う`doTransfer()`の実装が本家側のバージョンによって異なっていた。

- 1.19.2がバンドルする10.2.1系: `doTransfer()`が`this.maxTransfer`(コンストラクタで一度だけ読み込んだprivateフィールド)を直接参照する。
- 1.20.1がバンドルする12.1.1系: `doTransfer()`が`this.getMaxTransfer()`(オーバーライド可能な仮想メソッド)を経由する。

本MODのStack Upgradeによる転送量上限拡張は`getMaxTransfer()`のオーバーライドとして実装していたため、12.1.1系(1.20.1)では正しく反映される一方、10.2.1系(1.19.2)では`doTransfer()`がオーバーライドを一切経由せず、常にNBT由来の既定値(未設定時1000mB)のまま転送されていた。`Distributor`モジュールは本家の`doTransfer()`を経由しない完全独自の`transfer()`/`executeBalanced()`実装のため、この問題の影響を受けていなかった(これが当初「Distributor側は正常に見えるのにPuller/Senderだけおかしい」という非対称な症状として観測された理由)。

**対処**: `private final`フィールドはコンストラクタ実行時にNBTから読み込まれる性質を利用し、コンパイル処理(`installCompiler`のコンパイラ生成ラムダ)内で、本家コンパイル済みモジュールのコンストラクタが呼ばれる**前**に、NBT上の`"MaxTransfer"`タグそのものをStack Upgrade計算後の値で書き換える回避策を採用した。`FluidTransferUpgradeLogic`に新設した`forceMaxTransfer(ItemStack stack, int maxTransfer)`(既存の`forceDirection`と同様のパターン)を、影響を受ける5クラス(`FluidPullerModule`/`FluidPullerModule2`/`FluidSenderModule`/`FluidSenderModule2`/`FluidSenderModule3`)の`installCompiler`ラムダから、`forceDirection`呼び出し直後・コンパイル済みモジュールのコンストラクタ呼び出し直前に呼び出すよう統一した。

**検証**: 修正後の`build_run`は`SUCCESS`。`project_syncPrismInstanceMods`→`project_launchPrismInstance`で再起動し、`logs/latest.log`を`ERROR`/`FATAL`/`Exception`/`Cowardly`(大文字小文字区別なし)で検索して該当ゼロ、`Sound engine started`の出現(タイトル画面到達)を確認済み。実機でのStack Upgrade枚数と転送量の対応関係が期待どおりかというゲームプレイ上の最終確認はユーザー本人が行った上で「修正されました」との確認を得た。調査中に追加した一時診断ログは全て削除し、`CompiledFluidDistributorModule.java`・`FluidRouterBlockEntity.java`は`diff`により`Forge/1.20.1`側と再度完全一致することを確認済み。

**今後のポート作業への教訓**: 「本家ライブラリの同一メソッドが、本家側のバージョン間でオーバーライド可否(仮想ディスパッチか、コンストラクタキャッシュされたprivateフィールド直接参照か)を変えている」ケースは、こちらのオーバーライドコードが変わっていなくても、本家側のバンドルバージョンが違う移植先バージョンでだけ静かに無効化されうる。片方のバージョンだけで発生する不具合を調査する際は、自MOD側のロジック比較だけでなく、**両バージョンが依存する本家ライブラリ自体の実装差分をCFR等で直接比較する**ことを、Distributor側の「タンク残量による頭打ち」という別の(正常だが紛らわしい)挙動に惑わされる前の、より早い段階での調査手段として検討すべきである。


## 5. 参照資料

- `Z:\Claude\Projects\MinecraftMods\FluidRouters\design\PORT-DESIGN-multi-version-expansion-2026-08-27.md`(元設計書、全5バージョン共通)
- `Z:\Claude\Tools\tmp_mrdecomp_1192\`(ModularRouters 1.19.2実機解析、全352クラス一覧・デコンパイル済みソース・`modular-routers-1.19.2-10.2.19.jar`本体)
- [MinecraftForge/MinecraftForge — 1.19.xブランチ mdk/build.gradle](https://github.com/MinecraftForge/MinecraftForge/blob/1.19.x/mdk/build.gradle)
- [MinecraftForge/MinecraftForge — 1.19.xブランチ ForgeCapabilities.java](https://github.com/MinecraftForge/MinecraftForge/blob/1.19.x/src/main/java/net/minecraftforge/common/capabilities/ForgeCapabilities.java)
- [maven.blamejared.com — jei-1.19.2-forge](https://maven.blamejared.com/mezz/jei/jei-1.19.2-forge/maven-metadata.xml)
- [BlockBehaviour.Properties (forge 1.18.2-40.2.1) — .color(MaterialColor)確認用](https://nekoyue.github.io/ForgeJavaDocs-NG/javadoc/1.18.2/net/minecraft/world/level/block/state/BlockBehaviour.Properties.html)
