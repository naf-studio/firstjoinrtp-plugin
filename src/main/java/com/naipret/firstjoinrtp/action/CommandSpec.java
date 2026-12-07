package com.naipret.firstjoinrtp.action;

import java.util.Locale;

/**
 * Parsed representation of a configured command entry with its target executor.
 *
 * @param executor Target command executor ({@link Executor#CONSOLE} or {@link Executor#PLAYER}).
 * @param command Command string without prefix or leading slash.
 */
public record CommandSpec(Executor executor, String command) {

    /**
     * Supported command execution contexts.
     */
    public enum Executor {
        CONSOLE,
        PLAYER
    }

    /**
     * Parses a raw command entry supporting optional {@code [CONSOLE]} and {@code [PLAYER]} prefixes.
     * Defaults to {@link Executor#CONSOLE} when no prefix is present.
     *
     * @param raw Raw configured command string.
     * @return Parsed {@link CommandSpec}, or null if the input is null or blank.
     */
    public static CommandSpec parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        String upper = trimmed.toUpperCase(Locale.ROOT);
        Executor executor = Executor.CONSOLE;
        String body = trimmed;

        if (upper.startsWith("[CONSOLE]")) {
            executor = Executor.CONSOLE;
            body = trimmed.substring("[CONSOLE]".length()).trim();
        } else if (upper.startsWith("[PLAYER]")) {
            executor = Executor.PLAYER;
            body = trimmed.substring("[PLAYER]".length()).trim();
        }

        if (body.startsWith("/")) {
            body = body.substring(1).trim();
        }
        if (body.isEmpty()) {
            return null;
        }
        return new CommandSpec(executor, body);
    }
}
