package cts.yblk.cts.network;

import cts.yblk.cts.blockentity.*;
import cts.yblk.cts.menu.StashLayout;
import cts.yblk.cts.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("cts")
@PrefixGameTestTemplate(false)
public class CtsTests {
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    @GameTest(template = "empty")
    public static void conversion(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(POS);
        var player = FakePlayerFactory.getMinecraft(world);
        test.setBlock(POS, Blocks.DISPENSER);
        ((Container) world.getBlockEntity(pos)).setItem(8, new ItemStack(Items.APPLE, 7));
        ConvertContainerPacket.convert(world, pos, world.getBlockState(pos), player, true);
        var converted = (ConvertedContainerBlockEntity) world.getBlockEntity(pos);
        test.assertTrue(converted.layout() == StashLayout.DISPENSER, "wrong grid");
        test.assertTrue(converted.getCountMin(8) == 7, "lost template count");
        test.assertTrue(!converted.getUpdateTag().contains("OriginalData"), "source data exposed");
        test.assertTrue(world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).isEmpty(), "spilled inventory");
        converted.load(converted.saveWithoutMetadata());
        ConvertContainerPacket.revert(world, pos, world.getBlockState(pos), player);
        var original = ((Container) world.getBlockEntity(pos)).getItem(8);
        test.assertTrue(original.is(Items.APPLE) && original.getCount() == 7, "failed to restore");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void personalStock(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.CHEST.get());
        var chest = (CanStashBlockEntity) test.getBlockEntity(POS);
        var player = FakePlayerFactory.getMinecraft(test.getLevel());
        chest.placeTemplate(0, new ItemStack(Items.DIAMOND));
        chest.applySettings(CanStashBlockEntity.Mode.ITEMS, "", 3600, 1, false, true, CanStashBlockEntity.RefillMode.REPLACE);
        chest.forceRefill(player);
        var items = chest.contentsFor(player);
        for (int i = 0; i < items.getSlots(); i++) items.extractItem(i, 64, false);
        test.assertTrue(chest.cooldownFor(player) == 72000, "missing cooldown");
        test.assertTrue(!chest.getUpdateTag().contains("PlayerLoot"), "private loot exposed");
        chest.load(chest.saveWithoutMetadata());
        test.assertTrue(chest.cooldownFor(player) == 72000, "timer lost on reload");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void plateSize(GameTestHelper test) {
        test.setBlock(POS.below(), Blocks.STONE);
        test.setBlock(POS, ModBlocks.LOOT_PLATE.get());
        var plate = (LootPlateBlockEntity) test.getBlockEntity(POS);
        plate.placeTemplate(0, new ItemStack(Items.APPLE));
        plate.applySettings(LootPlateBlockEntity.Mode.ITEMS, "", 0, false, 150);
        var saved = plate.saveWithoutMetadata();
        test.assertTrue(plate.getUpdateTag().getInt("SizePercent") == 150, "size not synced");
        plate.applySettings(LootPlateBlockEntity.Mode.ITEMS, "", 0, false, Integer.MAX_VALUE);
        test.assertTrue(plate.getSizePercent() == 300, "oversized value accepted");
        plate.load(saved);
        test.assertTrue(plate.getSizePercent() == 150, "size not restored");
        saved.putInt("SizePercent", -100);
        plate.load(saved);
        test.assertTrue(plate.getSizePercent() == 20, "negative size accepted");
        saved.remove("SizePercent");
        plate.load(saved);
        test.assertTrue(plate.getSizePercent() == 100 && plate.getDisplayedItem().is(Items.APPLE), "legacy plate lost item or auto size");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void personalPlate(GameTestHelper test) {
        test.setBlock(POS.below(), Blocks.STONE);
        test.setBlock(POS, ModBlocks.LOOT_PLATE.get());
        var plate = (LootPlateBlockEntity) test.getBlockEntity(POS);
        var player = FakePlayerFactory.getMinecraft(test.getLevel());
        plate.placeTemplate(0, new ItemStack(Items.APPLE));
        plate.applySettings(LootPlateBlockEntity.Mode.ITEMS, "", 0, true);
        test.assertTrue(plate.tryPickup(player), "no initial claim");
        plate.load(plate.saveWithoutMetadata());
        test.assertTrue(!plate.tryPickup(player), "repeated one-shot claim");
        test.assertTrue(!plate.getUpdateTag().contains("PlayerCooldown"), "cooldowns exposed");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void legacyChances(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.CHEST.get());
        var chest = (CanStashBlockEntity) test.getBlockEntity(POS);
        chest.placeTemplate(0, new ItemStack(Items.APPLE));
        chest.placeTemplate(1, new ItemStack(Items.GOLD_INGOT));
        chest.forceRefill(null);
        int count = 0;
        for (int i = 0; i < 27; i++) count += chest.getContents().getStackInSlot(i).getCount();
        test.assertTrue(count == 2, "independent 100% rolls");
        var old = chest.saveWithoutMetadata();
        old.remove("IndependentChances");
        chest.load(old);
        test.assertTrue(!chest.saveWithoutMetadata().getBoolean("IndependentChances"), "legacy mode changed");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void oneShotShared(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.CHEST.get());
        var chest = (CanStashBlockEntity) test.getBlockEntity(POS);
        var player = FakePlayerFactory.getMinecraft(test.getLevel());
        chest.placeTemplate(0, new ItemStack(Items.DIAMOND));
        chest.applySettings(CanStashBlockEntity.Mode.ITEMS, "", 0, 1, false);
        chest.openChest(player);
        test.assertTrue(!chest.isContentsEmpty(), "first opening must generate loot");
        for (int i = 0; i < 27; i++) chest.getContents().extractItem(i, 64, false);
        chest.load(chest.saveWithoutMetadata());
        chest.openChest(player);
        test.assertTrue(chest.isContentsEmpty(), "second opening rerolled loot");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void hopperLimit(GameTestHelper test) {
        test.setBlock(POS, Blocks.HOPPER);
        var world = test.getLevel();
        var pos = test.absolutePos(POS);
        var player = FakePlayerFactory.getMinecraft(world);
        ConvertContainerPacket.convert(world, pos, world.getBlockState(pos), player, true);
        var chest = (ConvertedContainerBlockEntity) world.getBlockEntity(pos);
        chest.placeTemplate(0, new ItemStack(Items.ENDER_PEARL));
        chest.setEntry(0, 64, 64, 100, false, false, "", "");
        for (int n = 0; n < 20; n++) {
            chest.forceRefill(null);
            for (int i = 0; i < 27; i++) {
                var stack = chest.getContents().getStackInSlot(i);
                test.assertTrue(i < 5 || stack.isEmpty(), "invisible loot");
                test.assertTrue(stack.getCount() <= 16, "oversized stack");
            }
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void lootTableConversion(GameTestHelper test) {
        test.setBlock(POS, Blocks.CHEST);
        var world = test.getLevel();
        var pos = test.absolutePos(POS);
        var player = FakePlayerFactory.getMinecraft(world);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) world.getBlockEntity(pos);
        var table = net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON;
        chest.setLootTable(table, 1234L);
        ConvertContainerPacket.convert(world, pos, world.getBlockState(pos), player, true);
        test.assertTrue(world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).isEmpty(), "unpacked loot");
        ConvertContainerPacket.revert(world, pos, world.getBlockState(pos), player);
        var data = world.getBlockEntity(pos).saveWithoutMetadata();
        test.assertTrue(data.getString("LootTable").equals(table.toString()) && data.getLong("LootTableSeed") == 1234L,
                "lost loot table or seed");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void delayedRefill(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.CHEST.get());
        var chest = (CanStashBlockEntity) test.getBlockEntity(POS);
        var player = FakePlayerFactory.getMinecraft(test.getLevel());
        chest.placeTemplate(0, new ItemStack(Items.APPLE));
        chest.placeTemplate(1, new ItemStack(Items.DIAMOND));
        chest.applySettings(CanStashBlockEntity.Mode.ITEMS, "", 1, 1, false, true, CanStashBlockEntity.RefillMode.WHEN_EMPTY);
        chest.forceRefill(player);
        var stock = chest.contentsFor(player);
        for (int i = 0; i < 27; i++) if (!stock.extractItem(i, 64, false).isEmpty()) break;
        test.runAfterDelay(23, () -> {
            int left = 0;
            for (int i = 0; i < 27; i++) left += stock.extractItem(i, 64, false).getCount();
            test.assertTrue(left == 1, "replaced leftovers");
            test.runAfterDelay(3, () -> {
                int count = 0;
                for (int i = 0; i < 27; i++) count += stock.getStackInSlot(i).getCount();
                test.assertTrue(count == 2, "extra cooldown after emptying");
                test.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void legacyStock(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.CHEST.get());
        var chest = (CanStashBlockEntity) test.getBlockEntity(POS);
        var player = FakePlayerFactory.getMinecraft(test.getLevel());
        chest.placeTemplate(0, new ItemStack(Items.APPLE));
        chest.applySettings(CanStashBlockEntity.Mode.ITEMS, "", 3600, 1, false, true, CanStashBlockEntity.RefillMode.REPLACE);
        chest.contentsFor(player).setStackInSlot(6, new ItemStack(Items.EMERALD, 5));
        var legacy = chest.saveWithoutMetadata();
        legacy.remove("IndependentChances");
        legacy.remove("Generated");
        var stock = legacy.getList("PlayerLoot", 10).getCompound(0);
        stock.putBoolean("Touched", true);
        stock.remove("RefillAt");
        stock.putInt("Cooldown", 840);
        chest.load(legacy);
        chest.openChest(player);
        test.assertTrue(chest.cooldownFor(player) == 840, "legacy cooldown changed");
        var item = chest.contentsFor(player).getStackInSlot(6);
        test.assertTrue(item.is(Items.EMERALD) && item.getCount() == 5, "old personal loot lost");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void platePreview(GameTestHelper test) {
        test.setBlock(POS.below(), Blocks.STONE);
        test.setBlock(POS, ModBlocks.LOOT_PLATE.get());
        var plate = (LootPlateBlockEntity) test.getBlockEntity(POS);
        var player = FakePlayerFactory.getMinecraft(test.getLevel());
        plate.placeTemplate(0, new ItemStack(Items.GOLD_INGOT));
        plate.placeTemplate(1, new ItemStack(Items.DIAMOND));
        plate.applySettings(LootPlateBlockEntity.Mode.ITEMS, "", 60, true);
        plate.sendPreview(player);
        var saved = plate.saveWithoutMetadata();
        var preview = ItemStack.of(saved.getList("Previews", 10).getCompound(0).getCompound("Stack"));
        test.assertTrue(!preview.isEmpty() && !plate.getUpdateTag().contains("Previews"), "preview sync");
        plate.load(saved);
        int before = player.getInventory().countItem(preview.getItem());
        test.assertTrue(plate.tryPickup(player), "failed pickup");
        test.assertTrue(player.getInventory().countItem(preview.getItem()) == before + 1, "wrong preview item");
        test.assertTrue(!plate.tryPickup(player), "early pickup");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void oreDeadline(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.METAL_ORE.get().defaultBlockState()
                .setValue(cts.yblk.cts.block.MetalOreBlock.BROKEN, true));
        var ore = (MetalOreBlockEntity) test.getBlockEntity(POS);
        var data = ore.saveWithoutMetadata();
        data.putInt("Cooldown", 2000);
        data.putLong("ReadyAt", test.getLevel().getGameTime() - 1);
        ore.load(data);
        test.runAfterDelay(3, () -> {
            test.assertTrue(!ore.getBlockState().getValue(cts.yblk.cts.block.MetalOreBlock.BROKEN), "overdue ore");
            test.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void librarySnapshot(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.CHEST.get());
        var chest = (CanStashBlockEntity) test.getBlockEntity(POS);
        chest.placeTemplate(0, new ItemStack(Items.APPLE, 4));
        test.assertTrue(java.nio.file.Path.of("").toAbsolutePath().endsWith("cts-gametest"), "requires isolated test run");
        var library = cts.yblk.cts.library.SavedChestLibrary.get(test.getLevel());
        var entry = library.addFrom(chest, "CTS test");
        var summary = entry.writeSync(false).getCompound("Stash");
        test.assertTrue(!summary.contains("Template") && entry.writeSync(true).getCompound("Stash").contains("Template"),
                "incorrect library payload");
        test.assertTrue(library.rename(entry.id(), "Renamed") && !library.failed(), "failed library save");
        var path = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("cts/chest_library.nbt.bak");
        test.assertTrue(java.nio.file.Files.isRegularFile(path), "missing library backup");
        test.assertTrue(library.delete(entry.id()) && !library.failed(), "failed library delete");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void tagFirstRoll(GameTestHelper test) {
        test.setBlock(POS.below(), Blocks.STONE);
        test.setBlock(POS, ModBlocks.LOOT_PLATE.get());
        var plate = (LootPlateBlockEntity) test.getBlockEntity(POS);
        plate.applySettings(LootPlateBlockEntity.Mode.ITEMS, "", 0, false);
        plate.placeTemplate(0,new ItemStack(cts.yblk.cts.registry.ModItems.TAG_SLIP.get()));
        test.assertTrue(!plate.isConfigured(),"blank slip consumed a roll");
        plate.setEntry(0,2,2,100,false,false,"#minecraft:planks","minecraft:oak_planks");
        test.assertTrue(plate.getDisplayedItem().is(Items.OAK_PLANKS) && plate.getDisplayedItem().getCount()==2,"first tag roll failed");
        plate.load(plate.saveWithoutMetadata());
        test.assertTrue(plate.getDisplayedItem().is(Items.OAK_PLANKS),"tag lost after reload");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void tagFilter(GameTestHelper test) {
        var slip = new ItemStack(cts.yblk.cts.registry.ModItems.TAG_SLIP.get());
        cts.yblk.cts.item.TagSlipItem.apply(slip,"planks","");
        test.assertTrue(!cts.yblk.cts.item.TagSlipItem.canRoll(slip),"empty filter ignored");
        cts.yblk.cts.item.TagSlipItem.apply(slip,"planks","*");
        test.assertTrue(cts.yblk.cts.item.TagSlipItem.canRoll(slip),"all members missing");
        cts.yblk.cts.item.TagSlipItem.apply(slip,"","*");
        test.assertTrue(!cts.yblk.cts.item.TagSlipItem.canRoll(slip),"cleared tag survived");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void fixedSlots(GameTestHelper test) {
        test.setBlock(POS, ModBlocks.CHEST.get());
        var chest = (CanStashBlockEntity) test.getBlockEntity(POS);
        chest.placeTemplate(0, new ItemStack(cts.yblk.cts.registry.ModItems.TAG_SLIP.get()));
        test.assertTrue(!chest.isConfigured(), "empty tag started stash");
        chest.placeTemplate(0, new ItemStack(Items.APPLE));
        var saved = chest.saveWithoutMetadata();
        saved.getCompound("Template").putInt("Size", -1);
        chest.load(saved);
        test.assertTrue(chest.getTemplate().getSlots() == CanStashBlockEntity.SLOT_COUNT
                && chest.getTemplate().getStackInSlot(0).is(Items.APPLE), "broken template migration");
        test.succeed();
    }
}
