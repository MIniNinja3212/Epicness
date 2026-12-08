package com.advmultiplier;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Per-world, per-player progress. */
public class MultiplierData extends SavedData {
    public static final int MAX_MULTIPLIER = 256;
    private static final String NAME = "advmultiplier_players";

    private final Map<UUID, Integer> counts = new HashMap<>();
    private final Map<UUID, Integer> fishIndex = new HashMap<>();

    public static MultiplierData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(MultiplierData::new, MultiplierData::load, null), NAME);
    }

    private static MultiplierData load(CompoundTag tag, HolderLookup.Provider registries) {
        MultiplierData data = new MultiplierData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            UUID id = entry.getUUID("id");
            data.counts.put(id, entry.getInt("count"));
            data.fishIndex.put(id, entry.getInt("fish"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Set<UUID> ids = new HashSet<>(counts.keySet());
        ids.addAll(fishIndex.keySet());
        ListTag list = new ListTag();
        for (UUID id : ids) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            entry.putInt("count", counts.getOrDefault(id, 0));
            entry.putInt("fish", fishIndex.getOrDefault(id, 0));
            list.add(entry);
        }
        tag.put("players", list);
        return tag;
    }

    public int getCount(UUID player) {
        return counts.getOrDefault(player, 0);
    }

    /** Adds one advancement for the player and returns their new total. */
    public int addAdvancement(UUID player) {
        int n = getCount(player) + 1;
        counts.put(player, n);
        setDirty();
        return n;
    }

    public int multiplier(UUID player) {
        return multiplierFor(getCount(player));
    }

    /** Returns the current fishing-loot index for the player and moves them to the next one. */
    public int nextFishIndex(UUID player) {
        int size = FishingLoot.size();
        int i = fishIndex.getOrDefault(player, 0) % size;
        fishIndex.put(player, (i + 1) % size);
        setDirty();
        return i;
    }

    /**
     * 0 advancements = x1. 1 advancement = x2. Then it doubles at every 10th advancement
     * (10 = x4, 20 = x8 ...). Capped at 256 (reached at 70 advancements).
     */
    public static int multiplierFor(int advancements) {
        if (advancements <= 0) return 1;
        int doublings = Math.min(1 + advancements / 10, 8);
        return Math.min(MAX_MULTIPLIER, 1 << doublings);
    }

    /** How many more advancements until the next doubling, or -1 if at the cap. */
    public static int advancementsUntilDouble(int advancements) {
        if (multiplierFor(advancements) >= MAX_MULTIPLIER) return -1;
        if (advancements <= 0) return 1;
        return 10 - advancements % 10;
    }
}
