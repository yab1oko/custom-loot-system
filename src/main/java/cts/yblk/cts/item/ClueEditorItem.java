package cts.yblk.cts.item;

import cts.yblk.cts.block.ShelvingBlock;
import cts.yblk.cts.blockentity.CanStashBlockEntity;
import cts.yblk.cts.clue.ClueData;
import cts.yblk.cts.network.CluePacket;
import cts.yblk.cts.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;

public class ClueEditorItem extends Item {
    public ClueEditorItem() { super(new Properties().stacksTo(1)); }

    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level world = context.getLevel();
        if (context.getPlayer() == null || !context.getPlayer().isCreative()) return InteractionResult.FAIL;
        if (context.getPlayer() instanceof ServerPlayer player) {
            var pos = ShelvingBlock.inventoryPos(world, context.getClickedPos());
            if (world.getBlockEntity(pos) instanceof CanStashBlockEntity stash && !stash.isAirdropArmed()) {
                var clue = ClueData.get(player.serverLevel()).settings(pos);
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CluePacket(pos, clue));
            } else player.displayClientMessage(Component.translatable("gui.cts.clue.target"), true);
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("gui.cts.clue.target").withStyle(ChatFormatting.GRAY));
    }
}
