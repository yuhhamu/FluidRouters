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

- **Mixin互換レベル**: FluidRouters独自の5 Mixin(`MFLocatorMixin`/`CamouflageUpgradeMixin`/`CamouflageableBlockMixin`/`ModuleSettingsMessageMixin`/`BeamLineThicknessMixin`)は1.20.1版で`compatibilityLevel: JAVA_17`を使用している。Forge 43.5.x(1.19.2)が同梱するMixinライブラリの実バージョン・JAVA_17対応可否は一次資料で確認できていない。ModularRouters自体はMixinを使用しないため実機以外での確認手段がなく、**`build_run`成功後の実機起動テスト(Prismインスタンス起動+ログ確認)で最終確認する**。Mixinが発火しない場合はコンパイル自体は通ってもクラッシュ・機能欠落として顕在化するため、起動テスト時にMixin適用ログ(デバッグログ運用ポリシーに従い各Mixinに`LOGGER.info`を仕込み済み)を必ず確認すること。

## 3. 移植手順(実施記録)

1. `Z:\Claude\Projects\MinecraftMods\FluidRouters\Forge\1.19.2`へ、既存リポジトリ(`https://github.com/yuhhamu/FluidRouters.git`)を新規clone。
2. `main`ブランチから`forge/1.19.2`ブランチを新規作成(Git運用ポリシーのブランチ命名規則に準拠)。
3. `gradle.properties`: `minecraft_version`/`minecraft_version_range`/`forge_version`/`forge_version_range`/`loader_version_range`/`mapping_version`/`modularrouters_version`/`jei_version`/`mekanism_version`を1.19.2向けに更新(`mod_version`はバージョン番号ごとに独立カウントするポリシーに従い`0.1.0`のまま)。
4. `src/main/resources/META-INF/mods.toml`: ModularRouters依存の`versionRange`を`[10.2,)`に更新。
5. `build.gradle`: バージョン更新なし(2.2節参照)。依存関係コメントの日付・根拠のみ1.19.2向けに更新。
6. Javaソース45ファイルはコピーしたまま無変更(2.1節参照)。ビルドで初めて顕在化する差分があれば本節に追記する。
7. README.md/CURSEFORGE.md/DEVELOPMENT.mdのバージョン表記(Minecraft/Forgeバージョン、依存Modバージョン、ビルド手順のパス)を1.19.2向けに更新。
8. mc-moddev側: `toolchain.registerMcVersion`(1.19.2)、`toolchain.registerLoaderVersion`(FORGE 1.19.2 43.5.0 recommended / 43.5.2 latest)、`project.addTarget`(FORGE, 1.19.2)、`project.setTargetSourcePath`、`project.setTargetGitBranch`、`dependency.add`(ModularRouters、Target固有)を実施。

## 4. ビルド・起動確認の結果

(build_run・Prismインスタンス起動の結果をここに追記する)

## 5. 参照資料

- `Z:\Claude\Projects\MinecraftMods\FluidRouters\design\PORT-DESIGN-multi-version-expansion-2026-08-27.md`(元設計書、全5バージョン共通)
- `Z:\Claude\Tools\tmp_mrdecomp_1192\`(ModularRouters 1.19.2実機解析、全352クラス一覧・デコンパイル済みソース・`modular-routers-1.19.2-10.2.19.jar`本体)
- [MinecraftForge/MinecraftForge — 1.19.xブランチ mdk/build.gradle](https://github.com/MinecraftForge/MinecraftForge/blob/1.19.x/mdk/build.gradle)
- [MinecraftForge/MinecraftForge — 1.19.xブランチ ForgeCapabilities.java](https://github.com/MinecraftForge/MinecraftForge/blob/1.19.x/src/main/java/net/minecraftforge/common/capabilities/ForgeCapabilities.java)
- [maven.blamejared.com — jei-1.19.2-forge](https://maven.blamejared.com/mezz/jei/jei-1.19.2-forge/maven-metadata.xml)
