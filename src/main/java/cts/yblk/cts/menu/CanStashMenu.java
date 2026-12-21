package cts.yblk.cts.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.SlotItemHandler;
import cts.yblk.cts.blockentity.CanStashBlockEntity;
import cts.yblk.cts.block.CanStashBlock;
import cts.yblk.cts.registry.ModMenus;

public class CanStashMenu extends AbstractContainerMenu {
    private final CanStashBlockEntity stash;
    public final StashLayout layout;
    private final int[] timers = new int[2];

    public CanStashMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, menuFromPos(inventory, data.readBlockPos()), data.readEnum(StashLayout.class));
    }

    public CanStashMenu(int id, Inventory inventory, CanStashBlockEntity stash) {
        this(id, inventory, stash, stash.layout());
    }

    private CanStashMenu(int id, Inventory inventory, CanStashBlockEntity stash, StashLayout layout) {
        super(ModMenus.CAN_STASH.get(), id);
        this.stash = stash;
        this.layout = layout;
        this.addDataSlots(new ContainerData() {
            @Override
            public int get(int index) {
                if (index == 4) return stash.isAirdropArmed() ? 1 : 0;
                int ticks = index < 2 ? stash.cooldownFor(inventory.player) : stash.getAirdropDespawnTicks();
                return (ticks >>> (16 * (index & 1))) & 0xffff;
            }

            @Override
            public void set(int index, int value) {
                if (!inventory.player.level().isClientSide) return;
                if (index == 4) {
                    stash.setAirdropArmedClient(value != 0);
                    return;
                }
                int shift = 16 * (index & 1);
                int timer = index / 2;
                timers[timer] = (timers[timer] & ~(0xffff << shift)) | ((value & 0xffff) << shift);
            }

            @Override
            public int getCount() {
                return 5;
            }
        });
        var contents = inventory.player.level().isClientSide
                ? new net.minecraftforge.items.ItemStackHandler(layout.slots) : stash.contentsFor(inventory.player);
        for (int i = 0; i < layout.slots; i++) {
            addSlot(new SlotItemHandler(contents, i, layout.slotX(i), layout.slotY(i)));
        }
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, layout.inventoryY + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, layout.inventoryY + 58));
        }
    }

    private static CanStashBlockEntity menuFromPos(Inventory inventory, BlockPos pos) {
        if (inventory.player.level().getBlockEntity(pos) instanceof CanStashBlockEntity found) {
            return found;
        }
        throw new IllegalStateException("Can stash missing at " + pos);
    }

    @Override public void removed(Player player) {
        super.removed(player);
        stash.finishClue(player);
    }

    public int getCooldownTicks() {
        return timers[0];
    }

    public int getAirdropDespawnTicks() {
        return timers[1];
    }

    public boolean isAirdrop() {
        return stash.isAirdropArmed();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < layout.slots) {
            if (!this.moveItemStackTo(stack, layout.slots, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, layout.slots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return !stash.isRemoved() && stash.getLevel() != null
                && CanStashBlock.isSearchable(stash.getLevel().getBlockState(stash.getBlockPos()))
                && player.distanceToSqr(Vec3.atCenterOf(stash.getBlockPos())) <= 64.0D;
    }
}
