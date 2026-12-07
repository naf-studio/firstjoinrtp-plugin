## Summary
<!-- Provide a clear and concise overview of the changes in this pull request -->

## Type of Change

- [ ] `feat`: New feature or configuration option
- [ ] `fix`: Bug fix, teleportation edge case, or error handling improvement
- [ ] `refactor`: Internal code restructuring without behavioral modifications
- [ ] `chore`: Build system, Maven wrapper, or dependency maintenance
- [ ] `docs`: Documentation updates
- [ ] `test`: Unit test or smoke test additions

## Verification Checklist

- [ ] Executed and passed `./mvnw spotless:check checkstyle:check spotbugs:check verify`.
- [ ] Verified compatibility with Spigot, Paper, Purpur, Gale, LeafMC, and Folia targets (`1.20.4` through `26.x`).
- [ ] Player session state, listeners, storage connections, and scheduled tasks clean up cleanly on disable or disconnect.
- [ ] Added or updated unit tests for behavioral changes.

## Writing Style Checklist

Verify compliance with `docs/WRITING_STYLE.md`:

- [ ] All prose, comments, configs, and commit messages use standard US English.
- [ ] Zero decorative emojis appear in the diff.
- [ ] Zero mid-sentence bold text or bold-term-colon bullet formulas appear in Markdown.
- [ ] Headings and prose spell out `and` without using the ampersand symbol.
- [ ] Prose avoids slash-joined compound words.
- [ ] Backticks wrap only exact technical identifiers.
- [ ] Descriptions omit marketing adjectives and ceremonial summaries.

## Linked Issues
<!-- Example: Closes #12 -->
