package io.github.ve6om.ownloot.test;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootView;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import io.github.ve6om.ownloot.mixin.CompoundContainerAccessor;
//? if >=1.21.5 {
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;
*///?} else {
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.phys.AABB;

public class OwnLootGameTests /*? if <1.21.5 {*/implements FabricGameTest/*?}*/ {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static ChestBlockEntity lootChest(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = be(helper, pos);
        chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1234L);
        return chest;
    }

    private static Container openedContainer(ServerPlayer player) {
        if (!(player.containerMenu instanceof ChestMenu menu)) throw new AssertionError("no chest menu open, got " + player.containerMenu);
        return menu.getContainer();
    }

    private static int itemCount(Container c) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) n += c.getItem(i).getCount();
        return n;
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void eachPlayerGetsTheirOwnLoot(GameTestHelper helper) {
        ChestBlockEntity chest = lootChest(helper, POS);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        ServerPlayer b = helper.makeMockServerPlayerInLevel();

        a.openMenu(chest);
        Container viewA = openedContainer(a);
        helper.assertTrue(viewA instanceof LootView, "player A should see a per-player view");
        int countA = itemCount(viewA);
        helper.assertTrue(countA > 0, "player A's copy should contain loot");

        // A empties their copy; B must be unaffected.
        viewA.clearContent();
        a.closeContainer();

        b.openMenu(chest);
        Container viewB = openedContainer(b);
        helper.assertTrue(viewB instanceof LootView && viewB != viewA, "player B should get a separate view");
        helper.assertTrue(itemCount(viewB) > 0, "player B's copy should still be full");
        b.closeContainer();

        // A reopens: same (now empty) copy, no reroll.
        a.openMenu(chest);
        helper.assertTrue(itemCount(openedContainer(a)) == 0, "reopening must not reroll");
        a.closeContainer();

        helper.assertTrue(chest.getLootTable() != null, "the real chest keeps its loot table");
        helper.assertTrue(chest.isEmpty(), "the real chest stays empty");
        helper.assertTrue(((LootHolder) chest).ownloot$store().size() == 2, "two player copies stored");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void barrelsWorkToo(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.BARREL);
        BarrelBlockEntity barrel = be(helper, POS);
        barrel.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 99L);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        a.openMenu(barrel);
        helper.assertTrue(openedContainer(a) instanceof LootView, "barrel should open a per-player view");
        a.closeContainer();
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void hoppersAndPipesSeeNothing(GameTestHelper helper) {
        ChestBlockEntity chest = lootChest(helper, POS);
        BlockPos abs = helper.absolutePos(POS);
        helper.assertTrue(HopperBlockEntity.getContainerAt(helper.getLevel(), abs) == null, "hopper must not see a loot chest");
        helper.assertTrue(!chest.canPlaceItem(0, new ItemStack(Items.DIRT)), "nothing may be inserted into a loot chest");
        helper.assertTrue(chest.getItem(0).isEmpty() && chest.getLootTable() != null, "reading without a player must not roll loot");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void doubleChestUsesPerPlayerHalves(GameTestHelper helper) {
        BlockState base = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
        BlockPos left = POS, right = POS.east();
        helper.setBlock(left, base.setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(right, base.setValue(ChestBlock.TYPE, ChestType.RIGHT));
        ((ChestBlockEntity) be(helper, left)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1L);
        ((ChestBlockEntity) be(helper, right)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 2L);

        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        BlockPos abs = helper.absolutePos(left);
        a.openMenu(helper.getLevel().getBlockState(abs).getMenuProvider(helper.getLevel(), abs));
        Container c = openedContainer(a);
        helper.assertTrue(c.getContainerSize() == 54, "double chest should be 54 slots, was " + c.getContainerSize());
        helper.assertTrue(c instanceof CompoundContainer compound
                && ((CompoundContainerAccessor) compound).ownloot$first() instanceof LootView
                && ((CompoundContainerAccessor) compound).ownloot$second() instanceof LootView, "both halves should be per-player");
        a.closeContainer();
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void breakingNeedsSneak(GameTestHelper helper) {
        lootChest(helper, POS);
        BlockPos abs = helper.absolutePos(POS);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        a.setShiftKeyDown(false);
        helper.assertTrue(!a.gameMode.destroyBlock(abs), "breaking without sneaking should be refused");
        helper.assertBlockPresent(Blocks.CHEST, POS);
        a.setShiftKeyDown(true);
        helper.assertTrue(!a.gameMode.destroyBlock(abs), "first sneak-break only asks for confirmation");
        helper.assertBlockPresent(Blocks.CHEST, POS);
        helper.assertTrue(a.gameMode.destroyBlock(abs), "second sneak-break within the window should work");
        helper.assertBlockNotPresent(Blocks.CHEST, POS);
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void explosionsDontDestroyLoot(GameTestHelper helper) {
        lootChest(helper, POS);
        BlockPos dirt = POS.south();
        helper.setBlock(dirt, Blocks.DIRT);
        BlockPos abs = helper.absolutePos(POS.south(2));
        helper.getLevel().explode(null, abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, 3.0F, Level.ExplosionInteraction.TNT);
        helper.assertBlockNotPresent(Blocks.DIRT, dirt);
        helper.assertBlockPresent(Blocks.CHEST, POS);
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void lootSurvivesSaveAndLoad(GameTestHelper helper) {
        ChestBlockEntity chest = lootChest(helper, POS);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        a.openMenu(chest);
        int count = itemCount(openedContainer(a));
        a.closeContainer();

        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = chest.saveWithFullMetadata(registries);
        BlockEntity copy = BlockEntity.loadStatic(chest.getBlockPos(), chest.getBlockState(), tag, registries);
        PlayerLootStore store = ((LootHolder) copy).ownloot$store();
        helper.assertTrue(store != null && store.size() == 1, "store should survive a save/load");
        PlayerLootStore.Entry entry = store.get(a.getUUID());
        int loaded = 0;
        for (ItemStack s : entry.items) loaded += s.getCount();
        helper.assertTrue(loaded == count, "items should survive a save/load (" + loaded + " vs " + count + ")");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void chestMinecartsArePerPlayer(GameTestHelper helper) {
        MinecartChest cart = helper.spawn(/*? if >=26.1 {*//*net.minecraft.world.entity.EntityTypes*//*?} else {*/EntityType/*?}*/.CHEST_MINECART, POS);
        cart.setLootTable(BuiltInLootTables.ABANDONED_MINESHAFT, 77L);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        ServerPlayer b = helper.makeMockServerPlayerInLevel();
        a.openMenu(cart);
        Container viewA = openedContainer(a);
        a.closeContainer();
        b.openMenu(cart);
        Container viewB = openedContainer(b);
        b.closeContainer();
        helper.assertTrue(viewA instanceof LootView && viewB instanceof LootView && viewA != viewB, "carts should give per-player views");
        helper.assertTrue(cart.getLootTable() != null && cart.getItem(0).isEmpty(), "the real cart stays unrolled");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void playerPlacedContainersAreUntouched(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.CHEST);
        ChestBlockEntity chest = be(helper, POS);
        chest.setItem(0, new ItemStack(Items.DIAMOND));
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        a.openMenu(chest);
        helper.assertTrue(openedContainer(a) == chest, "a chest with no loot table must open normally");
        a.closeContainer();
        helper.assertTrue(((LootHolder) chest).ownloot$store() == null, "no per-player data for normal chests");
        helper.assertTrue(HopperBlockEntity.getContainerAt(helper.getLevel(), helper.absolutePos(POS)) == chest, "hoppers still see normal chests");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void hoppersIgnoreDoubleLootChests(GameTestHelper helper) {
        BlockState base = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
        helper.setBlock(POS, base.setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(POS.east(), base.setValue(ChestBlock.TYPE, ChestType.RIGHT));
        ((ChestBlockEntity) be(helper, POS)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1L);
        helper.assertTrue(HopperBlockEntity.getContainerAt(helper.getLevel(), helper.absolutePos(POS.east())) == null,
                "a hopper must not see a double chest with a loot half");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void brokenShulkerCantBeReplacedForNewLoot(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.SHULKER_BOX);
        var box = (net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity) be(helper, POS);
        box.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 5L);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        a.openMenu(box);
        a.closeContainer();
        a.setShiftKeyDown(true);
        a.gameMode.destroyBlock(helper.absolutePos(POS)); // arms the confirmation
        helper.assertTrue(a.gameMode.destroyBlock(helper.absolutePos(POS)), "confirmed sneak-break should work");
        helper.assertTrue(box.getLootTable() == null, "breaking must wipe the loot table so the item can't carry it");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void failedBreakKeepsLoot(GameTestHelper helper) {
        ChestBlockEntity chest = lootChest(helper, POS);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        a.setShiftKeyDown(true);
        a.gameMode.destroyBlock(helper.absolutePos(POS)); // arms the confirmation
        // Creative players can't break blocks with a sword, so vanilla refuses this break.
        a.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        helper.assertTrue(!a.gameMode.destroyBlock(helper.absolutePos(POS)), "sword break in creative should fail");
        helper.assertTrue(chest.getLootTable() != null, "a refused break must not wipe the loot");
        helper.succeed();
    }

    private static int itemsAround(GameTestHelper helper, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        int n = 0;
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3))) n += e.getItem().getCount();
        return n;
    }

    private static void clearItems(GameTestHelper helper, BlockPos rel) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(rel)).inflate(3)).forEach(ItemEntity::discard);
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void potsDropLootPerPlayerAndStay(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.DECORATED_POT);
        DecoratedPotBlockEntity pot = be(helper, POS);
        pot.setLootTable(BuiltInLootTables.TRIAL_CHAMBERS_CORRIDOR_POT, 42L);
        BlockPos abs = helper.absolutePos(POS);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        ServerPlayer b = helper.makeMockServerPlayerInLevel();

        helper.assertTrue(!a.gameMode.destroyBlock(abs), "hitting a loot pot must not break it");
        helper.assertBlockPresent(Blocks.DECORATED_POT, POS);
        helper.assertTrue(itemsAround(helper, POS) > 0, "player A's loot should drop");
        clearItems(helper, POS);

        helper.assertTrue(!a.gameMode.destroyBlock(abs), "second hit is refused too");
        helper.assertTrue(itemsAround(helper, POS) == 0, "player A gets nothing the second time");

        b.gameMode.destroyBlock(abs);
        helper.assertTrue(itemsAround(helper, POS) > 0, "player B gets their own loot");
        helper.assertTrue(pot.getLootTable() != null && pot.getTheItem().isEmpty(), "the pot keeps its loot table and stays empty");

        ClientboundBlockEntityDataPacket packet = ClientboundBlockEntityDataPacket.create(pot);
        helper.assertTrue(!packet.getTag().contains(PlayerLootStore.TAG), "per-player data must not be sent to clients");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void suspiciousSandIsPerPlayerAndStays(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.STONE);
        helper.setBlock(POS, Blocks.SUSPICIOUS_SAND);
        BrushableBlockEntity sand = be(helper, POS);
        sand.setLootTable(BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY, 7L);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        ServerPlayer b = helper.makeMockServerPlayerInLevel();

        long t = helper.getLevel().getGameTime();
        boolean done = false;
        for (int i = 0; i < 10 && !done; i++) done = brush(sand, t += 10, a);
        helper.assertTrue(done, "brushing should complete");
        helper.assertBlockPresent(Blocks.SUSPICIOUS_SAND, POS);
        helper.assertTrue(itemsAround(helper, POS) > 0, "player A should dig up an item");
        clearItems(helper, POS);

        done = false;
        for (int i = 0; i < 10 && !done; i++) done = brush(sand, t += 10, a);
        helper.assertTrue(itemsAround(helper, POS) == 0, "player A finds nothing the second time");

        done = false;
        for (int i = 0; i < 10 && !done; i++) done = brush(sand, t += 10, b);
        helper.assertTrue(itemsAround(helper, POS) > 0, "player B digs up their own item");
        helper.assertBlockPresent(Blocks.SUSPICIOUS_SAND, POS);
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void halfBrushedFindStaysWithItsPlayer(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.SUSPICIOUS_SAND);
        BrushableBlockEntity sand = be(helper, POS);
        sand.setLootTable(BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY, 7L);
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        ServerPlayer b = helper.makeMockServerPlayerInLevel();

        long t = helper.getLevel().getGameTime();
        brush(sand, t += 10, a); // A starts, then walks off

        boolean done = false;
        for (int i = 0; i < 10 && !done; i++) done = brush(sand, t += 10, b);
        helper.assertTrue(done && itemsAround(helper, POS) > 0, "B digs up a find");
        clearItems(helper, POS);

        done = false;
        for (int i = 0; i < 10 && !done; i++) done = brush(sand, t += 10, a);
        helper.assertTrue(itemsAround(helper, POS) > 0, "A still gets their own find");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void chestBoatsArePerPlayer(GameTestHelper helper) {
        //? if >=26.1 {
        /*ChestBoat boat = helper.spawn(net.minecraft.world.entity.EntityTypes.OAK_CHEST_BOAT, POS);
        *///?} else if >=1.21.2 {
        /*ChestBoat boat = helper.spawn(EntityType.OAK_CHEST_BOAT, POS);
        *///?}
        //? if >=1.21.2 {
        /*boat.setContainerLootTable(BuiltInLootTables.SHIPWRECK_TREASURE);
        boat.setContainerLootTableSeed(3L);
        *///?} else {
        ChestBoat boat = helper.spawn(EntityType.CHEST_BOAT, POS);
        boat.setLootTable(BuiltInLootTables.SHIPWRECK_TREASURE);
        boat.setLootTableSeed(3L);
        //?}
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        ServerPlayer b = helper.makeMockServerPlayerInLevel();
        a.openMenu(boat);
        Container viewA = openedContainer(a);
        a.closeContainer();
        b.openMenu(boat);
        Container viewB = openedContainer(b);
        b.closeContainer();
        helper.assertTrue(viewA instanceof LootView && viewB instanceof LootView && viewA != viewB, "boats should give per-player views");
        helper.assertTrue(boat./*? if >=1.21.2 {*//*getContainerLootTable*//*?} else {*/getLootTable/*?}*/() != null && boat.getItem(0).isEmpty(), "the real boat stays unrolled");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE)/*?}*/
    public void statsCommandRuns(GameTestHelper helper) {
        lootChest(helper, POS);
        var server = helper.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "ownloot stats");
        helper.succeed();
    }

    @GameTest/*? if <1.21.5 {*/(template = EMPTY_STRUCTURE, batch = "refresh")/*?}*/
    public void lootRefreshesAfterTimer(GameTestHelper helper) {
        int before = OwnLoot.config().refreshMinutes;
        OwnLoot.config().refreshMinutes = 1;
        LootRules.invalidateCaches();
        try {
            ChestBlockEntity chest = lootChest(helper, POS);
            ServerPlayer a = helper.makeMockServerPlayerInLevel();
            a.openMenu(chest);
            openedContainer(a).clearContent();
            a.closeContainer();

            PlayerLootStore store = ((LootHolder) chest).ownloot$store();
            PlayerLootStore.Entry old = store.get(a.getUUID());
            old.rolledAt -= 1200; // pretend a minute passed

            // A due copy isn't worth saving: it rerolls on next open anyway.
            CompoundTag saved = chest.saveWithFullMetadata(helper.getLevel().registryAccess());
            helper.assertTrue(!saved.contains(PlayerLootStore.TAG), "expired copies should be dropped on save");

            a.openMenu(chest);
            helper.assertTrue(itemCount(openedContainer(a)) > 0, "loot should reroll after the refresh time");
            helper.assertTrue(store.get(a.getUUID()) != old, "a new copy should replace the expired one");
            a.closeContainer();
        } finally {
            OwnLoot.config().refreshMinutes = before;
            LootRules.invalidateCaches();
        }
        helper.succeed();
    }

    private static boolean brush(BrushableBlockEntity block, long time, ServerPlayer player) {
        //? if >=1.21.2 {
        /*return block.brush(time, (net.minecraft.server.level.ServerLevel) player.level(), player, Direction.UP, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BRUSH));
        *///?} else
        return block.brush(time, player, Direction.UP);
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> T be(GameTestHelper helper, BlockPos pos) {
        //? if >=1.21.5 {
        /*return (T) helper.getBlockEntity(pos, BlockEntity.class);
        *///?} else
        return helper.getBlockEntity(pos);
    }
}
