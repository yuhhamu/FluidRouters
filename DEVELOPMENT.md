# FluidRouters 開発者向けドキュメント

## アーキテクチャ:「継承モジュール」と「模倣ブロック」

今回のリクエスト「ModularRoutersのアドオンとして、本家のコードを利用する。モジュールは本家クラスを継承する形で進め、Routerブロックは可能な限り模倣したブロックにする」を実現するにあたり、以下の技術的制約が判明したため、その中で「本家クラスの直接継承」を最大限追求する設計にしている。

### 判明した制約

- 本家の `CompiledModule#execute(ModularRouterBlockEntity router)` は、引数の型が本家の実BlockEntityクラスに**直接固定**されている(インターフェースではない)。そのため、別のBlockEntityクラス(本MODのFluidRouterBlockEntity)から本家の`execute()`を直接呼び出すことはできない。Mixin/ASMを使えば可能だが、本プロジェクトの方針として使用しない。
- 本家のRouterは内部に液体タンクを持たず、個々の「バッファスロット」に入った液体コンテナアイテム(バケツ等)を介して液体を扱う。ユーザー要望の「タンクを持つ専用ブロック」とは設計が異なる。
- 本家のGUI連携ヘルパー `MFLocator.getRouter(Level)` は、Minecraftの型付き`Level#getBlockEntity(pos, BlockEntityType)`(`be.getType() == type`の完全一致判定、`instanceof`ではない)を使っており、実ModularRouterBlockEntity型(`ModBlockEntities.MODULAR_ROUTER`)に固定されている。`FluidRouterBlockEntity`は`ModularRouterBlockEntity`をJavaのクラス継承としては正しく継承しているが、`getType()`は別の`BlockEntityType`(`ModBlockEntities.FLUID_ROUTER`)を返すため、このルックアップは常に失敗する。本家の`ModuleMenu`(コンストラクタでこのメソッドを呼ぶ)・`AbstractModuleScreen`(設定保存・キーバインドでの再オープン等で参照)の双方がこのヘルパーに依存しているため、「Router GUI内で設置済みモジュールをその場でクリックして設定を開く」ショートカットは、本家のクラスを無改変のまま使う限り実現できなかったが、2026-08-22に`MFLocatorMixin`(下記「実装ノート」参照)を導入して解消した。

### 採用した設計

**モジュール(本家クラス継承)**: `FluidPullerModule` / `FluidSenderModule` は本家の実クラス `me.desht.modularrouters.item.module.FluidModule1` を、`FluidPullerModule2` / `FluidSenderModule2` / `FluidSenderModule3` は本家の実クラス `FluidModule2` を、それぞれ継承している。設定画面・フィルター・ツールチップは完全に本家のものをそのまま使う。`FluidDistributorModule` のみ、本家に液体版の対応物が存在しないため、本家の実`SenderModule2`(publicなカスタムcompilerコンストラクタを持つ)を継承し、本家の実GUI(`ModMenuTypes.DISTRIBUTOR_MENU`ではなく独自の`FLUID_DISTRIBUTOR_MENU`に紐付けた、本家の実`DistributorModuleScreen`を継承する`FluidDistributorModuleScreen`)をそのまま流用することで、最大8ターゲット・4戦略(Round Robin/Random/Nearest First/Furthest First)・Pull/Push切替を本家同等に実装している。実行ロジックのみ独立クラス`CompiledFluidDistributorModule`(本家の`CompiledDistributorModule`のアルゴリズムを液体転送用に移植したもの)で行う。詳細は`LICENSE-THIRD-PARTY.md`とObsidianの`Knowledge/fluidrouters-distributor-full-reimplementation`を参照。

なお、本家の`CompiledModule#execute(ModularRouterBlockEntity router)`は引数型が本家の実BlockEntityクラスに固定されているため、いずれのモジュールも「本家のCompiled系クラスは設定を読み取るためだけに(router=nullで)構築し、実際の実行(液体転送)は自前の`FluidRouterBlockEntity`側で行う」という設計で統一している。

