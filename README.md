# FirstJoinRTP

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.4--1.20.6_%7C_1.21.x_%7C_26.x-brightgreen.svg)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-17_--_25-orange.svg)](https://adoptium.net/)
[![Modrinth](https://img.shields.io/badge/Modrinth-FirstJoinRTP-00AF5C?logo=modrinth&logoColor=white)](https://modrinth.com/plugin/naf-firstjoinrtp-plugin)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

FirstJoinRTP teleports new players to a random location upon their first entry into configured worlds by dispatching a configurable RTP command, then runs ordered post-teleport actions such as native spawnpoint assignment, commands, and player feedback. It supports Spigot, Paper, Purpur, Gale, LeafMC, and Folia across Minecraft `1.20.4` through `26.x`.

## Features

- Command-delegated RTP engine with verified configuration presets embedded in `config.yml` for vanilla `spreadplayers`, CMI, BetterRTP, HuskHomes, and EssentialsX.
- Deterministic RTP state machine (`PENDING`, `AWAITING_TELEPORT`, `GRACE_PERIOD`, `COMPLETED`) preventing duplicate post-teleport triggers.
- Local SQLite storage (`plugins/FirstJoinRTP/data.db`) tracking per-world player completion state with offline player status and reset support.
- Configurable player protections during teleportation and grace periods: visibility hiding, damage cancellation, mob target cancellation, and optional temporary blindness.
- Ordered post-RTP action pipeline supporting native spawnpoint assignment, `[CONSOLE]` and `[PLAYER]` commands with `%player%`, `%world%`, `%x%`, `%y%`, `%z%`, `%yaw%`, and `%pitch%` placeholders, plus chat, title, subtitle, actionbar, and sound feedback.
- Administrative `/firstjoinrtp` command with granular permissions and tab completion.
- Automatic backup of incompatible `config.yml` schemas to `config.yml.bak` before writing a fresh configuration.
- Standard bStats telemetry enabled in release builds and disabled by default in local development builds.

## Compatibility

- Minecraft versions: `1.20.4` through `1.20.6`, `1.21.x`, and `26.x`
- Server software: Spigot, Paper, Purpur, Gale, LeafMC, and Folia (`folia-supported: true`)
- Java runtimes: Java 17 through Java 25 (compiled with `--release 17`)

## Installation

1. Download `FirstJoinRTP-2.0.0.jar` from [Modrinth](https://modrinth.com/plugin/naf-firstjoinrtp-plugin) or [GitHub Releases](https://github.com/naf-studio/firstjoinrtp-plugin/releases).
2. Place the jar into the server's `plugins/` directory.
3. Start the server to generate `plugins/FirstJoinRTP/config.yml`.
4. Edit `config.yml` using the inline comments or consult [docs/CONFIGURATION.md](docs/CONFIGURATION.md).
5. Run `/firstjoinrtp reload` to apply changes without restarting.

## Commands and Permissions

| Command | Permission | Description |
|---|---|---|
| `/firstjoinrtp reload` | `firstjoinrtp.admin.reload` | Reloads `config.yml` and reinitializes SQLite storage if the database file changed. |
| `/firstjoinrtp status <player> [world]` | `firstjoinrtp.admin.status` | Displays per-world completion status for an online or offline player. |
| `/firstjoinrtp reset <player> [world]` | `firstjoinrtp.admin.reset` | Resets completion state for one world or all worlds for an online or offline player. |
| `/firstjoinrtp trigger <player> [world]` | `firstjoinrtp.admin.trigger` | Manually triggers RTP for an online player. |
| `/firstjoinrtp version` | `firstjoinrtp.admin.version` | Displays the installed plugin version. |

Additional permission nodes:

- `firstjoinrtp.admin.*`: Grants all administrative subcommands (default `op`).
- `firstjoinrtp.bypass`: Skips automatic first-join RTP when entering target worlds (default `false`).

## Documentation

- Architecture and threading model: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Configuration reference: [docs/CONFIGURATION.md](docs/CONFIGURATION.md)
- Engineering writing style guide: [docs/WRITING_STYLE.md](docs/WRITING_STYLE.md)
- Changelog: [CHANGELOG.md](CHANGELOG.md)
- Security policy: [SECURITY.md](SECURITY.md)

## Building from Source

Requires JDK 17 or newer. Use the bundled Maven Wrapper:

```bash
./mvnw clean verify spotless:check checkstyle:check spotbugs:check
```

On Windows:

```powershell
.\mvnw.cmd clean verify spotless:check checkstyle:check spotbugs:check
```

The shaded plugin jar is written to `target/FirstJoinRTP-2.0.0.jar`. Local builds default `bstats.plugin.id` to `0` so telemetry stays disabled during development.

To run local headless smoke tests against Paper or Folia:

```bash
./scripts/smoke-test.sh paper 1.21.11
./scripts/smoke-test.sh folia 1.21.11
```

On Windows:

```powershell
.\scripts\smoke-test.ps1 -Platform paper -McVersion 1.21.11
.\scripts\smoke-test.ps1 -Platform folia -McVersion 1.21.11
```

## Contributing

Contributions must follow [CONTRIBUTING.md](CONTRIBUTING.md) and [docs/WRITING_STYLE.md](docs/WRITING_STYLE.md).

## License

Licensed under the [MIT License](LICENSE). Copyright 2026 [naipret](https://github.com/naipret).
