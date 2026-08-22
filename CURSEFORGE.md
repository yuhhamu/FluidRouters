# FluidRouters

> This mod was developed with the help of Anthropic's AI assistant "Claude".

## What does this mod do?

Adds a **FluidRouter** block and Sender / Puller / Distributor modules for routing fluids.

Built as a proper addon for [ModularRouters](https://github.com/desht/ModularRouters) (by desht), so it requires the base mod and reuses its module configuration UX. The FluidRouter itself has an internal 8000 mB tank and can automatically pull or push fluid based on direction and filter settings once a module is installed. The higher-tier Sender/Puller modules support remote transfer, and the Distributor module can split or collect fluid across up to 8 targets using 4 strategies (Round Robin, Random, Nearest First, Furthest First).

## Requirements

- Minecraft: 1.20.1
- ModLoader: Forge 47.4.6+
- Dependencies: ModularRouters (Modrinth: `modular-routers`, tested with 12.1.1+) — required

## Installation

1. Install Minecraft Forge (47.4.6+).
2. Place ModularRouters into your `mods` folder.
3. Place this mod's jar file into your `mods` folder.

## Known Limitations

- The FluidDistributorModule cannot directly place/scoop raw fluid blocks in adjacent blocks (only blocks exposing a Fluid Handler capability are supported).
- The vanilla Router GUI's "click an installed module to configure it in place" shortcut is not available on this block due to an API type constraint.
- The vanilla Eco Mode, particle effects, and exact config-driven transfer rate numbers are not replicated.
- Fake player, camouflage upgrade, security upgrade, the vanilla energy buffer, and item beam particle networking are intentionally out of scope (unused by this mod). The ACTIVE block state is still reproduced.
- The Distributor module's item icon does not switch between Pull/Push variants (the vanilla mod has two icons; this mod always shows one).

## Credits

- Developed by yuuhamu
- This mod is a proper addon for [ModularRouters](https://github.com/desht/ModularRouters) (by Des Herriott), and some files are directly adapted from its source code. See LICENSE-THIRD-PARTY.md in the source repository for details.

## License

This mod is licensed under MIT. See [LICENSE](https://github.com/yuhhamu/FluidRouters/blob/main/LICENSE).

Copyright (c) 2026 yuuhamu

---

# FluidRouters

> 本MODの開発にはAnthropicのAIアシスタント「Claude」を活用しています。

## これは何をするMODですか?

液体を転送する **FluidRouter** ブロックと、Sender / Puller / Distributor モジュールを追加するMOD。

[ModularRouters](https://github.com/desht/ModularRouters)(desht作)の正規アドオンとして実装されており、本家を必須依存とすることで、本家のRouterと同じ感覚でモジュールを設定・運用できる。FluidRouter自体は内部にタンク(8000mB)を持つ専用ブロックで、モジュールを挿すことで指定した方向・フィルター条件に従って液体を自動的に吸い込む/送り出すことができる。Sender/Pullerの上位モジュールでは離れた場所への遠隔転送も可能。DistributorモジュールではRound Robin/Random/Nearest First/Furthest Firstの4戦略で最大8ターゲットへ液体を分配・収集できる。

## 必要なもの

- Minecraft: 1.20.1
- ModLoader: Forge 47.4.6以降
- 依存Mod: ModularRouters(Modrinth: `modular-routers`、12.1.1以降で動作確認済み) — 必須

## 導入方法

1. Minecraft Forge(47.4.6以降)を導入する。
2. ModularRoutersを`mods`フォルダに配置する。
3. 本MODの jar ファイルを`mods`フォルダに配置する。

## 既知の制限

- FluidDistributorModuleの隣接ブロックへの直接の生の液体ブロック汲み出し/注ぎ込みには対応していません(FluidHandlerケーパビリティを持つブロックのみ対応)。
- Router GUI内のモジュールその場設定ショートカットは、本家API側の型制約により提供できません。
- 本家のEco Mode、パーティクル演出、正確なconfig連動の転送レート数値は再現していません。
- fake player・camouflage upgrade・security upgrade・独自energy buffer・item beamパーティクルネットワーキングは意図的に対象外です(ACTIVEブロックステートのみ本家と同様に再現)。
- Distributorモジュールのアイテムアイコンは、Pull/Push状態に応じた切り替えを行いません。

## クレジット

- 開発: yuuhamu
- 本MODは[ModularRouters](https://github.com/desht/ModularRouters)(Des Herriott作)の正規アドオンであり、一部ファイルは本家のソースコードを直接移植しています。詳細はソースリポジトリのLICENSE-THIRD-PARTY.mdを参照してください。

## ライセンス

本MODは MIT ライセンスの下で公開されています。詳細は [LICENSE](https://github.com/yuhhamu/FluidRouters/blob/main/LICENSE) を参照してください。

Copyright (c) 2026 yuuhamu