**FluidRouterブロック(模倣ブロック)**: 本家の`ModularRouterBlockEntity`を模倣した新規ブロックとして実装している。7モジュールスロット+5アップグレードスロットという構成。`FACING`/`ACTIVE`ブロックステートは本家の`ModularRouterBlock.FACING`/`ACTIVE`を直接再利用し、モジュールが動作したtickは前面テクスチャが`modular_router_front_active`に切り替わる。本家の`RouterRedstoneBehaviour`列挙型をそのまま使いRedstoneモードやコンパレータ出力は本家と同じパターンを踏襲している。アップグレードスロットは本家の実UpgradeItem(Speed/Stack/Fluid/Muffler/Camouflage/Security Upgrade等)をinstanceof判定でそのまま受け付ける。

`FluidRouterBlockEntity`は`ModularRouterBlockEntity`を無改変で直接継承しているため、本家のCamouflage Upgrade・Security Upgrade・Eco Mode・Energy Buffer(RF/FEストレージ、モジュール実行時のコスト消費)は、いずれもJavaのクラス継承だけでロジック側は自動的に動作する。ただしCamouflage Upgradeの**見た目**(ブロックの外観をカモ対象へ差し替えるベイクモデル差し替え)と、Distributorモジュールの**Pull/Push状態に応じたアイテムアイコン切り替え**は、本家がクライアント専用イベントハンドラ内で本家自身の`Block`/`Item`インスタンスにのみハードコードして登録しているため、そのままでは本アドオンの別インスタンスには適用されない。この2点は`ClientModEvents`に本家と同一ロジックの独自登録を追加することで解決している(詳細は下記「実装ノート」参照)。fake player・item beamパーティクルネットワーキングについては、本MODの設計上そもそも発生しえない機能のため対象外としている(理由は下記「未実装・スコープ外」参照)。

内部に独自の`FluidTank`(既定8000mB、`FluidRoutersConfig`で調整可能)を持ち、本家の`execute()`を呼べない代わりに、本家の`CompiledFluidModule1`を`router=null`で構築する(本家のjavadocで明示的にサポートされた使い方)ことでモジュールの設定(方向・フィルター・最大転送量・レギュレーション・終了フラグ)を読み取り、実際の転送だけを自前のタンクに対して行う。Sender/Puller Mk2・Mk3の遠隔ターゲットは本家の`TargetedModule.getTarget(stack)`をそのまま呼び出して解決している。

## 追加アイテム

| アイテム | 継承元(本家クラス) | 備考 |
|---|---|---|
| FluidRouter(ブロック) | なし(新規、ModularRouterBlockEntityを模倣) | 内部タンク既定8000mB(config調整可) |
| FluidPullerModule | `FluidModule1` | 新規作成時はIN(吸込)に初期化 |
| FluidSenderModule | `FluidModule1` | 新規作成時はOUT(送出)に初期化 |
| FluidPullerModule2 | `FluidModule2` | 遠隔ターゲット、範囲制限あり |
| FluidSenderModule2 | `FluidModule2` | 遠隔ターゲット、範囲制限あり |
| FluidSenderModule3 | `FluidModule2`(`isRangeLimited`/`badDimension`をoverride) | 遠隔ターゲット、無制限 |
| FluidDistributorModule | `SenderModule2`(独自CompiledModule) | 最大8ターゲット・4戦略、Pull/Push切替対応 |
| FluidVoidModule | `VoidModule`(独自CompiledModule) | 内部タンクから直接液体を排出・消却。フィルター/Regulator Augment対応 |
| Tank Upgrade(アイテム) | なし(本MOD独自) | 1個につき内部タンク容量+1000mB、最大56個 |
| Balancer Augment(アイテム) | `AugmentItem` | FluidDistributorModule専用、Round Robin時のみ有効。全ターゲットの充填率を1mB単位で均等化 |

アップグレード(Speed/Stack/Fluid/Muffler/Camouflage/Security等)は独自実装を持たず、**本家ModularRoutersの実アイテムをそのまま**FluidRouterのアップグレードスロットで使用する(TankUpgrade・Balancer Augmentのみ本MOD独自の新規アイテム)。

## 性能・config設定

