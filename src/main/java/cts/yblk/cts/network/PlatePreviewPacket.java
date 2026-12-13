package cts.yblk.cts.network;

import cts.yblk.cts.blockentity.LootPlateBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PlatePreviewPacket(BlockPos pos) {
    public static void encode(PlatePreviewPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos);
    }

    public static PlatePreviewPacket decode(FriendlyByteBuf buf) {
        return new PlatePreviewPacket(buf.readBlockPos());
    }

    public static void handle(PlatePreviewPacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> {
            var player = context.getSender();
            if (player != null && packet.pos.closerToCenterThan(player.position(), 65)
                    && player.level().hasChunkAt(packet.pos)
                    && player.level().getBlockEntity(packet.pos) instanceof LootPlateBlockEntity plate
                    && plate.isPerPlayerLoot()) {
                plate.sendPreview(player);
            }
        });
        context.setPacketHandled(true);
    }
}
