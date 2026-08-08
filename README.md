# FluidRouters

ModularRouters(desht/ModularRouters, MC1.20.1)の**正規アドオン**として実装した、
液体を転送するMinecraft Forge 1.20.1 MOD。本家を必須依存とし、可能な限り本家の
実クラス・実ロジックをそのまま再利用することで、本家と同じ使用感を実現している。

## アーキテクチャ: 「正規拡張モジュール」+「模倣ブロック」

今回のリクエスト「ModularRoutersのアドオンとして、本家のコードを利用する。モジュールは
正規の拡張で進め、Routerブロックは可能な限り模倣したブロックにする」を実現するにあたり、
以下の技術的制約が判明したため、その中で最大限「正規」を追求する設計にしている。

### 判明した制約

- 本家の `CompiledModule#execute(ModularRouterBlockEntity router)` は、引数の型が本家の
  実BlockEntityクラスに**直接固定**されている(インターフェースではない)。そのため、
  別のBlockEntityクラス(本MODのFluidRouterBlockEntity)から本家の`execute()`を
  正規の手順で呼び出すことはできない(Mixin/ASMを使えば可能だが、本プロジェクトの方針として
  使用しない)。
- 本家のRouterは内部に液体タンクを持たず、1個の「バッファスロット」に入った液体コンテナ
  アイテム(バケツ等)を介して液体を扱う。ユーザー要望の「タンクを持つ専用ブロック」とは
  設計が異なる。
- 本家のGUI連携ヘルパー `MFLocator.moduleInRouter()` は実ModularRouterBlockEntity型に
  型チェックが固定されており、別ブロックのスロットからは使えない。

### 採用した設計

**モジュール(正規拡張)**: `FluidPullerModule` / `FluidSenderModule` は本家の実クラス
`me.desht.modularrouters.item.module.FluidModule1` を、`FluidPullerModule2` /
`FluidSenderModule2` / `FluidSenderModule3` は本家の実クラス `FluidModule2` を、
それぞれ正規に継承している。設定画面・フィルター・ツールチップは完全に本家のものを
そのまま使う。`FluidDistributorModule` のみ、本家に液体版の対応物が存在しないため、
本家の実`SenderModule2`(publicなカスタムcompilerコンストラクタを持つ)を正規継承し、
本家の実GUI(`ModMenuTypes.DISTRIBUTOR_MENU` / `DistributorModuleScreen`)をそのまま
流用することで、最大8ターゲット・4戦略(Round Robin/Random/Nearest First/Furthest
First)・Pull/Push切替を本家同等に実装している。実行ロジックのみ独立クラス
`CompiledFluidDistributorModule`(本家の`CompiledDistributorModule`のアルゴリズムを
液体転送用に移植したもの)で行う。詳細は`LICENSE-THIRD-PARTY.md`とObsidianの
`Knowledge/fluidrouters-distributor-full-reimplementation`を参照。

なお、本家の`CompiledModule#execute(ModularRouterBlockEntity router)`は引数型が本家の
実BlockEntityクラスに固定されているため、いずれのモジュールも「本家のCompiled系クラスは
設定を読み取るためだけに(router=nullで)構築し、実際の実行(液体転送)は自前の
`FluidRouterBlockEntity`側で行う」という設計で統一している。

**FluidRouterブロック(模倣ブロック)**: 本家の`ModularRouterBlockEntity`を模倣した新規
ブロックとして実装。9モジュールスロット+5アップグレードスロットという構成、
`FACING`/`ACTIVE`ブロックステート(本家の`ModularRouterBlock.FACING`/`ACTIVE`を直接
再利用、モジュールが動作したtickは前面テクスチャが`modular_router_front_active`に
切り替わる)、本家の`RouterRedstoneBehaviour`列挙型をそのまま使うRedstoneモード、
コンパレータ出力は本家と同じパターンを踏襲している。アップグレードスロットは本家の実
UpgradeItem(Speed/Stack/Fluid Upgrade等)をinstanceof判定でそのまま受け付ける。
本家の`ModularRouterBlockEntity`が持つfake player/camouflage/security upgrade/
energy buffer/beam粒子ネットワーキング等は、本MODが使わない機能のため対象外としている。

内部に独自の`FluidTank`(8000mB)を持ち、本家の`execute()`を呼べない代わりに、
本家の`CompiledFluidModule1`を`router=null`で構築する(本家のjavadocで明示的に
サポートされた使い方)ことでモジュールの設定(方向・フィルター・最大転送量・
レギュレーション・終了フラグ)を読み取り、実際の転送だけは自前のタンクに対して行う。
Sender/Puller Mk2・Mk3の遠隔ターゲットは本家の`TargetedModule.getTarget(stack)`を
そのまま呼び出して解決している。

## 追加アイテム

