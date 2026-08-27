# FluidRouters

> 本MODの開発にはAnthropicのAIアシスタント「Claude」を活用しています。

## これは何をするMODですか?

液体を転送する **FluidRouter** ブロックと、Sender / Puller / Distributor モジュールを追加するMOD。

[ModularRouters](https://www.curseforge.com/minecraft/mc-mods/modular-routers)(desht作)の**アドオン**として実装されており、本家を必須依存とすることで、本家のRouterと同じ感覚でモジュールを設定・運用できる。FluidRouter自体は内部にタンク(既定8000mB、config調整可)を持つ専用ブロックで、モジュールを挿すことで指定した方向・フィルター条件に従って液体を自動的に吸い込む/送り出すことができる。Sender/Pullerの上位モジュールでは離れた場所への遠隔転送も可能。DistributorモジュールではRound Robin/Random/Nearest First/Furthest Firstの4戦略で最大8ターゲットへ液体を分配・収集できる。

## 必要なもの

- Minecraft: 1.19.2
- ModLoader: Forge 43.5.0以降([43,))
- 依存Mod:
  - ModularRouters(Modrinth: `modular-routers`、10.2.19(Modrinthバージョン表記は1.19.2-10.2.1)以降で動作確認済み) — 必須

## 導入方法

1. Minecraft Forge(43.5.0以降)を導入する。
2. ModularRoutersを`mods`フォルダに配置する。
3. 本MODの jar ファイルを`mods`フォルダに配置する。

## 使い方

1. FluidRouterを設置する(向きは設置時のプレイヤーの向きの逆、本家Routerと同じ)。
2. 空手で右クリックするとGUIが開く。上段7スロットがモジュール、その下5スロットがアップグレード、左がタンク残量バー、左下がRedstoneモード/Ecoモードのボタン。
3. モジュールの設定(方向・フィルター・ホワイトリスト/ブラックリスト・終了フラグ・遠隔ターゲット)は、**モジュールを手に持って右クリック**(遠隔ターゲット系はスニーク+ブロックを右クリック)で開く、本家そのままのGUIで行う。
   - 本家のRouter GUI内の「設置済みモジュールをその場でクリックして設定を開く」ショートカットも、そのまま利用できる。
   - 液体フィルターは、JEIの一覧から液体アイコンをフィルタースロットへドラッグ&ドロップするだけで設定できる(液体入りバケツを用意してスロットへ手動で置く必要はない)。
4. バケツや液体アイテムを持って本体を右クリックすると、GUIの代わりにタンクへ直接注ぐ/汲むことができる。
5. 本家の実Speed/Stack/Fluid/Muffler/Camouflage/Security Upgradeをアップグレードスロットに挿すと性能や見た目が変わる。

追加されるアイテム(FluidPullerModule / FluidSenderModule / FluidPullerModule2 / FluidSenderModule2 / FluidSenderModule3 / FluidDistributorModule / FluidVoidModule / Tank Upgrade / Balancer Augment)や性能(動作間隔・転送量の計算式)、config設定項目の詳細は [DEVELOPMENT.md](./DEVELOPMENT.md) を参照。

## 開発者向け

内部アーキテクチャ(ModularRoutersとの継承関係、判明した技術的制約、採用した設計)の詳細は [DEVELOPMENT.md](./DEVELOPMENT.md) を参照してください。

## 既知の制限

現時点で既知の制限はありません。

## クレジット

- 開発: yuuhamu
- 本MODは[ModularRouters](https://www.curseforge.com/minecraft/mc-mods/modular-routers)(Des Herriott作)のアドオンであり、一部ファイルは本家のソースコードを直接移植している。移植元・ライセンスの詳細は [LICENSE-THIRD-PARTY.md](./LICENSE-THIRD-PARTY.md) を参照。

## ライセンス

本MODは MIT ライセンスの下で公開されています。詳細は [LICENSE](./LICENSE) を参照してください。

Copyright (c) 2026 yuuhamu
