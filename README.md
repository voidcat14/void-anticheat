# Void Anti Cheat (VAC)

**Status: integrated into [VoidcatCore](https://github.com/voidcat14/voidcatcore).**

The VAC detection logic from this repository has been ported into VoidcatCore as its built-in `AntiCheatService`. The standalone source is kept here as the original project/reference; Voidcat SMP should use the integrated VoidcatCore implementation.

## For Voidcat SMP

- Install **VoidcatCore only** for the integrated VAC checks.
- Do **not** install this standalone VoidAntiCheat JAR alongside VoidcatCore. Both register the `/vac` command and duplicate event checks.
- Configure the integrated checks in `plugins/VoidcatCore/config.yml` under `anticheat:`.
- Use `/vac help`, `/vac checks`, `/vac info <player>`, `/vac alerts`, `/vac verbose`, and `/vac reload`.
- Staff alerts require `vac.alerts` or `vac.admin`; `vac.bypass` excludes a player from checks.

## Integrated checks

- Speed and unusual vertical movement heuristics
- Reach-distance heuristic
- High-rate swing/animation heuristic
- Optional basic scaffold-placement heuristic (disabled by default)

The integrated checks are **advisory only**: they report suspicious activity and do not automatically punish players.

## Important limitations

This is an initial anti-cheat foundation, not a complete or guaranteed cheat detector. Movement, combat, ping, knockback, vehicles, effects, server lag, and normal game mechanics can produce unusual events. False positives are possible. Test and tune thresholds on the exact server version before relying on alerts.

Do not treat one flag as proof of cheating. Review evidence and tune thresholds for your server.

## Original standalone build

The original standalone plugin source and build workflow remain in this repository for reference. They are not the recommended Voidcat SMP deployment. The active integrated implementation and its build/release are maintained in [voidcatcore](https://github.com/voidcat14/voidcatcore).