- 動作間隔: 基本20tick、Speed Upgrade(本家実アイテム)1個につき2tick短縮、最短2tick(本家のtickRate計算をそのまま継承)。Eco Mode有効時は一定時間モジュール未動作が続くと本家の`lowPowerTickRate`まで自動的に間隔が伸びる(本家ロジックをそのまま継承)。
- 転送量: `FluidRoutersConfig`の`fluidTransfer.baseTransferRateMb`(既定1000mB)× Stack Upgrade段数に応じた倍率(2倍ずつ、`fluidTransfer.maxStackUpgradeExponent`段で頭打ち、既定6段=64倍)。
- タンク容量: `FluidRoutersConfig`の`tank.baseTankCapacityMb`(既定8000mB)+ TankUpgrade個数(`tank.maxTankUpgrades`、既定56個上限)× `tank.mbPerTankUpgrade`(既定1000mB)。
- Sender/Puller Mk2・Mk3の範囲・遠隔ターゲット判定は、本家`FluidModule2`/`TargetedModule`のロジックをそのまま利用するため、本家Fluid Module 2と同じ挙動になる。

設定ファイルは`config/fluidrouters-common.toml`(COMMON、`FluidRoutersConfig`クラスで定義)。デフォルト値は従来のハードコード値と完全に一致しているため、既存ワールドの数値は初回起動時点では変化しない。

## JEI連携: 液体フィルターのドラッグ&ドロップ登録

Puller/Sender Mk1-3・DistributorのフィルタースロットはFilterSlot(本家クラス)を使っているため、JEIの一覧から液体アイコンを直接ドラッグ&ドロップしてフィルターに登録できる(従来はバケツ等の液体コンテナアイテムを実際に用意してスロットへ手動配置する必要があった)。

実装は本家`me.desht.modularrouters.integration.jei.JEIModularRoutersPlugin`(`AbstractModuleScreen`向けにGhost Ingredientハンドラーを登録済み)と全く同じGhost Ingredient機構(`mezz.jei.api.gui.handlers.IGhostIngredientHandler`)を、本MOD側の画面クラス(`FluidRouterFluidModuleScreen`/`FluidDistributorModuleScreen`)向けに`FluidRoutersJeiPlugin`として明示的に自前登録したもの。JEIのハンドラー検索がサブクラスまで正しくマッチするかはJEI側の内部実装依存で確証が持てなかったため、本家に任せず確実に動作させる目的で重複登録している(`FluidModuleGhostIngredientHandler`/`FluidModuleGhostTarget`)。変換ロジック(`FluidStack`を`FluidUtil.getFilledBucket()`でバケツ化してから`ModuleFilterMessage`でサーバーへ送信する)も本家の`GhostTarget`と同一。

## ビルド方法

