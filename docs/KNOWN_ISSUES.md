# Known issues (0.2.0)
- The mod compiles in CI but the mod menu has not been tested in game by CI.
- The launcher app's Play button opens the official Minecraft Launcher; launching the game directly needs Microsoft auth (Phase 8). CI checks that the app starts, not that Play finds a real Minecraft Launcher.
- HUD positions can only be changed in config/vibeclient/features.json until HUD Studio exists.
- The .exe is unsigned, so Windows SmartScreen warns on first run.
- Players need Minecraft Java Edition and the official launcher, opened at least once.
