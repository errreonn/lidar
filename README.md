# LiDAR

LiDAR by errreonn for Minecraft Forge 26.4 and Java 25.

## In game

- Craft the single-use LiDAR with iron, redstone, and a compass, or take it from the Tools and Utilities creative tab.
- Hold it in either hand. It does not work from the inventory or armor slots.
- The server owner must configure `LIDAR_SERVER_KEY`. Enter `/lidar key <server-key>`, then `/lidar on` to enable scanning.
- Hold **R** to scan. Press **H** or run `/lidarui` for the in-game guide. Use `/lidar mode blocks`, `/lidar mode entities`, or `/lidar mode all` to choose what it detects. `/lidar off` disables your scanner.

## Server commands

`/lidar setlobby <x> <y> <z>` saves the lobby position in the world scoreboard. `/lidar minplayers <count>` sets and saves the minimum player count; `/lidar start` enables scanning for authorized players and broadcasts the round start, while `/lidar stop` disables scanning and broadcasts the end. `/lidar status` reports the saved state. `/lidar scare <targets>` sends the LiDAR warning to selected entities. `/lidar buildmap` builds a small lit lobby platform at the saved lobby position or at the command user's location.

## Builds

The regular jar requires the server key. The separate `-devkit.jar` is intended for local development and does not require a key. Run `gradle clean build devkitJar`; the client smoke-test configuration is `gradle runClient`.
