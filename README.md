# Own Loot

Per-player loot for chests, barrels, shulker boxes, dispensers/droppers and hoppers, **server-side only**. Players need nothing installed: vanilla clients just see a normal chest.

Each player who opens a structure's loot container gets their own roll. Optionally that roll refreshes after a set time, which keeps loot fresh on long-running servers.

**Supported:** Minecraft 1.21 to 1.21.1, 1.21.4, 1.21.11 and 26.3, on Fabric (Fabric API not needed) and NeoForge.

## How it works

- **Vanilla blocks are never replaced.** A loot chest stays a `minecraft:chest` that keeps its loot table. Removing the mod is safe: the next person to open the chest just gets one normal vanilla roll.
- **Nothing runs until someone opens a container.** No tickers, no chunk scanning, no block conversion.
- **Each player's loot is saved inside the container's own data**, so it's stored with the chunk. There's no global file.
- **Automation sees an empty container.** Hoppers, comparators and modded pipes can't pull loot out or push items in.
- **Breaking needs a sneak**, and loot containers survive explosions.
- **Clients never receive other players' loot.** Per-player data is stripped from block entity and chunk packets.

## Commands (permission level 2)

| Command | What it does |
|---|---|
| `/ownloot info [pos]` | Loot table, whether it's per-player, how many players have a copy, refresh time, and your own status. |
| `/ownloot reset [pos] [players]` | Forget everyone's (or the named players') loot so it rerolls on the next open. |
| `/ownloot reload` | Reread `config/ownloot.json`. |

## Config

Everything lives in `config/ownloot.json`, which is created on first start: master switch, refresh time (also per dimension), break protection, explosion protection and blacklists for containers, loot tables and dimensions.

## Building

```powershell
./gradlew.bat buildAndCollect
```

Jars end up in `build/libs/<mod version>/`.
