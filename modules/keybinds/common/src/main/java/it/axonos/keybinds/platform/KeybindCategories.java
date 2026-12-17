package it.axonos.keybinds.platform;

import it.axonos.core.platform.ModInfo;
import it.axonos.core.platform.Services;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

 
public final class KeybindCategories {

     
    private static final Set<String> VANILLA = Set.of(
        "key.categories.movement", "key.categories.misc", "key.categories.multiplayer", "key.categories.gameplay",
        "key.categories.ui", "key.categories.inventory", "key.categories.creative");

     
    private static final Set<String> NOISE = Set.of("key", "keys", "keybind", "keybinds", "keybinding", "keybindings",
        "category", "categories", "general", "main", "controls", "title", "name");

    private KeybindCategories() {
    }

     
    private static final String VANILLA_PREFIX = "key.category.minecraft.";

     
    public static boolean isVanilla(String category) {
        return VANILLA.contains(category) || category.startsWith(VANILLA_PREFIX);
    }

     
    public static String displayName(String category) {
        if (Language.getInstance().has(category)) {
            return I18n.get(category);
        }
        return prettify(lastMeaningfulToken(category));
    }

     
    public static String modDisplayName(String category) {
        if (isVanilla(category)) {
            return "Minecraft";
        }
        for (String token : category.toLowerCase(Locale.ROOT).split("[.:/]")) {
            if (token.isEmpty() || NOISE.contains(token)) {
                continue;
            }
            Optional<ModInfo> mod = Services.PLATFORM.getModInfo(token);
            if (mod.isPresent()) {
                return mod.get().displayName();
            }
        }
        return displayName(category);
    }

    private static String lastMeaningfulToken(String category) {
        String[] tokens = category.split("[.:/]");
        for (int i = tokens.length - 1; i >= 0; i--) {
            if (!tokens[i].isEmpty() && !NOISE.contains(tokens[i].toLowerCase(Locale.ROOT))) {
                return tokens[i];
            }
        }
        return category;
    }

    private static String prettify(String token) {
        StringBuilder out = new StringBuilder();
        for (String word : token.split("[_\\-]")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.isEmpty() ? token : out.toString();
    }
}
