# FluidRouters 開発者向けドキュメント

## アーキテクチャ:「継承モジュール」と「模倣ブロック」

今回のリクエスト「ModularRoutersのアドオンとして、本家のコードを利用する。モジュールは本家クラスを継承する形で進め、Routerブロックは可能な限り模倣したブロックにする」を実現するにあたり、以下の技術的制約が判明したため、その中で「本家クラスの直接継承」を最大限追求する設計にしている。

### 判明した制約

- 本家の `CompiledModule#execute(ModularRouterBlockEntity router)` は、引数の型が本家の実BlockEntityクラスに**直接固定**されている(インターフェースではない)。そのため、別のBlockEntityクラス(本MODのFluidRouterBlockEntity)から本家の`execute()`を直接呼び出すことはできない。Mixin/ASMを使えば可能だが、本プロジェクトの方針として使用しない。
- 本家のRouterは内部に液体タンクを持たず、個々の「バッファスロット」に入った液体コンテナアイテム(バケツ等)を介して液体を扱う。ユーザー要望の「タンクを持つ専用ブロック」とは設計が異なる。
- 本家のGUI連携ヘルパー `MFLocator.moduleInRouter()` は実ModularRouterBlockEntity型に型チェックが固定されており、別ブロックのスロットからは使えない。

### 採用した設計

**モジュール(本家クラス継承)**: `FluidPullerModule` / `FluidSenderModule` は本家の実クラス `me.desht.modularrouters.item.module.FluidModule1` を、`FluidPullerModule2` / `FluidSenderModule2` / `FluidSenderModule3` は本家の実クラス `FluidModule2` を、それぞれ継承している。設定画面・フィルター・ツールチップは完全に本家のものをそのまま使う。`FluidDistributorModule` のみ、本家に液体版の対応物が存在しないため、本家の実`SenderModule2`(publicなカスタムcompilerコンストラクタを持つ)を継承し、本家の実GUI(`ModMenuTypes.DISTRIBUTOR_MENU` / `DistributorModuleScreen`)をそのまま流用することで、最大8ターゲット・4戦略(Round Robin/Random/Nearest First/Furthest First)・Pull/Push切替を本家同等に実装している。実行ロジックのみ独立クラス`CompiledFluidDistributorModule`(本家の`CompiledDistributorModule`のアルゴリズムを液体転送用に移植したもの)で行う。詳細は`LICENSE-THIRD-PARTY.md`とObsidianの`Knowledge/fluidrouters-distributor-full-reimplementation`を参照。

なお、本家の`CompiledModule#execute(ModularRouterBlockEntity router)`は引数型が本家の実BlockEntityクラスに固定されているため、いずれのモジュールも「本家のCompiled系クラスは設定を読み取るためだけに(router=nullで)構築し、実際の実行(液体転送)は自前の`FluidRouterBlockEntity`側で行う」という設計で統一している。

**FluidRouterブロック(模倣ブロック)**: 本家の`ModularRouterBlockEntity`を模倣した新規ブロックとして実装している。7モジュールスロット+5アップグレードスロットという構成。`FACING`/`ACTIVE`ブロックステートは本家の`ModularRouterBlock.FACING`/`ACTIVE`を直接再利用し、モジュールが動作したtickは前面テクスチャが`modular_router_front_active`に切り替わる。本家の`RouterRedstoneBehaviour`列挙型をそのまま使いRedstoneモードやコンパレータ出力は本家と同じパターンを踏襲している。アップグレードスロットは本家の実UpgradeItem(Speed/Stack/Fluid Upgrade等)をinstanceof判定でそのまま受け付ける。本家の`ModularRouterBlockEntity`が持つfake player/camouflage/security upgrade/energy buffer/beam粒子ネットワーキング等は、本MODが使わない機能のため対象外としている。

内部に独自の`FluidTank`(8000mB)を持ち、本家の`execute()`を呼べない代わりに、本家の`CompiledFluidModule1`を`router=null`で構築する(本家のjavadocで明示的にサポートされた使い方)ことでモジュールの設定(方向・フィルター・最大転送量・レギュレーション・終了フラグ)を読み取り、実際の転送だけを自前のタンクに対して行う。Sender/Puller Mk2・Mk3の遠隔ターゲットは本家の`TargetedModule.getTarget(stack)`をそのまま呼び出して解決している。

