# Void Anti Cheat

A lightweight, server-side anti-cheat plugin for Paper-compatible Minecraft servers, including DivineMC builds that support the matching Paper API.

## Build

- Java 25
- Maven
- Paper API 1.21.11

Run:

```bash
mvn -B clean package
```

The plugin JAR is created at `target/VoidAntiCheat-0.1.0.jar`.

## Install

1. Download the JAR from the GitHub Releases page.
2. Put it in the server's `plugins/` folder.
3. Restart the server.
4. Edit `plugins/VoidAntiCheat/config.yml` and restart or run `/vac reload`.

## Commands

- `/vac` or `/vac help` — help
- `/vac checks` — list implemented checks
- `/vac info <player>` — show in-memory violation counts
- `/vac alerts` — toggle staff alerts
- `/vac verbose` — toggle console detail
- `/vac reload` — reload configuration

Permission: `vac.admin`. Alert recipients need `vac.alerts` or `vac.admin`. Bypass: `vac.bypass`.

## Current checks

- Speed and unusual vertical movement heuristics
- Reach distance heuristic
- High-rate swing/animation heuristic
- Optional basic scaffold placement heuristic (disabled by default)

## Important limitations

This is an initial foundation, **not a complete or guaranteed cheat detector**. Server-side checks cannot reliably identify every client modification. Movement, combat, ping, knockback, vehicles, effects, server lag, and game mechanics can produce unusual events. The included heuristics can produce false positives and should be tested on your exact server version before enforcement. Automatic punishment is deliberately off by default. More checks (including robust packet-level checks) require additional implementation and testing.

Do not use a single flag as proof of cheating. Review evidence and tune thresholds for your server.
