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

## 5. 参照資料

- `Z:\Claude\Projects\MinecraftMods\FluidRouters\design\PORT-DESIGN-multi-version-expansion-2026-08-27.md`(元設計書、全5バージョン共通)
- `Z:\Claude\Tools\tmp_mrdecomp_1192\`(ModularRouters 1.19.2実機解析、全352クラス一覧・デコンパイル済みソース・`modular-routers-1.19.2-10.2.19.jar`本体)
- [MinecraftForge/MinecraftForge — 1.19.xブランチ mdk/build.gradle](https://github.com/MinecraftForge/MinecraftForge/blob/1.19.x/mdk/build.gradle)
- [MinecraftForge/MinecraftForge — 1.19.xブランチ ForgeCapabilities.java](https://github.com/MinecraftForge/MinecraftForge/blob/1.19.x/src/main/java/net/minecraftforge/common/capabilities/ForgeCapabilities.java)
- [maven.blamejared.com — jei-1.19.2-forge](https://maven.blamejared.com/mezz/jei/jei-1.19.2-forge/maven-metadata.xml)
- [BlockBehaviour.Properties (forge 1.18.2-40.2.1) — .color(MaterialColor)確認用](https://nekoyue.github.io/ForgeJavaDocs-NG/javadoc/1.18.2/net/minecraft/world/level/block/state/BlockBehaviour.Properties.html)
