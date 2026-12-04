stonecutter active "1.21.1-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // Version- and loader-specific properties from `stonecutter.properties.toml`
    properties {
        tags(version, loader)
    }

    // Enables `//? if fabric {` / `//? if neoforge {` in sources
    constants {
        match(loader, "fabric", "neoforge")
    }

    swaps["mod_version"] = "\"${properties["mod.version"]}\";"

    replacements {
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
            // Minecarts and boats moved into their own packages
            replace("entity.vehicle.AbstractMinecart", "entity.vehicle.minecart.AbstractMinecart")
            replace("entity.vehicle.MinecartHopper", "entity.vehicle.minecart.MinecartHopper")
            replace("entity.vehicle.MinecartChest", "entity.vehicle.minecart.MinecartChest")
            replace("entity.vehicle.AbstractChestBoat", "entity.vehicle.boat.AbstractChestBoat")
            replace("entity.vehicle.ChestBoat", "entity.vehicle.boat.ChestBoat")
        }
        string(current.parsed >= "26.1") {
            replace("classTweaker v2 named", "classTweaker v2 official")
            replace("net.minecraft.advancements.CriteriaTriggers", "net.minecraft.advancements.triggers.CriteriaTriggers")
        }
    }
}