プロジェクト本体は`Z:\Claude\Projects\MinecraftMods\FluidRouters\Forge\1.19.2\`にある。`build.gradle`の依存関係(ModularRoutersのバージョン)は`gradle.properties`の`modularrouters_version`で管理しており、Modrinthのmavenプロキシ(`maven.modrinth:modular-routers:${modularrouters_version}`)経由で取得する。文字コード対策(`options.encoding = 'UTF-8'` / `filteringCharset = 'UTF-8'`)も織り込み済み。

mc-moddev-mcp-server経由でのビルドを推奨する(`build_run`、Target: Forge 1.19.2)。手動でビルドする場合は、上記ディレクトリで`gradlew build`を実行する。

1.19.2版はForge/1.20.1版のソースをベースに移植したもの(依存するModularRoutersのクラス名・パッケージパスが1.20.1とほぼ完全に一致するため、Javaソース自体はほぼ無変更)。詳細な差分・検証結果は[design/PORT-DESIGN-1.19.2.md](./design/PORT-DESIGN-1.19.2.md)を参照。

## コピー元コメントについて

`item/module/FluidDistributorModule.java`と`logic/compiled/CompiledFluidDistributorModule.java`は、それぞれ本家の`item.module.DistributorModule`・`logic.compiled.CompiledDistributorModule`から構造・アルゴリズムを移植したファイルであり、ファイル冒頭に移植元を明記するコメントを付与している(コメント除去・コピー元明記ポリシー準拠)。ライセンス上の詳細は[LICENSE-THIRD-PARTY.md](./LICENSE-THIRD-PARTY.md)を参照。

## 未実装・スコープ外

- FluidDistributorModuleの隣接ブロックへの直接の生の液体ブロック汲み出し/注ぎ込みは、意図的な未実装(スコープ外)としている。本MODの液体転送はFluidRouter本体のタンクも各モジュールも一貫してFluidHandlerケーパビリティを介する設計を採っており、ケーパビリティを持たない生の液体ブロックへの直接設置/採取は元より対応範囲に含めていない。加えて技術的にも、本家`CompiledFluidModule1`が持つバケツ相当のフォールバック処理はprivateメソッドのため継承先から呼び出せず、仮に対応する場合でも本家に頼らない独自実装が別途必要になる。

### fake player・item beamパーティクルネットワーキングについて(スコープ外の理由)

本家`ModularRouterBlockEntity`のfake player(サバイバル権限を借りたアイテム操作のための仮想プレイヤー)とitem beamパーティクルネットワーキング(アイテム転送時の飛翔アイコン同期の内部経路)は、いずれも**アイテム転送専用**の仕組みであり、FluidRoutersは液体しか転送しない設計上、これらのコードパスがそもそもトリガーされることがない(呼び出し元がすべてアイテム転送系のCompiledModuleに限られるため)。そのため「対応していない」のではなく「構造上動作しうる状況が存在しない」機能であり、既知の制限からは除外した。なお、液体版の転送演出(ビーム/ハロー)は本MOD独自の`FluidBeamHaloRenderer`/`FluidItemBeamMessage`が別途提供しており、本家のitem beamパーティクル演出に相当する機能はこちらでカバーされている。

Camouflage Upgrade・Security Upgrade・Energy Buffer・Eco Modeは、いずれも本家クラスの継承により既にロジック面で動作している(Camouflage Upgradeの視覚表現とDistributorのPull/Push表示アイコンについては、本家がクライアント側で本家自身のBlock/Itemインスタンスにのみ登録しているベイクモデル差し替え/アイテムプロパティを、`ClientModEvents`に同じロジックで個別に登録することで対応済み)。詳細は上記「アーキテクチャ」節を参照。

## 実装ノート(コード内コメントから移設)

コメント除去・コピー元明記ポリシーに従い、Javaソース内の実装コメント(Javadoc以外の`//`)を除去した。除去した内容のうち、後から見て非自明な設計判断・バグ修正の経緯は以下にまとめる(各項目は元々どのクラスに書かれていたコメントかを見出しに示す)。

### ClientModEvents: メニュー画面登録の重複エラー

本家Puller/Sender Mk1-3の設定画面を独自実装に差し替えるにあたり、当初は本家の`ModMenuTypes.FLUID_MENU`をそのまま再登録しようとしたが、`MenuScreens.register`は`Map#put`の戻り値がnullでない場合に必ず`IllegalStateException`を投げる仕様のため、「後から登録すれば上書きできる」という想定は誤りだった。そのため本MOD独自のMenuType(`ModMenuTypes.FLUID_MODULE_MENU`)を新規登録し、それに対してのみ独自スクリーンを紐付ける方式に修正した(各プリセットモジュールの`getMenuType()`もこちらを返すよう変更済み)。Distributorモジュールについても同様に、本家の`DISTRIBUTOR_MENU`ではなく独自の`FLUID_DISTRIBUTOR_MENU`を新規登録している。

`MinecraftForge.EVENT_BUS.register(FluidBeamHaloRenderer.class)`は、本家`ClientSetup#initEarly()`が`ModuleTargetRenderer.class`をForgeイベントバスに登録しているのと同じパターンを踏襲したもの。

### ClientModEvents: Camouflage Upgradeの見た目とDistributorのPull/Pushアイコン

本家のカモフラージュ描画(`ModelEvent.ModifyBakingResult`イベントでベイクモデルを`CamouflagingModel`にラップし、`RegisterColorHandlersEvent.Block`でブロック色をカモ対象へ委譲する仕組み)と、DistributorModuleのPull/Push状態に応じたアイテムアイコン切り替え(`ItemProperties.register`によるカスタムアイテムプロパティ`modularrouters:mode`)は、いずれも本家`ModBlocks.MODULAR_ROUTER`/`ModItems.DISTRIBUTOR_MODULE`という本家自身のインスタンスにのみハードコードされて登録されている。ロジック自体(BlockEntity側でのカモ状態保持、アイテムNBT上のPulling/Pushingフラグ)はJavaのクラス継承で本アドオンにもそのまま乗るが、この2つのクライアント専用登録だけは別インスタンス(`ModBlocks.FLUID_ROUTER`/`ModItems.FLUID_DISTRIBUTOR_MODULE`)には及ばない。本家と全く同じロジックを`FluidCamouflagingModel`として再実装し、`ClientModEvents`側で自分のインスタンス向けに個別登録することで解決した(使用APIはすべてpublicで、Mixinや同一パッケージトリックは不要)。

