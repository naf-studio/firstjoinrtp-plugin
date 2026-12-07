# Architecture

FirstJoinRTP separates configuration, scheduling, persistence, teleport execution, post-teleport actions, commands, and telemetry into independent packages under `com.naipret.firstjoinrtp`.

## Package Layout

- `com.naipret.firstjoinrtp`: Plugin bootstrap (`FirstJoinRTP`) and Bukkit event entry point (`RTPListener`).
- `com.naipret.firstjoinrtp.config`: Immutable typed configuration records (`PluginConfig`) and `ConfigManager` for loading, validation, reload, and incompatible schema backup.
- `com.naipret.firstjoinrtp.scheduler`: Platform-independent scheduling contract (`TaskScheduler`, `ScheduledTaskHandle`) and FoliaLib adapter (`FoliaTaskScheduler`).
- `com.naipret.firstjoinrtp.storage`: Persistence contract (`PlayerStateStorage`) and local SQLite implementation (`SqliteStorage`).
- `com.naipret.firstjoinrtp.rtp`: Deterministic state machine (`RtpState`, `PlayerRtpSession`, `RtpStateMachine`), command provider (`RtpProvider`, `CommandRtpProvider`), protection controls (`ProtectionManager`), and lifecycle orchestration (`RtpCoordinator`).
- `com.naipret.firstjoinrtp.action`: Post-teleport pipeline (`PostRtpActionPipeline`), command prefix parser (`CommandSpec`), and placeholder interpolation (`PlaceholderResolver`).
- `com.naipret.firstjoinrtp.command`: Administrative command handler and tab completer (`FirstJoinRtpCommand`).
- `com.naipret.firstjoinrtp.metrics`: Standard bStats telemetry setup, build property parsing, and shutdown (`MetricsManager`).

## RTP State Machine

Each active player session transitions strictly through four states managed by `RtpStateMachine`:

```text
PENDING -> AWAITING_TELEPORT -> GRACE_PERIOD -> COMPLETED
```

- `PENDING`: Player entered a configured target world and temporary protections are active while waiting for `advanced.initial-delay-ticks`.
- `AWAITING_TELEPORT`: `CommandRtpProvider` has dispatched the configured external command and `RtpCoordinator` is waiting for a matching `PlayerTeleportEvent` that satisfies destination world, `advanced.allowed-teleport-causes`, and `advanced.min-teleport-distance-blocks`.
- `GRACE_PERIOD`: Teleport landed, completion state is persisted in SQLite, and `PostRtpActionPipeline` has executed. Secondary teleports during this state cannot re-trigger completion or post-RTP actions because the `AWAITING_TELEPORT -> GRACE_PERIOD` transition succeeds at most once.
- `COMPLETED`: Temporary protections are removed and the session is evicted.

Timeouts, failed dispatches, player disconnects, and plugin shutdown cancel all tracked `ScheduledTaskHandle` instances and restore visibility and potion effects.

## Folia and Multi-Platform Scheduling

Production code never instantiates `BukkitRunnable` directly. All delayed tasks, console dispatches, and entity mutations route through `TaskScheduler`, backed by shaded `FoliaLib` (`com.naipret.firstjoinrtp.libs.folialib`):

- Console commands and global timeouts execute on the global region thread via `runGlobal` and `runGlobalLater`.
- Player visibility, potion effects, player commands, grace expiration, and feedback execute on the owning entity thread via `runAtEntity` and `runAtEntityLater`.

## SQLite Storage

`SqliteStorage` implements `PlayerStateStorage`, normalizes world names to lowercase, and persists `(player_uuid, world_name, completed_at)` rows in `plugins/FirstJoinRTP/data.db` (configurable via `advanced.database-file`) using the server-bundled `org.sqlite.JDBC` driver. Because storage is keyed by player UUID, `/firstjoinrtp status` and `/firstjoinrtp reset` operate consistently for both online and offline players without an external database server.
