package it.axonos.stages.server;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;


public final class StageProgressData extends SavedData {

    public static final class PlayerProgress {
        final Set<String> unlocked = new TreeSet<>();
        final Map<String, Integer> counters = new HashMap<>();
    }

    private static final String NAME = "axonos_stages";

    private final Set<String> global = new TreeSet<>();
    private final Map<UUID, PlayerProgress> players = new HashMap<>();

    public static StageProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(StageProgressData::new, StageProgressData::load, null), NAME);
    }

    Set<String> global() {
        return global;
    }

    @Nullable
    PlayerProgress find(UUID player) {
        return players.get(player);
    }

    PlayerProgress player(UUID player) {
        return players.computeIfAbsent(player, id -> new PlayerProgress());
    }

    Iterable<PlayerProgress> allPlayers() {
        return players.values();
    }

    static StageProgressData load(CompoundTag tag, HolderLookup.Provider registries) {
        StageProgressData data = new StageProgressData();
        readStrings(tag.getList("global", Tag.TAG_STRING), data.global);
        CompoundTag players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            CompoundTag entry = players.getCompound(key);
            PlayerProgress progress = data.player(uuid);
            readStrings(entry.getList("unlocked", Tag.TAG_STRING), progress.unlocked);
            CompoundTag counters = entry.getCompound("counters");
            for (String counter : counters.getAllKeys()) {
                progress.counters.put(counter, counters.getInt(counter));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("global", writeStrings(global));
        CompoundTag entries = new CompoundTag();
        players.forEach((uuid, progress) -> {
            if (progress.unlocked.isEmpty() && progress.counters.isEmpty()) {
                return;
            }
            CompoundTag entry = new CompoundTag();
            entry.put("unlocked", writeStrings(progress.unlocked));
            CompoundTag counters = new CompoundTag();
            progress.counters.forEach(counters::putInt);
            entry.put("counters", counters);
            entries.put(uuid.toString(), entry);
        });
        tag.put("players", entries);
        return tag;
    }

    private static void readStrings(ListTag list, Set<String> into) {
        for (int i = 0; i < list.size(); i++) {
            into.add(list.getString(i));
        }
    }

    private static ListTag writeStrings(Set<String> values) {
        ListTag list = new ListTag();
        values.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }
}
