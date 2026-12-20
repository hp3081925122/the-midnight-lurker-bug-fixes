# The Midnight Lurker Bug Fixes

Non-invasive bug-fix, stability, security, and performance patch mod for **The Midnight Lurker (`4.0.0-D3-beta`, Minecraft 1.20.1 Forge)**.

## [1.0.1 on CurseForge](https://www.curseforge.com/minecraft/mc-mods/the-midnight-lurker-bug-fixes/files/10465086)

Outcast trades now use independent slots and check the entire payout before a transfer. Void gateways check the full structure footprint and wait for a successful player transfer before placing blocks.

## Key Fixes

- **Critical Crash & Freeze Repairs**: Eliminates the 27,000,000-block synchronous loop freeze when entering The Void, fixes integer divide-by-zero / `% 0L` crashes in `Void Eye` / `Void Onyx Pickaxe` / `Void Scythe` projectiles, guards null target NPEs in `Omineye`/`Disciple`/`Phantom Head` AI, fixes `MenuStateUpdateMessage` S2C NPE, anvil-rename NPEs on Torn Pages, 3 null-player Overlay NPEs, and dedicated-server client-only class crashes.
- **Server TPS & Multiplayer Isolation**: Fixes multi-dimension timer speedup and 80+ pkt/s global sync storms, fixes the inverted `AggroPotion` 700³ scan bug, optimizes 2,250/tick `Creep` scans and 5,000-scan Boss ray blasts, replaces all 23 server-wide `/stopsound @a` commands with targeted stop-sound packets, isolates client shaders/fog/overlays per player, and fixes cross-dimension `WIN_GAME` packets.
- **Config, Grief Protection & Gameplay**: Fixes the bug where disabling `LURKER_EXTINGUISH_TORCHES` still extinguished torches, respects `mobGriefing` and protects Bedrock/chests from wall-breaking/portal/3×3 tools, allows `/kill` and Void damage (`BYPASSES_INVULNERABILITY`) without retaliating against nearby players, fixes `Outcast Trades` client-side dupe & remote XP-orb / Boss-start exploits, and unpacks `Umbral Oak Barrel` structure loot tables (`MCR-63`).
- **Blocks, Tools, Spawning & Client Memory**: Restores drops on 3 leaf blocks, removes hardcoded tool/shear/shield checks, adds missing map colors (`26` blocks) and standard tags, fixes 40 entity tracking ranges (`64~256` chunks -> `8~16`), caches `Destroytex` render layers, fixes 6+ static event memory leaks, fixes `myovecra_hedge_top.png.mcmeta` out-of-bounds frame, and streams 267 large audio files (`138.18 MB` compressed OGG) via TOP resource pack.

## Configuration

Generated at `config/midnightlurkerbugfix-common.toml` with individual toggles for core/network, containers, blocks/griefing, entities/spawning, TPS/multiplayer throttling, and client rendering fixes.

## Full Audit Record

See [扫描与修复记录.md](./扫描与修复记录.md) for the audit of 1,507 original classes, the 69-item MCreator checklist and the test results.
