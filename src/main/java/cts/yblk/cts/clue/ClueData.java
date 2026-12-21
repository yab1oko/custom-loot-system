package cts.yblk.cts.clue;

import cts.yblk.cts.Cts;
import cts.yblk.cts.blockentity.CanStashBlockEntity;
import cts.yblk.cts.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** One index per dimension. Never load a target chunk when rolling a note. */
@Mod.EventBusSubscriber(modid = Cts.MODID)
public final class ClueData extends SavedData {
    private static final UUID SHARED = new UUID(0, 0);
    private final Map<BlockPos, Site> sites = new LinkedHashMap<>();
    private final long seed;

    public static ClueData get(ServerLevel world) {
        return world.getDataStorage().computeIfAbsent(ClueData::load,
                () -> new ClueData(world.random.nextLong()), "cts_clues");
    }

    ClueData(long seed) { this.seed = seed; }

    private static final class Site {
        final BlockPos pos;
        final Clue clue;
        final boolean personal;
        boolean disabled;
        final Map<UUID, Visit> visits = new HashMap<>();

        Site(BlockPos pos, Clue clue, boolean personal) {
            this.pos = pos.immutable();
            this.clue = clue;
            this.personal = personal;
        }

        UUID owner(UUID player) { return personal ? player : SHARED; }
        Visit visit(UUID player) { return visits.get(owner(player)); }
    }

    // Before opening, the token pins a location. After opening, the remaining
    // stock stays accessible until empty. Then CTS owns the refill deadline.
    private record Visit(UUID token, long issued, boolean opened, long readyAt, boolean partial) {
        boolean pinned() { return !opened; }
        boolean available(long now) { return !opened || readyAt >= 0 && readyAt <= now; }
    }

    public Clue settings(BlockPos pos) {
        Site site = sites.get(pos);
        return site == null ? null : site.clue;
    }

    public void forget(BlockPos pos) {
        if (sites.remove(pos) != null) setDirty();
    }

    public boolean bind(BlockPos pos, Clue clue, boolean personal) {
        if (!clue.valid()) return false;
        if (!clue.group().isEmpty()) {
            for (Site other : sites.values()) {
                if (other.pos.equals(pos) || !other.clue.group().equals(clue.group())) continue;
                if (other.clue.count() != clue.count() || other.clue.days() != clue.days()
                        || other.personal != personal) return false;
            }
        }
        var site = new Site(pos, clue, personal);
        Site old = sites.put(site.pos, site);
        if (old != null && old.personal == personal) site.visits.putAll(old.visits);
        setDirty();
        return true;
    }

    /** Reflect edits to existing CTS loot without losing the map author's text. */
    public void syncTemplate(CanStashBlockEntity stash) {
        Site site = sites.get(stash.getBlockPos());
        if (site != null && site.disabled == stash.isConfigured()) {
            site.disabled = !site.disabled;
            setDirty();
        }
    }

    private Set<Site> active(UUID player, long day) {
        var selected = new LinkedHashSet<Site>();
        var pools = new LinkedHashMap<String, List<Site>>();
        for (Site site : sites.values()) {
            if (site.disabled) continue;
            if (site.clue.group().isEmpty()) selected.add(site);
            else pools.computeIfAbsent(site.clue.group(), key -> new ArrayList<>()).add(site);
        }
        for (var pool : pools.values()) {
            Clue group = pool.get(0).clue;
            // Keep selection stable across restarts and independent of chunk load order.
            Collections.shuffle(pool, new Random(seed ^ ((long)group.group().hashCode() << 32)
                    ^ (day / group.days() * 0x9E3779B97F4A7C15L)));
            int left = group.count();
            for (Site site : pool) {
                Visit v = site.visit(player);
                if (v != null && v.pinned()) {
                    selected.add(site);
                    left--;
                }
            }
            for (Site site : pool) {
                if (left <= 0) break;
                if (selected.add(site)) left--;
            }
        }
        return selected;
    }

