# Agent Handoff — Start Here

This folder is the operational handoff for any AI agent continuing this repository.

## Required reading order

1. Root [README](../README.md) — product purpose and top-level constraints.
2. [RULES.md](RULES.md) — mandatory working rules and decision boundaries.
3. [MASTER_PLAN.md](MASTER_PLAN.md) — end-to-end scope, phases, goals, deliverables and exit criteria.
4. [CURRENT_STATUS.md](CURRENT_STATUS.md) — authoritative current progress and next action.
5. [CHANGELOG.md](CHANGELOG.md) — concise history of project changes.

Then inspect the actual source tree, recent commits, open issues and GitHub Actions. Documentation is a handoff, not proof that code works.

## First response expected from a new agent

After reading, report:
- What the app is intended to do.
- What it must never do.
- Current phase and verified completion state.
- The single next authorized task.
- Any blocker or uncertainty.

Do not start implementing a later phase just because it appears in the plan.

## Source of truth

- Actual code and build/test output prove implementation status.
- `for-agent/CURRENT_STATUS.md` records the latest handoff state.
- `docs/TECHNICAL_SPEC.md` defines current technical intent.
- `docs/ROADMAP.md` is the concise milestone checklist.
- If these disagree, identify the conflict and ask for clarification before making a consequential design change.

**Update discipline:** Every code, configuration, test, documentation, or build-workflow change must be followed in the same work session by updates to CURRENT_STATUS.md and CHANGELOG.md. Update MASTER_PLAN.md or other specs when scope/design/acceptance criteria change.
