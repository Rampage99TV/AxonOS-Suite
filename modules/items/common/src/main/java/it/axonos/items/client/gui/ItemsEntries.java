package it.axonos.items.client.gui;

import it.axonos.core.platform.ModInfo;
import it.axonos.core.platform.Services;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.items.DisabledItems;
import it.axonos.items.client.ClientItems;
import it.axonos.items.model.ItemSelector;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;


final class ItemsEntries {

    enum Tab {
        ITEMS("Items"),
        TAGS("Tags"),
        MODS("Mods"),
        DISABLED("Disabled");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    record Entry(String target, String name, String detail, ItemStack icon, boolean enabled, boolean missing) {

        boolean matches(String query) {
            String text = name.toLowerCase(Locale.ROOT);
            for (String word : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
                boolean found = word.startsWith("@") && !target.startsWith("@")
                    ? isFrom(word.substring(1)) : target.contains(word) || text.contains(word);
                if (!found) {
                    return false;
                }
            }
            return true;
        }

        private boolean isFrom(String mod) {
            ItemSelector selector = ItemSelector.parse(target);
            if (selector == null || !selector.value().contains(":")) {
                return false;
            }
            String namespace = selector.value().substring(0, selector.value().indexOf(':'));
            return namespace.contains(mod) || modName(namespace).toLowerCase(Locale.ROOT).replace(" ", "").contains(mod);
        }
    }

    private static final Map<String, String> MOD_NAMES = new HashMap<>();

    private ItemsEntries() {
    }

    static List<Entry> load(Tab tab) {
        return switch (tab) {
            case ITEMS -> items();
            case TAGS -> tags();
            case MODS -> mods();
            case DISABLED -> ClientItems.rules().stream().map(ItemsEntries::rule).toList();
        };
    }

    static Tab tabOf(String item) {
        return ClientItems.rules().contains(item) && AxonRegistryHelper.item(item).isEmpty() ? Tab.DISABLED : Tab.ITEMS;
    }

    private static List<Entry> items() {
        return AxonRegistryHelper.allItems().map(item -> {
            ItemStack stack = new ItemStack(item);
            String id = AxonRegistryHelper.itemId(item).toString();
            return new Entry(id, stack.getHoverName().getString(), id, stack, !DisabledItems.contains(item), false);
        }).toList();
    }

    private static List<Entry> tags() {
        Map<String, Entry> result = new TreeMap<>();
        AxonRegistryHelper.allItemTags().forEach(tag -> {
            String target = "#" + tag.location();
            List<Item> members = AxonRegistryHelper.tagItems(tag);
            if (!members.isEmpty()) {
                result.put(target, new Entry(target, target, count(members.size(), "item"), new ItemStack(members.get(0)),
                    !ClientItems.rules().contains(target), false));
            }
        });
        ClientItems.rules().stream().filter(rule -> rule.startsWith("#")).forEach(rule ->
            result.putIfAbsent(rule, new Entry(rule, rule, "Every item disabled", new ItemStack(Items.NAME_TAG), false, false)));
        return new ArrayList<>(result.values());
    }

    private static List<Entry> mods() {
        Map<String, List<Item>> byMod = new TreeMap<>();
        AxonRegistryHelper.allItems().forEach(item ->
            byMod.computeIfAbsent(AxonRegistryHelper.itemId(item).getNamespace(), mod -> new ArrayList<>()).add(item));
        List<Entry> result = new ArrayList<>();
        byMod.forEach((mod, items) -> {
            int disabled = (int) items.stream().filter(DisabledItems::contains).count();
            String detail = disabled == 0 ? count(items.size(), "item") : disabled + " of " + count(items.size(), "item") + " disabled";
            result.add(new Entry("@" + mod, modName(mod), detail, new ItemStack(items.get(0)), disabled < items.size(), false));
        });
        result.sort(Comparator.comparing(entry -> entry.name().toLowerCase(Locale.ROOT)));
        return result;
    }

    private static Entry rule(String rule) {
        ItemSelector selector = ItemSelector.parse(rule);
        if (selector == null) {
            return new Entry(rule, rule, "", new ItemStack(Items.BARRIER), false, true);
        }
        String shown = selector.positive().toString();
        boolean known = true;
        ItemStack icon;
        String name;
        switch (selector.kind()) {
            case ITEM -> {
                icon = AxonRegistryHelper.item(selector.value()).map(ItemStack::new).orElse(ItemStack.EMPTY);
                known = !icon.isEmpty();
                name = known ? icon.getHoverName().getString() : shown;
            }
            case TAG -> {
                List<Item> members = AxonRegistryHelper.tagItems(AxonRegistryHelper.itemTag(ResourceLocation.parse(selector.value())));
                icon = new ItemStack(members.isEmpty() ? Items.NAME_TAG : members.get(0));
                name = shown;
            }
            default -> {
                icon = AxonRegistryHelper.allItems().filter(item -> AxonRegistryHelper.itemId(item).getNamespace().equals(selector.value()))
                    .findFirst().map(ItemStack::new).orElse(ItemStack.EMPTY);
                known = !icon.isEmpty();
                name = "Everything from " + modName(selector.value());
            }
        }
        String detail = !known ? "Not in this modpack" : selector.negated() ? "Always kept" : name.equals(shown) ? "" : shown;
        return new Entry(rule, name, detail, known ? icon : new ItemStack(Items.BARRIER), selector.negated(), !known);
    }

    private static String modName(String mod) {
        if (MOD_NAMES.isEmpty()) {
            for (ModInfo info : Services.PLATFORM.getLoadedMods()) {
                MOD_NAMES.put(info.modId(), info.displayName());
            }
        }
        return MOD_NAMES.getOrDefault(mod, mod);
    }

    private static String count(int amount, String noun) {
        return amount + " " + noun + (amount == 1 ? "" : "s");
    }
}
