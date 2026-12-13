package cts.yblk.cts.menu;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Shared by the server's loot placement and both sides of the survival menu. */
public enum StashLayout {
    CHEST("generic_54", 9, 3, 8, 18, 85, 168),
    DISPENSER("dispenser", 3, 3, 62, 17, 84, 166),
    HOPPER("hopper", 5, 1, 44, 20, 51, 133),
    SHULKER("shulker_box", 9, 3, 8, 18, 84, 166);

    public final ResourceLocation texture;
    public final int slots, inventoryY, height;
    private final int columns, x, y;

    StashLayout(String texture, int columns, int rows, int x, int y, int inventoryY, int height) {
        this.texture = new ResourceLocation("textures/gui/container/" + texture + ".png");
        this.columns = columns;
        this.slots = columns * rows;
        this.x = x;
        this.y = y;
        this.inventoryY = inventoryY;
        this.height = height;
    }

    public int slotX(int index) {
        return x + index % columns * 18;
    }

    public int slotY(int index) {
        return y + index / columns * 18;
    }

    public static StashLayout original(BlockState state) {
        if (state.getBlock() instanceof DispenserBlock) return DISPENSER; // Includes droppers.
        if (state.getBlock() instanceof HopperBlock) return HOPPER;
        if (state.getBlock() instanceof ShulkerBoxBlock) return SHULKER;
        return CHEST;
    }
}
