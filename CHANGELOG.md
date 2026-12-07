# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [2.0.0] - Unreleased

### Added

- Added Folia support (`folia-supported: true`) via shaded `FoliaLib` and `TaskScheduler` abstraction.
- Added built-in asynchronous `NATIVE` RTP provider with `WorldBorder` clamping, unsafe block and biome filters, and retry limits.
- Added deterministic RTP state machine (`PENDING`, `AWAITING_TELEPORT`, `GRACE_PERIOD`, `COMPLETED`).
- Added pluggable `PDC` and local `SQLITE` (`plugins/FirstJoinRTP/data.db`) player state storage with multi-world tracking and offline player lookup support.
- Added `skip-existing-players` option respecting `Player#hasPlayedBefore()`.
- Added structured `config.yml` `v2.0.0` schema with unit-suffixed keys, configurable `messages`, verified presets for CMI, BetterRTP, HuskHomes, EssentialsX, and vanilla `spreadplayers`, and automatic `v1.x` backup to `config.yml.v1.bak`.
- Added post-RTP action pipeline supporting native spawnpoint assignment, ordered `[CONSOLE]` and `[PLAYER]` commands with placeholders, and chat, title, subtitle, actionbar, and sound feedback.
- Added `/firstjoinrtp` subcommands (`reload`, `status`, `reset`, `trigger`, `version`) with granular `firstjoinrtp.admin.*` and `firstjoinrtp.bypass` permissions.
- Added bStats telemetry integration (Plugin ID `35923`) with custom charts for active RTP mode and storage backend.
- Added JUnit 5 and Mockito unit test suite with JaCoCo coverage reporting and headless Paper and Folia smoke test scripts.
- Added Modrinth release upload and `README.md` synchronization in `.github/workflows/release.yml`.
- Added `docs/WRITING_STYLE.md`, `docs/ARCHITECTURE.md`, `docs/CONFIGURATION.md`, `SECURITY.md`, `.pre-commit-config.yaml`, `committed.toml`, `typos.toml`, and `.github/dependabot.yml`.

### Changed

- Replaced all direct `BukkitRunnable` calls with `TaskScheduler`.
- Upgraded Maven Wrapper to `3.3.4` with Apache Maven `3.10.2` and updated Maven plugins and test dependencies to latest stable releases.

### Removed

- Removed the legacy `/fjrtp` command alias in favor of `/firstjoinrtp`.

## [1.7] - 2026-03-20

### Added

- Added `/firstjoinrtp reload` command with tab completion and `firstjoinrtp.admin` permission.

### Fixed

- Hardened teleportation event checks with null guards and visibility cleanup on player disconnect.

### Changed

- Expanded documented compatibility to Minecraft `1.20.4` through `1.20.6`, `1.21.x`, and `26.x`.
