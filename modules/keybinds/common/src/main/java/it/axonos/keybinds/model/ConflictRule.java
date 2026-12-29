package it.axonos.keybinds.model;

import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.platform.IKeybindPlatformHelper;
import it.axonos.keybinds.platform.KeyNames;

import java.util.Set;

 
@FunctionalInterface
public interface ConflictRule {

    boolean conflicts(KeybindEntry a, KeybindEntry b);

     
    ConflictRule SAME_KEY = (a, b) -> a != b && !KeyNames.isUnbound(a.stagedKey()) && a.stagedKey().equals(b.stagedKey());

     
    static ConflictRule of(IKeybindPlatformHelper platform) {
        return withDebugCombos((a, b) -> {
            if (a.external() != null || b.external() != null) {
                return externalConflict(a, b);
            }
            if (a.mapping() == null || b.mapping() == null) {
                return SAME_KEY.conflicts(a, b);
            }
            return platform.isConflicting(a.mapping(), a.stagedKey(), a.modifierKeys(),
                b.mapping(), b.stagedKey(), b.modifierKeys());
        });
    }

     
    static ConflictRule withDebugCombos(ConflictRule rule) {
        return (a, b) -> {
            Boolean debug = DebugCombos.conflicts(a, b);
            return debug != null ? debug : rule.conflicts(a, b);
        };
    }

    static boolean externalConflict(KeybindEntry a, KeybindEntry b) {
        if (!SAME_KEY.conflicts(a, b)) {
            return false;
        }
        ExternalKeybind ea = a.external();
        ExternalKeybind eb = b.external();
        if ((ea != null && !ea.blocksOtherActions()) || (eb != null && !eb.blocksOtherActions())) {
            return false;
        }
        if (ea != null && eb != null) {
            boolean contextsOverlap = (ea.activeInGame() && eb.activeInGame()) || (ea.activeInGui() && eb.activeInGui());
            return contextsOverlap && Set.copyOf(a.modifierKeys()).equals(Set.copyOf(b.modifierKeys()));
        }
        ExternalKeybind external = ea != null ? ea : eb;
        KeybindEntry externalEntry = ea != null ? a : b;
        return external.activeInGame() && externalEntry.modifierKeys().isEmpty();
    }
}
