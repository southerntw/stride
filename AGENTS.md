# AGENTS.md

## Architecture

- `workout/` is the pure domain core: plain Kotlin with zero `android.*` imports, unit-tested in `app/src/test`. New workout behaviour lands here first.
- `service/`, `data/` and `ui/` are adapters: they translate between Android (Service, TextToSpeech, AudioTrack, SharedPreferences, Compose) and the core, and keep their own logic thin.
- Design **deep modules**: a small interface with the behaviour behind it, tested through that interface. Before designing or restructuring a module, load the `codebase-design` skill and use its vocabulary.
- After a feature lands, or when a module starts fighting a change, run `/improve-codebase-architecture`.

## Commits

Conventional Commits: `type(scope): imperative subject`, one logical change per commit.

## Agent skills

### Issue tracker

Issues are tracked in GitHub Issues for `southerntw/stride`, via the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
