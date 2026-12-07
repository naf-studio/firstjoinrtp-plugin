# FirstJoinRTP

FirstJoinRTP is a lightweight plugin for Spigot, Paper, Purpur, Gale, LeafMC, and Folia that coordinates safe first-join random teleportation and post-teleport respawn or home setup.

## Features

- Triggers configurable random teleportation commands when a player enters a configured target world for the first time, supporting both direct joins and lobby or limbo world transitions.
- Executes ordered respawn and post-teleport commands after landing, allowing vanilla `/spawnpoint` or third-party home plugins such as CMI, HuskHomes, and EssentialsX.
- Protects players during teleportation and landing with temporary player hiding, damage cancellation, mob target cancellation, optional blindness, and a configurable grace period.
- Persists per-world player completion state in a local SQLite database (`plugins/FirstJoinRTP/data.db`) without requiring an external SQL server.
- Runs natively on Folia region and entity schedulers as well as traditional Bukkit and Paper servers.

## Compatibility

| Requirement | Supported Targets |
| --- | --- |
| Minecraft Versions | `1.20.4` through `1.20.6`, `1.21.x`, and `26.x` |
| Server Software | Spigot, Paper, Purpur, Gale, LeafMC, and Folia |
| Java Runtime | OpenJDK 17, 21, and 25 |

## Installation

1. Download `FirstJoinRTP-<version>.jar` from the Versions tab on Modrinth.
2. Place the jar file into your server `plugins` directory.
3. Restart the server to generate `plugins/FirstJoinRTP/config.yml` and `plugins/FirstJoinRTP/data.db`.
4. Edit `rtp.commands` and `respawn.commands` in `config.yml` to match your server setup.
5. Run `/firstjoinrtp reload` from the console or as an operator to apply changes.

## Verified Plugin Presets

FirstJoinRTP delegates random teleportation and respawn assignment to commands configured in `config.yml`, supporting `[CONSOLE]` and `[PLAYER]` execution prefixes.

| Integration | `rtp.commands` Preset | `respawn.commands` Preset |
| --- | --- | --- |
| Vanilla | `[CONSOLE] spreadplayers 0 0 150 10000 false %player%` | `[CONSOLE] spawnpoint %player% %x% %y% %z%` |
| CMI | `[CONSOLE] cmi rt %player% %world%` | `[CONSOLE] cmi sethome firstspawn %player% -p -l:%world%;%x%;%y%;%z% -overwrite` |
| BetterRTP | `[CONSOLE] betterrtp player %player% %world%` | Use vanilla `/spawnpoint` or your home plugin command |
| HuskHomes | `[CONSOLE] huskhomes:rtp %player% %world%` | `[PLAYER] huskhomes:sethome firstspawn` |
| EssentialsX | `[PLAYER] essentials:tpr` | `[PLAYER] essentials:sethome firstspawn` |

## Commands and Permissions

| Command | Permission | Description |
| --- | --- | --- |
| `/firstjoinrtp reload` | `firstjoinrtp.admin.reload` | Reloads `config.yml` from disk. |
| `/firstjoinrtp status <player> [world]` | `firstjoinrtp.admin.status` | Displays per-world completion status for online or offline players. |
| `/firstjoinrtp reset <player> [world]` | `firstjoinrtp.admin.reset` | Clears completion state for one world or all worlds. |
| `/firstjoinrtp trigger <player> [world]` | `firstjoinrtp.admin.trigger` | Manually triggers the first-join RTP sequence for an online player. |
| `/firstjoinrtp version` | `firstjoinrtp.admin.version` | Displays the active plugin version. |

The parent permission `firstjoinrtp.admin.*` grants all administrative subcommands and defaults to `op`. Players holding `firstjoinrtp.bypass` skip automatic first-join RTP.

## Default Configuration

<details>
<summary>Default config.yml</summary>

```yaml
{{CONFIG_YML}}
```

</details>

## Links

- [Configuration Reference](https://github.com/naf-studio/firstjoinrtp-plugin/blob/main/docs/CONFIGURATION.md)
- [Changelog](https://github.com/naf-studio/firstjoinrtp-plugin/blob/main/CHANGELOG.md)
- [Issue Tracker](https://github.com/naf-studio/firstjoinrtp-plugin/issues)