### FluidRouterBlock: use()でのクライアント同期

`use()`内で本家`ModularRouterBlock#use`と同じく、GUIを開く直前に現在の設定(redstone/eco/energyDirection)をクライアントへ同期する。本家`RouterSettingsMessage`は本家自身のBlockEntityTypeへのtypedルックアップを行うため使えず、代わりにuntyped版の`FluidRouterSettingsMessage`を送る。

### FluidBeamHaloRenderer: ハロー線の太さ・透明度

ユーザー要望により「太く・薄く」に調整した。中心のベース色(本家の細いビーム、`FluidRenderTypes.HALO_LINE`(線幅26)より明るい/太くない)が芯のように見えるよう、ハロー側は本家の`BEAM_LINE_THICK`(線幅10)よりずっと太い専用RenderTypeを使い、アルファもかなり低くして控えめな輪郭にしている(`alpha = 45`)。

### FluidTransferUpgradeLogic: ビーム色とNBT方向バグの経緯

バケツの飛翔アイコンが不格好とのユーザー要望により削除し、ビーム自体の色をPull=青主体(`PULL_BASE_COLOR = 0x2060FF`)・Send=緑主体(`SEND_BASE_COLOR = 0x30C040`)・液体の特徴色とのブレンドに変更した(本家アイテム版と同じ色`0xFFC000`はもう使わない)。

`executeFluidTransfer`内、ターゲットにIFluidHandler容量が無い(タンク/機械ではない)場合は、本家execute()がそのまま進むと直接の液体設置/採取フォールバックへ進んでしまうため、事前に確認して何もせずfalseで抜けるようにしている。OUT方向は転送前(=送り出す液体)、IN方向は転送後(=受け取った液体)のタンク内容をビームの飛翔アイコンに使い、転送が実際に成功した場合のみビームを追加する。

### CompiledFluidDistributorModule: Balancer Augmentのセクション

`executeBalanced`以降のメソッド群は、Balancer Augment(レベル均等化分配)専用のロジック。通常のRound Robinで1ターゲットずつ全量を送る代わりに、接続中の全ターゲットの充填率を均等化するよう、`levelUp`で事前に目標充填率を計算してから各ターゲットに1回ずつ実転送を行う設計になっている。

### FluidFilterSlotRenderer: 深度テストによるアイコン非表示バグ

JEIドラッグ&ドロップ経由でフィルタースロットに液体を登録すると、`FluidUtil.getFluidContained()`による液体検出自体は正しく成功し`renderFluidIcon()`の呼び出しも毎フレーム実行されているにもかかわらず、画面上はバケツのアイコンのままになる不具合が発生した(診断ログで検証済み)。原因は、`super.render()`内のスロットアイテム描画(`ItemRenderer`)が実際に3Dモデルとして深度バッファへ書き込みを行うため、その直後に平面の`blit()`でアイコンを上書きしようとしても深度テストに阻まれて描画結果が見えなくなっていたこと。`renderFluidIcon()`内で`RenderSystem.disableDepthTest()`を描画直前に呼び、直後に`enableDepthTest()`で元に戻すことで解決した。ツールチップ側も同様に、アイコンだけ差し替えてもスロットの`renderTooltip()`は本家標準のまま中身のバケツアイテム名を表示してしまうため、`FluidRouterFluidModuleScreen`/`FluidDistributorModuleScreen`双方で`renderTooltip(GuiGraphics, int, int)`をオーバーライドし、`FluidFilterSlotRenderer.getFluidTooltipName()`が液体名を返す場合はそちらを優先して描画するようにしている。

### MFLocatorMixin / ModuleSettingsMessageMixin: Router GUI内その場設定ショートカットの解消

