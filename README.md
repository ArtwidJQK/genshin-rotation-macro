# Genshin Rotation Macro

Android application prototype for authoring and managing user-configured screen-touch sequences.

## Current status

**P0 bootstrap** — project skeleton and cloud build pipeline.

Not implemented yet:
- Floating overlay
- Accessibility gesture dispatch
- Rotation editor
- Coordinate calibration

## Project constraints

- No game-process memory access.
- No code injection into the game.
- No screen-content or UI-tree inspection.
- All rotation data is user-authored and stored locally.
- Gesture automation is a separate, permission-gated milestone and must be tested in a controlled test app first.

## Build

The GitHub Actions workflow builds a debug APK on pushes to `main` and on manual dispatch.

## Risk notice

Using automation with third-party games may violate their terms or trigger account enforcement. This project does not claim compatibility or account safety.

## Agent handoff

If continuing this project with another AI agent, start with [for-agent/README.md](for-agent/README.md). It defines the required reading order, project rules, full milestone plan and current verified status.

## Development

See:
- [Technical specification](docs/TECHNICAL_SPEC.md)
- [Roadmap](docs/ROADMAP.md)
- [Test plan](docs/TEST_PLAN.md)
