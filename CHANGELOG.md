# Changelog

このプロジェクトの変更点は [Keep a Changelog](https://keepachangelog.com/ja/1.0.0/) 形式で記録し、
[Semantic Versioning](https://semver.org/lang/ja/) (バージョニングルール参照) に従う。

## [Unreleased]

### Added

- FluidRouterブロックを追加(内部タンク8000mB、7モジュールスロット+5アップグレードスロット)。
- FluidPullerModule / FluidSenderModule(ModularRoutersのFluidModule1を正規継承)を追加。
- FluidPullerModule2 / FluidSenderModule2 / FluidSenderModule3(ModularRoutersのFluidModule2を正規継承、遠隔ターゲット対応)を追加。
- FluidDistributorModule(最大8ターゲット・4戦略のラウンドロビン分配/収集)を追加。
- 日本語ローカライズ(ja_jp.json)を追加。

### Changed

- モジュールアイテムのテクスチャをModularRouters本家のレイヤー構成(layer0/layer1)を維持しつつ、独自のlayer2オーバーレイとして再構成。

### Fixed

- README.md / ja_jp.json / gradle.propertiesで発生していた文字化けを修正。
- Gradleの`gradle.properties`読み込みがISO-8859-1として行われるためmods.tomlのdescriptionが文字化けしていた問題を、`\uXXXX`エスケープ表記への変更で修正。
