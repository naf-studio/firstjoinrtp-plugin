# FirstJoinRTP

A lightweight plugin providing safe first-join RTP and spawnpoint setup via commands with third-party hooks.

FirstJoinRTP does not lock your server into a single random teleport or home system. You choose the exact commands it runs for random teleportation (`rtp.commands`) and for respawn or home setup (`respawn.commands`), and you can set either list to `[]` if you only want one stage. It runs on Bukkit, Spigot, Paper, Purpur, and Folia.

## How It Works

1. A new player enters one of your configured worlds for the first time.
2. FirstJoinRTP hides the player and cancels incoming damage and hostile mob targeting while running your configured random teleport command.
3. Once the player lands at the new location, FirstJoinRTP runs your configured respawn or home commands and plays optional feedback such as sounds, titles, or messages.
4. After a short grace period, protections end and the player is marked as completed for that world so the sequence does not repeat on future joins.

## Quick Setup

1. Download `FirstJoinRTP-<version>.jar` from the Versions tab on Modrinth.
2. Place the jar file into your server `plugins` directory.
3. Start the server to generate `plugins/FirstJoinRTP/config.yml`.
4. Edit `worlds`, `rtp.commands`, and `respawn.commands` in `config.yml` to match your server setup.
5. Run `/firstjoinrtp reload` from the console or as an operator to apply your changes.

## Command Examples

FirstJoinRTP runs any command you configure with `[CONSOLE]` or `[PLAYER]` prefixes, so it can work alongside vanilla Minecraft commands or common third-party RTP and home plugins. Set either command list to `[]` to disable that stage.

| Plugin | `rtp.commands` Example | `respawn.commands` Example |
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
