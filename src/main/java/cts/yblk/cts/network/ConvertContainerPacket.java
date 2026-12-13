package cts.yblk.cts.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import cts.yblk.cts.block.CanStashBlock;
import cts.yblk.cts.block.ConvertedContainerBlock;
import cts.yblk.cts.blockentity.CanStashBlockEntity;
import cts.yblk.cts.blockentity.ConvertedContainerBlockEntity;
import cts.yblk.cts.item.ConversionWandItem;
import cts.yblk.cts.registry.ModBlocks;

import java.util.function.Supplier;

public class ConvertContainerPacket {
    private final BlockPos pos;
    private final boolean revert;
    private final boolean originalGui;

    public ConvertContainerPacket(BlockPos pos, boolean revert, boolean originalGui) {
        this.originalGui = originalGui;
        this.pos = pos;
        this.revert = revert;
    }

    public static void encode(ConvertContainerPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos);
        buf.writeBoolean(packet.revert);
        buf.writeBoolean(packet.originalGui);
    }

    public static ConvertContainerPacket decode(FriendlyByteBuf buf) {
        return new ConvertContainerPacket(buf.readBlockPos(), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(ConvertContainerPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !player.getAbilities().instabuild) {
                return;
            }
            if (player.distanceToSqr(Vec3.atCenterOf(packet.pos)) > 64.0D) {
                return;
            }
            Level level = player.level();
            BlockState state = level.getBlockState(packet.pos);
            if (packet.revert) {
                revert(level, packet.pos, state, player);
            } else {
                convert(level, packet.pos, state, player, packet.originalGui);
            }
        });
        context.setPacketHandled(true);
    }

    static void convert(Level level, BlockPos pos, BlockState state, ServerPlayer player, boolean originalGui) {
        if (!ConversionWandItem.canConvert(level, pos, state)) {
            player.displayClientMessage(Component.translatable("gui.cts.convert_invalid"), true);
            return;
        }
        BlockEntity old = level.getBlockEntity(pos);
        if (!(old instanceof Container container)) return;
        CompoundTag original = old.saveWithoutMetadata().copy();
        ResourceLocation lootTable = lootTableOf(old, original);
        ItemStack[] preserved = lootTable == null ? snapshotItems(container) : null;

        if (lootTable == null && preserved == null) {
            player.displayClientMessage(Component.translatable("gui.cts.convert_overflow"), true);
            return;
        }

        Direction facing = ConvertedContainerBlock.facingFrom(state);
        BlockState converted = ModBlocks.CONVERTED_CONTAINER.get().defaultBlockState()
                .setValue(CanStashBlock.FACING, facing)
                .setValue(CanStashBlock.LOOTED, false);
        // Detach the original inventory before vanilla onRemove can unpack or scatter loot.
        level.removeBlockEntity(pos);
        if (!level.setBlock(pos, converted, Block.UPDATE_ALL)
                || !(level.getBlockEntity(pos) instanceof ConvertedContainerBlockEntity entity)) {
            restore(level, pos, state, original);
            player.displayClientMessage(Component.translatable("gui.cts.convert_invalid"), true);
            return;
        }
        entity.setMimic(state, originalGui, original);

        boolean openConfig = false;
        if (lootTable != null) {
            entity.applySettings(CanStashBlockEntity.Mode.LOOT_TABLE, lootTable.toString(),
                    entity.getRespawnSeconds(), entity.getSearchSeconds(), false);
        } else if (preserved.length > 0) {
            entity.setMode(CanStashBlockEntity.Mode.ITEMS);
            entity.importTemplates(preserved);
            openConfig = true;
        }

        player.displayClientMessage(Component.translatable("gui.cts.convert_done"), true);
        if (openConfig) {
            NetworkHooks.openScreen(player, entity, pos);
        }
    }

    static void revert(Level level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (!(level.getBlockEntity(pos) instanceof ConvertedContainerBlockEntity entity)) {
            player.displayClientMessage(Component.translatable("gui.cts.convert_invalid"), true);
            return;
        }
        BlockState mimic = entity.getMimic();
        if (mimic.isAir() || !mimic.hasBlockEntity()) {
            player.displayClientMessage(Component.translatable("gui.cts.convert_invalid"), true);
            return;
        }
        CompoundTag prior = entity.saveWithoutMetadata().copy();
        boolean restored;
        try {
            restored = restore(level, pos, mimic, entity.originalData());
        } catch (RuntimeException error) {
            cts.yblk.cts.Cts.LOGGER.error("Failed to restore {} at {}", mimic, pos, error);
            restored = false;
        }
        if (!restored) {
            if (!level.getBlockState(pos).equals(state)) {
                level.removeBlockEntity(pos);
                restore(level, pos, state, prior);
            }
            player.displayClientMessage(Component.translatable("gui.cts.convert_invalid"), true);
            return;
        }
        player.displayClientMessage(Component.translatable("gui.cts.convert_reverted"), true);
    }

    private static ResourceLocation lootTableOf(BlockEntity entity, CompoundTag tag) {
        if (!(entity instanceof RandomizableContainerBlockEntity)) {
            return null;
        }
        if (tag.contains("LootTable", Tag.TAG_STRING)) {
            return ResourceLocation.tryParse(tag.getString("LootTable"));
        }
        return null;
    }

    private static boolean restore(Level level, BlockPos pos, BlockState state, CompoundTag data) {
        if (!level.getBlockState(pos).equals(state) && !level.setBlock(pos, state, Block.UPDATE_CLIENTS)) return false;
        if (data != null) {
            BlockEntity restored = level.getBlockEntity(pos);
            if (restored == null) return false;
            restored.load(data);
            restored.setChanged();
        }
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        level.updateNeighborsAt(pos, state.getBlock());
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
        return true;
    }

    private static ItemStack[] snapshotItems(Container container) {
        int size = container.getContainerSize();
        ItemStack[] stacks = new ItemStack[Math.min(size, CanStashBlockEntity.SLOT_COUNT)];
        java.util.Arrays.fill(stacks, ItemStack.EMPTY);
        int occupied = 0;
        for (int i = 0; i < size; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            if (++occupied > stacks.length) return null;
            int dest = i;
            if (i >= stacks.length) {
                dest = 0;
                while (!stacks[dest].isEmpty()) dest++;
            }
            stacks[dest] = stack.copy();
        }
        return occupied == 0 ? new ItemStack[0] : stacks;
    }
}
