# Known issues (0.1.0)
- The `fabric/` code has never been compiled or run (written where Fabric/Mojang downloads were blocked). Dependency versions in gradle.properties are also unverified.
- FPS is the only widget. No in-game settings screen yet; edit `config/vibeclient/features.json` and restart.
- HUD on/off via Right Shift is not saved between sessions.
- The installer script compiles, but the installer has not been run on Windows, and the GitHub workflow has not been run yet.
- The .exe is unsigned, so Windows SmartScreen will warn on first run.
- Players need Minecraft Java Edition and the official launcher, opened at least once.
