# VIBECLIENT Infinity Update: roadmap and progress

Rules for every phase: build on a branch, test on all 19 supported versions plus a real Windows install, publish only if everything is green. Nothing is marked done until it has been tested. Everything cosmetic stays free.

Backup from before this update: branch `backup-before-infinity` (2.8.0).

## Starting point (inspected Dec 16, 2026)
Already in 2.8, so these get upgraded and not rebuilt: glass mod menu, HUD Studio (drag/resize), 30+ HUD widgets, Crosshair Studio (5 shapes), mod search + categories, per-module keybinds with conflict check, 5 fixed profiles, 20 animated skies, 20 kill effects, 40 particle cosmetics, launcher with Modrinth mod manager, 19 versions (1.20 to 1.21.11).

Not in the project: Spotify. There is no existing code to preserve.

## Phases
| Phase | Release | Scope | How it gets tested | Status |
|---|---|---|---|---|
| 1 | 2.9 | Launcher: animated startup, live status lights, update checker, new version picker | Rust unit tests, UI run in a browser, Windows install test | Done (2.9.0) |
| 2 | 3.0 | In-game animations (menu open/close, tabs, toggles), keybind manager screen, create/rename/delete profiles | In-game self-test on all versions | Done (3.0.0) |
| 3 | 3.1 | HUD editor: snapping, anchors, undo. Crosshair editor: color, gap, thickness, outline, live preview | Self-test + screenshots | Not started |
| 4 | 3.2-3.5 | 40+ new client-side mods, in batches of about 10 per release | Each mod gets its own self-test check | Not started |
| 5 | 3.6 | Free wardrobe: animated 3D player preview, 40+ modeled cosmetics, colors, outfits, achievement unlocks, seasonal sets | Render check per version; this is the riskiest phase because rendering APIs change a lot across 1.20-1.21.11 | Not started |
| 6 | 3.7 | More animated skies, kill effects, particle effects, with previews | Self-test cycles through every one | Not started |
| 7 | 3.8 | Performance and stability: frame-time measurements before/after, config corruption recovery, soak test | Measured, numbers recorded here | Not started |
| 8 | later | Skins library + screenshot studio, Spotify controls, more loaders (Quilt, NeoForge, Forge), older Minecraft versions | Compatibility verified per version, not assumed | Not started |

## Known limits
- Cosmetics are client-side: you see them, other players don't (that would need a server).
- Sky color changes aren't available on 1.21.11.
- Automated in-game tests run in singleplayer.
- The .exe is unsigned.

## Log
- Dec 16: repo public again, CI unblocked, 2.8 published. Backup made, roadmap written, Phase 1 started.
- Dec 16: Phase 1 passed UI tests, all 19 versions and the Windows install test (run 49958196103). Next: Phase 2.
- Dec 17: Phase 2 passed on all 19 versions and the Windows install test (run 50027391434, after rerunning two Maven-rate-limited jobs). Also fixed: active profile was not remembered across restarts. Next: Phase 3.