## 追加アイテム

| アイテム | 継承元(本家クラス) | 備考 |
|---|---|---|
| FluidRouter(ブロック) | なし(新規、ModularRouterBlockEntityを模倣) | 内部タンク8000mB |
| FluidPullerModule | `FluidModule1` | 新規作成時はIN(吸込)に初期化 |
| FluidSenderModule | `FluidModule1` | 新規作成時はOUT(送出)に初期化 |
| FluidPullerModule2 | `FluidModule2` | 遠隔ターゲット、範囲制限あり |
| FluidSenderModule2 | `FluidModule2` | 遠隔ターゲット、範囲制限あり |
| FluidSenderModule3 | `FluidModule2`(`isRangeLimited`/`badDimension`をoverride) | 遠隔ターゲット、無制限 |
| FluidDistributorModule | `ModuleItem`(独自CompiledModule) | 隣接6方向をラウンドロビン分配/収集 |

アップグレード(Speed/Stack/Fluid/Muffler等)は独自実装を持たず、**本家ModularRoutersの実アイテムをそのまま**FluidRouterのアップグレードスロットで使用する。

## 性能

- 動作間隔: 基本20tick、Speed Upgrade(本家実アイテム)1個につき2tick短縮、最短2tick。
- 転送量: 基本1000mB/tick、Fluid Upgrade(本家実アイテム)1個につき1000mB加算、上限64000mB(本家の実際のconfig値は取得できなかったため、同じ「加算式」の形を踏襲した独自の数値)。
- Sender/Puller Mk2・Mk3の範囲・遠隔ターゲット判定は、本家`FluidModule2`/`TargetedModule`のロジックをそのまま利用するため、本家Fluid Module 2と同じ挙動になる。

## ビルド方法

プロジェクト本体は`Z:\Claude\Projects\MinecraftMods\FluidRouters\Forge\1.20.1\`にある。`build.gradle`の依存関係(ModularRoutersのバージョン)は`gradle.properties`の`modularrouters_version`で管理しており、Modrinthのmavenプロキシ(`maven.modrinth:modular-routers:${modularrouters_version}`)経由で取得する。文字コード対策(`options.encoding = 'UTF-8'` / `filteringCharset = 'UTF-8'`)も織り込み済み。

mc-moddev-mcp-server経由でのビルドを推奨する(`build_run`、Target: Forge 1.20.1)。手動でビルドする場合は、上記ディレクトリで`gradlew build`を実行する。

## コピー元コメントについて

`item/module/FluidDistributorModule.java`と`logic/compiled/CompiledFluidDistributorModule.java`は、それぞれ本家の`item.module.DistributorModule`・`logic.compiled.CompiledDistributorModule`から構造・アルゴリズムを移植したファイルであり、ファイル冒頭に移植元を明記するコメントを付与している(コメント除去・コピー元明記ポリシー準拠)。ライセンス上の詳細は[LICENSE-THIRD-PARTY.md](./LICENSE-THIRD-PARTY.md)を参照。

## 未実装・スコープ外

- FluidDistributorModuleの隣接ブロックへの直接の生の液体ブロック汲み出し/注ぎ込み(本家CompiledFluidModule1のバケツ相当フォールバックはprivateメソッドで継承先から呼べないため、FluidHandlerケーパビリティを持つブロックのみに対応)。
- Router GUI内のモジュールその場設定ショートカット(前述の型制約により不可)。
- 本家のEco Mode、パーティクル演出、正確なconfig連動の転送レート数値。
- 本家`ModularRouterBlockEntity`のfake player・camouflage upgrade・security upgrade・独自energy buffer・item beamパーティクルネットワーキング等(本MODが使わない機能のため意図的に対象外。ACTIVEブロックステートのみ本家と同様に再現している)。
- Distributorモジュールの、Pull/Push状態に応じたアイテムアイコンの切り替え(本家は`distributor_module`/`distributor_module_pull`の2種を持つが、本MODは常に片方のみ表示)。

## 実装ノート(コード内コメントから移設)

コメント除去・コピー元明記ポリシーに従い、Javaソース内の実装コメント(Javadoc以外の`//`)を除去した。除去した内容のうち、後から見て非自明な設計判断・バグ修正の経緯は以下にまとめる(各項目は元々どのクラスに書かれていたコメントかを見出しに示す)。

