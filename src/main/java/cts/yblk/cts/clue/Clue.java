package cts.yblk.cts.clue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;

/** Map author settings. Chance is stored in hundredths of one percent. */
public record Clue(String title, String text, String sources, int chance, int radius,
                   String group, int count, int days, boolean locked) {
    public static final Clue DEFAULT = new Clue("", "", "yblk_zombies:infected_zombie,minecraft:zombie",
            40, 500, "", 1, 3, false);

    public boolean valid() {
        if (title.isBlank() || title.length() > 48 || text.isBlank() || text.length() > 512
                || sources.isBlank() || sources.length() > 256 || group.length() > 32
                || chance < 1 || chance > 10000 || radius < 0 || radius > 30000000
                || count < 1 || count > 999 || days < 1 || days > 999) return false;
        for (String id : sources.split(",", -1)) {
            if (!id.trim().contains(":") || ResourceLocation.tryParse(id.trim()) == null) return false;
        }
        return true;
    }

    public boolean matches(ResourceLocation type, Vec3 origin, BlockPos pos) {
        double x = origin.x - pos.getX() - .5, z = origin.z - pos.getZ() - .5;
        if (radius > 0 && x*x + z*z > (double)radius * radius) return false;
        for (String id : sources.split(",")) if (id.trim().equals(type.toString())) return true;
        return false;
    }

    public CompoundTag write() {
        var tag = new CompoundTag();
        tag.putString("Title", title);
        tag.putString("Text", text);
        tag.putString("Sources", sources);
        tag.putInt("Chance", chance);
        tag.putInt("Radius", radius);
        tag.putString("Group", group);
        tag.putInt("Count", count);
        tag.putInt("Days", days);
        tag.putBoolean("Locked", locked);
        return tag;
    }

    public static Clue read(CompoundTag tag) {
        return new Clue(tag.getString("Title").trim(), tag.getString("Text").trim(),
                tag.getString("Sources").trim(), tag.getInt("Chance"), tag.getInt("Radius"),
                tag.getString("Group").trim(), tag.getInt("Count"), tag.getInt("Days"), tag.getBoolean("Locked"));
    }
}
