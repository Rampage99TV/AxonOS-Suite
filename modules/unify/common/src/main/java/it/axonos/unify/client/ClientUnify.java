package it.axonos.unify.client;

import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.unify.model.MaterialGroup;
import it.axonos.unify.model.Unification;
import it.axonos.unify.model.UnifySettings;
import net.minecraft.world.item.Item;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;


public final class ClientUnify {

    private static List<MaterialGroup> groups = List.of();
    private static UnifySettings settings = new UnifySettings();
    private static Set<Item> hidden = Set.of();
    private static Runnable viewer = () -> { };

    private ClientUnify() {
    }

    public static List<MaterialGroup> groups() {
        return groups;
    }

    public static UnifySettings settings() {
        return settings;
    }

    public static Set<Item> hidden() {
        return hidden;
    }

    public static void setViewer(Runnable refresh) {
        viewer = refresh;
    }

    public static void update(List<MaterialGroup> newGroups, UnifySettings newSettings) {
        groups = newGroups;
        settings = newSettings;
        Set<Item> items = Collections.newSetFromMap(new IdentityHashMap<>());
        if (newSettings.hideInViewers) {
            new Unification(newGroups, newSettings.choices).replacements().keySet()
                .forEach(id -> AxonRegistryHelper.item(id).ifPresent(items::add));
        }
        if (!items.equals(hidden)) {
            hidden = items;
            viewer.run();
        }
    }

    public static void clear() {
        groups = List.of();
        settings = new UnifySettings();
        hidden = Set.of();
    }
}