| アイテム | 継承元(本家クラス) | 備考 |
|---|---|---|
| FluidRouter(ブロック) | なし(新規、ModularRouterBlockEntityを模倣) | 内部タンク8000mB |
| FluidPullerModule | `FluidModule1` | 新規作成時はIN(吸込)に初期化 |
| FluidSenderModule | `FluidModule1` | 新規作成時はOUT(送出)に初期化 |
| FluidPullerModule2 | `FluidModule2` | 遠隔ターゲット、射程制限あり |
| FluidSenderModule2 | `FluidModule2` | 遠隔ターゲット、射程制限あり |
| FluidSenderModule3 | `FluidModule2`(`isRangeLimited`/`badDimension`をoverride) | 遠隔ターゲット、無制限 |
| FluidDistributorModule | `ModuleItem`(独自CompiledModule) | 隣接6方向をラウンドロビン分配/収集 |

アップグレード(Speed/Stack/Fluid/Muffler等)は独自実装を持たず、**本家ModularRoutersの
実アイテムをそのまま**FluidRouterのアップグレードスロットで使用する。

## 性能

- 動作間隔: 基本20tick、Speed Upgrade(本家実アイテム)1個につき-2tick、最短2tick。
- 転送量: 基本1000mB/tick、Fluid Upgrade(本家実アイテム)1個につき+1000mB、上限64000mB
  (本家の実際のconfig値は取得できなかったため、同じ「加算式」の形を踏襲した独自の数値)。
- Sender/Puller Mk2・Mk3の射程・遠隔ターゲット判定は、本家`FluidModule2`/`TargetedModule`の
  ロジックをそのまま利用するため、本家Fluid Module 2と同じ挙動になる。

## 遊び方

1. FluidRouterを設置する(向きは設置時のプレイヤーの向きの逆、本家Routerと同じ)。
2. 空手で右クリックするとGUIが開く。上段9スロットがモジュール、その下5スロットが
   アップグレード、左がタンク残量バー、左下がRedstoneモードボタン。
3. モジュールの設定(方向・フィルター・ホワイトリスト/ブラックリスト・終了フラグ・
   遠隔ターゲット)は、**モジュールを手に持って右クリック**(遠隔ターゲット系はスニーク+
   ブロックを右クリック)で開く、本家そのままのGUIで行う。
   - 本家のRouter GUI内で「設置済みモジュールをその場でクリックして設定を開く」ショートカット
     は、本家側APIの型制約により本ブロックでは提供できない(手に持って設定してから挿す、
     または一度取り出して設定し直す運用になる)。
4. バケツ等の液体アイテムを持って本体を右クリックすると、GUIの代わりにタンクへ直接
   注ぐ/汲むことができる。
5. 本家の実Speed/Stack/Fluid/Muffler Upgradeをアップグレードスロットに挿すと性能が上がる。

## ビルド方法

`build.gradle`の依存関係に、ModularRoutersのCurseMaven座標を設定する必要がある
(`curse.maven:modular-routers-250294:<File ID>` の `<File ID>` を、CurseForgeの
ModularRoutersページで使いたいバージョンのファイルIDに差し替える)。手元にビルド済みjarが
依存関係は `F:\claude\MinecraftMods\Mod開発手順書.md` の標準手順に従い、Modrinthのmavenプロキシ
(`maven.modrinth:modular-routers:${modularrouters_version}`)経由で取得する設定済み
(CurseMavenのFile ID方式よりバージョン番号がそのまま使えて簡便。バージョンは
`gradle.properties`の`modularrouters_version`、2026-07-15時点でのMC1.20.1向け最新リリース
`12.1.1`を設定済み)。文字コード対策(`options.encoding = 'UTF-8'` / `filteringCharset = 'UTF-8'`)も
同手順書に沿って織り込み済み。

ビルドは `build.ps1`(`F:\claude\MinecraftMods\build-mod-template.ps1` のコピー、Java/Gradleの
自動検出・インストール込み)を使う:

```
cd F:\claude\MinecraftMods\FluidRouters
powershell -ExecutionPolicy Bypass -File build.ps1
```

このリポジトリには `gradle-wrapper.jar`(バイナリファイル)を含めていないため、`build.ps1`が
PATH上のGradleまたは自動ダウンロードしたGradleを使ってビルドする(プロジェクト固有の
`gradlew.bat`は無い状態でも動く)。

## 未実装・スコープ外

- FluidDistributorModuleの隣接ブロックへの直接の生の液体ブロック汲み出し/注ぎ込み
  (本家CompiledFluidModule1のバケツ相当フォールバックはprivateメソッドで継承先から
  呼べないため、FluidHandlerケーパビリティを持つブロックのみに対応)。
- Router GUI内でのモジュールその場設定ショートカット(前述の型制約により不可)。
- 本家のEco Mode、パーティクル演出、正確なconfig連動の転送レート数値。
- 本家`ModularRouterBlockEntity`のfake player・camouflage upgrade・security upgrade・
  独自energy buffer・item beamパーティクルネットワーキング等(本MODが使わない機能のため
  意図的に対象外)。ACTIVEブロックステートのみ本家と同様に再現している。
- Distributorモジュールの、Pull/Push状態に応じたアイテムアイコンの切り替え(本家は
  `distributor_module`/`distributor_module_pull`の2種を持つが、本MODは常に片方のみ表示)。
