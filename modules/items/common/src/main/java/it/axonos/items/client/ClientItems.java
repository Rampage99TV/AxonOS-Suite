package it.axonos.items.client;

import it.axonos.items.DisabledItems;

import java.util.List;


public final class ClientItems {

    private static List<String> rules = List.of();
    private static boolean deleteOwned;

    private ClientItems() {
    }

    public static List<String> rules() {
        return rules;
    }

    public static boolean deleteOwned() {
        return deleteOwned;
    }

    static void set(List<String> newRules, boolean newDeleteOwned) {
        rules = List.copyOf(newRules);
        deleteOwned = newDeleteOwned;
    }

    public static void clear() {
        set(List.of(), false);
        DisabledItems.setClient(List.of());
    }
}
