# Engineering Writing Style Guide

This guide defines prose and formatting rules for all documentation, comments, configuration files, commit messages, and pull requests in this repository.

## Language and Tone

- Write all repository content in standard US English.
- Use direct, active, and neutral sentences.
- State facts and behavior concretely without marketing adjectives such as seamless, powerful, robust, effortless, or cutting-edge.
- Omit ceremonial introductions and summary paragraphs that repeat earlier content.

## Formatting Rules

- Do not use decorative emojis anywhere in code, documentation, comments, or commit messages.
- Do not use bold text in the middle of a sentence.
- Do not use bold-term-colon bullet formulas. Write plain list items such as `- Target world: world name to monitor.` or write complete sentences.
- Spell out `and` in headings and prose instead of using the ampersand symbol.
- Avoid slash-joined compound words in prose. Write `Spigot and Paper` instead of `Spigot/Paper`, and write `disable or disconnect` instead of `disable/disconnect`.
- Use backticks only for exact identifiers such as file paths, command invocations, configuration keys, permission nodes, class names, method names, and literal values.

## Documentation Structure

- Keep headings descriptive and parallel in grammar.
- Present configuration keys and CLI commands in fenced code blocks with an explicit language identifier such as `yaml`, `bash`, `powershell`, or `text`.
- Keep inline configuration comments self-contained so an administrator can configure every option without opening external pages.

## Pre-Merge Style Checklist

Before opening or merging a pull request, verify that all changed files satisfy these checks:

1. All prose, comments, and identifiers use standard US English.
2. Zero decorative emojis appear in diffs.
3. Zero mid-sentence bold phrases or bold-term-colon bullets appear in Markdown files.
4. Headings and prose spell out `and` without using the ampersand symbol.
5. Prose avoids slash-joined compound words.
6. Backticks wrap only exact technical identifiers.
7. Descriptions omit marketing adjectives and ceremonial summaries.
