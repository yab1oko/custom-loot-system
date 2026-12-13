package cts.yblk.cts.blockentity;

import cts.yblk.cts.menu.StashLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class ConvertedContainerBlockEntity extends CanStashBlockEntity {
    // Kept only in this world, never in the copied item, library entry or client packet.
    private CompoundTag originalData;
    private boolean originalGui;
    private BlockState mimic = Blocks.BARREL.defaultBlockState();

    public ConvertedContainerBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public BlockState getMimic() {
        return mimic;
    }

    @Override
    public StashLayout layout() {
        return originalGui ? StashLayout.original(mimic) : StashLayout.CHEST;
    }

    public CompoundTag originalData() {
        return originalData == null ? null : originalData.copy();
    }

    public void setMimic(BlockState mimic, boolean originalGui, CompoundTag originalData) {
        this.originalData = originalData;
        this.originalGui = originalGui;
        this.mimic = mimic == null ? Blocks.BARREL.defaultBlockState() : mimic;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public Component getDisplayName() {
        return mimic.getBlock().getName();
    }

    @Override
    public void saveToItem(ItemStack stack) {
        super.saveToItem(stack);
        CompoundTag tag = BlockItem.getBlockEntityData(stack);
        if (tag == null) {
            tag = new CompoundTag();
        }
        tag.putBoolean("OriginalGui", originalGui);
        tag.put("Mimic", NbtUtils.writeBlockState(mimic));
        BlockItem.setBlockEntityData(stack, getType(), tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (originalData != null) tag.put("OriginalData", originalData.copy());
        tag.putBoolean("OriginalGui", originalGui);
        tag.put("Mimic", NbtUtils.writeBlockState(mimic));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putBoolean("OriginalGui", originalGui);
        tag.put("Mimic", NbtUtils.writeBlockState(mimic));
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        originalData = tag.contains("OriginalData", 10) ? tag.getCompound("OriginalData").copy() : null;
        super.load(tag);
        originalGui = tag.getBoolean("OriginalGui");
        if (tag.contains("Mimic", 10)) {
            var lookup = level != null
                    ? level.holderLookup(Registries.BLOCK)
                    : BuiltInRegistries.BLOCK.asLookup();
            mimic = NbtUtils.readBlockState(lookup, tag.getCompound("Mimic"));
        }
    }
}
