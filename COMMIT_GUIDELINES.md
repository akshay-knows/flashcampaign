# Commit Message Guidelines

FlashCampaign uses **Conventional Commits**. The goal is simple: make each commit message explain what kind of change was made.

## Format

```text
<type>(optional-scope): short description
```

The scope is optional. Use it when it helps identify the part of the project, such as `catalog`, `redemption`, `gateway`, `docker` or `docs`.

## Commit types

| Type | Use it when... | Example |
|---|---|---|
| `feat` | You add a new capability | `feat(catalog): add campaign clone endpoint` |
| `fix` | You correct a bug | `fix(redemption): prevent duplicate reservation` |
| `refactor` | You restructure code without changing behavior | `refactor(catalog): extract offer validation` |
| `docs` | You update README or other documentation | `docs: add local setup instructions` |
| `test` | You add or change tests | `test(redemption): cover expired reservations` |
| `perf` | You improve performance | `perf(catalog): reduce campaign lookup queries` |
| `build` | You change Maven, Docker or dependency build setup | `build(docker): optimize catalog image layers` |
| `ci` | You change CI/CD workflows | `ci: add Maven test workflow` |
| `chore` | You do maintenance that does not fit another type | `chore: update development tooling` |
| `style` | You make formatting-only changes | `style(catalog): format service classes` |
| `revert` | You revert an earlier commit | `revert: undo campaign validation change` |

### The three most useful distinctions

- **feat** = new functionality.
- **fix** = existing functionality was broken and is now corrected.
- **refactor** = internal code changed, but the externally visible behavior stayed the same.

## Simple rules

1. Start with the correct type, then add a scope only when useful.
2. Describe the change briefly using an action word: `add`, `fix`, `extract`, `update`.
3. Keep one logical change in each commit. Avoid combining unrelated work.
4. Do not use `feat` for code cleanup or `refactor` when behavior actually changes.
5. You do not need to commit every small edit. Commit when one logical task or milestone is complete.

For a breaking API or behavior change, add `!` after the type/scope, for example:

```text
feat(api)!: change reservation response contract
```

Explain the impact in the commit body when needed.

## How to use it

After finishing a logical change, run these commands from the repository root:

```bash
git status
git add <file-or-folder>
git commit -m "feat(redemption): add reservation expiry handling"
git push origin <your-branch>
```

Replace the example message with the type that matches your work. Replace `<file-or-folder>` with the files you want to include, and `<your-branch>` with the branch you are pushing.

For example, if you changed only documentation:

```bash
git add README.md CHANGELOG.md COMMIT_GUIDELINES.md
git commit -m "docs: document project conventions"
git push origin main
```

No additional Git tool, plugin or commit-message automation is required. Just follow the format when writing the message.
