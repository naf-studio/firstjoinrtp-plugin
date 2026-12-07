# Configuration Reference

FirstJoinRTP generates a self-documented `plugins/FirstJoinRTP/config.yml` on first startup. Every numeric key uses an explicit unit suffix: `-ticks` (20 ticks equal 1 second), `-seconds`, `-blocks`, or `-attempts`.

## Upgrading from v1.x

When FirstJoinRTP detects a `config.yml` whose `config-version` is not `"2.0.0"`, `ConfigManager` copies the existing file to `plugins/FirstJoinRTP/config.yml.v1.bak`, writes the `v2.0.0` default template, and logs a console warning. Review the backup file to transfer custom commands or world names, then run `/firstjoinrtp reload`.

## Section Reference

### general

- `general.target-worlds`: List of world names monitored for first-join RTP. Comparison is case-insensitive.
- `general.skip-existing-players`: When `true`, players for whom `Player#hasPlayedBefore()` returns `true` skip automatic RTP.
- `general.debug`: Enables additional diagnostic log output.

### storage

- `storage.type`: Selects `PDC` or `SQLITE`. Use `SQLITE` to enable offline player lookups and resets.
- `storage.sqlite.file`: Database filename inside `plugins/FirstJoinRTP/`, defaulting to `data.db`.

### rtp

- `rtp.mode`: Selects `NATIVE` (built-in asynchronous coordinate finder) or `COMMAND` (external command delegation).
- `rtp.initial-delay-ticks`: Delay after join or world change before starting RTP.
- `rtp.timeout-seconds`: Maximum duration before cancelling an active RTP sequence and restoring protections.
- `rtp.min-teleport-distance-blocks`: Minimum travel distance required to accept a `PlayerTeleportEvent` in `COMMAND` mode.

#### rtp.native

- `center-x-blocks`, `center-z-blocks`: Origin coordinates for random coordinate sampling.
- `min-radius-blocks`, `max-radius-blocks`: Radial sampling bounds around the center.
- `max-attempts`: Maximum candidate columns tested before failing.
- `respect-world-border`: Clamps candidate coordinates inside the active `WorldBorder` with a safety margin.
- `min-y-blocks`, `max-y-blocks`: Vertical search limits clamped to the world's height bounds.
- `unsafe-blocks`: `org.bukkit.Material` enum names rejected for standing ground.
- `unsafe-biomes`: `org.bukkit.block.Biome` enum names rejected during landing validation.

#### rtp.command

- `dispatch-command`: Command template executed in `COMMAND` mode. Supports `[CONSOLE]` (default) and `[PLAYER]` prefixes with `%player%` and `%world%` placeholders.
- `allowed-causes`: `PlayerTeleportEvent.TeleportCause` values accepted as completion triggers.

Verified command presets embedded in `config.yml`:

```yaml
# Vanilla spreadplayers
dispatch-command: "[CONSOLE] spreadplayers 0 0 150 10000 false %player%"

# CMI
dispatch-command: "[CONSOLE] cmi rt %player% %world%"

# BetterRTP
dispatch-command: "[CONSOLE] betterrtp player %player% %world%"

# HuskHomes
dispatch-command: "[CONSOLE] huskhomes:rtp %player% %world%"

# EssentialsX (console cannot target another player with /tpr; requires essentials.tpr)
dispatch-command: "[PLAYER] essentials:tpr"
```

### protection

- `hide-player`: Hides the player from other online players during RTP and grace.
- `prevent-damage`: Cancels incoming damage during RTP and grace.
- `prevent-mob-target`: Cancels hostile mob targeting during RTP and grace.
- `apply-blindness`: Applies temporary blindness during RTP.
- `blindness-duration-ticks`: Duration of temporary blindness in ticks.
- `grace-period-ticks`: Duration after landing before protections are removed.

### post-rtp

- `set-native-spawnpoint`: Assigns the landing location via `Player#setRespawnLocation(location, true)`.
- `commands`: Ordered list of `[CONSOLE]` and `[PLAYER]` commands supporting `%player%`, `%world%`, `%x%`, `%y%`, `%z%`, `%yaw%`, and `%pitch%`.
- `feedback`: Controls chat, title, subtitle, actionbar, and sound delivery after teleportation.

### messages

All player-facing chat, title, actionbar, administrative command responses, and console log strings are configurable under `messages` using ampersand color codes (`&a`, `&c`, `&e`, `&7`).
