# Agent handoff — MurderMystery

Read this first in any new Cursor session before changing this plugin or connecting it to the Genesi website / custom API.

## What this repo is

Patched [Plugily MurderMystery](https://github.com/Plugily-Projects/MurderMystery) `2.1.8` for Club — Paper 26.1.2+ and GenesiCore/games data.

| Item | Value |
|------|--------|
| Bukkit `name` | `MurderMystery` |
| Main class | `plugily.projects.murdermystery.Main` |
| Paper | `26.1.2+` |
| Data folder | `plugins/GenesiCore/games/MurderMystery/` |
| Player / admin commands | `/murdermystery` (`mm`, `murder`), `/murdermysterya` (`mma`, `murderadmin`) |

## Non-negotiables

- Keep runtime data under **`plugins/GenesiCore/games/MurderMystery/`** (via GenesiGamesApi).
- Do not relocate jars out of `plugins/`; only data folders live under GenesiCore/games.
- Preserve existing arena/config YAML — never wipe Club data to "test defaults".
- Rebuild via `scripts/build-patched-jar.sh`; do not redistribute decompiled MiniGamesBox as a separate product.

## Integration hooks (today)

Jar-patch pipeline in `scripts/build-patched-jar.sh`:

1. **`Main.onLoad`** — `GamesDataFolder.install(this)` (+ reflection fallback).
2. **`ServerVersion`** — year-based `26.1.2` maps to `v26_1` (fixes vendor bug that set patch=year and could fall back to `v0_0_0`, which disables the plugin).
3. **`plugin.yml`** — `api-version: '26.1'`, `depend: [GenesiGamesApi]`, Genesi branding.

Future API: arena join/leave, match outcomes, gold/role stats. Permissions remain `murdermystery.*`.

## Genesi API / website (future)

When wiring this minigame to the Genesi website or custom API:

1. Prefer a **companion bridge** (HTTP ↔ Paper) or signed console/WebSender commands — do not invent ad-hoc file writes while players are online.
2. Use **idempotent** grant/purchase IDs for any economy, points, or prize grants.
3. Keep OpenAPI / event schemas as the source of truth once they exist under GenesiCore or the web repo.
4. Soft-depend / respect **GenesiCore** inventory/limbo sync — avoid putting persistent items in player inventories that GenesiCore will overwrite.
5. Never commit SFTP, RCON, WebSender, or panel secrets.

## Shared stack

- Depends on **GenesiGamesApi** (`dev.genesi.games.*`) for data-folder redirect.
- Club SFTP: FileZilla site **Genesi / Club**.

## Build / deploy

```bash
# Place original in lib/murdermystery-2.1.8-original.jar (or pass path)
./scripts/build-patched-jar.sh
# → dist/MurderMystery-2.1.8-genesi.jar → Club plugins/
# data appears under plugins/GenesiCore/games/MurderMystery/ on first enable
```

Requires JDK 21+ (25 preferred). Needs local GenesiCore games-api build for compile classpath.

## Related

- Shared library + convention: `/Users/admin/GenesiCore` (`games-api`, `AGENTS.md`)
- Sibling minigames follow the same `GenesiCore/games/<name>/` layout
- Upstream: https://github.com/Plugily-Projects/MurderMystery (GPL-3.0)
