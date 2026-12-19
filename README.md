# VexomExtras

VexomSMP all-in-one jar: DeathPoint and a basic anti-cheat guard.

## Requirements
- Paper/Spigot 1.20+, Java 17+

## Build
```bash
mvn clean package
```
Jar: `target/vexomextras.jar` -> drop in `plugins/` and restart.
GitHub Actions builds it on every push to `main` (Actions tab -> run -> Artifacts).

## DeathPoint
Stand where players should respawn and run **`/deathpoint`**. Anyone who dies in that world respawns there
(with a portal-spiral effect and title). `/deathpoint clear` removes it.

## Guard (basic anti-cheat)
Alert-only checks for long-range hits, long-range block breaking, autoclicking and impossible head angles.
Staff with `vexomextras.alerts` see flags. Nothing punishes automatically unless you add `punish-commands`.
This is a supplement, **not** a replacement for a real anti-cheat like GrimAC.

## Commands
| Command | Permission | Does |
|---|---|---|
| `/deathpoint [clear]` | `vexomextras.admin` | Set where players respawn after dying in this world |
| `/vex sus [player]` | `vexomextras.guard` | List flagged players (click a name to teleport + spectate), or one player's details |
| `/vex tp <player>` / `/vex back` | `vexomextras.guard` | Teleport to a player in spectator / return to where you were |
| `/guard <alerts\|vl\|reset>` | `vexomextras.guard` | Alerts toggle / violations / reset |
| `/vexomextras reload` (`/vextras`) | `vexomextras.admin` | Reload config |

Other permissions: `vexomextras.alerts` (see guard alerts), `vexomextras.guard.bypass` (ignored by the guard).
All default to op.
