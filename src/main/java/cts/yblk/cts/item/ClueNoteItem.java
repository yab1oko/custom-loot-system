package cts.yblk.cts.item;

import cts.yblk.cts.client.ClueNoteScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.List;

public class ClueNoteItem extends Item {
    public ClueNoteItem() { super(new Properties().stacksTo(1)); }

    @Override public Component getName(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains("Title")
                ? Component.literal(stack.getTag().getString("Title")) : super.getName(stack);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack note = player.getItemInHand(hand);
        if (!note.hasTag() || !note.getTag().contains("Text")) return InteractionResultHolder.pass(note);
        if (level.isClientSide) {
            player.playSound(SoundEvents.BOOK_PAGE_TURN, .85f, .9f);
            ClueNoteScreen.open(note);
        }
        return InteractionResultHolder.sidedSuccess(note, level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, Level world, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("gui.cts.clue.read").withStyle(ChatFormatting.GRAY));
        if (stack.hasTag() && stack.getTag().getBoolean("Locked"))
            lines.add(Component.translatable("gui.cts.clue.keep").withStyle(ChatFormatting.GOLD));
    }
}
