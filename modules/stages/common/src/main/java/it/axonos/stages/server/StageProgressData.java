package it.axonos.stages.server;

import it.axonos.stages.AxonStagesCommon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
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

    private static final SavedDataType<StageProgressData> TYPE = new SavedDataType<>(AxonStagesCommon.id("progress"),
        StageProgressData::new, CompoundTag.CODEC.xmap(StageProgressData::load, StageProgressData::save), null);

    private final Set<String> global = new TreeSet<>();
    private final Map<UUID, PlayerProgress> players = new HashMap<>();

    public static StageProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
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

    static StageProgressData load(CompoundTag tag) {
        StageProgressData data = new StageProgressData();
        readStrings(tag.getListOrEmpty("global"), data.global);
        CompoundTag players = tag.getCompoundOrEmpty("players");
        for (String key : players.keySet()) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            CompoundTag entry = players.getCompoundOrEmpty(key);
            PlayerProgress progress = data.player(uuid);
            readStrings(entry.getListOrEmpty("unlocked"), progress.unlocked);
            CompoundTag counters = entry.getCompoundOrEmpty("counters");
            for (String counter : counters.keySet()) {
                progress.counters.put(counter, counters.getIntOr(counter, 0));
            }
        }
        return data;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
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
            list.getString(i).ifPresent(into::add);
        }
    }

    private static ListTag writeStrings(Set<String> values) {
        ListTag list = new ListTag();
        values.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }
}
