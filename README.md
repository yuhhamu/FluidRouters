# FluidRouters

> 本MODの開発にはAnthropicのAIアシスタント「Claude」を活用しています。

## これは何をするMODですか?

液体を転送する **FluidRouter** ブロックと、Sender / Puller / Distributor モジュールを追加するMOD。

[ModularRouters](https://github.com/desht/ModularRouters)(desht作)の**正規アドオン**として実装されており、本家を必須依存とすることで、本家のRouterと同じ感覚でモジュールを設定・運用できる。FluidRouter自体は内部にタンク(8000mB)を持つ専用ブロックで、モジュールを挿すことで指定した方向・フィルター条件に従って液体を自動的に吸い込む/送り出すことができる。Sender/Pullerの上位モジュールでは離れた場所への遠隔転送も可能。DistributorモジュールではRound Robin/Random/Nearest First/Furthest Firstの4戦略で最大8ターゲットへ液体を分配・収集できる。

## 必要なもの

- Minecraft: 1.20.1
- ModLoader: Forge 47.4.6以降([47,))
- 依存Mod:
  - ModularRouters(Modrinth: `modular-routers`、12.1.1以降で動作確認済み) — 必須

## 導入方法

1. Minecraft Forge(47.4.6以降)を導入する。
2. ModularRoutersを`mods`フォルダに配置する。
3. 本MODの jar ファイルを`mods`フォルダに配置する。

## 使い方

1. FluidRouterを設置する(向きは設置時のプレイヤーの向きの逆、本家Routerと同じ)。
2. 空手で右クリックするとGUIが開く。上段7スロットがモジュール、その下5スロットがアップグレード、左がタンク残量バー、左下がRedstoneモードのボタン。
3. モジュールの設定(方向・フィルター・ホワイトリスト/ブラックリスト・終了フラグ・遠隔ターゲット)は、**モジュールを手に持って右クリック**(遠隔ターゲット系はスニーク+ブロックを右クリック)で開く、本家そのままのGUIで行う。
   - 本家のRouter GUI内の「設置済みモジュールをその場でクリックして設定を開く」ショートカットは、本家側APIの型制約により本ブロックでは提供できない。手に持って設定してから挿す、もしくは一度取り出して設定し直す運用になる。
4. バケツや液体アイテムを持って本体を右クリックすると、GUIの代わりにタンクへ直接注ぐ/汲むことができる。
5. 本家の実Speed/Stack/Fluid/Muffler Upgradeをアップグレードスロットに挿すと性能が上がる。

追加されるアイテム(FluidPullerModule / FluidSenderModule / FluidSenderModule2 / FluidSenderModule3 / FluidDistributorModule)や性能(動作間隔・転送量の計算式)の詳細は [DEVELOPMENT.md](./DEVELOPMENT.md) を参照。

## 開発者向け

内部アーキテクチャ(ModularRoutersとの継承関係、判明した技術的制約、採用した設計)の詳細は [DEVELOPMENT.md](./DEVELOPMENT.md) を参照してください。

## 既知の制限

- FluidDistributorModuleの隣接ブロックへの直接の生の液体ブロック汲み出し/注ぎ込み(本家CompiledFluidModule1のバケツ相当フォールバックはprivateメソッドで継承先から呼べないため、FluidHandlerケーパビリティを持つブロックのみに対応)。
- Router GUI内のモジュールその場設定ショートカット(本家API側の型制約により不可)。
- 本家のEco Mode、パーティクル演出、正確なconfig連動の転送レート数値。
- 本家`ModularRouterBlockEntity`のfake player・camouflage upgrade・security upgrade・独自energy buffer・item beamパーティクルネットワーキング等(本MODが使わない機能のため意図的に対象外。ACTIVEブロックステートのみ本家と同様に再現している)。
- Distributorモジュールの、Pull/Push状態に応じたアイテムアイコンの切り替え(本家は`distributor_module`/`distributor_module_pull`の2種を持つが、本MODは常に片方のみ表示)。

## クレジット

- 開発: yuuhamu
- 本MODは[ModularRouters](https://github.com/desht/ModularRouters)(Des Herriott作)の正規アドオンであり、一部ファイルは本家のソースコードを直接移植している。移植元・ライセンスの詳細は [LICENSE-THIRD-PARTY.md](./LICENSE-THIRD-PARTY.md) を参照。

## ライセンス

本MODは MIT ライセンスの下で公開されています。詳細は [LICENSE](./LICENSE) を参照してください。

Copyright (c) 2026 yuuhamu