2026-08-22、`MFLocatorMixin`を導入し、「判明した制約」に記載した`MFLocator.getRouter(Level)`の型付きBlockEntityルックアップ問題を解消した。本家の`getRouter()`先頭に`@Inject(at = @At("HEAD"), cancellable = true)`で割り込み、Minecraftの型付き`Level#getBlockEntity(pos, BlockEntityType)`(完全一致判定)ではなくuntyped版`Level#getBlockEntity(pos)` + `instanceof ModularRouterBlockEntity`判定に差し替えることで、`FluidRouterBlockEntity`(`ModularRouterBlockEntity`をJava継承として正しく継承している)に対しても本家の`ModuleMenu`/`AbstractModuleScreen`/`OpenGuiMessage`が本来のAPIのまま正しく機能するようになった。対象は本家(サードパーティMod)クラスのため`remap = false`が必要(`fg.deobf()`経由で既に実行時と同じメソッド名になっているため)。実機起動+実際にRouter GUI内でモジュール設定を開く操作で、Mixin内のログが実際に出力されることを確認済み。

その後2026-08-23、上記だけでは「ショートカットから設定を変更しても、モジュールを再挿入しない限り実際の動作に反映されない」という副次的な不具合が判明した。原因は本家`ModuleSettingsMessage#handle`内のラムダ(`lambda$handle$1`)が、`MFLocatorMixin`が直しているのとは別に、同じ「本家ModularRouterBlockEntity型への完全一致BlockEntityTypeルックアップ」を独自にインライン展開して持っていたため。`ModuleSettingsMessageMixin`で対応したが、当初試した`@Redirect` + `@At(target = "...")`方式は、サードパーティクラス向けの`remap = false`がクラス内の全ての`@At(target=...)`文字列参照(Vanilla API呼び出し含む)にも及んでしまい、実機(PACKAGEDサーバー)でSRG名解決に失敗して`InjectionError`で起動クラッシュした。最終的に`@At(target=...)`文字列を一切使わない`@Inject(at = @At("HEAD"), cancellable = true)`方式に統一し、`lambda$handle$1`の処理内容そのものを通常のJavaコードとしてMixin内に丸ごと再実装(`ci.cancel()`で元処理を完全に置き換え)することで解決した。こちらも実機でショートカットからの設定変更が再挿入なしに反映されること、およびログ出力を確認済み。

両Mixinとも、本プロジェクトが過去に複数回遭遇した「サードパーティModクラスへのMixinはバイトコード上は検証できても実機では発火しない」事象(`Knowledge/modularrouters-reflection-compiler-override-instead-of-mixin`参照)を踏まえ、実機起動+実際の操作+ログ出力確認までを経た上で導入している。

### CamouflageUpgradeMixin / CamouflageableBlockMixin / FluidCamouflagingModel: 自己カモフラージュによる無限再帰クラッシュの修正

2026-08-23、FluidRouter同士(または本家Routerとの間)でCamouflage Upgradeを使い、互いをカモフラージュ対象に設定すると`StackOverflowError`でクライアントがクラッシュする不具合が判明した(実機クラッシュレポート`crash-2026-08-23_09.05.59-client.txt`で確認)。原因は本家`CamouflageableBlock`の`getCollisionShape`等の判定メソッドが、`getCamoState(reader, pos)`で取得したカモフラージュ先の`BlockState`に対して同じ判定メソッドを再度呼び出す構造になっており、カモフラージュ先自身も`CamouflageableBlock`(本家Router・FluidRouterのいずれでも)だった場合、同じ非nullカモを返し続けて無限に再帰すること。本家は`CamouflageUpgrade#isBlockOKForCamo`で本家自身の`ModularRouterBlock`を明示的に除外して回避しているが、別クラスである本MODの`FluidRouterBlock`はこのチェックの対象外だった。

3段階で対応した。

1. `CamouflageUpgradeMixin`(`CamouflageUpgrade#isBlockOKForCamo`の先頭に割り込み)で、対象ブロックが`CamouflageableBlock`のインスタンスであれば無条件で選択不可にする。ただしこれは「今から新規に選択すること」しか防げない。
2. `CamouflageableBlockMixin`(`CamouflageableBlock#getCamoState`の`@At("RETURN")`に割り込み)で、解決されたカモフラージュ先が`CamouflageableBlock`のインスタンスであれば戻り値を`null`に強制的に差し替える恒久修正。全ての判定メソッドが経由する唯一のチョークポイントを塞ぐため、修正前から既にワールドに存在していた不正なカモ設定(実際のクラッシュの直接原因)にも効く。
3. `FluidCamouflagingModel`(クライアント専用のベイクモデルラッパー、上記「アーキテクチャ」節参照)側にも同様の安全装置(`fluidrouters$sanitizeCamoState`)を個別に追加した。これは上記2つのMixinが対象とするサーバー/共有ロジック側の経路とは別に、クライアントの描画パイプライン自身が独自の再帰経路を持つため。

