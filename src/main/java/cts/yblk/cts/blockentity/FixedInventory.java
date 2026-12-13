package cts.yblk.cts.blockentity;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.items.ItemStackHandler;

final class FixedInventory {
    private FixedInventory() {}

    // Forge normally trusts the saved Size, but these menus have fixed slot indices.
    static void load(ItemStackHandler handler, CompoundTag saved) {
        if (saved.getInt("Size") != handler.getSlots()) {
            saved = saved.copy();
            saved.putInt("Size", handler.getSlots());
        }
        handler.deserializeNBT(saved);
    }
}
