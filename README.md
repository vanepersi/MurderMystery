# MurderMystery (Genesiverse)

Patched [Plugily MurderMystery](https://github.com/Plugily-Projects/MurderMystery) **2.1.8** for the Genesiverse Club server — **Paper 26.1.2+** with data under GenesiCore/games.

## Changes

1. **GenesiGamesApi** — hard-depend; data folder `plugins/GenesiCore/games/MurderMystery/` via `Main.onLoad`.
2. **Paper 26.1.2+** — `api-version: '26.1'`; `ServerVersion` correctly maps year-based versions (`26.1.2` → `v26_1`) so the plugin does not refuse to start.
3. Soft-depend on **GenesiCore** / Vault kept optional.

Commands and permissions stay Plugily-compatible (`/mm`, `/mma`, `murdermystery.*`).

## Requirements

- Paper **26.1.2+**
- **GenesiGamesApi** on the server (`plugins/GenesiGamesApi.jar`)
- Optional: PlaceholderAPI, CorpseReborn, party plugins

## Build

```bash
# Original vendor jar:
#   lib/murdermystery-2.1.8-original.jar

export JAVA_HOME=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
./scripts/build-patched-jar.sh
```

Output: `dist/MurderMystery-2.1.8-genesi.jar`

## Install (Club)

1. Ensure `GenesiGamesApi.jar` is in `plugins/`.
2. Deploy `MurderMystery-2.1.8-genesi.jar` to `plugins/`.
3. Start once — configs land in `plugins/GenesiCore/games/MurderMystery/`.
4. Migrate any old `plugins/MurderMystery/` YAML into that folder if upgrading.

## License

Upstream MurderMystery / MiniGamesBox are **GPL-3.0** (Plugily Projects). Genesi patches in `patches/` follow the same license.
