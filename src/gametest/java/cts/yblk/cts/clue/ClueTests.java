package cts.yblk.cts.clue;

import cts.yblk.cts.blockentity.CanStashBlockEntity;
import cts.yblk.cts.network.CluePacket;
import cts.yblk.cts.registry.ModBlocks;
import cts.yblk.cts.registry.ModItems;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("cts")
@PrefixGameTestTemplate(false)
public class ClueTests {
    private static final ResourceLocation SOURCE = new ResourceLocation("yblk_zombies:infected_zombie");
    private static final Clue LOCKED = new Clue("Третьи ворота", "У стены.\nПод окном.", SOURCE.toString(),
            10000, 25, "garages", 1, 2, true);
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    @GameTest(template = "empty")
    public static void rotation(GameTestHelper h) {
        var player = FakePlayerFactory.getMinecraft(h.getLevel());
        var id = player.getUUID();
        var index = new ClueData(149);
        for (int i=0; i<15; i++) h.assertTrue(index.bind(POS.east(i), LOCKED, true), "bind");
        h.assertTrue(!index.bind(POS.west(), LOCKED, false), "mixed personal and shared");
        var first = index.activePositions(id, 0);
        h.assertTrue(first.size() == 1 && first.equals(index.activePositions(id, 1)), "rotation size/time");
        boolean changed = false;
        for (int day = 2; day <= 20; day+=2) changed |= !first.equals(index.activePositions(id, day));
        h.assertTrue(changed, "seeded rotation never changed");
        var random = RandomSource.create(147);
        Vec3 origin = Vec3.atCenterOf(POS);
        h.assertTrue(index.roll(player, SOURCE, origin.add(60,0,0), 0, 0, random).isEmpty(), "radius");
        h.assertTrue(index.roll(player, new ResourceLocation("minecraft:cow"), origin, 0, 0, random).isEmpty(), "source");
        var note = index.roll(player, SOURCE, origin, 0, 0, random);
        h.assertTrue(note.is(ModItems.CLUE_NOTE.get()) && !note.getTag().contains("Pos"), "note or coordinates");
        var reloaded = ClueData.load(index.save(new CompoundTag()));
        h.assertTrue(reloaded.activePositions(id, 62).equals(first), "pin lost after save");
        h.assertTrue(reloaded.roll(player, SOURCE, origin, 1000, 62, random).isEmpty(), "duplicate");
        var replacement = reloaded.roll(player, SOURCE, origin, 24000, 62, random);
        h.assertTrue(ItemStack.isSameItemSameTags(replacement, note), "lost note recovery");
        var pos = first.iterator().next();
        h.assertTrue(!reloaded.allows(player, pos), "missing note");
        player.getInventory().setItem(7, note);
        try {
            h.assertTrue(reloaded.allows(player, pos), "inventory note rejected");
            h.assertTrue(reloaded.roll(player, SOURCE, origin, 99000, 62, random).isEmpty(), "already held");
        } finally { player.getInventory().setItem(7, ItemStack.EMPTY); }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void clueStock(GameTestHelper h) {
        h.setBlock(POS, ModBlocks.TOOLBOX.get());
        var world = h.getLevel();
        var stash = (CanStashBlockEntity) h.getBlockEntity(POS);
        var pos = stash.getBlockPos();
        var player = FakePlayerFactory.getMinecraft(world);
        var data = ClueData.get(world);
        var clue = new Clue("Запас", "Смотри под лестницей", SOURCE.toString(), 10000, 0, "", 1, 1, false);
        stash.placeTemplate(0, new ItemStack(Items.APPLE));
        stash.applySettings(CanStashBlockEntity.Mode.ITEMS, "", 0, 1, false);
        h.assertTrue(data.bind(pos, clue, false), "bind");
        var random = RandomSource.create(105);
        stash.placeTemplate(0, ItemStack.EMPTY);
        h.assertTrue(data.roll(player, SOURCE, Vec3.ZERO, 3, 0, random).isEmpty(), "empty template");
        stash.placeTemplate(0, new ItemStack(Items.APPLE));
        h.assertTrue(data.activePositions(player.getUUID(), 0).contains(pos), "template not re-enabled");
        data.opened(player, stash, false);
        h.assertTrue(data.allows(player, pos) && data.roll(player, SOURCE, Vec3.ZERO, 4, 1, random).isEmpty(), "partial stock");
        data.opened(player, stash, true);
        h.assertTrue(!data.allows(player, pos), "one-shot reopened");
        h.assertTrue(data.roll(player, SOURCE, Vec3.ZERO, 9000000, 1, random).isEmpty(), "one-shot note");
        stash.forceRefill(player);
        h.assertTrue(data.allows(player, pos), "admin refill");
        stash.applySettings(CanStashBlockEntity.Mode.ITEMS, "", 60, 1, false);
        stash.setCooldownTicks(1200);
        data.opened(player, stash, false);
        var partial = ClueData.load(data.save(new CompoundTag()));
        h.assertTrue(partial.allows(player, pos), "leftovers lost");
        h.assertTrue(partial.roll(player, SOURCE, Vec3.ZERO, world.getGameTime()+1199, 1, random).isEmpty(), "partial roll early");
        h.assertTrue(!partial.roll(player, SOURCE, Vec3.ZERO, world.getGameTime()+1200, 1, random).isEmpty(), "partial roll missing");
        stash.applySettings(CanStashBlockEntity.Mode.ITEMS, "", 60, 1, false, false, CanStashBlockEntity.RefillMode.WHEN_EMPTY);
        data.opened(player, stash, false);
        h.assertTrue(data.roll(player, SOURCE, Vec3.ZERO, world.getGameTime()+1201, 1, random).isEmpty(), "refilled while occupied");
        data.opened(player, stash, true);
        h.assertTrue(data.roll(player, SOURCE, Vec3.ZERO, world.getGameTime()+1199, 1, random).isEmpty(), "early refill");
        h.assertTrue(!data.roll(player, SOURCE, Vec3.ZERO, world.getGameTime()+1200, 1, random).isEmpty(), "refill deadline");
        h.setBlock(POS, net.minecraft.world.level.block.Blocks.AIR);
        h.assertTrue(data.settings(pos) == null, "removed container left clues");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneRollPerKill(GameTestHelper h) {
        var player = FakePlayerFactory.getMinecraft(h.getLevel());
        var record = new Clue("A", "B", SOURCE.toString(), 40, 0, "", 1, 1, false);
        var random = RandomSource.create(98);
        var pool = new ClueData(101);
        for (int i = 0; i < 15; i++) pool.bind(POS.east(i), record, false);
        int drops = 0;
        for (int i = 0; i < 10000; i++) {
            if (!pool.roll(player, SOURCE, Vec3.ZERO, 24001L * i, i, random).isEmpty()) drops++;
        }
        h.assertTrue(drops >= 15 && drops <= 70, "unexpected combined odds " + drops);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void cluePacket(GameTestHelper h) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new CluePacket(POS, LOCKED).encode(buf);
            var decoded = CluePacket.decode(buf);
            h.assertTrue(LOCKED.equals(decoded.clue()) && POS.equals(decoded.pos()), "packet changed");
            new CluePacket(POS, null).encode(buf);
            h.assertTrue(CluePacket.decode(buf).clue() == null, "remove packet");
            var bad = LOCKED.write();
            bad.putInt("Chance", 10001);
            h.assertTrue(!Clue.read(bad).valid(), "odds validation");
            bad = LOCKED.write();
            bad.putString("Sources", "bad id!");
            h.assertTrue(!Clue.read(bad).valid(), "invalid mob");
        } finally { buf.release(); }
        h.succeed();
    }
}
