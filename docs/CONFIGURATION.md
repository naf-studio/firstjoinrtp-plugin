# Configuration Reference

FirstJoinRTP generates a self-documented `plugins/FirstJoinRTP/config.yml` on first startup. Every numeric key uses an explicit unit suffix: `-ticks` (20 ticks equal 1 second), `-seconds`, or `-blocks`.

## Schema Upgrades

When FirstJoinRTP detects a `config.yml` whose `config-version` does not match the expected schema version, `ConfigManager` copies the existing file to `plugins/FirstJoinRTP/config.yml.bak`, writes a fresh default template, and logs a console warning. Review `config.yml.bak` to transfer custom commands or world names, then run `/firstjoinrtp reload`.

## Section Reference

### worlds

- `worlds`: List of world names monitored for first-join RTP, defaulting to `["world"]`. Comparison is case-insensitive.

### rtp

- `rtp.commands`: Ordered list of `[CONSOLE]` (default) and `[PLAYER]` commands executed to trigger random teleportation. Supports `%player%` and `%world%` placeholders. Set to `[]` to disable random teleportation.

Example command setups embedded in `config.yml` for working alongside vanilla Minecraft or common third-party plugins:

```yaml
# Vanilla spreadplayers (default)
commands:
  - "[CONSOLE] spreadplayers 0 0 150 10000 false %player%"

# CMI
commands:
  - "[CONSOLE] cmi rt %player% %world%"

# BetterRTP
commands:
  - "[CONSOLE] betterrtp player %player% %world%"

# HuskHomes
commands:
  - "[CONSOLE] huskhomes:rtp %player% %world%"

# EssentialsX (console cannot target another player with /tpr; requires essentials.tpr)
commands:
  - "[PLAYER] essentials:tpr"

# Disable RTP
commands: []
```

### respawn

- `respawn.commands`: Ordered list of `[CONSOLE]` and `[PLAYER]` commands executed after a successful RTP. Supports `%player%`, `%world%`, `%x%`, `%y%`, `%z%`, `%yaw%`, and `%pitch%`. Defaults to `["[CONSOLE] spawnpoint %player% %x% %y% %z%"]`. Set to `[]` to disable all respawn and post-teleport commands.

Example respawn command setups embedded in `config.yml`:

```yaml
# Vanilla /spawnpoint (default)
commands:
  - "[CONSOLE] spawnpoint %player% %x% %y% %z%"

# CMI sethome
commands:
  - "[CONSOLE] cmi sethome firstspawn %player% -p -l:%world%;%x%;%y%;%z% -overwrite"

# HuskHomes (requires huskhomes.command.sethome on the player)
commands:
  - "[PLAYER] huskhomes:sethome firstspawn"

# EssentialsX (requires essentials.sethome on the player)
commands:
  - "[PLAYER] essentials:sethome firstspawn"

# Disable respawn commands
commands: []
```

### protection

- `protection.hide-player`: Hides the player from other online players during RTP and grace.
- `protection.prevent-damage`: Cancels incoming damage during RTP and grace.
- `protection.prevent-mob-target`: Cancels hostile mob targeting during RTP and grace.
- `protection.apply-blindness`: Applies temporary blindness while waiting for teleportation.
- `protection.blindness-duration-ticks`: Duration of temporary blindness in ticks.
- `protection.grace-period-ticks`: Duration after landing before protections are removed.

### feedback

- `feedback.chat-enabled`: Sends `messages.player.teleport-success` after teleportation (defaults to `false`).
- `feedback.title-enabled`: Displays `messages.player.title` and `messages.player.subtitle` after teleportation (defaults to `false`).
- `feedback.title-fade-in-ticks`: Title fade-in duration in ticks.
- `feedback.title-stay-ticks`: Title stay duration in ticks.
- `feedback.title-fade-out-ticks`: Title fade-out duration in ticks.
- `feedback.actionbar-enabled`: Sends `messages.player.actionbar` after teleportation (defaults to `false`).
- `feedback.sound-enabled`: Plays a sound effect after teleportation (defaults to `true`).
- `feedback.sound-name`: Bukkit `Sound` enum name or namespaced key (defaults to `ENTITY_ENDERMAN_TELEPORT`).
- `feedback.sound-volume`: Sound playback volume.
- `feedback.sound-pitch`: Sound playback pitch.

### advanced

- `advanced.skip-existing-players`: When `true`, players for whom `Player#hasPlayedBefore()` returns `true` skip automatic RTP.
- `advanced.initial-delay-ticks`: Delay after join or world change before starting RTP.
- `advanced.timeout-seconds`: Maximum duration before canceling an active RTP sequence and restoring protections.
- `advanced.min-teleport-distance-blocks`: Minimum travel distance required to accept a `PlayerTeleportEvent` as the RTP landing.
- `advanced.allowed-teleport-causes`: `PlayerTeleportEvent.TeleportCause` values accepted as completion triggers.
- `advanced.database-file`: Local SQLite database filename inside `plugins/FirstJoinRTP/`, defaulting to `data.db`.
- `advanced.debug`: Enables additional diagnostic log output.

### messages

All player-facing chat, title, actionbar, administrative command responses, and console log strings are configurable under `messages` using ampersand color codes (`&a`, `&c`, `&e`, `&7`).
