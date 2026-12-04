# Own Loot (Forge 1.12.2)

Per-player loot for chests, trapped chests, shulker boxes, dispensers/droppers, hoppers and chest minecarts, **server-side only**. Players need nothing installed: vanilla clients and modded clients both just see a normal chest.

Each player who opens a structure's loot container gets their own roll. Optionally that roll refreshes after a set time, which keeps loot fresh on long-running servers.

This branch is the Forge 1.12.2 version. The modern versions (1.21.x and 26.x, Fabric and NeoForge) live on `main`.

**Requires** [MixinBooter](https://www.curseforge.com/minecraft/mc-mods/mixin-booter) 9.0 or newer on the server.

## How it works

- **Vanilla blocks are never replaced.** A loot chest stays a `minecraft:chest` that keeps its loot table forever. Removing the mod is safe: the next person to open the chest just gets one normal vanilla roll.
- **Nothing runs until someone opens a container.** There are no tickers, no chunk scanning and no block conversion.
- **Each player's loot is saved inside the container's own data**, so it's stored with the chunk. There's no global file, and nothing is left behind when a container is destroyed.
- **Automation sees an empty container.** Hoppers, hopper minecarts, comparators and modded pipes can't pull loot out or push items in.
- **Double chests work.** If one half is a loot chest, each player sees their own copy of that half.
- **Modded loot containers work automatically** if they extend `TileEntityLockableLoot`. Blacklist any that misbehave.
- **Breaking asks first.** Breaking a loot container needs a sneak, and then a second hit within a few seconds. The warning says how many players still have their own loot inside. Breaking it destroys the loot table too, so a shulker box can't be picked up and placed again for fresh rolls.
- **Machines can't break loot containers** (quarries, block breakers and other fake players), since they never sneak. Set `breakProtection` to `ANYONE` if you want them to.
- **Clients never receive other players' loot.** Per-player data is stripped from tile entity and chunk packets.

## Commands (permission level 2)

| Command | What it does |
|---|---|
| `/ownloot info [x y z]` | Loot table, whether it's per-player, how many players have a copy, refresh time, and your own status. Without a position it uses the block you're looking at. |
| `/ownloot reset [x y z] [players]` | Forget everyone's (or the named players') loot so it rerolls on the next open. |
| `/ownloot stats` | Loot blocks and loot minecarts loaded right now, player copies they hold, and counters since the server started. |
| `/ownloot reload` | Reread `config/ownloot.json`. |

## Config: `config/ownloot.json`

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch. When off, every container behaves exactly like vanilla. |
| `refreshMinutes` | `0` | Minutes before a player's loot rerolls. `0` means never. |
| `refreshMinutesByDimension` | `{}` | Per-dimension override, by name or id, e.g. `{"the_nether": 60, "1": 0}`. |
| `breakProtection` | `SNEAK` | `SNEAK`: anyone can break while sneaking. `OPS_ONLY`: only operators, while sneaking. `ANYONE`: no protection. |
| `breakConfirmSeconds` | `10` | How long the second, confirming hit has to land. `0` turns the confirmation off. |
| `explosionProof` | `true` | Loot containers and loot minecarts survive explosions. |
| `minecarts` | `true` | Chest minecarts get per-player loot. |
| `vanillaContainersOnly` | `false` | Only handle `minecraft:` containers. |
| `containerBlacklist` | `[]` | Tile entity or entity ids to leave vanilla. `mod:*` matches a whole mod. |
| `lootTableBlacklist` | `[]` | Loot table ids to leave vanilla. `mod:*` matches a whole namespace. |
| `dimensionBlacklist` | `[]` | Dimensions where loot stays shared, by name or id. |
| `indicator.*` | on, every 40 ticks, 16 blocks, `happyVillager` × 3 | Particles that only you see, above containers you haven't looted yet (or whose loot has refreshed). |

## Building

Uses [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) with Java 8 (Gradle downloads it if it's missing).

```powershell
./gradlew.bat build
```

The jar is written to `build/libs/`. `./gradlew.bat runServer` starts a dev server; `-Downloot.auditMixins=true` is set on it and logs `Mixin audit finished: every mixin target loaded` once the server has started.

## License

All rights reserved. See [LICENSE](LICENSE) for what you can and can't do.
