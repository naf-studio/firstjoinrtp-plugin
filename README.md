# FirstJoinRTP

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.4%E2%80%931.20.6_%7C_1.21.x_%7C_26.1.x_%7C_26.2_%7C_26.3-brightgreen.svg)](https://papermc.io/) [![Platforms](https://img.shields.io/badge/Platforms-Bukkit_%7C_Spigot_%7C_Paper_%7C_Purpur_%7C_Folia-blue.svg)](https://papermc.io/) [![Modrinth](https://img.shields.io/modrinth/v/naf-firstjoinrtp-plugin?label=Modrinth&color=00AF5C&logo=modrinth&logoColor=white)](https://modrinth.com/plugin/naf-firstjoinrtp-plugin)

A lightweight plugin providing safe first-join RTP and spawnpoint setup via commands with third-party hooks.

FirstJoinRTP does not impose a fixed random teleport or home mechanism. Instead, it orchestrates configurable `[CONSOLE]` and `[PLAYER]` commands for teleportation (`rtp.commands`) and post-teleport respawn or home setup (`respawn.commands`), allowing either list to be set to `[]` when a stage is not needed. This command-driven design lets FirstJoinRTP work alongside vanilla commands or third-party plugins such as CMI, BetterRTP, HuskHomes, and EssentialsX.

## Features

- Command-driven RTP orchestration with example command setups in `config.yml` for working alongside vanilla `spreadplayers`, CMI, BetterRTP, HuskHomes, and EssentialsX.
- Deterministic RTP state machine (`PENDING`, `AWAITING_TELEPORT`, `GRACE_PERIOD`, `COMPLETED`) preventing duplicate post-teleport triggers.
- Local SQLite storage (`plugins/FirstJoinRTP/data.db`) tracking per-world player completion state with offline player status and reset support.
- Configurable player protections during teleportation and grace periods: visibility hiding, damage cancellation, mob target cancellation, and optional temporary blindness.
- Ordered post-RTP action pipeline executing `[CONSOLE]` and `[PLAYER]` respawn commands with `%player%`, `%world%`, `%x%`, `%y%`, `%z%`, `%yaw%`, and `%pitch%` placeholders, plus optional chat, title, subtitle, actionbar, and sound feedback.
- Administrative `/firstjoinrtp` command with granular permissions and tab completion.
- Automatic backup of incompatible `config.yml` schemas to `config.yml.bak` before writing a fresh configuration.
- Standard bStats telemetry enabled in release builds and disabled by default in local development builds.

## Compatibility

- Minecraft versions: `1.20.4` through `1.20.6`, `1.21.x`, `26.1.x`, `26.2`, and `26.3`
- Server software: Bukkit, Spigot, Paper, Purpur, and Folia (`folia-supported: true`)
- Java runtimes: Java 17 through Java 25 (compiled with `--release 17`)

## Installation

1. Download `FirstJoinRTP-<version>.jar` from [Modrinth](https://modrinth.com/plugin/naf-firstjoinrtp-plugin) or [GitHub Releases](https://github.com/naf-studio/firstjoinrtp-plugin/releases).
2. Place the jar into the server `plugins/` directory.
3. Start the server to generate `plugins/FirstJoinRTP/config.yml`.
4. Edit `config.yml` using the inline comments or consult [docs/CONFIGURATION.md](docs/CONFIGURATION.md).
5. Run `/firstjoinrtp reload` to apply changes without restarting.

## Commands and Permissions

| Command | Permission | Description |
| --- | --- | --- |
| `/firstjoinrtp reload` | `firstjoinrtp.admin.reload` | Reloads `config.yml` and reinitializes SQLite storage if the database file changed. |
| `/firstjoinrtp status <player> [world]` | `firstjoinrtp.admin.status` | Displays per-world completion status for an online or offline player. |
| `/firstjoinrtp reset <player> [world]` | `firstjoinrtp.admin.reset` | Resets completion state for one world or all worlds for an online or offline player. |
| `/firstjoinrtp trigger <player> [world]` | `firstjoinrtp.admin.trigger` | Manually triggers RTP for an online player. |
| `/firstjoinrtp version` | `firstjoinrtp.admin.version` | Displays the installed plugin version. |

Additional permission nodes:

- `firstjoinrtp.admin.*`: Grants all administrative subcommands (default `op`).
- `firstjoinrtp.bypass`: Skips automatic first-join RTP when entering target worlds (default `false`).

## Architecture Overview

FirstJoinRTP coordinates first-join teleportation through four components:

- `RtpCoordinator`: Tracks per-player RTP sessions across `PENDING`, `AWAITING_TELEPORT`, `GRACE_PERIOD`, and `COMPLETED` states, enforces timeouts, and coordinates protection restoration on completion or disconnect.
- `TaskScheduler`: Abstracts global, entity, and async scheduling through shaded `FoliaLib` so all tasks run safely on both traditional Bukkit servers and Folia region threads.
- `SqliteStorage`: Persists per-world player completion records in `plugins/FirstJoinRTP/data.db` on background threads.
- `PostRtpActionPipeline`: Resolves coordinate placeholders, runs ordered `respawn.commands`, and delivers configured chat, title, actionbar, and sound feedback after landing.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the complete module layout and threading contract.

## Building from Source

Requires JDK 17 or newer. Use the bundled Maven Wrapper.

On Linux:

```bash
./mvnw clean verify spotless:check checkstyle:check spotbugs:check
```

On Windows:

```powershell
.\mvnw.cmd clean verify spotless:check checkstyle:check spotbugs:check
```

The shaded plugin jar is written to `target/FirstJoinRTP-<version>.jar`. Local builds default `bstats.plugin.id` to `0` so telemetry stays disabled during development.

To run local headless smoke tests against Paper or Folia.

On Linux:

```bash
./scripts/smoke-test.sh paper 1.21.11
./scripts/smoke-test.sh folia 1.21.11
```

On Windows:

```powershell
.\scripts\smoke-test.ps1 -Platform paper -McVersion 1.21.11
.\scripts\smoke-test.ps1 -Platform folia -McVersion 1.21.11
```

## Documentation

- Architecture and threading model: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Configuration reference: [docs/CONFIGURATION.md](docs/CONFIGURATION.md)
- Engineering writing style guide: [docs/WRITING_STYLE.md](docs/WRITING_STYLE.md)
- Modrinth project page: [MODRINTH.md](MODRINTH.md)
- Changelog: [CHANGELOG.md](CHANGELOG.md)
- Security policy: [SECURITY.md](SECURITY.md)

## Contributing

Contributions must follow [CONTRIBUTING.md](CONTRIBUTING.md) and [docs/WRITING_STYLE.md](docs/WRITING_STYLE.md).

## License

Licensed under the [MIT License](LICENSE). Copyright 2026 [naipret](https://github.com/naipret).
