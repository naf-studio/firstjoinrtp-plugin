# Contributing to FirstJoinRTP

This document describes engineering standards, contribution workflow, and architectural conventions for `firstjoinrtp-plugin`.

## 1. Branching Strategy and Workflow

This project uses trunk-based development:

- `main`: Stable production branch. All changes targeting `main` must arrive through a pull request and pass continuous integration checks.
- Feature branches start from `main` with a descriptive prefix:
  - `feat/<short-description>`: New functionality, providers, listeners, or configuration options.
  - `fix/<short-description>`: Bug fixes, teleportation edge cases, or error handling improvements.
  - `refactor/<short-description>`: Internal code restructuring without behavioral changes.
  - `chore/<short-description>`: Build tooling, dependency maintenance, or CI updates.
  - `docs/<short-description>`: Documentation updates.

## 2. Commit Standards

### 2.1. Conventional Commits

All commit messages must follow the Conventional Commits specification:

```text
<type>(<scope>): <short description in lowercase>
```

- Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`.
- Optional scope: Component or module name such as `config`, `storage`, `rtp`, `command`, `scheduler`, or `build`.
- Subject: Concise imperative phrase in lowercase with no trailing period, maximum 72 characters.

### 2.2. Atomic Commits

- Keep each commit focused on one logical change.
- Separate formatting updates, dependency upgrades, and runtime behavior changes into distinct commits.
- Keep the project compilable at every commit.

## 3. Prose and Documentation Standards

All documentation, comments, configuration text, commit messages, and pull request descriptions must comply with [docs/WRITING_STYLE.md](docs/WRITING_STYLE.md).

### Pre-Merge Style Checklist

1. All prose, comments, and identifiers use standard US English.
2. Zero decorative emojis appear in code, docs, configs, or commits.
3. Zero mid-sentence bold text or bold-term-colon bullet formulas appear in Markdown.
4. Headings and prose spell out `and` without using the ampersand symbol.
5. Prose avoids slash-joined compound words.
6. Backticks wrap only exact technical identifiers.
7. Text omits marketing adjectives and ceremonial summaries.

## 4. Code Quality and Verification

- Build tool: Apache Maven via `./mvnw` on Unix or `.\mvnw.cmd` on Windows.
- Target bytecode: Java 17 (`--release 17`), supporting Java 17 through Java 25 runtimes.
- Local git hooks: Running any Maven lifecycle command (for example `./mvnw initialize`) installs JVM-native POSIX hooks from `config/git-hooks/` via `git-build-hook-maven-plugin`. No Python, Rust, or Node.js tools are required.
  - `pre-commit`: Blocks direct commits to `main` and runs `./mvnw -B spotless:check checkstyle:check`.
  - `commit-msg`: Validates Conventional Commits syntax and subject length.
- Local verification command:

```bash
./mvnw -B clean verify spotless:check checkstyle:check spotbugs:check
```

On Windows:

```powershell
.\mvnw.cmd -B clean verify spotless:check checkstyle:check spotbugs:check
```

To apply formatting automatically:

```bash
./mvnw spotless:apply
```

## 5. Minecraft Architecture Principles

- Maintain Spigot API compatibility across Spigot, Paper, Purpur, Gale, LeafMC, and Folia for Minecraft `1.20.4` through `26.x`.
- Route all scheduled work through the Folia-compatible `TaskScheduler` abstraction instead of calling `BukkitRunnable` directly.
- Verify `player.isOnline()` before interacting with players inside asynchronous or delayed callbacks.
- Clean up session state, scheduled tasks, storage connections, and metrics in `onDisable()`.

## 6. Pull Request Process

1. Rebase your working branch on the latest `main`.
2. Run `./mvnw -B clean verify spotless:check checkstyle:check spotbugs:check`.
3. Open a pull request against `main` and complete every item in the pull request template.
4. Reference related issues using `Closes #<number>`.
