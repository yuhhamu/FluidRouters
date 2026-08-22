# Changelog

このプロジェクトの変更点は [Keep a Changelog](https://keepachangelog.com/ja/1.0.0/) 形式で記録し、
[Semantic Versioning](https://semver.org/lang/ja/) (バージョニングルール参照) に従う。

## [Unreleased]

### Added

- FluidRouterブロックを追加(内部タンク8000mB、7モジュールスロット+5アップグレードスロット)。
- FluidPullerModule / FluidSenderModule(ModularRoutersのFluidModule1を継承)を追加。
- FluidPullerModule2 / FluidSenderModule2 / FluidSenderModule3(ModularRoutersのFluidModule2を継承、遠隔ターゲット対応)を追加。
- FluidDistributorModule(最大8ターゲット・4戦略のラウンドロビン分配/収集)を追加。
- 日本語ローカライズ(ja_jp.json)を追加。
- FluidDistributorModuleのアイテムアイコンを、Pull/Push状態(本家と同じNBTフラグ)に応じて自動的に切り替えるようにした。
- 転送量・タンク容量に関するconfig(`config/fluidrouters-common.toml`、`FluidRoutersConfig`)を追加。基本転送量・Stack Upgrade倍率上限・基礎タンク容量・TankUpgrade上限/増加量を調整可能にした(既定値は従来のハードコード値と同一)。

### Changed

- モジュールアイテムのテクスチャをModularRouters本家のレイヤー構成(layer0/layer1)を維持しつつ、独自のlayer2オーバーレイとして再構成。

### Fixed

- README.md / ja_jp.json / gradle.propertiesで発生していた文字化けを修正。
- Gradleの`gradle.properties`読み込みがISO-8859-1として行われるためmods.tomlのdescriptionが文字化けしていた問題を、`\uXXXX`エスケープ表記への変更で修正。

### Docs

- README/DEVELOPMENT.mdの「既知の制限」を実装状況に合わせて更新: Eco Mode・パーティクル演出・config連動の転送レートは既に動作済み(パーティクル演出は独自のFluidBeamHaloRenderer/FluidItemBeamMessageが担っている)であることを明記し、該当項目を削除。Camouflage Upgrade・Security Upgrade・Energy BufferはModularRouterBlockEntityの継承により既にロジック面で動作していることを明記(Camouflage Upgradeの視覚表現のみ、本家がクライアント側で本家自身のBlockインスタンスにのみ登録しているベイクモデル差し替えを、自分のインスタンス向けに個別実装して追加対応した)。fake player・item beamパーティクルネットワーキングは、FluidRoutersが液体しか転送しない設計上そもそも該当コードパスが発火しえないことを明記し、既知の制限から除外した。
