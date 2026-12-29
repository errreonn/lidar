# LiDAR

LiDAR by errreonn for Minecraft Forge 26.4 / Java 25.

## Use

- Keep LiDAR in either hand. It does nothing from the inventory or armor slots.
- Shift + right-click LiDAR to open the restored wide setup screen. Install one battery and upgrade cards in their matching slots.
- Hold **R** to scan while the server has enabled scanning for you and the scanner has battery charge. The top-right status shows `OFF`, `NO BATTERY`, `STBY`, or `SCAN`; the HUD also shows compact point returns. Returns remain while LiDAR is held, can be cleared with **C** or the setup-screen button, and disappear when LiDAR leaves both hands or scanning is disabled.
- The battery lasts about **8 hours** while enabled and held idle, or about **2 hours** of continuous scanning. Its capacity is 28,800 charge units; active scanning drains four units each second and idle operation drains one.
- Battery and upgrade-card recipes are intentionally not included while the crafting system is being redesigned.
- Upgrade cards change scanner behavior: memory sets return capacity, perception extends range, speed increases refresh rate, and size widens the scan grid. Higher tiers must be installed in order.
- The separate `lidar-resourcepack-26.4.zip` supplies item models and textures. It uses compact 32×32 pixel art based on the previous pack's charcoal, worn-metal, and red-signal style.
- The scanner's 3D model and held-item transforms are restored from the original LiDAR JAR and use the new resource-pack texture.
- A normal dedicated server must configure `LIDAR_SERVER_KEY` on the server process. Players do not enter or transmit this key. The regular mod stays inactive in singleplayer/local worlds even if the variable is present.
- The separate `-devkit.jar` bypasses the server key and is intended for local development.
- Press **H** or use `/lidarui` for the guide. Server commands are restricted to server administrators.

## Administrator commands

`/lidar` toggles the caller. `/lidar on <targets>` and `/lidar off <targets>` enable or disable selected players. `/lidar mode blocks|entities|all` filters scan returns; `/lidar mode precision|spread|sweep` selects the scan profile for the caller. The same profile command is available under `/lidar pattern`.

`/lidar setlobby <x> <y> <z>`, `/lidar minplayers <count>`, `/lidar start`, `/lidar stop`, and `/lidar status` control the round. `/lidar scare <targets>` sends the test message. `/lidar buildmap` builds the small lit lobby platform.

All `/lidar` commands require server administrator permission. There is no player-facing key-entry command.

## Port status

The current build restores the scanner model, setup layout, status indicator, and basic precision/spread/sweep profiles. The original campaign and most environmental horror systems are still being ported; this build is not yet feature-complete with the original JAR.

## Server and client workload

The scan-return HUD is currently sampled on the client and capped to a small grid. Minecraft still draws the HUD and item textures on each client; a resource pack cannot move rendering to the server. A later server-authoritative scan protocol can move world sampling to the server and send only compact result updates to clients.

## Builds

Run `gradle --no-daemon clean build devkitJar`. `runClient` uses the regular build source set, so it tests normal server-key behavior rather than the devkit artifact.
