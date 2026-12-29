package it.axonos.unify.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class MaterialGroups {

    private static final Set<String> FORMS = Set.of(
        "ingots", "nuggets", "storage_blocks", "raw_materials", "gems", "dusts", "small_dusts", "tiny_dusts", "dirty_dusts",
        "plates", "double_plates", "dense_plates", "large_plates", "sheets", "gears", "rods", "long_rods", "bolts", "screws", "rings",
        "wires", "fine_wires", "coils", "foils", "sheetmetals", "coins", "clumps", "crystals", "shards", "crushed_raw_materials",
        "crushed_ores");

    private static final Set<String> MIXED = Set.of("c:rods/wooden", "c:rods/all_metal", "c:gems/all", "c:plates/all_metal");

    private MaterialGroups() {
    }

    public static boolean isMaterialTag(String tag) {
        if (!tag.startsWith("c:") || MIXED.contains(tag)) {
            return false;
        }
        String path = tag.substring(2);
        int slash = path.indexOf('/');
        return slash > 0 && slash == path.lastIndexOf('/') && slash < path.length() - 1
            && FORMS.contains(path.substring(0, slash));
    }

    public static List<MaterialGroup> find(Map<String, ? extends Collection<String>> tags) {
        List<MaterialGroup> groups = new ArrayList<>();
        tags.forEach((tag, items) -> {
            if (isMaterialTag(tag)) {
                List<String> distinct = new LinkedHashSet<>(items).stream().filter(item -> !item.equals("minecraft:air")).sorted(ITEM_ORDER).toList();
                if (distinct.stream().map(MaterialGroup::namespace).distinct().count() > 1) {
                    groups.add(new MaterialGroup(tag, distinct));
                }
            }
        });
        groups.sort(Comparator.comparing(MaterialGroup::material).thenComparing(MaterialGroup::form));
        return groups;
    }

    public static final Comparator<String> ITEM_ORDER = Comparator
        .comparing((String item) -> !item.startsWith("minecraft:")).thenComparing(Comparator.naturalOrder());

    public static Map<String, Integer> countByMod(Collection<MaterialGroup> groups) {
        Map<String, Integer> counts = new HashMap<>();
        for (MaterialGroup group : groups) {
            group.items().stream().map(MaterialGroup::namespace).distinct().forEach(mod -> counts.merge(mod, 1, Integer::sum));
        }
        return counts;
    }

    public static boolean isClearCut(MaterialGroup group) {
        return group.items().stream().map(MaterialGroup::namespace).distinct().count() == group.items().size();
    }

    public static String suggest(MaterialGroup group, Map<String, Integer> countByMod) {
        return group.items().stream().min(Comparator
            .comparing((String item) -> !item.startsWith("minecraft:"))
            .thenComparing(item -> -countByMod.getOrDefault(MaterialGroup.namespace(item), 0))
            .thenComparing(Comparator.naturalOrder())).orElseThrow();
    }
}