いずれも実機起動+実際にカモフラージュ設定を試みる操作、および修正前から自己カモフラージュ済みだったRouterが参加時クラッシュせず正常に読み込まれることを確認済み。

### MFLocatorMixin / ModuleSettingsMessageMixin: Router GUI内その場設定ショートカットの解消

2026-08-22、`MFLocatorMixin`を導入し、「判明した制約」に記載した`MFLocator.getRouter(Level)`の型付きBlockEntityルックアップ問題を解消した。本家の`getRouter()`先頭に`@Inject(at = @At("HEAD"), cancellable = true)`で割り込み、Minecraftの型付き`Level#getBlockEntity(pos, BlockEntityType)`(完全一致判定)ではなくuntyped版`Level#getBlockEntity(pos)` + `instanceof ModularRouterBlockEntity`判定に差し替えることで、`FluidRouterBlockEntity`(`ModularRouterBlockEntity`をJava継承として正しく継承している)に対しても本家の`ModuleMenu`/`AbstractModuleScreen`/`OpenGuiMessage`が本来のAPIのまま正しく機能するようになった。対象は本家(サードパーティMod)クラスのため`remap = false`が必要(`fg.deobf()`経由で既に実行時と同じメソッド名になっているため)。実機起動+実際にRouter GUI内でモジュール設定を開く操作で、Mixin内のログが実際に出力されることを確認済み。

その後2026-08-23、上記だけでは「ショートカットから設定を変更しても、モジュールを再挿入しない限り実際の動作に反映されない」という副次的な不具合が判明した。原因は本家`ModuleSettingsMessage#handle`内のラムダ(`lambda$handle$1`)が、`MFLocatorMixin`が直しているのとは別に、同じ「本家ModularRouterBlockEntity型への完全一致BlockEntityTypeルックアップ」を独自にインライン展開して持っていたため。`ModuleSettingsMessageMixin`で対応したが、当初試した`@Redirect` + `@At(target = "...")`方式は、サードパーティクラス向けの`remap = false`がクラス内の全ての`@At(target=...)`文字列参照(Vanilla API呼び出し含む)にも及んでしまい、実機(PACKAGEDサーバー)でSRG名解決に失敗して`InjectionError`で起動クラッシュした。最終的に`@At(target=...)`文字列を一切使わない`@Inject(at = @At("HEAD"), cancellable = true)`方式に統一し、`lambda$handle$1`の処理内容そのものを通常のJavaコードとしてMixin内に丸ごと再実装(`ci.cancel()`で元処理を完全に置き換え)することで解決した。こちらも実機でショートカットからの設定変更が再挿入なしに反映されること、およびログ出力を確認済み。

両Mixinとも、本プロジェクトが過去に複数回遭遇した「サードパーティModクラスへのMixinはバイトコード上は検証できても実機では発火しない」事象(`Knowledge/modularrouters-reflection-compiler-override-instead-of-mixin`参照)を踏まえ、実機起動+実際の操作+ログ出力確認までを経た上で導入している。

さらに、`FluidRouterScreen`にも本家`ModularRouterScreen#keyPressed`/`mouseClicked`/`handleModuleConfig`と同等の操作(モジュール設定キーバインドまたは中クリックでその場設定を開く)を新規追加している。これは本家クラスのコピーではなく、本家の公開API(`MFLocator#moduleInRouter`・`OpenGuiMessage#openModuleInRouter`・本家自身の`PacketHandler#NETWORK`)を呼び出すだけの新規統合コードであり、`MFLocatorMixin`が`MFLocator#getRouter(Level)`を修正して初めて機能する。

### FluidDistributorModule / CompiledFluidDistributorModule: ModularRoutersからの移植について

この2ファイルはModularRoutersの`DistributorModule`/`CompiledDistributorModule`(いずれもMIT、Copyright (c) 2016 Des Herriott)から構造・アルゴリズムを移植しており、ファイル冒頭にコピー元を明記するコメントを付与している。ライセンス全文は[LICENSE-THIRD-PARTY.md](./LICENSE-THIRD-PARTY.md)を参照。
