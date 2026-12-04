# Own Loot

Per-player loot for chests, barrels, shulker boxes, dispensers/droppers, hoppers, chest minecarts, chest boats, decorated pots and suspicious sand/gravel, **server-side only**. Players need nothing installed: vanilla clients and modded clients both just see a normal chest.

Each player who opens a structure's loot container gets their own roll. Optionally that roll refreshes after a set time, which keeps loot fresh on long-running servers.

**Supported:** Minecraft 1.21 to 1.21.1, 1.21.4, 1.21.11 and 26.3, on Fabric (Fabric API not needed) and NeoForge.

## How it works

- **Vanilla blocks are never replaced.** A loot chest stays a `minecraft:chest` that keeps its loot table forever. Removing the mod is safe: the next person to open the chest just gets one normal vanilla roll.
- **Nothing runs until someone opens a container.** There are no tickers, no chunk scanning and no block conversion. The check on other paths (hoppers, explosions, item reads) is a field read plus a cached lookup.
- **Each player's loot is saved inside the container's own data**, so it's stored with the chunk. There's no global file, and nothing is left behind when a container is destroyed.
- **Automation sees an empty container.** Hoppers, hopper minecarts, comparators and modded pipes (Fabric Transfer API and NeoForge item handlers) can't pull loot out or push items in.
- **Modded loot containers work automatically** if they're built on vanilla's lootable container class and have 9 to 54 slots. Blacklist any that misbehave.
- **Pots and suspicious blocks stay put.** Hitting a loot pot (or shooting it) drops that player's own loot, and the pot stays for the next player. Brushing suspicious sand or gravel digs up your own find, and the block resets instead of turning into plain sand.
- **Breaking asks first.** Breaking a loot container needs a sneak, and then a second hit within a few seconds. The warning says how many players still have their own loot inside. Breaking it destroys the loot table too, so a shulker box can't be picked up and placed again for fresh rolls.
- **Clients never receive other players' loot.** Per-player data is stripped from block entity and chunk packets.
- **Refresh costs nothing while idle.** The roll time is stored with each player's loot and compared only when the container is opened.

## Commands (permission level 2)

| Command | What it does |
|---|---|
| `/ownloot info [pos]` | Loot table, whether it's per-player, how many players have a copy, refresh time, and your own status. Without `pos` it uses the block you're looking at. |
| `/ownloot reset [pos] [players]` | Forget everyone's (or the named players') loot so it rerolls on the next open. |
| `/ownloot stats` | Loot blocks and loot minecarts/boats loaded right now, player copies they hold, and counters since the server started (rolls, blocked breaks, destroyed loot blocks, top loot tables). |
| `/ownloot reload` | Reread `config/ownloot.json`. |

## Config: `config/ownloot.json`

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch. When off, every container behaves exactly like vanilla. |
| `refreshMinutes` | `0` | Minutes before a player's loot rerolls. `0` means never. |
| `refreshMinutesByDimension` | `{}` | Per-dimension override, e.g. `{"minecraft:overworld": 120}`. |
| `breakProtection` | `SNEAK` | `SNEAK`: anyone can break while sneaking. `OPS_ONLY`: only operators, while sneaking. `ANYONE`: no protection. |
| `breakConfirmSeconds` | `10` | How long (0 to 300) the second, confirming hit has to land. `0` turns the confirmation off. |
| `explosionProof` | `true` | Loot containers, pots, suspicious blocks, loot minecarts and loot boats survive explosions. |
| `minecarts` | `true` | Chest minecarts get per-player loot. |
| `boats` | `true` | Chest boats and bamboo chest rafts get per-player loot. |
| `pots` | `true` | Decorated pots with a loot table (trial chambers) give per-player loot. |
| `brushables` | `true` | Suspicious sand and gravel give per-player finds. |
| `vanillaContainersOnly` | `false` | Only handle `minecraft:` containers. |
| `containerBlacklist` | `["lootr:*"]` | Block entity or entity type ids to leave vanilla. `mod:*` matches a whole mod. |
| `lootTableBlacklist` | `[]` | Loot table ids to leave vanilla. `mod:*` matches a whole namespace. |
| `dimensionBlacklist` | `[]` | Dimensions where loot stays shared. |
| `indicator.*` | on, every 40 ticks, 16 blocks, `minecraft:happy_villager` × 3 | Particles that only you see, above containers you haven't looted yet (or whose loot has refreshed). |

## Building

The project uses [Stonecutter](https://stonecutter.kikugie.dev/) to build one codebase for several Minecraft versions and loaders. Gradle runs on JDK 25 (`gradle/gradle-daemon-jvm.properties`), and each Minecraft target uses its own JDK (21 for 1.21.1).

Build every jar and collect them in `build/libs/<mod version>/`:

```powershell
./gradlew.bat buildAndCollect
```

Build or test one target (names are `<version>-<loader>`, for example `1.21.11-neoforge`):

```powershell
./gradlew.bat ":1.21.1-fabric:build"
```

```powershell
./gradlew.bat ":1.21.1-fabric:runGameTest"
```

Each target runs in its own folder under `run/`, so worlds from different versions never mix. The jars are written to `versions/<version>-<loader>/build/libs/`.

### Adding a Minecraft version

1. Add a `match(...)` line in `settings.gradle.kts`.
2. Add that version's dependencies to `stonecutter.properties.toml`.
3. Fix compile errors with `//? if >=x` comments. Most version differences live in `core/Compat.java`, `PlayerLootStore` (NBT before 1.21.6, `ValueInput`/`ValueOutput` after), the save/load mixins, and package moves handled in `stonecutter.gradle.kts`.
4. Run the game tests. `-Downloot.auditMixins=true` is set on every run config and logs `Mixin audit finished: every mixin target loaded` once the server has started.

Everything is vanilla mixins plus a two-line entrypoint per loader, so there is no loader-specific logic to port.

## Known limits (v0.1)

- **Item frames aren't covered** (treasure maps in shipwrecks are chests, so they are).
- **Some modded containers aren't intercepted.** A container whose own `createMenu` replaces vanilla's opens the normal shared way.
- **Per-player data can still be copied server-side.** Creative pick-block with data and structure blocks copy a block's data, including its players' loot.
- **Machines and other mods that break blocks directly bypass break protection.** Quarries and tree fellers, for example. Nothing drops and the loot is gone.
- **Testing so far:** Fabric game tests with fake players on every supported version, and NeoForge server boots with the mixin audit. It still needs a play test with a real client.

## License

All rights reserved. You can use Own Loot on any server and include it in free modpacks, but don't re-upload or sell it. See [LICENSE](LICENSE) for the full terms.
