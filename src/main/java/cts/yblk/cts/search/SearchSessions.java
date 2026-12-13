package cts.yblk.cts.search;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import cts.yblk.cts.Cts;
import cts.yblk.cts.blockentity.CanStashBlockEntity;

import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side record of an in-progress container search.
 * Opening the loot is rejected until this timer has elapsed.
 */
@Mod.EventBusSubscriber(modid = Cts.MODID)
public final class SearchSessions {
    private static final int STALE_TICKS = 40;
    private static final Map<UUID, Active> ACTIVE = new ConcurrentHashMap<>();

    private SearchSessions() {
    }

    public static void start(ServerPlayer player, BlockPos inventory) {
        if (!(player.level().getBlockEntity(inventory) instanceof CanStashBlockEntity stash)) {
            return;
        }
        int required = Math.max(1, stash.getEffectiveSearchSeconds() * 20);
        ACTIVE.put(player.getUUID(), new Active(stash, inventory.immutable(), player.serverLevel().getGameTime(), required));
    }

    public static void stop(ServerPlayer player) {
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) {
            return;
        }
        // Releasing early cancels the search. Finishing (or the stop packet racing
        // the open packet) must keep the session so the container can still open.
        long elapsed = player.serverLevel().getGameTime() - active.startTick;
        if (elapsed < active.requiredTicks) {
            ACTIVE.remove(player.getUUID());
        }
    }

    public static boolean allowOpen(ServerPlayer player, BlockPos inventory) {
        Active active = ACTIVE.get(player.getUUID());
        if (active == null || !active.pos.equals(inventory) || active.stash.isRemoved()
                || active.stash.getLevel() != player.level()) {
            return false;
        }
        if (player.distanceToSqr(Vec3.atCenterOf(inventory)) > 64.0D) {
            ACTIVE.remove(player.getUUID());
            return false;
        }
        long elapsed = player.serverLevel().getGameTime() - active.startTick;
        if (elapsed < active.requiredTicks) {
            return false;
        }
        ACTIVE.remove(player.getUUID());
        return true;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        ACTIVE.entrySet().removeIf(entry -> {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            Active active = entry.getValue();
            return player == null || active.stash.isRemoved() || player.level() != active.stash.getLevel()
                    || player.level().getGameTime() - active.startTick > active.requiredTicks + STALE_TICKS
                    || player.distanceToSqr(Vec3.atCenterOf(active.pos)) > 64.0D;
        });
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppingEvent event) {
        ACTIVE.clear();
    }

    private static final class Active {
        private final CanStashBlockEntity stash;
        private final BlockPos pos;
        private final long startTick;
        private final int requiredTicks;

        private Active(CanStashBlockEntity stash, BlockPos pos, long startTick, int requiredTicks) {
            this.stash = stash;
            this.pos = pos;
            this.startTick = startTick;
            this.requiredTicks = requiredTicks;
        }
    }
}
