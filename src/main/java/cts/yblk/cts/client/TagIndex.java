package cts.yblk.cts.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.TreeSet;
import java.util.List;

public final class TagIndex {
    private static List<String> ids;

    private TagIndex() {
    }

    static void invalidate() {
        ids = null;
    }

    public static List<String> ids() {
        if (ids == null || ids.isEmpty()) {
            var found = new TreeSet<String>();
            for (TagKey<Item> key : BuiltInRegistries.ITEM.getTagNames().toList()) {
                found.add(key.location().toString());
            }
            for (TagKey<Block> key : BuiltInRegistries.BLOCK.getTagNames().toList()) {
                found.add(key.location().toString());
            }
            ids = List.copyOf(found);
        }
        return ids;
    }
}
