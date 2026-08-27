# FluidRouters

> This mod was developed with the help of Anthropic's AI assistant "Claude".

## What does this mod do?

Adds a **FluidRouter** block and Sender / Puller / Distributor modules for routing fluids.

Built as an addon for [ModularRouters](https://www.curseforge.com/minecraft/mc-mods/modular-routers) (by desht), so it requires the base mod and reuses its module configuration UX. Fluid filters can be set directly by dragging a fluid from JEI's ingredient list onto a filter slot, with no need to place a filled bucket by hand.

### Added items

- **FluidRouter** — the router block itself. Has an internal tank (8000 mB by default, adjustable via config) and up to 7 module slots + 5 upgrade slots.
- **FluidPullerModule** / **FluidSenderModule** (Mk1) — pull fluid from an adjacent tank into the FluidRouter, or push fluid from the FluidRouter into an adjacent tank.
- **FluidPullerModule2** / **FluidSenderModule2** (Mk2) — same as Mk1, but can target a tank at a distance (range-limited) instead of only an adjacent block.
- **FluidSenderModule3** (Mk3) — a Mk2 Sender variant with no range limit and no same-dimension restriction, letting you push fluid to a target in a different dimension.
- **FluidDistributorModule** — splits or collects fluid across up to 8 targets using one of 4 strategies (Round Robin, Random, Nearest First, Furthest First); can switch between Pull and Push, and supports the Balancer Augment.
- **FluidVoidModule** — drains and discards fluid directly from the FluidRouter's internal tank instead of destroying items; respects the filter and the Regulator Augment.
- **Tank Upgrade** — an upgrade item that increases the FluidRouter's internal tank capacity by 1000 mB per item, up to 56 stacked.
- **Balancer Augment** — an upgrade item exclusive to the FluidDistributorModule; while its strategy is Round Robin, it equalizes the fill level across all connected targets down to 1 mB precision instead of sending a full batch to one target per tick.

All of the base mod's real upgrade items (Speed / Stack / Muffler / Camouflage / Security) work directly in the FluidRouter's upgrade slots as well.

## Requirements

- Minecraft: 1.19.2
- ModLoader: Forge 43.5.0+
- Dependencies: ModularRouters (Modrinth: `modular-routers`, tested with 10.2.19 / Modrinth label 1.19.2-10.2.1+) — required

## Installation

1. Install Minecraft Forge (43.5.0+).
2. Place ModularRouters into your `mods` folder.
3. Place this mod's jar file into your `mods` folder.

## Known Limitations

No known limitations at this time.

Note: the author isn't fully happy with the current item/block textures yet, so they may change in a future update.

## Credits

- Developed by yuuhamu
- This mod is an addon for [ModularRouters](https://www.curseforge.com/minecraft/mc-mods/modular-routers) (by Des Herriott), and some files are directly adapted from its source code. See LICENSE-THIRD-PARTY.md in the source repository for details.

## License

This mod is licensed under MIT. See [LICENSE](https://github.com/yuhhamu/FluidRouters/blob/main/LICENSE).

Copyright (c) 2026 yuuhamu

---

# FluidRouters

> 本MODの開発にはAnthropicのAIアシスタント「Claude」を活用しています。

## これは何をするMODですか?

液体を転送する **FluidRouter** ブロックと、Sender / Puller / Distributor モジュールを追加するMOD。

[ModularRouters](https://www.curseforge.com/minecraft/mc-mods/modular-routers)(desht作)のアドオンとして実装されており、本家を必須依存とすることで、本家のRouterと同じ感覚でモジュールを設定・運用できる。液体フィルターはJEIの一覧から液体アイコンをフィルタースロットへドラッグ&ドロップするだけで設定でき、液体入りバケツを手に入れてスロットへ置く必要はない。

### 追加されるアイテム

- **FluidRouter** — 本体ブロック。内部タンク(既定8000mB、config調整可)、最大7モジュールスロット+5アップグレードスロットを持つ。
- **FluidPullerModule / FluidSenderModule(Mk1)** — 隣接するタンクから液体を吸い込む/隣接するタンクへ液体を送り出す基本モジュール。
- **FluidPullerModule2 / FluidSenderModule2(Mk2)** — Mk1と同じ機能に加え、隣接ブロックだけでなく離れた場所のタンクを対象にできる(範囲制限あり)。
- **FluidSenderModule3(Mk3)** — Mk2 Senderの上位版。範囲制限が無く、異なるディメンションのターゲットへも送信できる。
- **FluidDistributorModule** — Round Robin/Random/Nearest First/Furthest Firstの4戦略で最大8ターゲットへ液体を分配・収集する。Pull/Push切替に対応し、Balancer Augmentにも対応する。
- **FluidVoidModule** — アイテムを消却する代わりに、FluidRouterの内部タンクから直接液体を排出・消却する。フィルターとRegulator Augmentの設定を尊重する。
- **Tank Upgrade** — FluidRouterの内部タンク容量を1個につき1000mB増加させるアップグレードアイテム(最大56個)。
- **Balancer Augment** — FluidDistributorModule専用のアップグレードアイテム。戦略がRound Robinの場合のみ効果を発揮し、毎tick1ターゲットへまとめて送る代わりに、接続中の全ターゲットの充填率を1mB単位で均等化しながら分配する。

本家の実アップグレードアイテム(Speed / Stack / Muffler / Camouflage / Security)もそのままFluidRouterのアップグレードスロットで使用できる。

## 必要なもの

- Minecraft: 1.19.2
- ModLoader: Forge 43.5.0以降
- 依存Mod: ModularRouters(Modrinth: `modular-routers`、10.2.19(Modrinthバージョン表記は1.19.2-10.2.1)以降で動作確認済み) — 必須

## 導入方法

1. Minecraft Forge(43.5.0以降)を導入する。
2. ModularRoutersを`mods`フォルダに配置する。
3. 本MODの jar ファイルを`mods`フォルダに配置する。

## 既知の制限

現時点で既知の制限はありません。

注記: 現在のアイテム・ブロックのテクスチャには作者自身まだ満足しておらず、今後のアップデートで変更される可能性があります。

## クレジット

- 開発: yuuhamu
- 本MODは[ModularRouters](https://www.curseforge.com/minecraft/mc-mods/modular-routers)(Des Herriott作)のアドオンであり、一部ファイルは本家のソースコードを直接移植しています。詳細はソースリポジトリのLICENSE-THIRD-PARTY.mdを参照してください。

## ライセンス

本MODは MIT ライセンスの下で公開されています。詳細は [LICENSE](https://github.com/yuhhamu/FluidRouters/blob/main/LICENSE) を参照してください。

Copyright (c) 2026 yuuhamu
