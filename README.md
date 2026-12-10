# TQ Respec for Android

A native Android port of [TQRespec](https://github.com/epinter/tqrespec) - the Titan Quest savegame editor - with **vaults** support and a **dark Material 3** UI.

## Features

- **Characters**: list all characters in your save folder (including archived and mobile saves), view level, money, available attribute/skill points.
- **Attributes**: edit Health, Energy, Strength, Dexterity, Intelligence with in-game increment rules; decreasing an attribute returns points to "Available Points".
- **Skills**: view all learned skills and reclaim skill points (per-skill or all).
- **Misc**: edit money, experience points, character level.
- **Vaults** *(new)*: TQVault-compatible vault files under `SaveData/Vaults/*.vault` - create, list, and delete vaults; stash (transfer area) parsing via `winsys.dxb`/`winsys.dxg`.
- **Archive/unarchive** characters (moves folder to/from `SaveData/Main/ArchivedCharacters`).
- **Automatic backup**: a zip of `Player.chr` is written to `TQRespecBackup/` before every save.
- **Mobile saves**: detects Titan Quest: Legendary Edition saves (`__save1`, ...) with UTF-32LE string handling.
- **Dark UI**: always-dark Material 3 theme with TQ gold/bronze accents.
- **Multi-language**: EN + 12 translations (pt, ru, de, fr, es, it, uk, pl, cs, zh, ko,  ja).

## How it works

Save files are accessed through the **Storage Access Framework**: pick your save folder once (e.g. `Documents/My Games/Titan Quest - Immortal Throne`), and the app keeps permission. No storage permissions needed.

### Save format engine

The `save/` package ports TQRespec's (GPL-3.0) battle-tested parsing approach:

- Files are `begin_block`/`end_block` trees of length-prefixed variables (INT, FLOAT, STRING, STRING_UTF_16_LE, STRING_UTF_32_LE, UID, STREAM).
- Changes are stored as raw byte splices per offset (`FileDataMap`) and applied in ascending order, then the header CRC32 is patched.
- Variable catalogs (`PlayerFileVariable`, `StashFileVariable`) are generated from TQRespec's Java sources, so all 124 player variables and 18 stash variables are covered.

## Building

Requires Android Studio (Koala+) or Gradle 8.9 + JDK 17:

```bash
./gradlew assembleDebug
```

Run unit tests:

```bash
./gradlew test
```

## Save folder layout

```
<SaveFolder>/
├── SaveData/Main/<Character>/Player.chr
├── SaveData/Main/ArchivedCharacters/
├── SaveData/User/          (winsys.dxb / winsys.dxg)
└── Vaults/*.vault           (TQVault-compatible)
```

> **Important**: always keep a full backup of your save folder. Do not edit characters while the game is running.

## Attribution

- Save-file format knowledge ported from [TQRespec](https://github.com/epinter/tqrespec) by Emerson Pinter (GPL-3.0).
- Vault file concept compatible with [TQVaultAE](https://github.com/EtienneLamoureux/TQVaultAE).

## License

GPL-3.0 (same as TQRespec).
