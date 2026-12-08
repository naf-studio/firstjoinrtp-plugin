# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [2.0.0] - 2026-12-07

### Breaking Changes

- Legacy `v1.x` player completion data stored in `PersistentDataContainer` is not migrated to SQLite. Existing servers upgrading from `v1.x` can enable `advanced.skip-existing-players: true` so returning players who have played before skip first-join RTP.
- Replaced the `v1.x` `config.yml` layout with the `2.0.0` schema. On startup, incompatible `config.yml` files are backed up to `config.yml.bak` before writing a fresh configuration.
- Removed the legacy `/fjrtp` command alias in favor of `/firstjoinrtp`.

### Added

- Added Folia support (`folia-supported: true`) via shaded `FoliaLib` and `TaskScheduler` abstraction.
- Added deterministic RTP state machine (`PENDING`, `AWAITING_TELEPORT`, `GRACE_PERIOD`, `COMPLETED`) with command-delegated RTP execution and teleport event validation.
- Added local SQLite player state storage (`plugins/FirstJoinRTP/data.db`) with per-world tracking and offline player lookup and reset support.
- Added `advanced.skip-existing-players` option respecting `Player#hasPlayedBefore()`.
- Added priority-ordered `config.yml` schema (`worlds`, `rtp`, `respawn`, `protection`, `feedback`, `advanced`, `messages`) with unit-suffixed keys, configurable `messages`, example command setups for vanilla `spreadplayers`, CMI, BetterRTP, HuskHomes, and EssentialsX, and automatic backup of incompatible schemas to `config.yml.bak`.
- Added post-RTP action pipeline supporting ordered `[CONSOLE]` and `[PLAYER]` respawn commands with placeholders (defaulting to vanilla `/spawnpoint`) and optional chat, title, subtitle, actionbar, and sound feedback.
- Added `/firstjoinrtp` subcommands (`reload`, `status`, `reset`, `trigger`, `version`) with granular `firstjoinrtp.admin.*` and `firstjoinrtp.bypass` permissions.
- Added standard bStats telemetry injected at release build time via `-Dbstats.plugin.id` (disabled by default for local development builds).
- Added JUnit 5 and Mockito unit test suite with JaCoCo coverage reporting and headless Paper and Folia smoke test scripts.
- Added Modrinth release upload and `MODRINTH.md` synchronization in `.github/workflows/release.yml`.
- Added JVM-native git hooks under `config/git-hooks/` installed automatically by `git-build-hook-maven-plugin`.
- Added `docs/WRITING_STYLE.md`, `docs/ARCHITECTURE.md`, `docs/CONFIGURATION.md`, `SECURITY.md`, and `.github/dependabot.yml`.

### Changed

- Replaced all direct `BukkitRunnable` calls with `TaskScheduler`.
- Upgraded Maven Wrapper to `3.3.4` with Apache Maven `3.10.2` and updated Maven plugins and test dependencies to latest stable releases.

## [1.7] - 2026-03-20

### Added

- Added `/firstjoinrtp reload` command with tab completion and `firstjoinrtp.admin` permission.

### Fixed

- Hardened teleportation event checks with null guards and visibility cleanup on player disconnect.

### Changed

- Expanded documented compatibility to Minecraft `1.20.4` through `1.20.6`, `1.21.x`, and `26.x`.
