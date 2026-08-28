# Changelog

このプロジェクトの変更点は [Keep a Changelog](https://keepachangelog.com/ja/1.0.0/) 形式で記録し、
[Semantic Versioning](https://semver.org/lang/ja/) (バージョニングルール参照) に従う。

## [Unreleased]

### Added

- FluidRouterブロックを追加(内部タンク8000mB、7モジュールスロット+5アップグレードスロット)。
- FluidPullerModule / FluidSenderModule(ModularRoutersのFluidModule1を継承)を追加。
- FluidPullerModule2 / FluidSenderModule2 / FluidSenderModule3(ModularRoutersのFluidModule2を継承、遠隔ターゲット対応)を追加。
- FluidDistributorModule(最大8ターゲット・4戦略のラウンドロビン分配/収集)を追加。
- FluidVoidModule(ModularRoutersの実VoidModuleを継承)を追加。アイテムバッファではなくFluidRouterの内部タンクから直接液体を排出・消却する。フィルター(スマートフィルター含む)・Regulator Augment対応。
- Tank Upgrade(本MOD独自のアップグレードアイテム)を追加。1個につき内部タンク容量が1000mB増加し、最大56個まで挿入可能。
- Balancer Augment(本MOD独自のアップグレードアイテム)を追加。FluidDistributorModule専用で、戦略がRound Robinの場合のみ、全ターゲットの充填率を1mB単位で均等化しながら分配する。
- 日本語ローカライズ(ja_jp.json)を追加。
- FluidDistributorModuleのアイテムアイコンを、Pull/Push状態(本家と同じNBTフラグ)に応じて自動的に切り替えるようにした。
- 転送量・タンク容量に関するconfig(`config/fluidrouters-common.toml`、`FluidRoutersConfig`)を追加。基本転送量・Stack Upgrade倍率上限・基礎タンク容量・TankUpgrade上限/増加量を調整可能にした(既定値は従来のハードコード値と同一)。
- JEIの一覧から液体アイコンをフィルタースロットへドラッグ&ドロップするだけでフィルターに登録できるようにした(Puller/Sender Mk1-3、Distributor対応)。
- Router GUI内で設置済みモジュールをその場でクリック/キー操作して設定を開くショートカットを、`MFLocatorMixin`により本家クラス無改変のまま有効化した。

### Changed

- モジュールアイテムのテクスチャをModularRouters本家のレイヤー構成(layer0/layer1)を維持しつつ、独自のlayer2オーバーレイとして再構成。
- FluidPullerModule/FluidSenderModule(Mk1)・FluidPullerModule2/FluidSenderModule2(Mk2)・FluidSenderModule3(Mk3)・FluidDistributorModule・FluidRouterブロックのクラフトレシピを、本家ModularRoutersのBlank Module/Blank Upgradeを起点とした構成に調整。
- 液体色ハロー(`FluidRenderTypes.HALO_LINE_SHARD`)の線幅を26.0→18.0に縮小。
- ModularRouters本体のビーム線幅定数(`ModRenderTypes`)を、Mixin(`BeamLineThicknessMixin`)で2.0/3.0倍に縮小。

### Fixed
- FluidVoidModule(液体焼却モジュール)が、Regulation Amount設定とアップグレードによる転送量上限に従って少しずつしか液体を焼却しない実装になっていた不具合を修正。実行の都度、バッファ(内部タンク)内の液体を全量即座に削除するようにした。
- README.md / ja_jp.json / gradle.propertiesで発生していた文字化けを修正。
- Gradleの`gradle.properties`読み込みがISO-8859-1として行われるためmods.tomlのdescriptionが文字化けしていた問題を、`\uXXXX`エスケープ表記への変更で修正。
- JEIドラッグ&ドロップで液体を登録した際、フィルタースロットのアイコンがバケツの絵のままになる不具合を修正(スロットアイテム描画時の深度バッファ書き込みにより上書き描画が隠れていたため、描画時に深度テストを無効化)。ツールチップも中身の液体名を表示するよう修正。
- Router GUI内のその場設定ショートカットから設定を変更しても、モジュールを再挿入しない限り実際の動作に反映されない不具合を`ModuleSettingsMessageMixin`で修正。
- FluidSenderModule3(Mk3)のツールチップに、無制限のはずの射程を示す誤った"Range"表記が残っていた不具合を修正。
- FluidRouter/本家Router同士を互いにカモフラージュ対象に設定すると`StackOverflowError`でクラッシュする不具合を修正。新規選択のブロック(`CamouflageUpgradeMixin`)・既存のワールドデータ(`CamouflageableBlockMixin`)・クライアント描画(`FluidCamouflagingModel`)の3箇所で、カモフラージュ先がRouter系ブロック自身の場合を無効化するよう対応。
- Sender Mk3でディメンションを跨いだ転送が機能しない不具合を修正(本家`CompiledFluidModule1#execute`が常にルーター自身のディメンションでターゲット座標を解決してしまうバグを回避し、ターゲット側の正しい`ServerLevel`を解決した上で実転送ロジックのみを直接呼び出す方式に変更)。
- Puller/Sender系モジュール(Mk1/Mk2/Mk3)で、Stack Upgradeによる転送量上限の拡張が1.19.2でのみ反映されない不具合を修正(本家ModularRoutersのバンドルバージョン差異により、`CompiledFluidModule1#doTransfer`がオーバーライド可能な`getMaxTransfer()`ではなくコンストラクタキャッシュされたprivateフィールドを直接参照していたため。コンパイル時にNBT上の`MaxTransfer`値自体を書き換える方式で回避)。
- FluidSenderModule3(Mk3)が生成するビームが、通常の送信/受信モジュールと同じ見た目のままで、本家ModularRoutersのMk3(クロスディメンション送信)特有のビーム表現(ルーター前方1マス先へ向かう短い紫色のフェードするビーム)になっていなかった不具合を修正(`CompiledFluidTransferModule3`を新設し切り替え)。
- 液体色レーザーが流体の生のtint値をそのままビームの色として使っており、実際のテクスチャの見た目と乖離した色になっていた不具合を修正(`FluidBeamHaloRenderer#computeFluidRepresentativeColor`でstillテクスチャのRGB平均値を算出するよう変更)。

### Docs

- README/DEVELOPMENT.mdの「既知の制限」を実装状況に合わせて更新: Eco Mode・パーティクル演出・config連動の転送レートは既に動作済み(パーティクル演出は独自のFluidBeamHaloRenderer/FluidItemBeamMessageが担っている)であることを明記し、該当項目を削除。Camouflage Upgrade・Security Upgrade・Energy BufferはModularRouterBlockEntityの継承により既にロジック面で動作していることを明記(Camouflage Upgradeの視覚表現のみ、本家がクライアント側で本家自身のBlockインスタンスにのみ登録しているベイクモデル差し替えを、自分のインスタンス向けに個別実装して追加対応した)。fake player・item beamパーティクルネットワーキングは、FluidRoutersが液体しか転送しない設計上そもそも該当コードパスが発火しえないことを明記し、既知の制限から除外した。
- CURSEFORGE.mdの「既知の制限」がREADME.md側の更新に追従できておらず古い5項目のまま残っていた(Eco Mode/パーティクル/config連動転送レート、fake player等対象外、Distributorアイコン非切替の3項目は既に解消済みだった)ため、README.mdと同じ2項目に揃えた。あわせて、CurseForgeページ閲覧者向けに追加アイテム(FluidRouter/FluidPullerModule/FluidSenderModule/FluidPullerModule2/FluidSenderModule2/FluidSenderModule3/FluidDistributorModule/Tank Upgrade)の説明一覧を「What does this mod do? / これは何をするMODですか?」節に追加した。
- README/CURSEFORGE.mdの「既知の制限」から、`MFLocatorMixin`/`ModuleSettingsMessageMixin`により実装済みとなっていた「Router GUI内のモジュールその場設定ショートカット」を削除。また「FluidDistributorModuleの隣接ブロックへの直接の生の液体ブロック汲み出し/注ぎ込み」は制限ではなく意図的な未実装(スコープ外)であることを明記し、「既知の制限」ではなくDEVELOPMENT.mdの「未実装・スコープ外」節への記載に統一した(結果として既知の制限に該当する項目がなくなったため、README/CURSEFORGE.mdとも「現時点で既知の制限はありません」に更新)。あわせてDEVELOPMENT.mdに`MFLocatorMixin`/`ModuleSettingsMessageMixin`を解説する「実装ノート」を追加。Balancer Augmentの1mB単位均等分配の説明もCURSEFORGE.mdの追加アイテム一覧に補記した。