### ClientModEvents: メニュー画面登録の重複エラー

本家Puller/Sender Mk1-3の設定画面を独自実装に差し替えるにあたり、当初は本家の`ModMenuTypes.FLUID_MENU`をそのまま再登録しようとしたが、`MenuScreens.register`は`Map#put`の戻り値がnullでない場合に必ず`IllegalStateException`を投げる仕様のため、「後から登録すれば上書きできる」という想定は誤りだった。そのため本MOD独自のMenuType(`ModMenuTypes.FLUID_MODULE_MENU`)を新規登録し、それに対してのみ独自スクリーンを紐付ける方式に修正した(各プリセットモジュールの`getMenuType()`もこちらを返すよう変更済み)。Distributorモジュールについても同様に、本家の`DISTRIBUTOR_MENU`ではなく独自の`FLUID_DISTRIBUTOR_MENU`を新規登録している。

`MinecraftForge.EVENT_BUS.register(FluidBeamHaloRenderer.class)`は、本家`ClientSetup#initEarly()`が`ModuleTargetRenderer.class`をForgeイベントバスに登録しているのと同じパターンを踏襲したもの。

### FluidRouterBlock: use()でのクライアント同期

`use()`内で本家`ModularRouterBlock#use`と同じく、GUIを開く直前に現在の設定(redstone/eco/energyDirection)をクライアントへ同期する。本家`RouterSettingsMessage`は本家自身のBlockEntityTypeへのtypedルックアップを行うため使えず、代わりにuntyped版の`FluidRouterSettingsMessage`を送る。

### FluidBeamHaloRenderer: ハロー線の太さ・透明度

ユーザー要望により「太く・薄く」に調整した。中心のベース色(本家の細いビーム、`FluidRenderTypes.HALO_LINE`(線幅26)より明るい/太くない)が芯のように見えるよう、ハロー側は本家の`BEAM_LINE_THICK`(線幅10)よりずっと太い専用RenderTypeを使い、アルファもかなり低くして控えめな輪郭にしている(`alpha = 45`)。

### FluidTransferUpgradeLogic: ビーム色とNBT方向バグの経緯

バケツの飛翔アイコンが不格好とのユーザー要望により削除し、ビーム自体の色をPull=青主体(`PULL_BASE_COLOR = 0x2060FF`)・Send=緑主体(`SEND_BASE_COLOR = 0x30C040`)・液体の特徴色とのブレンドに変更した(本家アイテム版と同じ色`0xFFC000`はもう使わない)。

`executeFluidTransfer`内、ターゲットにIFluidHandler容量が無い(タンク/機械ではない)場合は、本家execute()がそのまま進むと直接の液体設置/採取フォールバックへ進んでしまうため、事前に確認して何もせずfalseで抜けるようにしている。OUT方向は転送前(=送り出す液体)、IN方向は転送後(=受け取った液体)のタンク内容をビームの飛翔アイコンに使い、転送が実際に成功した場合のみビームを追加する。

### CompiledFluidDistributorModule: Balancer Augmentのセクション

`executeBalanced`以降のメソッド群は、Balancer Augment(レベル均等化分配)専用のロジック。通常のRound Robinで1ターゲットずつ全量を送る代わりに、接続中の全ターゲットの充填率を均等化するよう、`levelUp`で事前に目標充填率を計算してから各ターゲットに1回ずつ実転送を行う設計になっている。

### FluidDistributorModule / CompiledFluidDistributorModule: ModularRoutersからの移植について

この2ファイルはModularRoutersの`DistributorModule`/`CompiledDistributorModule`(いずれもMIT、Copyright (c) 2016 Des Herriott)から構造・アルゴリズムを移植しており、ファイル冒頭にコピー元を明記するコメントを付与している。ライセンス全文は[LICENSE-THIRD-PARTY.md](./LICENSE-THIRD-PARTY.md)を参照。
