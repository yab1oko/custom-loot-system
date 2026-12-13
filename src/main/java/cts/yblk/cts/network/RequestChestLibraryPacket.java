package cts.yblk.cts.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import cts.yblk.cts.library.SavedChestLibrary;

import java.util.function.Supplier;

public class RequestChestLibraryPacket {
    private final java.util.UUID selection;

    public RequestChestLibraryPacket() {
        this(null);
    }

    public RequestChestLibraryPacket(java.util.UUID selection) {
        this.selection = selection;
    }

    public static void encode(RequestChestLibraryPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.selection != null);
        if (packet.selection != null) buf.writeUUID(packet.selection);
    }

    public static RequestChestLibraryPacket decode(FriendlyByteBuf buf) {
        return new RequestChestLibraryPacket(buf.readBoolean() ? buf.readUUID() : null);
    }

    static boolean warnIfFailed(ServerPlayer player, SavedChestLibrary library) {
        if (!library.failed()) return false;
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.cts.library_io_error"), false);
        return true;
    }

    public static void handle(RequestChestLibraryPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !player.getAbilities().instabuild) {
                return;
            }
            SavedChestLibrary library = SavedChestLibrary.get(player.serverLevel());
            warnIfFailed(player, library);
            if (packet.selection != null) {
                library.find(packet.selection).ifPresent(entry ->
                        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                                new SyncChestLibraryPacket(java.util.List.of(entry), true)));
                return;
            }
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new SyncChestLibraryPacket(library.entries()));
        });
        context.setPacketHandled(true);
    }
}
