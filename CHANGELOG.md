# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Established engineering writing standards in `docs/WRITING_STYLE.md`, security reporting instructions in `SECURITY.md`, and changelog tracking in `CHANGELOG.md`.
- Added local developer tooling configurations (`.pre-commit-config.yaml`, `committed.toml`, `typos.toml`) and `.github/dependabot.yml`.
- Configured Spotless, Checkstyle, and SpotBugs checks in `pom.xml`.

## [1.7] - 2026-03-20

### Added

- Added `/firstjoinrtp reload` command with tab completion and `firstjoinrtp.admin` permission.

### Fixed

- Hardened teleportation event checks with null guards and visibility cleanup on player disconnect.

### Changed

- Expanded documented compatibility to Minecraft `1.20.4` through `1.20.6`, `1.21.x`, and `26.x`.
