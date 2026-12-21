package cts.yblk.cts.network;

import cts.yblk.cts.blockentity.CanStashBlockEntity;
import cts.yblk.cts.client.ClueEditorScreen;
import cts.yblk.cts.clue.Clue;
import cts.yblk.cts.clue.ClueData;
import cts.yblk.cts.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Server opens the editor with the current settings. Client submits an edit or unlink. */
public record CluePacket(BlockPos pos, Clue clue, Status status) {
    public enum Status { EDIT, SAVED, REMOVED, CONFIGURE, CONFLICT }

    public CluePacket(BlockPos pos, Clue clue) { this(pos, clue, Status.EDIT); }


    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(status);
        buf.writeNbt(clue == null ? null : clue.write());
    }

    public static CluePacket decode(FriendlyByteBuf buf) {
        var pos = buf.readBlockPos();
        Status status = buf.readEnum(Status.class);
        var tag = buf.readNbt();
        return new CluePacket(pos, tag == null ? null : Clue.read(tag), status);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        var ctx = supplier.get();
        ctx.enqueueWork(() -> {
            var player = ctx.getSender();
            if (player == null) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClueEditorScreen.receive(this));
                return;
            }
            var world = player.serverLevel();
            if (status != Status.EDIT || !player.isCreative() || !player.isHolding(ModItems.CLUE_EDITOR.get())
                    || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64 || !world.hasChunkAt(pos)
                    || !(world.getBlockEntity(pos) instanceof CanStashBlockEntity stash) || stash.isAirdropArmed()) return;
            var index = ClueData.get(world);
            Status result;
            if (clue == null) {
                index.forget(pos);
                result = Status.REMOVED;
            } else if (!clue.valid() || !stash.isConfigured()) {
                result = Status.CONFIGURE;
            } else result = index.bind(pos, clue, stash.isPerPlayerLoot()) ? Status.SAVED : Status.CONFLICT;
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CluePacket(pos, null, result));
            if (result == Status.REMOVED || result == Status.SAVED) {
                player.displayClientMessage(Component.translatable("gui.cts.clue." + result.name().toLowerCase(java.util.Locale.ROOT)), true);
            }
        });
        ctx.setPacketHandled(true);
    }
}