    Set<BlockPos> activePositions(UUID player, long day) {
        Set<BlockPos> positions = new HashSet<>();
        for (Site site : active(player, day)) positions.add(site.pos);
        return positions;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void drops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel world)
                || !event.isRecentlyHit() || !(mob.getKillCredit() instanceof ServerPlayer player)
                || player.isCreative() || player.isSpectator()
                || !world.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        var index = get(world);
        if (index.sites.isEmpty()) return;
        ItemStack note = index.roll(player, BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()),
                mob.position(), world.getGameTime(), day(world), world.random);
        if (!note.isEmpty()) {
            var drop = new ItemEntity(world, mob.getX(), mob.getY() + .25, mob.getZ(), note);
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
    }

    private static long day(ServerLevel world) {
        return Math.max(0, world.getServer().overworld().getDayTime()) / 24000L;
    }

    // Select one eligible destination first. Adding sites never multiplies the drop rate.
    ItemStack roll(Player player, ResourceLocation type, Vec3 origin, long now, long day, RandomSource random) {
        Site choice = null;
        int n = 0;
        for (Site site : active(player.getUUID(), day)) {
            if (!site.clue.matches(type, origin, site.pos)) continue;
            Visit visit = site.visit(player.getUUID());
            if (visit != null && (!visit.available(now) || visit.pinned()
                    && (now - visit.issued < 24000 || carries(player, visit.token)))) continue;
            if (random.nextInt(++n) == 0) choice = site;
        }
        if (choice == null || random.nextInt(10000) >= choice.clue.chance()) return ItemStack.EMPTY;
        Visit last = choice.visit(player.getUUID());
        // A replacement for a lost note does not invalidate another player's copy.
        UUID token = last != null && last.pinned() ? last.token : UUID.randomUUID();
        choice.visits.put(choice.owner(player.getUUID()), new Visit(token, now, false, 0, false));
        setDirty();
        var note = new ItemStack(ModItems.CLUE_NOTE.get());
        var tag = note.getOrCreateTag();
        tag.putUUID("ClueId", token);
        tag.putString("Title", choice.clue.title());
        tag.putString("Text", choice.clue.text());
        tag.putBoolean("Locked", choice.clue.locked());
        return note;
    }

    private static boolean carries(Player player, UUID token) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.CLUE_NOTE.get()) && stack.hasTag() && stack.getTag().hasUUID("ClueId")
                    && token.equals(stack.getTag().getUUID("ClueId"))) return true;
        }
        return false;
    }

    public boolean allows(ServerPlayer player, BlockPos pos) {
        Site site = sites.get(pos);
        if (site == null || player.isCreative()) return true;
        var world = player.serverLevel();
        Visit visit = site.visit(player.getUUID());
        if (visit != null && visit.partial && !visit.available(world.getGameTime())) return true;
        if ((visit != null && !visit.available(world.getGameTime())) ||
                !active(player.getUUID(), day(world)).contains(site)) {
            player.displayClientMessage(Component.translatable("gui.cts.clue.empty"), true);
            return false;
        }
        if (site.clue.locked() && (visit == null || !visit.pinned() || !carries(player, visit.token))) {
            player.displayClientMessage(Component.translatable("gui.cts.clue.need_note"), true);
            return false;
        }
        return true;
    }

    public void opened(Player player, CanStashBlockEntity stash, boolean empty) {
        Site site = sites.get(stash.getBlockPos());
        if (site == null || player.isCreative()) return;
        long next = -1;
        int cooldown = stash.cooldownFor(player);
        if (empty || cooldown > 0 && stash.getRefillMode() == CanStashBlockEntity.RefillMode.REPLACE) {
            next = stash.getRespawnSeconds() == 0 ? Long.MAX_VALUE :
                    player.level().getGameTime() + cooldown;
        }
        site.visits.put(site.owner(player.getUUID()), new Visit(SHARED, 0, true, next, !empty));
        setDirty();
    }

    public void reset(BlockPos pos) {
        Site site = sites.get(pos);
        if (site != null && site.visits.values().removeIf(Visit::opened)) setDirty();
    }

    @Override public CompoundTag save(CompoundTag root) {
        root.putLong("Seed", seed);
        ListTag entries = new ListTag();
        for (Site site : sites.values()) {
            var tag = site.clue.write();
            tag.putLong("Pos", site.pos.asLong());
            tag.putBoolean("Personal", site.personal);
            tag.putBoolean("Disabled", site.disabled);
            var visits = new ListTag();
            site.visits.forEach((owner, v) -> {
                var value = new CompoundTag();
                value.putUUID("Owner", owner);
                value.putUUID("Token", v.token);
                value.putLong("Issued", v.issued);
                value.putBoolean("Opened", v.opened);
                value.putLong("Ready", v.readyAt);
                value.putBoolean("Partial", v.partial);
                visits.add(value);
            });
            tag.put("Visits", visits);
            entries.add(tag);
        }
        root.put("Sites", entries);
        return root;
    }

    static ClueData load(CompoundTag root) {
        var index = new ClueData(root.getLong("Seed"));
        for (Tag entry : root.getList("Sites", Tag.TAG_COMPOUND)) {
            var tag = (CompoundTag)entry;
            Clue clue = Clue.read(tag);
            if (!clue.valid()) continue;
            var site = new Site(BlockPos.of(tag.getLong("Pos")), clue, tag.getBoolean("Personal"));
            site.disabled = tag.getBoolean("Disabled");
            for (Tag raw : tag.getList("Visits", Tag.TAG_COMPOUND)) {
                CompoundTag v = (CompoundTag)raw;
                if (v.hasUUID("Owner") && v.hasUUID("Token"))
                    site.visits.put(v.getUUID("Owner"), new Visit(v.getUUID("Token"), v.getLong("Issued"),
                            v.getBoolean("Opened"), v.getLong("Ready"), v.getBoolean("Partial")));
            }
            index.sites.put(site.pos, site);
        }
        return index;
    }
}
