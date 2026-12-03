# Powah Legacy (Unofficial 1.12.2 port) — PREVIEW

**Powah!** — the clean, tiered Forge Energy mod — now on **Minecraft 1.12.2** (Forge or Cleanroom).
Same blocks, same seven tiers, same numbers and the original textures and models. Everything speaks Forge Energy (FE),
so it plugs straight into Mekanism, Ender IO, Thermal, Immersive Engineering, Actually Additions and friends.

> **PREVIEW / beta.** It has been play-tested in survival, but there will be bugs. Please
> **[report them here](../../issues/new?template=bug_report.md)** — not to the Powah authors.

![Reactor](docs/images/04_reactor_multiblock.png)

## Features
- **Seven tiers** of everything: starter, basic, hardened, blazing, niotic, spirited, nitro.
- **Generators:** Furnator (furnace fuel), Magmator (lava, 100,000 FE per bucket), Thermo Generator (heat source
  below + water), Solar Panel, and the **Reactor** — place 36 reactor blocks and it builds itself into a 3x4x3
  multiblock running on uraninite, with carbon / redstone / coolant boosts and an auto mode.
- **Energy Cells** (+ creative), **Energy Cables** with per-side in / out / off.
- **Ender Cells & Ender Gates:** a wireless per-player network, 12 channels, any distance, any dimension.
- **Energizing:** an Energizing Orb + Energizing Rods sitting on any FE source — right click items onto the orb to make
  energized steel, blazing / niotic / spirited / nitro crystals, ender cores and more.
- **Player Transmitter**, **Energy Hopper**, **Energy Discharger**, **Batteries**, **Wrench** (config / rotate / link,
  shift-click to pick a machine up *with* its energy).
- Uraninite ore and dry ice world gen, **JEI** categories, and the in-game **Powah book**.

## Screenshots
| | |
|---|---|
| ![Furnator, rod, cables and cells](docs/images/01_furnator_rod_cables_cells.png) | ![Reactor running](docs/images/05_reactor_gui_running.png) |
| ![Energizing a blazing crystal](docs/images/09_energizing_blazing_crystal_via_ender_network.png) | ![Solar, Magmator, Thermo](docs/images/10_solar_magmator_thermo.png) |
| ![The Powah book](docs/images/03_book_reactor_page.png) | |

## Getting started (survival)
1. Coal + clay + blaze powder → **dielectric paste** → dielectric rods → **dielectric casing**.
2. Build a **Furnator** and burn coal.
3. Put an **Energizing Rod** on the Furnator (or a cable/cell) and an **Energizing Orb** within 4 blocks.
   Right click iron + gold onto the orb → energized steel.
4. Higher tiers need energized crystals (blaze rod → blazing, diamond → niotic, emerald → spirited, nether star → nitro).
5. Mine uraninite, craft 36 reactor blocks and place one: the reactor assembles itself.

## Requirements
- Minecraft **1.12.2** with **Forge 14.23.5.2860+** or **[Cleanroom](https://github.com/CleanroomMC/Cleanroom)**
- Optional: [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) for recipe pages

## Config
`config/powah.cfg` (energy values per tier, fuels, coolants, heat sources, ender channels, ore gen) and
`config/powah/energizing/*.json` for extra or replacement energizing recipes.

## Known issues
- ~120 new block ids (7 tiers × 13 machines): big packs should use RoughlyEnoughIDs / JustEnoughIDs.
- Not yet tested on a dedicated multiplayer server.
- Deepslate ore variants are gone (no deepslate in 1.12); dry ice uses 4 packed ice (no blue ice in 1.12).

## Please report bugs!
Found something broken? **[Open an issue](../../issues/new?template=bug_report.md)** with your log
(`logs/latest.log`) and mod list. Every report helps.

## Credits & license
- **[Powah!](https://github.com/Technici4n/Powah)** by **owmii** (original) and **Technici4n** (maintainer),
  textures by **Cyn** and **SammySemicolon** — LGPL-3.0. All art, models, lang and guide text are theirs.
- This port is a derivative work and is also **LGPL-3.0** (see `LICENSE`, `LICENSE-GPL-3.0`, `NOTICE.md`).
  The Powah authors are not affiliated with this port.
- Made with AI (Claude Opus 5.5), directed by Josie. Built with Claude Code and Blockbench.
