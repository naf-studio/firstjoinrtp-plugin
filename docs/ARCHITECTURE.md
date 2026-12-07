# Architecture

FirstJoinRTP `v2.0.0` separates configuration, scheduling, persistence, teleport execution, post-teleport actions, commands, and telemetry into independent packages under `com.naipret.firstjoinrtp`.

## Package Layout

- `com.naipret.firstjoinrtp`: Plugin bootstrap (`FirstJoinRTP`) and Bukkit event entry point (`RTPListener`).
- `com.naipret.firstjoinrtp.config`: Immutable typed configuration records (`PluginConfig`, `RtpMode`, `StorageType`) and `ConfigManager` for loading, validation, reload, and `v1.x` backup migration.
- `com.naipret.firstjoinrtp.scheduler`: Platform-independent scheduling contract (`TaskScheduler`, `ScheduledTaskHandle`) and FoliaLib adapter (`FoliaTaskScheduler`).
- `com.naipret.firstjoinrtp.storage`: Pluggable persistence contract (`PlayerStateStorage`), `PdcStorage`, `SqliteStorage`, `StorageFactory`, and `LegacyPdcHelper`.
- `com.naipret.firstjoinrtp.rtp`: Deterministic state machine (`RtpState`, `PlayerRtpSession`, `RtpStateMachine`), providers (`RtpProvider`, `NativeRtpProvider`, `CommandRtpProvider`), coordinate validation (`SafeLocationFinder`), protection controls (`ProtectionManager`), and lifecycle orchestration (`RtpCoordinator`).
- `com.naipret.firstjoinrtp.action`: Post-teleport pipeline (`PostRtpActionPipeline`), command prefix parser (`CommandSpec`), and placeholder interpolation (`PlaceholderResolver`).
- `com.naipret.firstjoinrtp.command`: Administrative command handler and tab completer (`FirstJoinRtpCommand`).
- `com.naipret.firstjoinrtp.metrics`: Optional bStats telemetry setup and shutdown (`MetricsManager`).

## RTP State Machine

Each active player session transitions strictly through four states managed by `RtpStateMachine`:

```text
PENDING -> AWAITING_TELEPORT -> GRACE_PERIOD -> COMPLETED
```

- `PENDING`: Player entered a configured target world and temporary protections are active while waiting for `rtp.initial-delay-ticks`.
- `AWAITING_TELEPORT`: Either `NativeRtpProvider` is probing candidate columns and invoking `teleportAsync`, or `CommandRtpProvider` has dispatched the external command and `RtpCoordinator` is waiting for a matching `PlayerTeleportEvent`.
- `GRACE_PERIOD`: Teleport landed, completion state is persisted, and `PostRtpActionPipeline` has executed. Secondary teleports during this state cannot re-trigger completion or post-RTP actions because the `AWAITING_TELEPORT -> GRACE_PERIOD` transition succeeds at most once.
- `COMPLETED`: Temporary protections are removed and the session is evicted.

Timeouts, failed searches, player disconnects, and plugin shutdown cancel all tracked `ScheduledTaskHandle` instances and restore visibility and potion effects.

## Folia and Multi-Platform Scheduling

Production code never instantiates `BukkitRunnable` directly. All delayed tasks, region probes, entity mutations, and asynchronous teleports route through `TaskScheduler`, backed by shaded `FoliaLib` (`com.naipret.firstjoinrtp.libs.folialib`):

- Console commands and global timeouts execute on the global region thread.
- Column safety checks in `NativeRtpProvider` execute via `runAtLocation` on the region thread owning the candidate chunk.
- Player visibility, potion effects, native respawn assignment, player commands, and feedback execute via `runAtEntity` on the owning entity thread.
- Native teleports use `teleportAsync`.

## Storage and v1.7 Compatibility

Both `PdcStorage` and `SqliteStorage` implement `PlayerStateStorage` and normalize world names to lowercase:

- `PdcStorage` stores completed world names in `firstjoinrtp:rtp_completed_worlds` on each player's `PersistentDataContainer`.
- `SqliteStorage` persists `(player_uuid, world_name, completed_at)` rows in `plugins/FirstJoinRTP/data.db` using the server-bundled `org.sqlite.JDBC` driver, enabling offline player status and reset operations without an external SQL server.
- Both backends read the legacy `v1.7` `firstjoinrtp:rtp_completed` byte key automatically so previously teleported players are not re-teleported after upgrading.
